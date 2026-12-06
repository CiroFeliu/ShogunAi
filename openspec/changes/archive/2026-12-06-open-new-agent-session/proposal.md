# Proposal

## Why

Some work runs several agent sessions on the same checkout because a worktree doesn't fit (for example an Obsidian vault, which only sees the main checkout). Today `taxilane open <target> --herdr` on a checkout Herdr already has open only focuses its live agent, and the agent that wants another session there has no sanctioned way to start one: launching it by hand needs `herdr pane run` or `herdr agent start`, which agents are told not to use because they are loose launches or typing into another session's terminal.

## What Changes

- New `--new` option for `taxilane open <task id | path | branch>`: it always starts another agent session instead of focusing the live one.
  - Herdr: when Herdr already has the worktree's workspace open, a new focused tab is created in that workspace, in the worktree's folder and with the worktree's environment, and the project's agent (or the one `--agent` names) is started in that tab's pane. When the workspace isn't open, the open behaves exactly as today (the workspace is created with the agent in it).
  - Orca: a new focused terminal is started in the worktree with the agent, even when one of its terminals already runs a live agent.
- It works for every target `open` accepts, the main checkout included, not only worktrees created by Taxilane.
- The session name gets the usual `-2`, `-3`… suffix when a live Claude session already has it, so every session can be messaged.
- `--json` reports the new pane (Herdr) or terminal (Orca), the agent and the session name, with the outcome `started-agent`.
- `--new` isn't accepted in a multirepo folder (groups and the multirepo agent): a usage error says so.
- The `parallel` workflow rules (`taxilane guide parallel`) gain a rule naming `taxilane open <id | path> --<runner> --new` for another session in a checkout that already has one; the session-start context is unchanged.
- Docs: the CLI guide and the agents page (recipes) describe `--new`, in English and Spanish.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `herdr-integration`: `taxilane open --herdr --new` opens another agent session in a new tab of the worktree's workspace.
- `orca-integration`: `taxilane open --orca --new` starts another agent session in a new terminal.
- `agent-workflow-guide`: the `parallel` topic names `--new` for another session in a checkout that already has one.

## Impact

- `core`: `HerdrClient` gains `createTab`, implemented in `CliHerdrClient` with `herdr tab create`; `OpenWorktreeInHerdrUseCase`, `OpenWorktreeInOrcaUseCase` and the `AgentRunner` port take a "new session" flag; `WorkflowRules` gains a rule.
- `cli`: `parseOpen`, `CliCommand.Open`, the open dispatch, the multirepo open guard and the help text.
- Desktop app: unchanged (its "Open in Herdr/Orca" keeps the default behaviour).
- Docs: `docs/guide/cli.md`, `docs/agents.md` and their `.es.md` translations; roadmap only if it lists this.
