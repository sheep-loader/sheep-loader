[中文](TESTING.md) | [English](TESTING.en.md)

# Sheep Loader 1.0 Acceptance Checklist (Manual)

Automated tests can only prove static/offline logic is correct; this checklist is for real-device acceptance before the 1.0 release. **Do not launch the game automatically**; testers execute each item manually and record results.

## 0. Automated Checks (Required Every Release)

```bash
cd sheep-loader
./mvnw -B clean test
bash scripts/package.sh
python3 scripts/verify-release.py release/sheep-loader-<version>
python3 scripts/generate-api-html.py --check
```

Pass criteria:
- Maven clean build and all tests pass (including `sheep-core` module tests, `sheep-api` contract/API tests, `sheep-loader` Hook/Adapter/CLI/embeddedCode tests, `sheep-installer` install/upgrade/rollback/uninstall and signing/verification/install-mod tests; `GameContractTest`, `HookTransformerTest`, and `AdapterGeneratorTest` run when game fixtures are provided and otherwise show skipped).
- `verify-release.py` outputs `Release verification OK`, and the package contains **no** `examples/` and no game classes/assets.
- `scripts/package.sh` generates `release/sheep-loader-<version>-windows-linux.zip` + `.sha256` and `release/sheep-loader-<version>-src.zip` + `.sha256` (no system `zip` command required).
- `python3 scripts/generate-api-html.py --check` outputs `[site-check] OK`.

## 1. Environment Matrix

| Environment | Version | Required |
|---|---|---|
| Steam official `game.jar` | 2026-12-19 build (sha256 `d27fbd…c496d`) | Yes |
| Legacy `aoh3.exe` | 2024-10-25 (sha256 `7621b2…fecc`) | Yes |
| Legacy `aoh3.exe` | 2024-10-21 (sha256 `df18d0…6153`) | Recommended |
| Windows 10/11 real machine | — | Yes |
| Linux + Wine (optional) | — | Recommended |
| Android real device (when mobile releases) | ARM64 Android 8+ | Yes (mobile) |

## 2. Install/Upgrade Checks

- [ ] Extract the release package and confirm there is no `examples/` directory; `sheep-mod/` initially installs only `sheep-api.jar` (plus `.sheep/`).
- [ ] On Windows run `install.bat`, or on Linux run `./install.sh <game-dir>`; the installer outputs `Original game files were not modified.`.
- [ ] `java -jar sheep-installer.jar doctor --game-dir <game>` returns `Result: OK`; `status` shows `Game matches: yes`, `Mods: 1`.
- [ ] Original game file verification: the sha256 of `game.jar` / `aoh3.exe` is unchanged before and after installation, and no files other than `sheep-mod/` are added to the game directory.
- [ ] After upgrading over an old version, the old `config.json` and user mods are preserved; no example/test mods are automatically added to `sheep-mod/`.
- [ ] Uninstall: `uninstall.bat/.sh` (without `--purge`) removes only `.sheep`, preserving mods and config; `--purge` removes the entire `sheep-mod/`.

## 2.5 0.8.5 New Capability Pre-checks (Static/Host-side)

- [ ] `HookTransformerTest` / `AdapterGeneratorTest` pass for all three builds: 22 target classes / 67 hooks.
- [ ] `preflight` outputs `[problem] invalid patch ...` for an invalid JSON patch; constructing two mods overriding the same target outputs `[conflict]`; the `scripts/` directory does not appear in overlay targets.
- [ ] Copy the script mod from source `examples/example-script-mod/` into `sheep-mod/` (or write your own) and pass `check-mod`; startup log shows `Loaded script mod script <mod>:scripts/main.js`; verify native buttons/script events on real hardware per item 3.2.
- [ ] Native button injection: register `NativeUi.addButton` on `MAIN_MENU` with a test mod, confirm on real hardware that the button appears and is clickable; after closing, the button is removed from the current menu.

## 2.6 0.9.3 New Capability Pre-checks

- [ ] The `report` bundle includes `state/recovery.json` (when present), `reports/selftest-report.json` (after running self-test), and `workshop.txt`; `doctor` warns about `recovery-needed`.
- [ ] After install/upgrade `.sheep/backup/state.json` exists; `java -jar sheep-installer.jar rollback --game-dir <game>` restores the previous version and `doctor` passes.
- [ ] After manually placing `recovery-needed` in `.sheep/`, launching via `sheep-play` should automatically enter safe mode (log shows SAFE MODE), and the marker is deleted after a successful ready.
- [ ] In-game Mod Manager: Up/Dn order changes write `config.json.order` and take effect next launch; the log filter box filters `latest.log`; Self-Test generates `selftest-report.json` and all checks pass; Reload Data/Reload Scripts produce reload entries in the log.
- [ ] `version` / `status` show `versionCode 1000`; `state.json` contains `"versionCode": 1000`; when the update source provides `versionCode`, updates are judged numerically (without `versionCode`, numeric SemVer comparison is used).
- [ ] `portable --game-dir <game> --payload <release>/payload --dry-run` prints the portable directory and command, and adds no files to the game directory; actual launch (optional) can enter the game.
- [ ] All four `new-mod` types (data/script/code/mixin) pass `check-mod` after generation (code/mixin require Maven build).
- [ ] `keygen` → `sign-mod <mod> --key ...` → `verify-mod <mod>` succeeds; modifying mod files makes `verify-mod` fail.
- [ ] `install-mod <local jar/folder>` places the mod into `sheep-mod/` and `doctor` sees it; sha256 mismatch is rejected; `registry-install` works with a local `registry-index.json`; `import-workshop` correctly distinguishes sheep format and official mod.txt format when a Steam Workshop directory exists.
- [ ] Declarative rules: copy/build `examples/example-rules-mod/` from source into `sheep-mod/`, startup log contains `[rules:sheep.example.rules:rules/main.json] loaded 2 rule(s)`; `turnStart` logs appear.
- [ ] Script sandbox: when a script mod declares `"scriptSandbox": true` in `custom.sheep`, `Java.type('java.io.File')` is blocked while the `Sheep` facade and allow-listed classes work; without the declaration behavior is unchanged.
- [ ] With an invalid JSON overlay result (e.g. whole-file overriding a `.json` with invalid content), `preflight` reports `invalid JSON overlay result`.

## 2.8 0.9.6 Extended Capability Pre-checks

- [ ] `SheepApi.methodHooks()`: register `before/after` hooks by descriptor; can read/modify arguments and return values, call `skipOriginal()`; exception isolation counter increases; `onIfAvailable` returns null for nonexistent methods.
- [ ] PC: hooks take effect after restarting the game; when `Save_1` throws, `SaveDataEvent.SAVE_FAILURE` receives the exception and `saveKey`, and the original exception continues to propagate (verifiable via tests/logs).
- [ ] Android: `index-apk game.apk -o index.json` and `diff-index old.json new.json` run; after `patch --hook owner#method(desc)` or `--hook-file` generates wrappers, confirm the corresponding `MethodHooks` callbacks fire in runtime logs (using a test Mod or logs).
- [ ] `GameObjects` reads the player civilization's `fGold` and modifies it via `trySet`; `SheepApi.refreshWorld()` refreshes the cache; `GameTasks.runOnMainThread` returns from a background thread to the main thread for execution.
- [ ] `SheepApi.saveData(modId)` writes per-slot `.sheep/save-data/<slot>/<modId>.json`; automatically restores after loading a save; the file remains after disabling and re-enabling the Mod; all four stages of `SaveDataEvent` fire as required.
- [ ] `SheepApi.ui().input().register(priority, ...)` intercepts F8/clicks and consumes events; after closing the registration events propagate again; `NativeUi`/`NativeMenu` native elements remain operable.
- [ ] `SheepApi.mapView()`: on the Steam build, `provinceCenterToScreenX/Y`, `centerOnProvince`, `setZoom`, and `visibleViewBounds` work normally; on old 2024 builds they return NaN/null/default values without throwing; `onDrawAfter` executes after `Map.drawMap`.
- [ ] Editor: entering the scenario editor, `SheepApi.editor().isEditingScenario()`/`scenario()`/`details()`/`scenarioTag()` are readable; `addPage` + `addEntry` can show an entry on the specified editor screen and open the custom page; `EditorData`'s `save/copyTo/exportTo/importFrom` generate/read `.sheep/editor-data/<modId>/<scenarioTag>.json`.
- [ ] UFMS reservation: register test command `ping` and `dispatch("/ping")` returns a reply; interceptors can consume commands; `Ufms.time().advanceTurns` returns unsupported without a provider; `capture` returns metadata, `restore` is unsupported by default; after installing a test `UfmsProvider`, restore/time/participant interfaces use the provider.
- [ ] `version`/`status` show `0.9.6` and `versionCode 906`; `site/sheep-api/index.html` and `api-contract.json` show version 0.9.6.

## 2.9 Native Settlement Hook Event Catalog Pre-checks (0.9.6 Append, Version Unchanged)

- [ ] `SheepApi.settlementCatalog()` returns 30 catalog entries covering 9 categories ECONOMY/FINANCE/RESEARCH/CONSTRUCTION/ARMY_ARRIVAL/CASUALTY/COUNTRY_ELIMINATED/SURRENDER/VICTORY_DEFEAT; every `selector()` matches in real builds (PC offline contract test `NativeSettlementProbeTest`).
- [ ] PC startup log contains `Registered native settlement hook catalog (30 entries)`; `GameThread`/`Civilization` monthly settlement triggers `EconomySettlementEvent`/`FinanceSettlementEvent`/`ResearchSettlementEvent`; `GameThread_Turns`/`Province` construction progress triggers `ConstructionSettlementEvent`.
- [ ] Army arrival at a province triggers `ArmyArrivalEvent` (armyKey/from/to/civId are sensible); battle end triggers `CasualtyEvent` (attacker/defender casualties, defeated army lists); the army destroyed event's before has civId/regiments and after retains captured values; `War.addCasualties` triggers WAR_TALLY.
- [ ] `Game.removeCivilization` triggers `CountryEliminatedEvent` (before has civilization name/province count/capital; after retains captured values); `DiplomacyManager.updateAfterRemoveCiv` triggers `DIPLOMACY_CLEANUP`.
- [ ] `DiplomacyManager.surrenderWar` before triggers `SurrenderEvent`; after a listener calls `cancel()`, surrender is skipped, returns false, and there is no after; without cancellation, after's `accepted()` matches the native return value.
- [ ] `GameThread.checkGameOver` triggers `VictoryDefeatEvent`: when the player has 0 provinces `outcome=DEFEAT`, and `gameLostScreen` becomes true after switching to `GAME_LOST`; when the player is the only surviving civilization and has provinces, `victory=true` (heuristic).
- [ ] Scripts/rules can subscribe with `economysettlement`/`financesettlement`/`researchsettlement`/`constructionsettlement`/`armyarrival`/`casualty`/`countryeliminated`/`surrender`/`victorydefeat`; a rule with `cancel: true` on `surrender` can block surrender.
- [ ] When Android reruns `patch <apk> -o <out.apk>`, notes list `generic hook wrapped` or optional skipped entries for settlement catalog wrappers; the generated APK triggers corresponding events in monthly settlement/battle/surrender/victory-defeat scenarios (verifiable with a test Mod or logs).

## 2.7 0.9.5 schemaVersion 3 and Gauntlet Fix Pre-checks

- [ ] `check-mod` gives `legacy schema 2 mod.json is no longer supported; migrate to schemaVersion 3` for old `schema: 2` manifests; old `loaderApi`/`game`/`dependencies` manifests cannot load.
- [ ] New-format examples (`schemaVersion: 3`, `environment`, `depends`, `custom.sheep`) pass `check-mod` and loading; example Mods and gauntlet manifests have all been migrated.
- [ ] `depends` string/array OR, space/comma AND, `provides` aliases, `recommends`/`suggests` only affect logs/ordering, `breaks`/`conflicts` disable the declarer on match; an invalid version range disables only the corresponding Mod without breaking resolution.
- [ ] `entrypoints` accepts strings and array/object forms and executes multiple entrypoints by `main` + current platform key; `mixins` objects activate according to `environment`.
- [ ] PC directory Mod `jars` relative paths and JAR Mod `jars` extract to `sheep-mod/.sheep/cache/nested/<modId>/` and join class loading; `check-mod` also validates entrypoints/classes in nested JARs.
- [ ] At PC startup all enabled Mods/contexts are registered before `onLoad` runs, so `sheep.api`'s first initialization can discover and load rules and scripts of subsequent Mods; an entrypoint initialization failure removes that Mod and its dependents while other Mods continue.
- [ ] `LoaderContext.readResource("/...")`, `ResourceManager`, `SheepApi.config(modId, "../x.json")`, and `ModConfig.load(dir, "/tmp/x.json")` all throw `IllegalArgumentException`.
- [ ] After a script listener throws, the log records `disabled after listener error`, `ScriptRuntime.loadedScripts()` no longer contains that script, and active decreases.
- [ ] Gauntlet cases `manifest.semver.invalid_range`, `resource.read.leading_slash`, `config.filename_traversal`, `script.listener_error_disable_contract`, `rules.manifest_loaded` all PASS (Android also has `android.resource.leading_slash` PASS).

## 2.10 1.0.0 Version Sync and Release Pre-checks

- [ ] `pom.xml`, `Adapter`, `SheepApi`, installer constants, adapter `loaderApi`, examples, and packaging scripts all report `1.0.0`, with `versionCode` `1000`.
- [ ] `version`/`status` output `1.0.0 (versionCode 1000, API 1.0.0)`; `site/sheep-api/index.html` and `api-contract.json` show version `1.0.0`.
- [ ] The PC build and unit tests pass, the `1.0.0` release package passes `verify-release.py`, the graphical manager uses the FlatLaf GTK/libadwaita-inspired theme, and Java 8 plus the frozen Java API remain compatible.

## 3. PC Real-Machine Smoke Test (Each Build)

Clear or back up the old `latest.log` before launch for easier checking.

### 3.1 Startup and Lifecycle
- [ ] Normal launch (`sheep-play.bat` / `sheep-play.sh`) reaches the main menu with normal title/version.
- [ ] `.sheep/logs/latest.log`: `Game ready` appears; no `[ERROR]`, no `required hook was not applied`, no Mixin injection failure.
- [ ] `.sheep/state.json`'s `adapterId` / `launchFile` match the actual game build (Steam should be `aoh3-win32-20261219` / `game.jar`).
- [ ] New game → select scenario → enter map; `ScenarioLoadedEvent` and `NewGameStartedEvent` trigger normally (check logs or example test mod).
- [ ] Save → load; `SaveGameEvent`, `LoadGameEvent`, `SaveLoadedEvent` work normally.
- [ ] Exit the game; no lingering crash window; `GameShutdownEvent` logging is normal.
- [ ] Debug launch (`sheep-play-debug`) and console logs are normal; safe mode (`sheep-safe-mode`) can still enter the game with all mods disabled.
- [ ] After uninstalling/disabling `sheep-api.jar`, mods depending on `sheep.api` are rejected with a clear dependency error in the log.

### 3.2 Core Hooks and Cancellable Events
Verify with a temporary test mod (built from source `examples/`, or a self-written Mixin/API test mod):
- [ ] `WarDeclareEvent.cancel()` blocks declaration of war with no subsequent `WarDeclaredEvent`; without cancellation, war is declared normally and the after event fires.
- [ ] `BuildingQueueEvent.cancel()` blocks queueing; without cancellation, `BuildingQueuedEvent` fires and costs/queueing work normally.
- [ ] `RecruitEvent.cancel()`, `ArmyMoveEvent.cancel()` likewise.
- [ ] `ProvinceOwnerChangeEvent.cancel()` blocks `setProvinceOwner`; without cancellation, province ownership changes and native behavior is normal.
- [ ] `NativeElementClickEvent.cancel()` blocks native button logic; `NativeElementRightClickEvent` intercepts right clicks; hover events only fire when the element changes, without spam.
- [ ] Spot-check new notification events: `BattleStartedEvent`/`BattleEndedEvent`, `BattleCreatedEvent`/`BattleUpdateEvent`, `SiegeStatusEvent`/`SiegeProgressEvent`, `TechnologyResearchedEvent`, `LoanTakenEvent`/`LoanRepaidEvent`, `LawAdoptedEvent`, `EventDecisionEvent`, `EventTriggerEvent`, `AiUpdateEvent`, `ProvinceControllerChangedEvent` (each fires at least once with sensible arguments).
- [ ] `AiDecisionEvent.cancel()` skips the corresponding AI decision step (test one as needed); `PeaceTreatyEvent.cancel()` blocks `enforceDemands`; `EventOutcomeEvent.cancel()` skips executing the event option outcome.
- [ ] Script mod: `Sheep.on(...)`/`onCancellable` events, `Sheep.actions()`, `Sheep.ui().toast()`, `Sheep.config()`, `Sheep.scheduleSeconds` work; a script exception only disables that script and writes a log, without affecting other mods.
- [ ] `TurnEndEvent`/`TurnStartEvent` fire on the game thread; using `Dispatch.MAIN_THREAD` or `scheduler().submit` in a listener to modify UI does not crash.

### 3.3 Actions and Data Access
- [ ] `addGold` / `setGold` / `addManpower`: state matches `ActionResult.ok()`; invalid civId returns `ok=false` without crashing.
- [ ] `addBuildingConstruction` / `completeBuilding` / `destroyBuilding` / `cancelBuildingConstruction`.
- [ ] `declareWar` / `makePeace` / `addAlliance` / `addTruce` / `setRelation` / `addVassal` / `setVassalTributeLevel`.
- [ ] `recruitArmy` / `moveArmy` / `disbandArmy` / `moveCapital`.
- [ ] `setActiveResearch` / `takeLoan` / `repayLoan` / `setWarWeariness` / `advanceDays` / `setGameSpeed` (check speed is clamped to MIN/MAX).
- [ ] Calling an Action off the main thread returns failure reason `must be called on the game main thread`.
- [ ] Spot-check `ContentLookup`: `buildingById`, `technologyById`, `eventById`, `governmentById`, `religionById`, `lawById`, `armyType`, `scenarioByTag` fields are sensible; `Province.data5()`–`data10()` and `populationData()` are non-null (if that build has data).
- [ ] `Diplomacy.vassals()`/`overlordCivId()`/`rivals()`/`defensivePacts()`/`guaranteedBy()` match in-game checks.
- [ ] `Civilization.hasTechnology/researchProgress/loans/warWeariness` match UI display.
- [ ] `WorldCache`: repeated queries within the same frame return consistent results; refreshed after turn advance, loading a save, or a new scenario (e.g. province list/civilization gold changes are visible).

### 3.4 In-Game Mod Manager and UI
- [ ] The `Sheep` toolbar appears at the bottom-left of the main menu; clicking **Mod Manager** opens the panel; pressing **F10** also opens/refreshes it.
- [ ] Mod Manager shows loader/API/adapter, `sheep-mod` path, installed mods (id/name/version/source/loaded state); the `sheep.api` checkbox is disabled.
- [ ] Unchecking a mod (not `sheep.api`) → `sheep-mod/config.json`'s `disabled` is updated while preserving `order`/other keys; after restart that mod is no longer loaded; re-checking restores it.
- [ ] The bottom of Mod Manager shows the last ~18 lines of `latest.log`; placeholder text appears when there are no logs.
- [ ] Main menu toolbar buttons (`Ui.menuButtons()`), Mod Settings page (`Ui.settings()`), confirm/input dialogs, toast, and keybindings (F10 and custom keys) work in the main menu and in-game; after closing, native main menu input works normally again.
- [ ] Full-screen replacement (e.g. the example's `SHEEP_EXAMPLE_CUSTOM_MENU=1` test): entering the replacement screen suppresses native rendering/input; "Restore native menu" restores native UI.
- [ ] `NativeUi.enqueue` modifies native menu element text/visibility in `GameReadyEvent`/button callbacks without throwing `ConcurrentModificationException`.
- [ ] Custom fonts/CJK: `UiTheme.useDefaultCjkFont(26)` renders Chinese correctly, and falls back to the default font without crashing if loading fails.

### 3.5 Diagnostics and Release Tools
- [ ] `java -jar sheep-installer.jar preflight --game-dir <game>` returns 0 and lists overlay targets; with two mods overriding the same path it reports load-order conflict.
- [ ] `java -jar sheep-installer.jar report --game-dir <game>` generates a zip; unzip and check `report.txt`, `env.txt`, `status.txt`, `doctor.txt`, `overlay.txt`, `mods.txt`, `state/*`, `logs/*`, `adapters/index.txt` all exist with sensible content; it must not contain game classes/assets or keys.
- [ ] The GUI diagnostics page's "Export report" button generates a report and shows the path.
- [ ] After manually deleting `sheep-api.jar` from `sheep-mod/` (or in an uninstalled directory), `report` still generates and clearly states the missing status.
- [ ] `check-mod`, `dump-overlay`, and `explain-path` still work for user mods.
- [ ] Standalone mobile GUI: `java -jar sheep-mobile-patcher.jar gui` (or double-clicking the JAR with no arguments) opens the window, allowing selection of APK/output/keystore, compatibility checks, patching and signing, and `pack-mod` conversion; the original APK is not modified.
- [ ] `new-mod`, `keygen`, `sign-mod`, `verify-mod`, `install-mod`, `registry-install`, `import-workshop` CLI run successfully per the [Usage guide](USAGE.en.md) examples.

## 4. Mobile Acceptance (Required When Mobile Releases with 1.0)

- [ ] `sheep-mobile-patcher.jar info <apk>` identifies PairIP status and target version; APKs with PairIP enabled are rejected.
- [ ] `patch <apk> -o <out.apk>` succeeds; `apksigner verify` passes (v2); `zipalign -c` passes; `classes2.dex` and `META-INF/sheep-mobile.json` exist; `info` recognizes `already patched: true` on the output.
- [ ] On a real device: uninstall the old version → install the output APK → grant "All Files Access" permission.
- [ ] Place a data mod (`example-mobile-data-mod/`) and a DEX code mod (`pack-mod` output) into `/storage/emulated/0/sheep-mod/`, launch the game and confirm the mods work; logs are written to `.sheep/logs/latest.log` or `adb logcat -s SheepMobile`.
- [ ] When permission is not granted/directory is missing/directory is empty, the app does not crash and gives readable prompts.
- [ ] The mobile tool signing key (default `~/.sheep/mobile/keystore.p12` + `keystore.properties`) stays unchanged after upgrade packaging, allowing overwrite installation of older patched APKs.
- [ ] Mobile contains no game classes/assets/JRE; if the release package only includes tools and example mods, confirm no game content is distributed.

## 5. Pass Criteria

- All "Required" environments + all blocking items checked and passed;
- No new crashes/blocking bugs; no unknown `[ERROR]` in `latest.log`;
- Release package verification passes and docs/CHANGELOG.md plus this checklist are updated;
- 1.0.0 has been released based on the automated checks and existing acceptance records; for major future 1.x changes, tagging an rc first for small-scale validation is still recommended.

---

## 6. Verification Records (Migrated from the Old README)

Environment: Linux + Wine 11.23 + Xvfb + bundled Windows JRE (2024-10-25 build uses amd64 JRE 8u191; 2024-10-21 build uses x86 JRE 8u472).

Verified:

- Unit tests (Maven): all loader + sheep-api tests pass (JSON/patches/dependencies/overlay/all-file-path overrides/SheepFiles/adapters/Mixin config validation/language properties merge/EventBus priority and main-thread dispatch/ModConfig isolation and failure handling/Scheduler frame and second tasks/165 `ScreenIds` mappings/GameHooks cancellation and argument cloning/SheepCli/Hook transformation/new event bridging/Localization/ActionResult/per-mod resource reading/log ring buffer, plus the new `GameContractTest` reflection contract verification for three game builds). 0.8.5 only ran host-side unit tests and offline bytecode verification, without launching the game.
- 0.5.1 UX features host-side verification: `gui` compiles/packages; `check-update` verified version comparison/URL/notes output against a local HTTP update source; install script templates pass bash syntax check; GUI interactive testing was not performed.
- Offline bytecode verification (no game launch): `HookTransformerTest` transforms all 22 hooked target classes in the 2024-10-21 / 2024-10-25 `aoh3.exe` and 2026-12-19 Steam `game.jar` (including new `AI_Manager`, `BattleManager`, `Battle`, `PeaceTreaty`, `Event`, `EventOption`, etc.) and validates with ASM `CheckClassAdapter`. `AdapterGeneratorTest` verifies all 22 target classes / 67 hooks match in all three builds.
- Reflection contract verification (no game launch): `GameContractTest` reads class files from all three builds directly with ASM and checks all hardcoded `sheep-api` class/field/method signatures (including 165 `ScreenIds` native fields, content tables, diplomacy/vassals, technology/loans, battle/siege/laws/event decisions, AI/peace treaties/event triggers and outcomes, native button construction, etc.); the Steam build strictly verifies all `ScreenIds`, while old builds treat new view fields as optional.
- CLI host-side verification: `dump-overlay`, `explain-path game/Governments.json`, `check-mod` (example data mod), and `doctor` on a local game directory all return expected results; the game was not launched.
- 0.8.5 tools host-side verification: `report` generated a diagnostics zip and `report.txt`/`env.txt`/`status.txt`/`doctor.txt`/`overlay.txt`/`mods.txt`/`state/*`/`adapters/index.txt` contents were checked; `preflight` returned `Result: OK`; `doctor` continued to pass; `ModManagerDataTest` passed (scanning/config.json toggling/log tail/refusing to overwrite corrupted config); GUI and report button compiled but GUI interaction was not tested; the in-game Mod Manager had not yet been shown on real hardware.
- Language overlay host-side verification (no game launch): `LanguageProperties` merged real `Bundle.properties`, `Bundle_cn_sp.properties`, and `civilizations/Bundle_cn_sp.properties`, with all original keys preserved, overridden keys effective, and new keys appended correctly. The example language overlay was not verified in-game.
- 2024-10-25 build launched via Wine + new loader:
  - Adapter `aoh3-win32-20241025` verified; Mixin/ASM libraries in `.sheep/lib` loaded; both Mixin configs (`sheep-api.mixins.json`, `sheep.example.mixin.mixins.json`) registered and transformed;
  - `sheep.api` and the example API mod initialized; the pure Mixin example mod with no entrypoint injected successfully into `AA_Game.create()` RETURN;
  - Events `LoaderReadyEvent`/`GameReadyEvent`/`FrameEvent` fired normally via `sheep-api` Mixins; data patches applied and were hit by `FileManager.loadFile`;
  - Native initialization was automatically skipped when Steam was not running, with no `steamworks4j64.dll` crash;
  - `MixinMenuManager` injected successfully; custom HUD overlay confirmed above native UI via real screenshots; `EconomyIncomeEvent` actually fired on old-build scenario load; full-screen replacement/native menu suppression APIs were implemented and injected via Mixin, but full interaction acceptance still requires later manual verification, and default examples do not enable them.
- 2024-10-21 old build regression: loader 0.2.0 + Mixin subsystem + example mods passed launch verification (0.2.1 only added pure data language overlays and did not launch the game again).
- 0.5.1 new features (GUI manager, multilingual UI, update check, log capture, CLI arguments, extended core hooks, safe mode and startup recovery, diagnostic CLI, new sheep-api events/accessors/actions/fonts, etc.) only received host-side unit tests, offline bytecode verification, CLI, and local HTTP update source verification, **without launching the game** (by agreement the game is no longer auto-launched).
- 0.5.1 release package SHA-256 in `release/sheep-loader-0.5.1-windows-linux.zip.sha256`.
- 0.8.5 new capability host-side verification: all 53 Maven tests pass (new `ScriptRuntimeTest`: script manifest reading, directory/JAR script resources, Nashorn event registration and cancel declaration of war; `NativeMenuButtonRegistryTest`: ASM-generated native button subclass and callback execution); `HookTransformerTest`/`AdapterGeneratorTest` cover 22 target classes / 67 hooks across three builds; `GameContractTest` extended for AI/battle/peace treaty/event trigger and outcome/native button construction contracts; `preflight` actually reports invalid JSON patch diagnostics and multi-mod load-order conflicts; `examples/example-script-mod` passes `check-mod`; script runtime and native button injection not yet verified on real hardware.
- 0.9.0 host-side verification: all 56 Maven tests pass (new `RuleEngineTest`, `SelfTestTest`, script sandbox/Nashorn tests, ModManagerData ordering tests, etc.); CLI verified `new-mod` four types, `check-mod` on script/rules examples (0 overlay candidates), `install-mod`/`registry-install` (including sha256 rejection), `keygen`/`sign-mod`/`verify-mod` (verification fails after tampering), `portable --dry-run`, install backup/`rollback` round trip and `doctor` all as expected; `preflight` reports invalid JSON overlay results; `report` includes `workshop.txt`/recovery/backup/self-test entries; mobile `sheep-mobile-patcher` tests pass (standalone GUI compiles, not click-tested on desktop/real device).
- 0.9.0 release package SHA-256 in `release/sheep-loader-0.9.0-windows-linux.zip.sha256`; installation completed in the official Steam directory `Age_of_History_3_steam/` (`launchFile=game.jar`, `adapter=aoh3-win32-20261219`), `doctor` returned `Result: OK`; the game was not auto-launched at that time, and these features were later verified by the author and multiple testers in long real-device sessions (see the 0.9.3 record at the end).
- 0.9.1 version sync verification: all 58 Maven tests pass; versions unified to 0.9.1 across loader/API/installer/adapters/examples/docs/function table site; release package was not rebuilt.
- 0.9.2 easter egg verification: all 61 Maven tests pass; added tests for `name="8218"` + `rainfall=true` metadata parsing, trigger matching, and the 8218 modal overlay; versions unified to 0.9.2; release package was not rebuilt.
- 0.9.3 fix verification: all 65 Maven tests pass; covers UI input chain fixes, default CJK font loading, resolution prompt, 8218 text/closing logic, `GameReady` automatic trigger integration test, declaration-of-war `NoSuchMethodError` fix (`HookTransformerTest` verifies all `SheepHooks` static call signatures in transformed bytecode), and `versionCode` (903) numeric comparison and `0.9.114514 < 0.10.1` SemVer regression tests; 0.9.3 was repackaged and synced to both workspace game directories.
- 0.9.3 real-device verification (recorded 2026-12-28): the author and multiple invited testers completed long real-device testing covering PC startup/operation with no issues found; previous "pending manual acceptance/real-device verification" statuses were updated (see [platform capability matrix](PLATFORMS.en.md)). Individual interactions can still be regressed using the checklist above.
- 0.9.5 verification: `./mvnw -B clean test` fully passes (including schemaVersion 3, dependency/conflict/nested JAR and gauntlet regressions); `bash scripts/package.sh` generates `release/sheep-loader-0.9.5` and zip/sha256 and passes `verify-release.py`; `scripts/generate-api-html.py --check` passes; `sheep-crypto` project `clean test`, R8 build, and `schemaVersion: 3` manifest checks pass.
- 0.9.6 native settlement Hook append verification (version remains 0.9.6): PC `./mvnw -B clean test` fully passes (`SettlementHooksTest` 4 items, `NativeSettlementProbeTest` verifies all 30 catalog entries exist in Steam `game.jar`); Android `./mvnw -B clean test` fully passes (`SettlementHooksTest` 4 items, `GenericSmaliPatcherTest` includes catalog 30 optional selector parsing/deduplication and missing-entry skipping, `ApkPatcherIntegrationTest` still skips 1 item due to no `-Dsheep.test.apk`); both platforms pass `scripts/generate-api-html.py --check`; version was not bumped and no new tag/Release was created.
- 0.9.6 verification: PC `./mvnw -B clean test` fully passes (new MethodHooks/GenericMethodHookTransformer/GameObject/SaveData/SaveFailureEvent/UiInput/EditorData/UfmsReserved tests, `HookTransformerTest` bytecode validation for the new `Save_1` exception path passes, `GameContractTest` safely skips missing `MapCamera` on old 2024 builds and fully verifies the Steam build); Android `./mvnw -B clean test` fully passes (including `GenericMethodHookTransformerTest`, `GenericSmaliPatcherTest`, `ApkIndexerTest`, `MobileMethodHookTest`, UI/save/editor/UFMS tests; `ApkPatcherIntegrationTest` skips 1 item due to missing `-Dsheep.test.apk`); both platforms' `scripts/package.sh` generate `release/sheep-loader-0.9.6` / `release/sheep-loader-android-0.9.6` and pass `verify-release.py`, with Android runtime DEX rebuilt to 498140 bytes; both platforms pass `scripts/generate-api-html.py --check`; `sheep-crypto` `./mvnw -B test` passes; `sheep-installer version` outputs `0.9.6 (versionCode 906, API 0.9.6)`, `check-mod` on example JARs and patcher `pack-mod` smoke tests pass. End-to-end real Android APK generic Hook patching/indexing tests still await `-Dsheep.test.apk`.
- 0.9.7 version sync validation: `./mvnw -B clean test` passed fully (11 modules, 129 tests, 0 failures); `bash scripts/package.sh` generated `release/sheep-loader-0.9.7` plus zip/sha256, `verify-release.py` printed `Release verification OK` (53 files), and `scripts/generate-api-html.py --check` passed; `sheep-installer version` outputs `0.9.7 (versionCode 907, API 0.9.7)`; PC functionality remains unchanged from 0.9.6.
- 1.0.0 release validation (2027-01-02): `./mvnw -B clean test` passed fully (11 modules, 131 tests, 0 failures); `bash scripts/package.sh` generated `release/sheep-loader-1.0.0` plus zip/sha256, `verify-release.py` printed `Release verification OK` (53 files), and `scripts/generate-api-html.py --check` passed; `sheep-installer version` outputs `1.0.0 (versionCode 1000, API 1.0.0)`; the graphical manager theme and version migration passed unit tests and package verification, and the game was not auto-launched.
- Linux native Java launch validation (2027-01-02): `./mvnw -B clean test` passed fully (11 modules, 135 tests, 0 failures, with 4 new `LinuxJavaLaunchTest` cases); `bash scripts/package.sh` passed `verify-release.py` (53 files) and the site check; default native Java, `-wine`/`--wine` Wine fallback, both `game.jar`/`aoh3.exe` targets, and safe/debug/portable dry-run paths passed; the game was not auto-launched for real Linux verification.
- Install/launch/doctor flows did not modify original `aoh3.exe`, `jre/`, `game/`, `gfx/`, `ui/`, `audio/`, `map/`, or `settings/`; release packages pass `verify-release.py` (no game files/classes/assets).
