# Spec Delta

## Purpose

Lets Taxilane use the Herdr desktop app (herdr-app on herdr-core) as a runner: opening worktrees and agents in its spaces, reading its agents' states, closing its spaces when worktrees are removed, and provisioning worktrees the app creates itself.

## ADDED Requirements

### Requirement: Detect the Herdr app
Taxilane SHALL treat the Herdr app as installed when both the `herdr-app` and `hc` commands are found, on `PATH` or in `~/.local/bin` (`herdr-app.exe` and `hc.exe` on Windows). Herdr TUI's `herdr` command SHALL NOT count as the Herdr app, nor the Herdr app as Herdr TUI.

#### Scenario: Only the app installed
- **WHEN** `herdr-app` and `hc` are in `~/.local/bin` and `herdr` isn't installed
- **THEN** Herdr app is an installed runner and Herdr isn't

#### Scenario: Core without the app
- **WHEN** `hc` is installed but `herdr-app` isn't
- **THEN** Herdr app isn't an installed runner

### Requirement: Offer "Open in Herdr app"
When the Herdr app is installed, the worktree's detail, its row's context menu, the command palette, the tray and the menu bar SHALL offer an "Open in Herdr app" action, as the primary action when Herdr app is the runner in use and in "Open with…" otherwise.

#### Scenario: Herdr app is the runner in use
- **WHEN** the runner in use is Herdr app and the user selects a worktree
- **THEN** the detail's primary action reads "Open in Herdr app" and ⌘O opens the worktree in the Herdr app

#### Scenario: App not installed
- **WHEN** the Herdr app isn't installed
- **THEN** no "Open in Herdr app" action is shown anywhere

### Requirement: Start the app before opening
When the Herdr app is installed but its window isn't running, opening a worktree in it SHALL start the app and wait up to 30 seconds for it to accept commands before opening the worktree. When it doesn't in time, the open SHALL fail with a message and change nothing.

#### Scenario: Window closed
- **WHEN** the app's window isn't running and the user opens a worktree in the Herdr app
- **THEN** Taxilane starts the app, waits until it accepts commands and then opens the worktree

#### Scenario: App doesn't start
- **WHEN** the app doesn't accept commands within 30 seconds
- **THEN** the open fails naming the Herdr app, and no worktree, space or terminal is changed

### Requirement: Focus a live agent
When herdr-core has a live terminal shown in the Herdr app, in the worktree's folder, that reports an agent status, opening the worktree in the Herdr app SHALL focus that agent and SHALL NOT type anything into any terminal nor open a space or tab.

#### Scenario: Agent already running
- **WHEN** the worktree has an agent reporting `idle` in a Herdr app space and the user opens it in the Herdr app
- **THEN** the app focuses that agent and the outcome is "focused"

### Requirement: Open the worktree as a space with its agent
When no live agent runs in the worktree, opening it in the Herdr app SHALL create a focused space in the worktree's folder, named after the worktree, whose first tab runs the agent launch command with every variable `taxilane env` prints for the worktree.

#### Scenario: First open
- **WHEN** the worktree has no Herdr app terminal and the user opens it in the Herdr app
- **THEN** a new focused space opens in the worktree's folder running the agent with the worktree's environment, and the outcome is "opened"

#### Scenario: Space open without an agent
- **WHEN** the worktree already has a Herdr app space but no live agent in it
- **THEN** Taxilane adds a focused tab to that space running the agent, does not create another space, and the outcome is "started agent"

### Requirement: Wait for the agent to start
After starting the agent command in the Herdr app, Taxilane SHALL wait up to 10 seconds for herdr-core to report an agent status in that terminal, or for Claude Code's session registry to show a live session in the worktree's folder. When the time runs out, the open SHALL fail with an error naming the terminal and the agent command.

#### Scenario: Agent never reports
- **WHEN** the agent started in the new terminal reports no status within 10 seconds and no live Claude session appears
- **THEN** the open fails naming the terminal's address and the agent command, and the terminal is left open for the user to read

### Requirement: Open from the command line
`taxilane open <target> --herdr-app`, or `taxilane open <target>` without a runner flag when Herdr app is the runner in use, SHALL open the worktree in the Herdr app exactly as the desktop app's "Open in Herdr app" does, print one line saying what happened, and with `--json` report `path`, `branch`, `herdr_app` (`opened`, `started_agent` or `focused`), `terminal`, `agent` and `session_name`. `--herdr`, `--orca` and `--herdr-app` SHALL be mutually exclusive.

#### Scenario: JSON output
- **WHEN** the user runs `taxilane open TASK-123 --herdr-app --json` on a worktree without a Herdr app space
- **THEN** the output reports `"herdr_app": "opened"` with the new terminal's address in `terminal`

#### Scenario: Two runner flags
- **WHEN** the user runs `taxilane open TASK-123 --herdr --herdr-app`
- **THEN** the command fails with a usage error (exit code 2) and opens nothing

### Requirement: Report failures on the command line
`taxilane open --herdr-app`, and `taxilane open` when Herdr app is the runner in use, SHALL report on standard error, with exit code 1, that the Herdr app isn't installed, that it didn't start, that its command failed, or that the agent didn't start.

#### Scenario: Not installed
- **WHEN** the user runs `taxilane open TASK-123 --herdr-app` and the Herdr app isn't installed
- **THEN** standard error says the Herdr app isn't installed and the exit code is 1

### Requirement: Open another session
`taxilane open <target> --herdr-app --new` SHALL start another agent session in a new focused tab of the worktree's Herdr app space, creating the space when there's none, even when a live agent already runs there. It SHALL name the session distinctly from live Claude sessions, appending `-2`, `-3`… as with Herdr, and report the terminal and session name.

#### Scenario: Second session
- **WHEN** the worktree's space has a live agent and the user runs `taxilane open TASK-123 --herdr-app --new`
- **THEN** a new focused tab in that space runs the agent with session name `TASK-123-2`, and the output names its terminal

### Requirement: Open groups and the multirepo agent
Opening a multirepo group in the Herdr app SHALL open each of its worktrees as `Open in Herdr app` does for one worktree, reporting each worktree's result, and opening the multirepo agent SHALL do the same in the multirepo folder.

#### Scenario: Group of two
- **WHEN** the user opens a group with an API and an app worktree in the Herdr app
- **THEN** each worktree gets its own space with its agent, and a failure in one is reported without stopping the other

### Requirement: Tell the outcome in the desktop app
After "Open in Herdr app", the desktop app SHALL say, in English and Spanish, whether the worktree was opened with its agent, its agent was started in its open space, or its live agent was focused, and SHALL show an agent that didn't start as an error naming the terminal.

#### Scenario: Focused
- **WHEN** "Open in Herdr app" focuses a live agent
- **THEN** the app says the agent was focused in the Herdr app

### Requirement: Read agent states from herdr-core
Taxilane SHALL read the Herdr app's agents from herdr-core at most once per check for all projects, matching terminals to worktrees by folder and mapping `working`, `blocked`, `done`, `idle` and `error` to the worktree's agent state. It SHALL NOT start herdr-core or the app to read them, and after a failed read SHALL wait at least 30 seconds before trying again.

#### Scenario: Agent needs you
- **WHEN** a Herdr app agent in a worktree reports `blocked`
- **THEN** the worktree shows "Waiting for you" with Herdr app as its runner

#### Scenario: Core not running
- **WHEN** herdr-core isn't running
- **THEN** no herdr-core command that would start it runs, and the worktrees show no Herdr app agents

#### Scenario: Read fails
- **WHEN** reading the agents fails
- **THEN** the rest of the worktree list is shown without delay and no read is tried again for 30 seconds

### Requirement: Close the space when a worktree is removed
Every Taxilane removal path (the desktop app's remove action and "Clean up", `taxilane remove`, `taxilane clean --yes` and `taxilane hook worktree-remove`) SHALL close the Herdr app spaces of each worktree it actually removes, looking them up before removing, and end the herdr-core terminals in it when the window isn't running.

#### Scenario: Space open
- **WHEN** the user removes a worktree that has a Herdr app space
- **THEN** after the removal succeeds, the space and the agents in it are closed

### Requirement: Removal without the app stays the same
A removal SHALL behave as before, with no Herdr app message, when the Herdr app isn't installed, herdr-core isn't running or has no terminal in the worktree. Taxilane SHALL NOT start the app or herdr-core to remove a worktree. When closing fails, the removal SHALL still succeed and a warning SHALL name the worktree and the error.

#### Scenario: Closing fails
- **WHEN** closing the worktree's space fails
- **THEN** the worktree is removed and a warning names the worktree and the Herdr app's error

### Requirement: Warn before removing
Before the user confirms a removal, Taxilane SHALL say which of the worktrees to remove have Herdr app terminals and that those, with their agents, will be closed. The lookup SHALL NOT delay or block the confirmation.

#### Scenario: Cleanup dialog
- **WHEN** the user opens "Clean up" with a merged worktree that has a Herdr app agent
- **THEN** the dialog says that worktree's Herdr app space and agent will be closed

### Requirement: Ship a Taxilane mod for the app
The repository SHALL ship a Herdr app mod in `integrations/herdr-app/mods/taxilane/` with no visible panel. `taxilane hooks --herdr-app`, and an action in Settings, SHALL install it into the app's mods folder (`$HERDR_APP_HOME/mods/taxilane`, default `~/.config/herdr-app/mods/taxilane`), replacing an older copy, and say where.

#### Scenario: Install the mod
- **WHEN** the user runs `taxilane hooks --herdr-app` with the Herdr app installed
- **THEN** the mod's files are copied into `~/.config/herdr-app/mods/taxilane/` and the command prints that path

#### Scenario: App not installed
- **WHEN** the user runs `taxilane hooks --herdr-app` and the Herdr app isn't installed
- **THEN** the command fails saying the Herdr app isn't installed and copies nothing

### Requirement: The mod reports worktrees the app creates
While the app runs, the mod SHALL run `taxilane hook herdr-app created <path>` once for each checkout that appears in the app's worktrees folder (`worktrees.directory` in its settings, default `~/.herdr/worktrees`), and `taxilane hook herdr-app removed <path> --branch <branch> --repo <repository>` once for each that disappears, with the branch and main repository it recorded when the checkout appeared.

#### Scenario: New worktree in the app
- **WHEN** the user creates a worktree with the app's "New worktree" dialog
- **THEN** the mod runs `taxilane hook herdr-app created` with the new checkout's path

#### Scenario: Worktree made by Taxilane
- **WHEN** Taxilane creates a worktree in its own worktrees folder and opens it in the app
- **THEN** the mod runs no hook for it

### Requirement: Provision worktrees the app creates
`taxilane hook herdr-app created <path>` SHALL provision the worktree like `taxilane provision <path>`, printing each copied file's relative path, and when the repository has a Taxilane project and the worktree isn't inside its worktrees folder, SHALL print a note naming that folder and recommending creating worktrees from Taxilane.

#### Scenario: Provisioned
- **WHEN** the mod reports a new checkout of a repository with a Taxilane project
- **THEN** the worktree gets the project's files and the note names the project's worktrees folder

### Requirement: Delete the merged branch of a worktree the app removes
`taxilane hook herdr-app removed <path> --branch <branch> --repo <repository>` SHALL, when the repository has a Taxilane project, delete the branch only if it is merged into the project's main branch, keeping it otherwise, as `taxilane hook herdr` does for Herdr's `worktree.removed`. It SHALL exit with code 0 in every case but a usage error.

#### Scenario: Merged branch
- **WHEN** the app removes a checkout whose branch `feature/login` is merged
- **THEN** the hook deletes `feature/login` and exits with code 0

#### Scenario: Unmerged branch
- **WHEN** the removed checkout's branch isn't merged
- **THEN** the branch is kept, a note saying so goes to standard error, and the command exits with code 0

#### Scenario: Repository without a Taxilane project
- **WHEN** the removed checkout's repository has no Taxilane project
- **THEN** no branch is deleted and the command exits with code 0
