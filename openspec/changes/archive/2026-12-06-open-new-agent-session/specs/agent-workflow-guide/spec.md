## ADDED Requirements

### Requirement: Rule for another session in the same checkout
The `parallel` topic SHALL tell agents, when the runner in use is available, that another session in a checkout that already has one (for example the main checkout, when a worktree doesn't fit) is opened with `taxilane open <id | path> --<runner> --new`, naming the runner in use, and that it reports the new session's name to message it. The context injected at session start SHALL NOT carry this rule.

#### Scenario: Herdr in use
- **WHEN** Herdr is the runner in use and available, and the user runs `taxilane guide parallel`
- **THEN** the output says to open another session in a checkout that already has one with `taxilane open <id | path> --herdr --new`

#### Scenario: Runner not available
- **WHEN** no runner is available and the user runs `taxilane guide parallel`
- **THEN** the rule is listed under "Not applicable here:" with its condition

#### Scenario: Session start
- **WHEN** a Claude Code session starts in a worktree and Herdr is available
- **THEN** the context doesn't mention `--new`
