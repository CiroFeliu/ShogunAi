## MODIFIED Requirements

### Requirement: Report the session name of a focused agent
When `taxilane open --herdr` only focuses a live agent, it SHALL focus the pane whose foreground processes include a live Claude session whose folder is the opened folder, preferring the session with the name Taxilane would give it and otherwise the most recently started one, and SHALL report that session's name as `session_name`.

#### Scenario: Already open
- **WHEN** the worktree's live agent is focused and the registry has a live session named `main-repo-task-123` in its folder
- **THEN** the result has `herdr` `focused` and `session_name` `main-repo-task-123`

#### Scenario: Already open with a name of its own
- **WHEN** the focused session was started by hand and Claude Code named it `task-123-1a`
- **THEN** the result has `session_name` `task-123-1a`

#### Scenario: Several sessions in one workspace
- **WHEN** pane `w1:p2` runs the live session `main-repo-task-123-2`, pane `w1:p1` runs a Claude started by hand without a name, and the user runs `taxilane open TASK-123 --herdr`
- **THEN** pane `w1:p2` is focused and the result has `session_name` `main-repo-task-123-2`

#### Scenario: Focused session not found
- **WHEN** the focused agent isn't Claude, or no live session in the registry is in its folder
- **THEN** `session_name` is `null`

## ADDED Requirements

### Requirement: Focus the Orca terminal of the preferred session
When `taxilane open --orca` only focuses a live agent, it SHALL focus the terminal whose handle a live Claude session in the opened folder carries in its process environment, preferring sessions as `taxilane open --herdr` does, and SHALL report that session's name as `session_name`.

#### Scenario: Several sessions in one worktree
- **WHEN** terminal `term_b` runs the live session `main-repo-task-123-2`, terminal `term_a` runs a Claude started by hand without a name, and the user runs `taxilane open TASK-123 --orca`
- **THEN** terminal `term_b` is focused and the result has `session_name` `main-repo-task-123-2`

### Requirement: Focused agent without a session tied to it
When no live session in the opened folder is tied to a pane or terminal, `taxilane open --herdr` and `--orca` SHALL focus the first one with a live agent. They SHALL report a session name only when Taxilane couldn't read where any session runs, that pane or terminal is the only one running Claude, and the folder has exactly one live named session; otherwise `session_name` SHALL be `null`.

#### Scenario: Where the session runs can't be read
- **WHEN** Herdr reports no foreground processes for the workspace's only Claude pane and the folder has one live session named `main-repo-task-123`
- **THEN** that pane is focused and `session_name` is `main-repo-task-123`

#### Scenario: Session shown to run elsewhere
- **WHEN** the workspace's only Claude pane runs pid 500 and the folder's only live session, `main-repo-task-123`, runs as pid 900 in another editor
- **THEN** that pane is focused and `session_name` is `null`

#### Scenario: Several Claude panes or sessions
- **WHEN** two panes of the workspace run Claude, the folder has two live named sessions and neither session's process is in a pane
- **THEN** the first pane with a live agent is focused and `session_name` is `null`
