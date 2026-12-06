# Design

## Context

See proposal.md (Why). Taxilane already has two runners behind the `AgentRunner` port (`RunnerId { HERDR, ORCA }`, `runnerInUse`, `Settings.runner`), each with its own client port and argv adapter (`HerdrClient`/`CliHerdrClient`, `OrcaClient`/`CliOrcaClient`). The archived `orca-integration` and `orca-runner-choice` changes are the precedent for adding one.

The Herdr desktop app is two programs (read from `herdr-app --help`, `herdr-app --skill`, `hc --help`, `hc --skill` and the app's generated `AGENTS.md`, versions 0.1.20 / 0.1.23):

- `herdr-app`: the window. `herdr-app do <command> --arg value` runs an app command (`space.new {name, folder, argv, focus}`, `tab.new {space, folder, argv, focus}`, `space.close {id, confirmed}`, `agent.focus {terminal}`) and prints `{space, tab, terminal}` or `{error}` with exit code 1. `herdr-app ls` lists spaces, tabs and terminals and `herdr-app status` what the window shows; both need the window running.
- `hc` (herdr-core): the server that runs every terminal. `hc ls --json [--label k=v]` lists live terminals with labels, launch `cwd`, foreground folder and OSC 7501 `status` (`idle`, `working`, `done`, `blocked`, `error`). `hc kill <t>` ends one. Terminals the app shows carry the labels `herdr.space=<id>` and `herdr.tab=<id>`. A normal `hc` command starts a stopped core.
- Mods are JavaScript in `$HERDR_APP_HOME/mods/<name>/` (default `~/.config/herdr-app`), hot-reloaded, with `exec(cmd, args)`, `watchFolder(dir)`, `spaces()` (each with `folder` and `branch`), `settings()` and `localStorage`. There's no event API for "worktree created".
- The app keeps no shared state with Herdr TUI: different server, config (`~/.config/herdr-app` vs `~/.config/herdr`) and worktrees folder (`worktrees.directory`, default `~/.herdr/worktrees`).

## Goals / Non-Goals

**Goals:**
- Parity with the TUI runner for open, `--new`, agent states, closing on removal and the worktree hook, through a third `RunnerId`.
- No real `herdr-app`/`hc` write in tests: fakes and JSON fixtures, as `AGENTS.md` requires.

**Non-Goals:**
- Taxilane notifications for Herdr app agents (`AgentNotification`'s runner): the app already notifies; a follow-up on the roadmap.
- Orca-only features: board sync, emulator/simulator views, ports.
- Remote machines (`hc machine`, `space.new {machine}`): local machine only.
- The first-run tour and keyboard-shortcut texts keep naming Herdr and Orca; the shortcut follows the runner in use as it already does.
- Migrating a Herdr TUI setup (plugin, workspaces) to the app.

## Decisions

### A separate runner, not a Herdr variant
`RunnerId.HERDR_APP("Herdr app")` with its own port `HerdrAppClient` and adapter `CliHerdrAppClient`, its own `HerdrAppAgentRunner` and use cases. The maintainer first chose a variant of Herdr and changed to a separate runner once it was clear that no command, model (workspace/pane vs space/tab/terminal), config or server is shared: a variant would branch inside every `*Herdr*` use case. Shared logic that is genuinely the same (the `cd -- '<folder>' && <command>` launch line, session naming, waiting for an agent) is reused from the existing helpers, not copied.

### Enum order, flag and JSON key
`HERDR_APP` goes last in `RunnerId`, so `runnerInUse` and `runnersInUseOrder` keep Herdr, Orca first and older `settings.json` files deserialize unchanged. Today `RunnerId.flag` is `name.lowercase()` and doubles as the JSON key; `herdr_app` would be a poor flag. `flag` becomes `name.lowercase().replace('_', '-')` (`--herdr-app`) and a new `jsonKey` keeps `name.lowercase()` (`"herdr_app"`); Herdr's and Orca's flags and keys are unchanged. `handleKey` for Herdr app is `terminal`, as for Orca.

### Which command for what
- Structure (`space.new`, `tab.new`, `agent.focus`, `space.close`) through `herdr-app do`, because only the window may change spaces and tabs.
- Reads through `hc ls --json`: it works without the window and gives statuses and labels in one call. A worktree's terminals are those whose foreground folder (or launch `cwd` when there's none) is inside the worktree; its spaces are their `herdr.space` labels.
- Ending terminals when the window isn't running, on removal: `hc kill` per terminal.

Alternative rejected: starting agents with `hc run --keep --label herdr.space=<new id>` so the app adopts them without its window. It would work headless but can't focus anything, and invents space ids the app doesn't know until it's opened.

### Never start the core to read
`hc` starts a stopped core on any normal command. State reads and removal first check that the core is running without starting it, and do nothing when it isn't. The check is `hc server status --json` if it proves not to start the core (to verify in task 1), otherwise the presence of the core's socket from `HC_SOCKET`/its default path. Opening a worktree may start the core: it starts the app anyway.

### Starting the window
When `herdr-app status` fails, Taxilane launches `herdr-app` detached (no arguments opens the window) and polls `herdr-app status` every 500 ms for up to 30 s, as Orca's open does with `orca open`. On macOS this goes through the binary in `~/.local/bin`, which links into `~/Applications/Herdr.app`.

### Environment for the agent
`space.new` and `tab.new` take `argv` but no environment. The agent runs as `argv = ["env", "N=V", …, <agent command>]` (PowerShell `$env:N='V';` prefix on Windows), the approach Orca's open already uses. The shell left after the agent exits doesn't have the variables; that's acceptable and documented, like Orca.

### Opening flow
1. Read terminals (`hc ls --json`). If one in the worktree reports a status and belongs to a space → `agent.focus` → FOCUSED.
2. Else if the worktree has a space → `tab.new {space, folder, argv, focus: true}` → STARTED_AGENT.
3. Else `space.new {name: <worktree id>, folder, argv, focus: true}` → OPENED.
4. Wait up to 10 s (500 ms polls of `hc ls --json`, or Claude's session registry) for a status on the returned terminal.
`--new` skips step 1. Groups and the multirepo agent loop over worktrees as Orca's group open does.

### The mod watches the app's worktrees folder, not spaces
The mod (`integrations/herdr-app/mods/taxilane/main.js`, `mod.json` with `"place": "none"`) reads `settings().worktrees.directory` (default `~/.herdr/worktrees`), lists `<directory>/<repo>/<branch>` checkouts on start and after each `watchFolder` wake-up, and compares with the set it recorded in `localStorage`. New checkout → it records the branch and main repository (`git rev-parse --abbrev-ref HEAD` and `--path-format=absolute --git-common-dir` through `exec`) and runs `taxilane hook herdr-app created <path>`. Gone checkout → `taxilane hook herdr-app removed <path> --branch <b> --repo <r>`. Only the app's "New worktree" puts checkouts there; Taxilane's own worktrees live in the project's worktrees folder, so the mod never reprovisions them.

Alternative rejected: reacting to new entries in `spaces()`. Opening a Taxilane worktree in the app also creates a space, so the mod couldn't tell the two apart, and a removed space doesn't mean a removed checkout.

`taxilane hooks --herdr-app` copies the mod's files, shipped as resources of the `cli` jar and of the desktop app, into the mods folder, replacing an older copy. The first run of `created`/`removed` reuses `provisionWorktreeAt` and the branch deletion of `hookHerdr`, moved into a shared helper file.

### Code placement and the length caps
New CLI parsing, the `hook herdr-app` and `hooks --herdr-app` commands and JSON live in new files (`HerdrAppCommands.kt`, `HerdrAppHookCommand.kt`); `TaxilaneCli.kt`, `CommandJson.kt`, `WorktreeArguments.kt`, `AppContainer.kt`, `ProjectWorktrees.kt` and `WorktreeBoard.kt` only get dispatch lines or `when` branches. Any of them that no longer fits its cap has code moved out in this change. New errors go in a `WorktreeError.HerdrApp*` group, in its own file if `WorktreeError.kt` doesn't fit.

### Tests
`FakeHerdrAppClient` in `testFixtures`; JSON fixtures in `core/src/test/resources/herdr-app/` captured from the real commands in task 1; the e2e `FakeRunner` learns `herdr-app` and `hc`. `core` and `cli` keep 100% lines and branches; no new kover exclusion.

## Risks / Trade-offs

- [The app and core are young (0.1.x) and their JSON may change] → Parse leniently (ignore unknown keys), keep fixtures per version, and fail with the command's own error text.
- [`hc ls` starts the core] → The running-core check before every passive read; covered by a test that the fake records no `ls` when the core is down.
- [The mod runs only while the app's window is open] → A checkout created and removed while the window is closed is missed; on the next start the mod diffs the folder against its record and reports what changed. Documented.
- [`env` prefix leaves the tab's shell without the variables] → Same trade-off as Orca; documented in `docs/agents.md`.
- [Matching terminals to worktrees by folder] → An agent that `cd`s out of the worktree is lost; the launch `cwd` is the fallback.

## Migration Plan

Additive: no setting changes meaning. `JsonSettingsFile` decodes with `ignoreUnknownKeys` but not `coerceInputValues`, so today an unknown `runner` value makes the whole file unreadable and every setting falls back to its default. This change turns on `coerceInputValues` there, so an unknown runner reads as no choice, and tests it. A version of Taxilane older than this change still can't read a file that recorded `HERDR_APP`: going back means choosing Herdr or Orca first, which the docs say.

## Open Questions

- Exact JSON shapes of `hc ls --json`, `herdr-app do` and `herdr-app status` with no window, and whether `hc server status` starts a stopped core. Task 1 captures them in an isolated session (own `HC_SESSION`, `XDG_*`, `HERDR_APP_HOME`, no `HERDR_*` variables), with the maintainer's permission for the exact commands; they only shape parsing and fixtures.
