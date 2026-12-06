# Tasks

## 1. Herdr client

- [x] 1.1 Add `createTab(workspaceId, cwd, environment): String` to `HerdrClient` and implement it in `CliHerdrClient` with `herdr tab create --workspace <id> --cwd <path> [--env K=V]… --focus`, reading `.result.root_pane.pane_id`; cover the argv, the environment flags and an unexpected response in `CliHerdrClientTest` with a fixture of Herdr 0.9.5's output.
- [x] 1.2 Implement `createTab` in `FakeHerdrClient` (records the call, adds a pane to the workspace) so use-case tests can assert on it.

## 2. Use cases and runner port

- [x] 2.1 Add `newSession: Boolean = false` to `OpenWorktreeInHerdrUseCase.invoke`: when the workspace is already open, skip focusing and pane reuse, create a tab with the worktree's environment and launch the agent there with outcome `STARTED_AGENT`; covered in `OpenWorktreeInHerdrUseCaseTest` for a workspace with a live agent (new tab, live pane untouched, nothing focused), a workspace not open (same as today) and the agent not starting in the tab (error names the tab's pane).
- [x] 2.2 Add `newSession: Boolean = false` to `OpenWorktreeInOrcaUseCase.invoke`, skipping `focusLiveAgent`; covered by a test where a live agent exists and a new terminal is started with a `-2` session name.
- [x] 2.3 Add `newSession: Boolean = false` to `AgentRunner.openWorktree` and pass it through `HerdrAgentRunner` and `OrcaAgentRunner`; covered in `AgentRunnersTest`.
- [x] 2.4 Tie a focused agent to its session: `HerdrPaneProcesses.foregroundPids` read from `foreground_processes` in `CliHerdrClient`; `HerdrAgentLauncher.focusLiveAgent` and `OrcaAgentLauncher.focusLiveAgent` focus the pane or terminal of the preferred live session and report its name, and report a name without a tie only when one Claude pane or terminal and one named session exist; replace `ClaudeSessionNaming.focusedSessionName`; covered in `CliHerdrClientTest`, `HerdrAgentLauncherTest`, `ClaudeSessionNamingTest` and `OpenWorktreeInOrcaUseCaseTest`, and in `docs/guide/cli.md` and `.es.md`.

## 3. CLI

- [x] 3.1 Parse `--new` in `parseOpen` into `CliCommand.Open.newSession`; covered in `ParseArgumentsTest`.
- [x] 3.2 Pass `newSession` from `open` to the runner, and refuse `--new` in `openInMultirepo` with exit code 2 and a message saying it opens a single repository's checkout; covered by CLI tests for Herdr (line and `--json` with the new pane and `-2` session name), Orca, and the multirepo refusal. Keep `TaxilaneCli.kt` within its length cap, moving code out if needed.
- [x] 3.3 Document `--new` in `CliHelp` for both `--herdr` and `--orca` forms; covered by the help test.

## 4. Workflow guide

- [x] 4.1 Add the `parallel.open-new` rule (condition `RUNNER`, not in session start, runner-specific text); covered in `WorkflowRulesTest` for Herdr, Orca, not applicable, and its absence from the session-start context.

## 5. Docs

- [x] 5.1 Describe `--new` in `docs/guide/cli.md` (`open` section) and `docs/guide/cli.es.md`.
- [x] 5.2 Describe another session in the same checkout in `docs/agents.md` (Herdr and Orca recipes) and `docs/agents.es.md`; verify with `mkdocs build --strict` if available.

## 6. Verification

- [x] 6.1 Run `./gradlew test koverVerify` and get it green, covering every new line and branch.

## Workflow follow-up

- `code-review high` on the uncommitted change, fix what holds up, re-run `./gradlew test koverVerify`.
- `/opsx:archive`, check the roadmap (`docs/roadmap.md` and `.es.md`).
- Implementation commit, push, bring the branch up to date with `develop`, open the PR against `develop` assigned to CiroFeliu.
