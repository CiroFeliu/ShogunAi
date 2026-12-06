## ADDED Requirements

### Requirement: Open another agent session in Herdr from the command line
`taxilane open <target> --herdr --new` SHALL start another agent session for the target instead of focusing a live one. When Herdr already has the target's workspace open, it SHALL create a new focused tab in that workspace, in the target's folder and with every variable `taxilane env` prints for it, and start the agent there, keeping the existing tabs and panes. Otherwise it SHALL open the workspace as without `--new`.

#### Scenario: Workspace open with a live agent
- **WHEN** Herdr has the worktree of TASK-123 open with a live agent in pane `w1:p1` and the user runs `taxilane open TASK-123 --herdr --new`
- **THEN** a new tab opens in that workspace in the worktree's folder with the worktree's environment, the agent launch command runs in its pane, pane `w1:p1` keeps its agent, and the output names the new pane

#### Scenario: Workspace not open
- **WHEN** Herdr doesn't have the worktree of TASK-123 open and the user runs `taxilane open TASK-123 --herdr --new`
- **THEN** the worktree opens in Herdr as with `taxilane open TASK-123 --herdr`

#### Scenario: Main checkout
- **WHEN** Herdr has the repository's main checkout open with a live agent and the user runs `taxilane open <main checkout path> --herdr --new`
- **THEN** a new tab opens in that workspace in the main checkout and the agent starts in it

#### Scenario: Another agent
- **WHEN** the user runs `taxilane open TASK-123 --herdr --new --agent codex` and the project declares an agent named Codex
- **THEN** the new tab runs Codex's launch command

#### Scenario: Agent not detected in the new tab
- **WHEN** Herdr doesn't report the agent in the new tab's pane within 10 seconds
- **THEN** the command fails with exit code 1 naming that pane and the command, and the tab is left open

### Requirement: Report another Herdr session for messaging
`taxilane open --herdr --new` SHALL name the new session distinctly from live Claude sessions, appending `-2`, `-3`… when a live session already has the name it would give, and SHALL report the new pane and the session name, on its line and in `--json` (`"herdr": "started-agent"`, `pane_id`, `agent`, `session_name`).

#### Scenario: Second Claude session in the main checkout
- **WHEN** a live Claude session named `main-repo` runs in the main checkout's workspace and the user runs `taxilane open <main checkout path> --herdr --new --json`
- **THEN** the agent command runs with `-n main-repo-2` and the JSON has `"herdr": "started-agent"`, the new tab's `pane_id` and `"session_name": "main-repo-2"`

### Requirement: Another session only for a single target
`taxilane open --new` SHALL be refused with a usage error (exit code 2) in a multirepo folder, both for a group and for the multirepo agent, and SHALL open nothing.

#### Scenario: Group target
- **WHEN** the user runs `taxilane open TASK-123 --herdr --new` in a multirepo folder
- **THEN** the command fails with a usage error saying `--new` opens a single repository's checkout, and opens nothing
