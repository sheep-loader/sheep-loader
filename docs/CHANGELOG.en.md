[中文](CHANGELOG.md) | [English](CHANGELOG.en.md)

# Changelog

## Unreleased — Native Linux Java by default and `-wine` fallback

- Linux launcher scripts (`sheep-play*.sh` / `sheep-safe-mode.sh`) and installer `launch` / `portable` now default to running `game.jar` or `aoh3.exe` with system Java 8+; both are fat jars with `DesktopLauncher` and include Linux native libraries.
- Added `-wine` / `--wine` to explicitly fall back to Wine + the game's bundled Windows JRE; `--linux-java` remains accepted as a compatibility alias for native Java.
- Unified Java runtime resolution order: `SHEEP_JAVA` → `SHEEP_JAVA_HOME` → `JAVA_HOME` → `java` from `PATH`; Linux install output now reports `sheep-play.sh` and no longer warns about the Windows JRE being missing.
- Updated launcher scripts, installer, and Linux argument tests; error messages mention the `-wine` fallback.

## 1.0.0 — GTK/libadwaita-inspired graphical manager theme and first stable 1.0 release

- **1.0 stable release**: synced version to **1.0.0** (`pom.xml`, `Adapter.LOADER_VERSION/API_VERSION = 1.0.0`, `Adapter.VERSION_CODE = 1000`, `SheepApi.API_VERSION`, installer constants, adapter `loaderApi`, examples, packaging scripts, CI, documentation, and function-table site); the frozen Java API remains compatible.
- **Graphical manager theme**: the graphical installer/manager now uses FlatLaf 3.8.1 with a GTK/libadwaita-inspired theme: light/dark switching (Theme menu, or `SHEEP_THEME=light|dark` / `-Dsheep.theme=light|dark`), card-style header/directory/action areas, and unified table/log/dialog styling; Java 8 and the single `sheep-installer.jar` distribution are unchanged, as is CLI behavior.
- **Release and licensing**: the repository is published publicly under GPL-3.0-or-later / Sheep Authorized Closed-Source License; release packages are built, verified, and uploaded automatically by GitHub Actions.
- Updated `docs/THIRD_PARTY` (FlatLaf, Apache-2.0) and the release guard to allow `com/formdev/flatlaf/` classes inside the installer jar.

## 0.9.7 — Shared Baseline Version Sync

- **Version sync**: synced version to **0.9.7** (`pom.xml`, `Adapter.LOADER_VERSION/API_VERSION = 0.9.7`, `Adapter.VERSION_CODE = 907`, `SheepApi.API_VERSION`, installer constants, adapter `loaderApi`, examples, packaging scripts, CI, and function-table site); PC functionality is unchanged from 0.9.6 and the frozen Java API is unchanged.
- **Android side**: see the [changelog](https://github.com/sheep-loader/sheep-loader-android/blob/main/docs/CHANGELOG.en.md) in the `sheep-loader-android` repository for the Android-side changes in 0.9.7.

## 0.9.6 — Generic Method Hooks, Object/Save Extensions, UI/Map/Editor, and UFMS Reservation

- **Generic method-level hooks (PC and Android)**: added `MethodHooks` / `MethodHook` / `MethodHookContext` / `MethodInfo` / `HookOperation` / `HookRegistration`, supporting `before/after`, argument modification, return value modification, skipping the original method, `self` reference, exception isolation, priority ordering, stable ID aliases, method index JSON loading, and capability queries; `SheepApi.methodHooks()` is the public entry point, and `sheep-mod/.sheep/method-index.json` is loaded automatically at startup.
  - PC adds `GenericMethodHookTransformer` wired into `SheepTransformer`, generating ASM wrappers for any registered method by descriptor (supporting primitive/wide/instance/private/static methods).
  - Android adds `GenericHookSpec` / `GenericSmaliPatcher`; patching supports `--hook owner#method(descriptor)`, `--hook-file <json>`, and `--hook-all-hookable`; runtime dispatch goes through the same `MethodHookBridge` → `MethodHooks` without modifying loader Java code.
  - When `Save_1` throws, the original exception continues to propagate while `GameHooks.SAVE_FAILED` triggers `SaveDataEvent.SAVE_FAILURE`.
- **Native object access and main-thread tasks**: added `GameObject`, `GameObjects` (`of/wrapAll/listStatic/listField/mapValues/query/find/civilizations/provinces/armies/refreshWorld`), and `GameTasks`; `SheepApi.refreshWorld()` refreshes the per-frame world cache.
- **Save extensions**: added `SaveData`, `SaveDataStore`, and `SaveDataEvent` (`BEFORE_SAVE/SAVE_SUCCESS/SAVE_FAILURE/LOAD_COMPLETE`), isolated per save slot + modId as sidecar files at `sheep-mod/.sheep/save-data/<slot>/<modId>.json`, with atomic writes and retention after a mod is disabled; PC/Android save hook event arguments include the current `saveKey`.
- **UI input interception and map camera**: added `UiInput` and the `Ui.input()` interceptor chain (priority, consumption stopping propagation, exception isolation, covering all input events), running before the custom UI Stage; added `MapView` / `SheepApi.mapView()` (screen/view/map/province coordinate conversion, camera angle/height/tilt/matrix, map position and zoom, movement/zoom toggles, visible bounds, `Map.drawMap/drawMapBorder` hooks); old 2024 builds lacking `MapCamera` degrade safely.
- **Scenario editor interface**: added `ScenarioEditor` / `EditorData` / `EditorDataStore`; reads current editing Details/tag/campaign/current province, supports custom pages as MODAL overlays, entry buttons injected into native editor screens, full-screen replace/restore, and per-mod + per-scenario isolated sidecar data save/read/copy/export/import (`.sheep/editor-data/<modId>/<scenarioTag>.json`).
- **UFMS reserved interfaces**: added `Ufms`, providing command registration/interception/dispatch, participant identity/order, time pause/resume/speed/advance days/advance turns placeholders, world snapshot capture/restore placeholders, and a `UfmsProvider` extension point; full multiplayer transport and world-state snapshot restoration are left for future work.
- **Android version index/diff tools**: added `ApkIndexer` (`index-apk`) and `IndexDiff` (`diff-index`); `PatchOptions`/`MobilePatcherMain` gained generic hook options.
- **Documentation and tests**: updated API, cookbook, platform matrix, testing docs, and generated site; added tests for method hooks, generic wrappers, indexing, object access, save data, UI input, editor data, and UFMS reservation, and extended real signature contract checks.
- **Version sync**: synced version to **0.9.6** (`pom.xml`, `Adapter.VERSION_CODE = 906`, loader/API/installer constants, adapter `loaderApi`, examples, packaging scripts, and function table site); frozen Java APIs only received additions.

### 0.9.6 Append — Native Settlement Hook Event Catalog (Version Unchanged)

- Added `SettlementHookCatalog`, `SettlementHooks`, `SettlementCatalog`, and 9 typed events: `EconomySettlementEvent`, `FinanceSettlementEvent`, `ResearchSettlementEvent`, `ConstructionSettlementEvent`, `ArmyArrivalEvent`, `CasualtyEvent`, `CountryEliminatedEvent`, `SurrenderEvent`, and `VictoryDefeatEvent`; mapping 30 native method entries in total.
- At PC startup, `MethodHooks` automatically generates ASM wrappers; during Android patching, optional smali wrappers are generated automatically; `SheepApiRuntime` registers the catalog at startup and forwards before/after calls as typed events and `GameHookEvent`; `Hooks` adds `SETTLEMENT_*_BEFORE/AFTER` constants.
- `SurrenderEvent` is cancellable in the before stage (skips `DiplomacyManager.surrenderWar` and returns `false`); `CasualtyEvent` covers battle casualties/army destruction/war tallies; `CountryEliminatedEvent` covers `Game.removeCivilization` and diplomacy cleanup; `VictoryDefeatEvent` reads player defeat checks, alive civilization count, and the `GAME_LOST` screen.
- Android `ApkPatcher` automatically attaches the 30 catalog entries as optional generic wrappers, skipping missing entries and recording them in notes; scripts/rules gain 9 settlement event names; function table site and related docs synced. This append did not change the version (still 0.9.6 / versionCode 906) and created no new tag or Release.

## 0.9.5 — Fabric-Style schemaVersion 3 and Gauntlet Fixes

- **Mod format upgrade (hard switch to `schemaVersion: 3`)**: `mod.json` uses Fabric-style top-level fields (`schemaVersion`, `id`, `version`, `name`, `description`, `authors`, `contributors`, `contact`, `license`, `icon`, `environment`, `entrypoints`, `mixins`, `depends`, `recommends`, `suggests`, `breaks`, `conflicts`, `provides`, `jars`, `custom`); legacy `schema: 2` is incompatible and returns an explicit migration error; `sheeploader` remains the virtual loader Mod id.
- **Removed game build version restrictions**: removed `game`/`gameVersions`/`gameMatches` filtering; platform filtering uses `environment`; `entrypoints` accepts strings and `{value, adapter}` object arrays, running by `main` + current platform key; `mixins` accepts strings/arrays/`{config, environment}`; Android rejects active Mixin configs.
- **Sheep-specific fields moved to `custom.sheep`**: `loadAfter`, `priority`, `rules`, `scripts`, `scriptSandbox`, `embeddedCode`, `encryptedArchive`, `rainfall`.
- **Dependency/alias/conflict semantics**: `depends` accepts strings or arrays, with space/comma AND and `||` OR; `recommends`/`suggests` only affect ordering and logs; `breaks`/`conflicts` disable the declarer when an enabled target matches and propagate dependency failure; `provides` supports aliases; Android's built-in `sheep.api` automatically satisfies dependencies; invalid SemVer ranges disable only the affected Mod. Added a Fabric-style `VersionRequirement` parser.
- **Nested JARs (`jars`)**: PC directory Mods load by relative path; PC JAR Mods extract to `sheep-mod/.sheep/cache/nested/<modId>/`; nested classes participate in entrypoint/Mixin/duplicate-class/forbidden-core-class checks; Android rejects nested JARs and points to `pack-mod`; encrypted archives do not support nested JARs.
- **Gauntlet-exposed defect fixes**: register all enabled Mods/contexts before running `onLoad`; isolate failing entrypoints together with that Mod and its dependents; invalid version ranges no longer break resolution; config file names and resource reads reject path traversal and leading `/`; after a script listener error the script is disabled and removed from loaded/active, `dispose` is idempotent, and hot-reload state resets correctly.
- **Tools and examples**: `new-mod` generates the new manifest; diagnostics/CLI output new fields; all built-in examples and `examples/gauntlet-*` migrated to the new format; `sheep-crypto` adapted accordingly.
- **Version sync**: synced version to **0.9.5** (`Adapter.VERSION_CODE = 905`); frozen Java API signatures unchanged.

## 0.9.4 — Engineering and Encrypted Mod Support

- **Version sync**: synced version to **0.9.4** (`Adapter.VERSION_CODE = 904`); added `examples/gauntlet-*` minefield test Mods.
- **Encrypted Mods (`sheep-crypt-v1`)**: added the outer `encryptedArchive` declaration and pre-resolution decryption flow; companion standalone `sheep-crypto` project (PC/Android runtime and `sheep-encrypt` tool). Archives use ZIP STORE with each file independently AES-256-GCM encrypted and real paths hidden in the encrypted manifest; code, overlays, language, and `ctx.readResource` all load through decrypted entries; PC uses an in-memory ClassLoader and Android uses `InMemoryDexClassLoader`.
- **Dual key modes**: `keyMode: "offline" | "server"`; offline mode wraps a random DEK with a built-in offline public key (`wrappedKey`/`ephemeralPublicKey`/`keySalt`), while server mode delivers it via token verification + ECDH/HKDF; the first version does not support encrypted Mixins/embedded code/Android permission declarations.
- **Protection and signing enhancements**: decrypted resources now use in-memory overlay handles only and are not written to plaintext cache; optional `.sheep.sig` signatures are verified automatically, tampered Mods are disabled with `signature invalid`, and unsigned Mods still load; `sheep-crypto` artifacts are R8-obfuscated with debug info stripped, plus compile-time interface stubs.
- **Engineering and build fixes**: disabled the Sponge Mixin annotation processor for clean source builds; added JDK 17 notes, Maven Wrapper, and GitHub Actions CI; added a pure Python archive script generating zips and `.sha256` files.
- **Declarative `conflicts`**: `mod.json` gained optional `conflicts`; when a conflicting enabled target matches the version, the declarer is disabled and dependency failures propagate, and disabling the target in config resolves the conflict.
- **Tests and site**: core tests moved to `sheep-core/src/test`; added install/upgrade/rollback/uninstall and signing/verification/tampering/local-install tests; fixture tests support environment variables and fail when explicitly configured but invalid; site generation is deterministic and supports `--check`.
- **Clarified license holder**: copyright holder in the closed-source license and README unified to `sheep_mc` (GitHub `@sheep-mc`), matching the CLA.

## 0.9.3 — UI Input, CJK Font, and declareWar Crash Fixes

- Fixed unresponsive custom UI clicks at the root: full-screen `screenLayer` and `UiLayer` groups now use `Touchable.childrenOnly`; toolbar/Mod Manager root tables no longer block lower layers; the input processor reattaches each frame and recursively checks `InputMultiplexer` to avoid double-wrapping; pointer input uses pointer-sticky multi-coordinate mapping and logs hit types; the 8218 modal accepts any left click and Esc/Enter/Space to close.
- When `UiTheme.fontPath` is unset, custom UI now loads the game's bundled CJK font by default (`game/fonts/NotoSansCJKkr-Regular.otf`, falling back to `DOSGothic.ttf`), fixing tofu boxes for Chinese; font selection and failures are logged under `[sheep-ui]`.
- The 8218 modal text changed to a custom Chinese-branded label, uses the game's bundled CJK font, and closes via OK, backdrop, any left click, Esc, Enter, or Space.
- During UI initialization, if the window resolution clearly differs from the screen resolution (beyond title-bar/border decoration delta), a modal confirmation prompt appears; choosing Yes saves and switches window resolution, while No keeps the current size and relies on multi-mapping input.
- Fixed the declare-war crash (`NoSuchMethodError` caused by an injected bytecode descriptor mismatch with `SheepHooks.onDeclareWarBefore`) and added regression verification for all transformed `SheepHooks` static call signatures.
- Added a monotonic numeric version code `Adapter.VERSION_CODE = 903` (also written to `state.json` and shown by `status`/`version`); update checks support `versionCode` and compare it numerically, otherwise falling back to component-wise numeric SemVer comparison (`0.9.114514 < 0.10.1`).
- Added the Contributor License Agreement `CLA.md`, clarifying dual licensing and contribution grants; added the API freeze and compatibility guide recommending `>=0.9.0, <2.0.0` over `^0.9.x`.
- Added explicit on-demand embedded code `embeddedCode` (PC `.jar` / Android `.dex`), invoked only by the Mod via `LoaderContext.hasEmbeddedCode()/runEmbeddedCode(args...)`; the loader never executes it automatically.
- Version synced to **0.9.3**; the author and multiple invited testers completed long real-device verification with no issues found.

## 0.9.2 — Metadata-Triggered 8218 Easter Egg

- Added a hidden metadata-triggered easter egg: when an enabled Mod has `name` `8218` and a truthy `rainfall` flag (boolean `true`, string `"true"`/`"1"`/`"yes"`, nested `metadata.rainfall`, or field value `rainfall=true`), a centered modal showing `8218` opens once after `GameReady`; disabled/safe-mode/other names do not trigger it.
- Version, docs, adapters, examples, packaging scripts, and function table site synced to **0.9.2**; the release package was not rebuilt.

## 0.9.1 — Version Sync, Contribution Requirements, and Language Overlay Fix

- Version synced to **0.9.1** (`pom.xml`, loader/API/installer constants, adapter `loaderApi`, examples, docs, packaging scripts, and function table site).
- Added `CONTRIBUTING.md`: notify `sheep_mc` before major modifications, core loader/Hook/Mixin pipeline changes, or route/architecture changes.
- Fixed `OverlayEngine.affects()` for libGDX `I18NBundle` extension-less base handles (e.g. `game/languages/Bundle`) so `Bundle.properties` / `Bundle_*.properties` language overrides are hit by locale lookups; added regression tests.
- No API signature changes; existing mods remain compatible.

## 0.9.0 — 1.0 Readiness: Self-Test/Recovery, Mobile GUI, Hot Reload, and Mod Distribution

- **Self-test and crash recovery**: built-in `SelfTest` writes `.sheep/reports/selftest-report.json`; the loader tracks consecutive init failures, writes `recovery-needed` after 2 consecutive failures, and `sheep-play`/`sheep-play-debug` automatically start in safe mode next time; installs back up the old `.sheep` to `.sheep/backup` before upgrades and add `rollback`; `doctor`/`report` include recovery and self-test data.
- **Mobile productization**: `sheep-mobile-patcher` adds a standalone Swing GUI (file selection, compatibility check, patch and sign, `pack-mod` conversion, key folder); version line synced to 0.9.0.
- **Portable launch and dev loop**: added `portable [--dry-run]` preparing a cached read-only portable sheep directory and launching via bundled JRE/Wine; Mod Manager adds Up/Dn load order, log filtering, Self-Test, Reload Data/Scripts; `SHEEP_DEV=1` binds F11/F12 hot reload; added `SheepApi.reloadData/reloadScripts/reloadRules`, overlay hot swapping, and the `new-mod` scaffolder.
- **Mod distribution and signing**: added `install-mod`, `registry-install`, `import-workshop`, `keygen`, `sign-mod`, and `verify-mod` (RSA-2048/SHA256withRSA sidecar `.sheep.sig` with manifest hash and key fingerprint).
- **Declarative rules and script sandbox**: `mod.json` `rules` loaded by `RuleEngine` (events, field conditions/operators, chance, `cancel`, built-in actions); scripts support `"scriptSandbox": true` (Nashorn ClassFilter allow-list); the JS engine is not created when there are no scripts (lazy loading).
- **Performance and preflight**: no per-frame `FrameEvent` allocation when there are no listeners; `preflight` validates resolved JSON overlay results and reports conflicts; `report` adds `workshop.txt`, recovery/backup/self-test files. Release packages still contain no example mods.
- **Revision (2026-12-26)**: standardized script paths to `scripts/main.js` relative to the Mod root; `check-mod` validates `scripts`/`rules` file existence, path legality, and rule JSON syntax; Linux GUI automatically sets `_JAVA_AWT_WM_NONREPARENTING=1` to fix blank windows; added the standalone API function table generator, platform capability matrix, and build metadata; added script subscription/task/log quotas and diagnostic summaries, and clarified that the sandbox is not a strong security boundary.

## 0.8.5 — Data/Script Tooling and Large Gameplay API Completion

- **Script Mod runtime (JavaScript / Nashorn)**: `mod.json` can declare scripts; `sheep-api` loads them before `LoaderReadyEvent` and binds the `Sheep` facade (events, cancellable events, hooks, scheduling, per-mod config, Actions, ContentLookup, UI, world access); errors are isolated per script and logged as `[script:mod:file]`; `scripts/` does not count as overlay targets.
- **Overlay/patch preflight hardening**: `OverlayEngine` records diagnostics for invalid patches, missing base files, and failed patch applications; `preflight` reports diagnostics and multi-mod override conflicts; `doctor` shows conflict counts.
- **AI hooks**: `AI_Manager.updateAll()` fires `AiUpdateEvent`, and 6 cancellable `AiDecisionEvent` steps (build/recruit/generals/cores-religion/move/peace-reorganize).
- **Battle internals**: `BattleCreatedEvent` (`BattleManager.addBattle`) and `BattleUpdateEvent` (`Battle.updateBattle`) with `BattleView` metadata.
- **Peace treaties**: cancellable `PeaceTreatyEvent` before `PeaceTreaty.enforceDemands` with `PeaceTreatyView` (war key, both sides, demanded provinces, reparations, vassalization, government/religion changes, military access, humiliate, return provinces, scores, etc.).
- **Event condition/outcome hooks**: `EventTriggerEvent` (condition evaluation result) and cancellable `EventOutcomeEvent` (before option outcome execution).
- **Native menu button injection**: ASM generates a `Button` subclass at runtime with a Java callback registry; `NativeMenu.addButton(...)` for one-off injection and `NativeUi.addButton(...)` for persistent per-screen injection executed at safe frame boundaries, unregistering callbacks on removal.
- Core hooks reached **67 hooks / 22 target classes**, verified offline across all three builds; version stays **0.8.5** pending real-device acceptance.

## 0.8.0 — 1.0 Hardening: Diagnostics and In-Game Manager

- **Diagnostic report**: added `sheep-installer.jar report [--output <zip>]` (alias `bugreport`) and a GUI "Export report" button; bundles environment, status, doctor, overlay diagnostics, adapter summary, Mod inventory, state/config, and log tails (up to 512 KB per log), excluding game files and signing keys.
- **Preflight validation**: added `preflight` dry-run overlay checks reporting Mod resolution errors, unresolved overlay targets, and multi-Mod load-order conflicts; `doctor` points to `preflight` when conflicts exist.
- **In-game Mod Manager**: open with **F10**, the main menu `Sheep` toolbar **Mod Manager**, or `SheepApi.ui().openModManager()`; shows loader/API/adapter, installed Mods, and log tail; toggling Mods writes `sheep-mod/config.json` (preserving `order` and other keys, `sheep.api` locked enabled) and takes effect next launch.
- Added `SheepApi.sheepHome()`, `Ui.openModManager()`, `Ui.closeModManager()`, `Ui.isModManagerOpen()`, and the unit-tested `ModManagerData` utility.
- Added the `docs/TESTING.md` 1.0 manual acceptance checklist and this changelog.

## 0.7.1 — Release Package Cleanup

- Removed example/test Mods from the PC release package and installer install set; `sheep-mod/` now installs only `sheep-api.jar` by default.
- The release guard rejects any `examples/` directory or example jar in the package.

## 0.7.0 — sheep-api Overhaul

- **Config and error handling**: per-Mod config `SheepApi.config(modId, fileName)`; `ModConfig.save()` throws on failure, and `trySave()` was added.
- **Actions and events**: all `Actions` return `ActionResult` with validation, main-thread checks, and failure logging; fixed `cancelAllRecruits` false success; `EventBus` adds `Dispatch.MAIN_THREAD`, argument cloning, and `Cancellable` events.
- **Core hooks**: added 20 core hooks (55 total / 16 target classes), covering cancellable war/building/recruit/army-move/province-owner/menu-click/right-click, plus building cancel/destroy, loans, technology/research, province controller, battle start/end, siege status/progress, law adoption, event decisions, and hover.
- **Content and accessors**: added typed content wrappers (buildings/technologies/events/governments/religions/laws/unit types/armies/scenarios) with lookup by id/tag; `Province` gained `ProvinceData5`–`10` and population data; `Diplomacy` gained vassals/overlord/rivals/defensive pacts/guaranteedBy/improving relations lists; `Civilization` gained technology, loans `LoanInfo`, and war weariness; `Economy` gained loan lists.
- **Caching and queries**: `Civilization.all`/`Province.all`/`Army.all` use per-frame snapshot caches; added `findByTag/findByName/findByKey/ownedBy/controlledBy`.
- **UI**: `ScreenIds` covers all 165 Steam `MenuManager` view fields; added keybindings, main menu toolbar buttons, Mod Settings hub, confirm/input dialogs; `NativeUi.enqueue` safe mutation queue; native element right-click/hover and cancellable click events; completed typed methods for `NativeButton/NativeText/NativeSlider`.
- **Resources and localization**: per-Mod resource reading; `Localization.currentLocale()` reads the game's current language; `Scheduler` adds `submit`/`callOnMainThread`/seconds-based tasks; `TextFormat` locale-stable formatting; fixed `FontManager` stream leaks.
- **Build baseline**: lowered the libGDX compile baseline to 1.10.0 (Steam runtime), compatible with older 1.13.0; added `GameContractTest` reflection contract verification for all three builds; rewrote the API reference and cookbook.

## 0.6.1 — Steam `game.jar` Support

- `GameTarget` auto-detects Steam `game.jar` (preferred) or legacy `aoh3.exe`; bundled `aoh3-win32-20261219` adapter.
- The installer records `launchFile`; status/doctor/GUI/CLI/launch scripts support `game.jar`; install/uninstall wrappers auto-adapt to both directory layouts.

## 0.6.0 and Earlier

- PC/mobile split, `sheep-core` extraction, Mixin 0.15.5 integration, data/resource virtual overlay, JSON patches, language overrides, installer/manager GUI, diagnostics CLI, 0.5.1 API events/actions/content lookup, and the mobile APK patcher/runtime.
