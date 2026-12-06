## ADDED Requirements

### Requirement: Open another agent session in Orca from the command line
`taxilane open <target> --orca --new` SHALL start the agent in a new focused terminal of the target's workspace with every variable `taxilane env` prints for it, even when one of its terminals already runs a live agent, and SHALL keep the existing terminals. It SHALL name the session distinctly from live Claude sessions and report the new terminal and the session name, on its line and in `--json` (`"orca": "started-agent"`, `terminal`, `agent`, `session_name`).

#### Scenario: Live agent in the worktree
- **WHEN** one of the worktree's Orca terminals runs a live Claude session named `main-repo-task-123` and the user runs `taxilane open TASK-123 --orca --new --json`
- **THEN** a new terminal runs the agent command with `-n main-repo-task-123-2`, the existing terminal keeps its agent, and the JSON has `"orca": "started-agent"`, the new terminal and `"session_name": "main-repo-task-123-2"`

#### Scenario: No live agent
- **WHEN** none of the worktree's Orca terminals runs a live agent and the user runs `taxilane open TASK-123 --orca --new`
- **THEN** the worktree opens in Orca as with `taxilane open TASK-123 --orca`
