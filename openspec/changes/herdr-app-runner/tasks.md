# Tasks

## 1. Herdr app port and CLI adapter

- [ ] 1.1 With the maintainer's permission for the exact commands and their undo, record JSON fixtures from Herdr app 0.1.20 / herdr-core 0.1.23 in an isolated session (own `HC_SESSION`, `XDG_CONFIG_HOME`, `XDG_DATA_HOME`, `XDG_STATE_HOME`, `HERDR_APP_HOME`, every `HERDR_*` variable unset; snapshot `hc ls` of the real core first and check it unchanged after the first write) into `core/src/test/resources/herdr-app/`: `hc ls --json` with idle/working/blocked/done agents and app labels, `hc server status --json` with the core stopped and running, `herdr-app status` with and without a window, `herdr-app do space.new`/`tab.new`/`agent.focus`/`space.close` results and an `{error}`. Settle the running-core check in `design.md`. Verify: fixtures use placeholder paths (`grep -r "$HOME"` is empty) and the real core's terminal list is unchanged.
- [ ] 1.2 Add `RunnerId.HERDR_APP("Herdr app")` last, `RunnerId.flag` as kebab-case and a new `jsonKey`, and `coerceInputValues` in `JsonSettingsFile`. Verify: tests that `--herdr`/`--orca` flags and JSON keys are unchanged, `HERDR_APP` gives `--herdr-app`/`herdr_app`, and a `settings.json` with an unknown runner keeps its other settings and reads as no choice.
- [ ] 1.3 Add the `HerdrAppClient` port, the `HerdrApp.kt` model (terminals with labels, folder and status; space and tab results), `WorktreeError.HerdrApp*` (`NotInstalled`, `NotStarted`, `CommandFailed`, `AgentNotStarted`) and `FakeHerdrAppClient` in `testFixtures`. Verify: `./gradlew :core:compileKotlin :core:compileTestFixturesKotlin` without warnings.
- [ ] 1.4 Implement `CliHerdrAppClient`: lookup of `herdr-app` and `hc` on `PATH` and in `~/.local/bin` (`.exe` on Windows, taking `osName`), argv commands, lenient parsing, the running-core check that never starts the core, starting the window detached and polling `herdr-app status`. Verify: `CliHerdrAppClientTest` against the fixtures and a fake `ShellCommandExecutor` asserts every argv and parsed field, both lookups and that no `hc ls` runs when the core is down.
- [ ] 1.5 Document the port and adapter in `docs/architecture/` (`domain.md`, `infrastructure.md`, `overview.md`) and their `.es.md`. Verify: `mkdocs build --strict`.

## 2. Open in Herdr app

- [ ] 2.1 Implement `OpenWorktreeInHerdrAppUseCase`: start the window (30 s), focus a live agent, else `tab.new` in the worktree's space, else `space.new`, with the `env` prefix (PowerShell on Windows) built by the helpers shared with Orca, and wait 10 s for the agent or the Claude session. Verify: use-case tests with `FakeHerdrAppClient` for every scenario of "Start the app before opening", "Focus a live agent", "Open the worktree as a space with its agent" and "Wait for the agent to start", including `/tmp` vs `/private/tmp`.
- [ ] 2.2 Add `--new` (new tab, distinct session name) and the group and multirepo-agent opens, and `HerdrAppAgentRunner` implementing `AgentRunner`. Verify: tests for "Open another session" and "Open groups and the multirepo agent".
- [ ] 2.3 Add `taxilane open --herdr-app` in a new file with dispatch lines only in `WorktreeArguments.kt`/`TaxilaneCli.kt`/`CommandJson.kt`: mutually exclusive runner flags, text and JSON output, exit codes, help, `agentRunner(id)`. Verify: CLI tests for "Open from the command line" and "Report failures on the command line"; e2e `FakeRunner` serves `herdr-app` and `hc` and `RunnerEndToEndTest` covers an open; `./gradlew :cli:run --args="open --help"` shows `--herdr-app`.
- [ ] 2.4 Add "Open in Herdr app" to the detail, row context menu, palette, tray and menu bar (`OpenTarget.HERDR_APP`), its outcome messages and errors in English and Spanish, and the runner badge. Verify: desktop tests for "Offer \"Open in Herdr app\"" and "Tell the outcome in the desktop app", i18n key parity; run the app (`taxilane headless start`) and open a sample worktree in the real Herdr app with the maintainer's go-ahead.
- [ ] 2.5 Document opening in the Herdr app in `docs/agents.md` (new "Herdr app" section), `docs/guide/cli.md`, `docs/guide/desktop-app.md` and `docs/guide/installation.md`, with Spanish translations, including the `env`-prefix trade-off. Verify: `mkdocs build --strict`.

## 3. Runner choice with three runners

- [ ] 3.1 Detect the Herdr app with the other tools and list it in Settings → Default runner, `runnerInUse` order Herdr, Orca, Herdr app, menus ordered by the runner in use, workflow rules naming it. Verify: tests for every scenario of the `runner-choice` and `default-runner` deltas.
- [ ] 3.2 Update "Choosing the runner" in `docs/agents.md` and its `.es.md`, including going back to an older Taxilane. Verify: `mkdocs build --strict`.

## 4. Agent states and removal

- [ ] 4.1 Add the Herdr app source to `DetectRunningAgentsUseCase`: one read per check after the running-core check, folder matching, status mapping (`error` as needs you), `AgentStateSource.HERDR_APP`, 30 s backoff. Verify: tests for every scenario of "Read agent states from herdr-core"; `taxilane status --json` reports `stateSource` `herdr_app`.
- [ ] 4.2 Implement `CloseHerdrAppSpacesUseCase` and wire it into `ProjectEngine`'s removal paths: look up before removing, `space.close` with the window running, `hc kill` otherwise, warning on failure, nothing when the core isn't running. Verify: tests for "Close the space when a worktree is removed" and "Removal without the app stays the same" across `remove`, `clean --yes` and `hook worktree-remove`.
- [ ] 4.3 Show the pre-removal notice in the desktop app's remove and "Clean up" dialogs and in the CLI. Verify: tests for "Warn before removing" in English and Spanish.
- [ ] 4.4 Document states and removal in `docs/agents.md` and its `.es.md`. Verify: `mkdocs build --strict`.

## 5. The Taxilane mod

- [ ] 5.1 Write the mod in `integrations/herdr-app/mods/taxilane/` (`mod.json` with `"place": "none"`, `main.js` watching `worktrees.directory`, recording branch and repository, running the hooks through `exec`) and its `README.md`. Verify: `herdr-app check integrations/herdr-app/mods/taxilane` passes, run in the isolated home from 1.1.
- [ ] 5.2 Implement `taxilane hook herdr-app created <path>` and `removed <path> --branch <b> --repo <r>` in a new file, sharing provisioning and merged-branch deletion with `hook herdr` through an extracted helper. Verify: CLI tests for "Provision worktrees the app creates" and "Delete the merged branch of a worktree the app removes"; `HerdrPlugin`/`hook herdr` tests still pass.
- [ ] 5.3 Implement `taxilane hooks --herdr-app` and the Settings action installing the mod from bundled resources into `$HERDR_APP_HOME/mods/taxilane`. Verify: tests for "Ship a Taxilane mod for the app" with a temporary home; a test that the bundled files equal `integrations/herdr-app/`.
- [ ] 5.4 With the maintainer's permission, install the mod in the real app and check "The mod reports worktrees the app creates": a worktree created and removed from the app's dialog is provisioned and its merged branch deleted; a Taxilane worktree opened in the app triggers nothing. Verify: observed behaviour, reported in the handoff.
- [ ] 5.5 Document the mod in `docs/agents.md` and `integrations/herdr-app/README.md`, with Spanish translations of the docs page. Verify: `mkdocs build --strict`.

## 6. Integration checks

- [ ] 6.1 Run `./gradlew test koverVerify` and `./gradlew :cli:e2eTest`; raise coverage floors crossed past a whole percentage. Verify: both pass; `FILE_LENGTH_CAPS` unchanged.
- [ ] 6.2 End-to-end with the real Herdr app: `taxilane open <id> --herdr-app`, `--new`, the "Waiting for you" state of a blocked agent, and removing the worktree closing its space; Herdr TUI's workspaces unchanged. Verify: observed behaviour, reported in the handoff.

## Workflow follow-up

- Code review (`code-review high`), archive (`/openspec-archive-change`) with the roadmap update in `docs/roadmap.md` and `.es.md` (Herdr app runner done; follow-ups: notifications, remote machines), implementation commit, push, PR to `develop`.
