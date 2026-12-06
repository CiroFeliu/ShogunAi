# Design

## Context

`taxilane open --herdr` goes through `OpenWorktreeInHerdrUseCase`: `herdr worktree open --cwd <repo> --path <target> --focus` finds or creates the workspace, then, when it was already open, `HerdrAgentLauncher.focusLiveAgent` focuses a live agent and returns, or `paneForAgent` picks an idle pane to reuse or a split. The agent is started with `herdr pane run <pane> "cd '<folder>' && <named command>"` and its start is verified by polling `herdr pane list`. The same path already serves the main checkout: `findWorktreeTarget` accepts the main worktree and `herdr worktree open --path <main checkout>` resolves to the repository's own workspace.

Herdr 0.9.5's `herdr tab create` takes `--workspace`, `--cwd`, `--label`, `--env KEY=VALUE` and `--focus`, and returns `.result.tab` and `.result.root_pane`; it can't launch a command itself. It was agreed while planning this change that Taxilane starts the agent in the tab's root pane with `herdr pane run`, as it already does in panes it splits: Taxilane only types into a pane it has just created, never into another session's terminal.

`taxilane open --orca` goes through `OpenWorktreeInOrcaUseCase`, which returns early from `OrcaAgentLauncher.focusLiveAgent` and otherwise starts a new terminal with `OrcaAgentLauncher.start`.

## Goals / Non-Goals

**Goals:**
- One flag, `--new`, with the same meaning on both runners: skip focusing and reusing, always start another session.
- Reuse the existing launcher, naming (`ClaudeSessionNaming.freeName` already appends `-2`, `-3`…) and start verification.

**Non-Goals:**
- No desktop-app action for another session; the desktop app keeps "Open in Herdr/Orca" as it is.
- No `--new` for multirepo groups or the multirepo agent (refused with a usage error): a group opens one session per repository, and "another session of every repository" has no clear use yet.
- No tab label beyond Herdr's default.

## Decisions

- **New tab, not a split.** A tab keeps the existing session's layout intact and gives the new session the full window; a split would shrink the live agent's pane on every extra session. Alternative considered: splitting the live pane, as the "Add a pane to the open workspace" path does; rejected for the layout reason.
- **`HerdrClient.createTab(workspaceId, cwd, environment): String`** returning the root pane id, implemented with `herdr tab create --workspace <id> --cwd <path> [--env K=V]… --focus`. The environment goes through `--env`, as `splitPane` does, so the tab's shell has the worktree's variables.
- **The flag travels as a parameter, `newSession: Boolean = false`,** on `AgentRunner.openWorktree`, `OpenWorktreeInHerdrUseCase.invoke` and `OpenWorktreeInOrcaUseCase.invoke`. Default `false` keeps every current caller (desktop app, tests) unchanged. Alternative considered: a separate `openAnotherSession` port method; rejected because both runners only differ from `openWorktree` by skipping one step.
- **Herdr flow with `newSession`:** after `openWorktree`, when `alreadyOpen`, skip `focusLiveAgent` and `paneForAgent`, resolve the environment, `createTab`, then `launcher.launch(..., HerdrOutcome.STARTED_AGENT, sessionName, path)`. When the workspace wasn't open, follow the existing fresh-open path (its outcome stays `OPENED`).
- **Orca flow with `newSession`:** skip `focusLiveAgent`; everything else (device view, environment, start) is unchanged.
- **CLI:** `parseOpen` accepts `--new`; `CliCommand.Open` gains `newSession`; `open` passes it to the runner; `openInMultirepo` refuses it with exit code 2. The human line and `--json` reuse `openingLine`/`openJson`, which already carry `STARTED_AGENT`, the pane or terminal and the session name.
- **Workflow rule `parallel.open-new`,** condition `RUNNER`, not in session start, its text built per runner like `parallel.open`. The session-start context keeps its line budget.
- **Focusing ties the session to its pane or terminal.** With `--new`, several live sessions in one checkout become normal, and a plain `open` used to focus the first live pane while naming the expected or newest session from the registry, with no link between the two, so an orchestrator could message the wrong session. Herdr's `pane process-info` lists the pids of a pane's foreground processes (the `claude` process is among them, also under `headroom wrap`), so `HerdrPaneProcesses` gains `foregroundPids` and `HerdrAgentLauncher.focusLiveAgent` focuses the Claude pane holding the preferred live session (expected name, then newest). Orca already ties a session to a terminal through `ORCA_TERMINAL_HANDLE` in the session process's environment (`ClaudeSessionNaming.terminalOf`), and `OrcaAgentLauncher.focusLiveAgent` uses it the same way. When nothing ties a session to a pane, a name is reported only when Taxilane couldn't read where any session runs and it is unambiguous: one Claude pane or terminal and one named session in the folder; when it could read them and none matches, the session runs elsewhere (another editor, another terminal) and no name is reported. Alternative considered: reporting a name only with exactly one session; rejected because it drops the name in the common case of one Herdr session plus a session elsewhere in the same folder.
- **File length caps:** `TaxilaneCli.kt` is close to its cap; the multirepo refusal and the flag wiring are a few lines. If it doesn't fit, the multirepo open guard moves to a file of its own rather than raising the cap.

## Risks / Trade-offs

- [`herdr tab create` changes its flags or response in a later Herdr version] → `CliHerdrClient` reads `.result.root_pane.pane_id` like `workspace create`, and an unexpected response fails with `HerdrCommandFailed` naming the command; tests use a fixture of 0.9.5's output.
- [The new tab's shell starts in a folder other than the target] → the launcher already prefixes `cd '<folder>' &&` to the command, so the agent runs in the target regardless.
- [Several sessions in one checkout edit the same files] → that is the user's explicit choice when a worktree doesn't fit; the workflow rule names it as the exception, not the default.
