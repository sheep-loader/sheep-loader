# Changelog

## 0.9.3 — UI input, CJK font & declareWar crash fixes
- Fixed unclickable custom UI at the root: full-screen `screenLayer` and `UiLayer` groups now use `Touchable.childrenOnly` (the topmost DEBUG layer previously swallowed every Stage hit); toolbar/ModManager root tables no longer block lower layers. The UI input processor also reattaches itself each frame if the game or another mod replaces `Gdx.input`'s `InputProcessor` (recursively checking `InputMultiplexer` chains to avoid double-wrapping), pointer input tries candidate coordinate mappings with a pointer-sticky mapping across down/drag/up and logs candidate hit types, and the 8218 modal accepts any left click (plus Esc/Enter/Space) as a top-level fallback.
- The 8218 modal now displays `团协会-rainfall-8218不出品`, uses the game's bundled CJK font, and closes from OK, backdrop, any left click, Esc, Enter or Space.
- Custom UI now defaults to the game's bundled CJK font (`game/fonts/NotoSansCJKkr-Regular.otf`, falling back to `DOSGothic.ttf`) whenever `UiTheme.fontPath` is not set, instead of the Latin-only libGDX `BitmapFont`, so Chinese mod names and labels render instead of tofu boxes; font selection/failure is logged under `[sheep-ui]`.
- On UI init, a real window-vs-screen resolution mismatch (beyond 32x64px title-bar/border decoration deltas) logs a warning and opens a modal prompt (`您当前分辨率与屏幕分辨率不符，是否改到屏幕分辨率`); choosing 是 saves the screen resolution via the game's desktop settings and calls `setWindowedMode`/`setFullscreenMode`, while 否 keeps the current size and relies on multi-mapping input.
- Fixed declaring war crashing the game with `NoSuchMethodError: sheep.loader.hooks.SheepHooks.onDeclareWarBefore(IIZLjava/util/List;Z)Z`: the injected bytecode descriptor now matches `SheepHooks.onDeclareWarBefore(int, int, boolean, Object, boolean)`, and `HookTransformerTest` now verifies every transformed `INVOKESTATIC` call to `SheepHooks` resolves to an actual method name/descriptor.
- Added a monotonic numeric version code (`Adapter.VERSION_CODE = 903`, also written to `state.json` and shown by installer `status`/`version`); update checker accepts `"versionCode"` in its JSON source and compares it directly (larger = newer), falling back to numeric component-wise SemVer comparison otherwise (e.g. `0.9.114514 < 0.10.1`).
- Version metadata synced to **0.9.3** across `pom.xml`, loader/API/installer constants, adapters' `loaderApi`, examples, current-version docs, packaging scripts and the generated function-table site.
- Added tests for `GameReady` automatic trigger integration, metadata flag parsing, trigger matching and the UI overlay; existing `0.9.x` `loaderApi` compatibility is unchanged.

## 0.9.2 — metadata-triggered 8218 easter egg
- Added a hidden metadata-triggered easter egg: when an active mod's manifest has name `8218` and a truthy `rainfall` flag (`"rainfall": true`, nested `metadata.rainfall`, or a literal `rainfall=true` value), a centered modal window showing `8218` opens once after `GameReady`; the flag is carried through `ModInfo`, and disabled/safe-mode mods or other names do not trigger it.
- Version metadata synced to **0.9.2** across `pom.xml`, loader/API/installer constants, adapters' `loaderApi`, examples, current-version docs, packaging scripts and the generated function-table site.
- Added tests for metadata flag parsing, trigger matching and the UI overlay; existing `0.9.x` `loaderApi` compatibility is unchanged.

## 0.9.1 — version sync & contribution policy
- Bumped loader/API/packaging metadata to **0.9.1** across `pom.xml`, `Adapter.LOADER_VERSION`/`API_VERSION`, `SheepApi.API_VERSION`, installer constants, adapters' `loaderApi`, examples, current-version docs, packaging scripts and the generated function-table site.
- Added `CONTRIBUTING.md`: advance notice to `sheep_mc` is required before major modifications, core loader/Hook/Mixin pipeline changes, or route/architecture changes.
- Fixed `OverlayEngine.affects()` for libGDX `I18NBundle` extension-less base handles (e.g. `game/languages/Bundle`): when an overlay contributes `Bundle.properties` / `Bundle_*.properties` siblings, the base handle is now wrapped so locale lookups see the overlay; regression assertions added in `OverlayEngineTest`.
- No API signature changes. Existing mods declaring `loaderApi: "^0.9.0"` remain compatible under SemVer (`>=0.9.0 <0.10.0`).

## 0.9.0 — 1.0 readiness: selftest/recovery, mobile GUI, hot reload & mod distribution
- **Self-test & crash recovery**: built-in `SelfTest` (`SelfTest` button in in-game Mod Manager, `SheepApi.runSelfTest()`) writes `.sheep/reports/selftest-report.json`; loader counts consecutive init failures (`recovery.json`), writes `recovery-needed` after 2 failures and `sheep-play`/`sheep-play-debug` scripts automatically launch in safe mode for that run; installer backs up previous `.sheep` to `.sheep/backup` before upgrades and adds `rollback`; `doctor`/`report` include recovery/selftest data.
- **Mobile productization**: `sheep-mobile-patcher` now opens a standalone Swing GUI with no args or `gui` (file pickers, compatibility check, patch+sign, mod pack conversion, keystore/key folder); version line synced to 0.9.0; docs updated.
- **Portable launch & dev loop**: `portable [--dry-run]` prepares a cached read-only portable sheep home (no installation in game dir) and launches via bundled JRE / Wine; in-game Mod Manager adds load-order Up/Dn, log filter, Self-Test, Reload Data/Scripts; `SHEEP_DEV=1` binds F11 (data reload) / F12 (scripts+rules reload); `SheepApi.reloadData/reloadScripts/reloadRules`; loader `reloadOverlays()` swaps overlay in `SheepFiles`; `new-mod <dir> --type data|script|code|mixin` scaffolds mods.
- **Mod distribution & signing**: `install-mod <path|url> [--sha256]`, `registry-install <id> [--index]`, `import-workshop` (Steam Workshop `2772750` items with sheep `mod.json`; reports official `mod.txt` items as natively managed), `keygen`, `sign-mod`, `verify-mod` (RSA-2048/SHA256withRSA sidecar `.sheep.sig`, manifest hash + key fingerprint).
- **Declarative rules & script sandbox**: JSON rules (`mod.json` `rules`, `RuleEngine`, conditions/operators/placeholders, action list, cancel flag) documented in `docs/RULES.md` with `examples/example-rules-mod/`; script mods support `"scriptSandbox": true` (Nashorn ClassFilter allow-list); script/rules load lazily (no JS engine if no scripts).
- **Performance & preflight**: `EventBusImpl.hasListeners` skips `FrameEvent` allocation when unused; `preflight` validates resolved `.json` overlay results; report includes `workshop.txt`, recovery markers, backup state and selftest report.
- Samples remain source-repository-only (`examples/`); release package still ships no example/test mods.
- Real-game/on-device validation for new UI/script/mobile features still required (see `docs/TESTING.md`).

### 0.9.0 修订（2026-12-26）
- **Script path consistency**: `examples/example-script-mod`, `new-mod --type script`, and docs now declare `"scripts": ["scripts/main.js"]` (paths are relative to the mod root); `ScriptRuntime` logs a concrete path hint when a script is missing; `docs/SCRIPTING.md` documents Nashorn/JRE 8 ES5 and Java-name shadowing caveats (`Boolean.TRUE` etc.).
- **`check-mod` file validation**: validates that declared `scripts` / `rules` files exist inside directory or jar mods, rejects absolute/`..` paths, and checks rule files are valid JSON with a `rules` array.
- **Linux GUI blank-window workaround**: `InstallerMain` re-executes GUI launches with `_JAVA_AWT_WM_NONREPARENTING=1` when missing on Linux; `sheep-manager.sh` template exports it; fixes blank Swing windows on Niri/XWayland and other reparenting/tiling compositors.
- **API function table**: added standalone HTML/JSON generator (`scripts/generate-api-html.py`) and generated `site/sheep-api/` reference (API/functions/events/rules/Hook tables, search & platform filters).
- **Platform matrix & build metadata**: added 16-row PC vs Android capability matrix (`docs/PLATFORMS.md`, synced to mobile docs and HTML site), three-build adapter metadata (size/SHA-256/Hook signature digest), Hook/Mixin/reflection/missing classification table, and Java/JS/rules/Android/Mixin templates in the HTML reference; corrected README stale "16 Hook classes / 55 hooks" text to current 22 classes / 67 hooks.
- **Script quotas & observability**: `ScriptFacade` now enforces per-script listener (512), scheduled-task (512) and log (5000) quotas; tracks `errorCount()/lastError()`; `ScriptRuntime.diagnosticsSummary()` reports loaded/active/loadFailures/runtimeErrors/last errors and is included in `SelfTest`'s scripts check; `docs/SCRIPTING.md` documents quotas and clarifies Nashorn ClassFilter is not a hard security boundary.

## 0.8.5 — data/script tooling & large-gameplay API completion
- **Script mod runtime (JavaScript / Nashorn)**: mods can declare `scripts` in `mod.json`; `sheep-api` loads scripts before `LoaderReadyEvent`, binds a `Sheep` facade (events incl. cancellable before-events, hooks, scheduling, per-mod config, actions, content, UI, world access), isolates errors per script, and excludes `scripts/` from overlay candidates. New `docs/SCRIPTING.md` + source-only `examples/example-script-mod/`.
- **Overlay/JSON-patch preflight hardening**: `OverlayEngine` now records diagnostics for invalid patches, missing bases and failed patch applications; `preflight` reports them and load-order conflicts; `doctor` already surfaces conflict counts; `scripts/` excluded from directory/archive overlay scans.
- **AI hooks**: `AI_Manager.updateAll()` (`AiUpdateEvent`) and 6 per-civ cancellable decision steps (`AiDecisionEvent`: build_invest, recruit_army, recruit_generals, cores_religion, move_units, reorganize_peace).
- **Battle internals**: `BattleManager.addBattle(Battle)` (`BattleCreatedEvent`) and `Battle.updateBattle()` (`BattleUpdateEvent`) with `BattleView` metadata.
- **Peace treaty terms**: cancellable `PeaceTreatyEvent` before `PeaceTreaty.enforceDemands(boolean)` with `PeaceTreatyView` (war key, civ ids, demanded provinces, gold, war reparations, vassalization, government/religion demands, military access, humiliate, return provinces, scores).
- **Event condition/outcome hooks**: `Event.runTriggers(int)` (`EventTriggerEvent` with event id/civ/passed) and cancellable `EventOption.executeOutcome(int)` (`EventOutcomeEvent`).
- **Native menu injection**: ASM-generated `Button` subclass with Java callback registry; `NativeMenu.addButton(...)` for one-off injection and `NativeUi.addButton(ScreenId, ...)` persistent per-screen buttons injected at safe frame boundaries; callbacks unregistered on removal.
- Core hooks now **67 hooks / 22 target classes** (all three supported builds offline-verified); `GameContractTest` extended for the new gameplay and native-button reflection contracts; new script runtime and native button generation tests.
- No version bump to 0.9/1.0: kept as 0.8.5 while real-game validation continues.

## 0.8.0 — 1.0 hardening (diagnostics & in-game manager)
- **Diagnostic report (`report` / `bugreport`)**: new `java -jar sheep-installer.jar report [--output <zip>]` command and GUI "Export report" button; writes a zip bundle with environment, status, doctor, overlay diagnostics, adapter summary, mod inventory, state/config files and log tails (last 512 KB per log). No game files or signing keys are included.
- **Preflight validation (`preflight`)**: dry-run overlay validation; reports mod resolution errors, unresolved overlay targets and load-order conflicts (targets with contributions from multiple mods). `doctor` now mentions load-order conflicts and points to `preflight`.
- **In-game Mod Manager**: press **F10** (or use main-menu toolbar button **Mod Manager**, or `SheepApi.ui().openModManager()`) to open the built-in overlay showing loader/API/adapter info, installed mods (id/name/version/package/loaded state), toggle mods for the next launch (safely writes `sheep-mod/config.json` while preserving order/extra keys; `sheep.api` is locked enabled), and the latest log tail. Main-menu toolbar now always includes a built-in Mod Manager entry.
- **New `SheepApi` helpers**: `SheepApi.sheepHome()`, `Ui.openModManager()`, `Ui.closeModManager()`, `Ui.isModManagerOpen()`; new `ModManagerData` utility (unit tested).
- **Docs**: added `docs/TESTING.md` manual acceptance checklist for 1.0 and this changelog.

## 0.7.1 — release package cleanup
- Removed example/test mods from the PC release package and installer install set; `sheep-mod/` defaults to only `sheep-api.jar`.
- Release guard rejects any `examples/` directory or example jar in the package.

## 0.7.0 — sheep-api overhaul
- Per-mod config (`SheepApi.config(modId, fileName)`), `ModConfig.save()` failure handling + `trySave()`.
- `Actions` return `ActionResult` with validation, main-thread guard and failure logging; fixed `cancelAllRecruits` false success.
- `EventBus` `Dispatch.MAIN_THREAD`, listener argument cloning, `Cancellable` before-events.
- 20 new core hooks (55 total / 16 target classes): cancellable war/building/recruit/army-move/province-owner/menu-click/right-click, plus building cancel/destroy, loans, tech/research, province controller, battle start/end, siege status/progress, law adoption, event decision, hover.
- Typed content wrappers (buildings/tech/events/governments/religions/laws/units/armies/scenarios) with by-id/tag lookups; `ProvinceData5`–`10` + population data.
- Diplomacy vassals/overlord/rivals/defensive pacts/guaranteedBy/relations; Civilization tech/loans/war weariness; Economy loans.
- Per-frame world cache for `Civilization.all` / `Province.all` / `Army.all`; tag/name/key/owner lookups.
- UI: `ScreenIds` covers all 165 Steam `MenuManager` view fields; keybindings, main-menu toolbar buttons, Mod Settings hub/pages, confirm/input dialogs; `NativeUi.enqueue` safe mutation queue; typed `NativeButton`/`NativeText`/`NativeSlider`.
- Per-mod resource reading; `Localization` reads game language; `Scheduler.submit/callOnMainThread` and seconds-based tasks; `TextFormat` locale-stable; `FontManager` stream leak fix.
- libGDX compile baseline 1.10.0 (Steam runtime; compatible with 1.13.0 old builds).
- Offline `GameContractTest` against all three supported builds; 16-class / 55-hook transform tests; `docs/API.md` rewrite and `docs/API_COOKBOOK.md`.

## 0.6.1 — Steam game.jar support
- `GameTarget` auto-detects Steam `game.jar` (preferred) or legacy `aoh3.exe`; bundled adapter `aoh3-win32-20261219`.
- Installer records `launchFile`; status/doctor/GUI/CLI/launch scripts support `game.jar`; install/uninstall wrappers auto-detect both layouts.

## 0.6.0 and earlier
- PC/mobile split, sheep-core extraction, Mixin 0.15.5, data/asset virtual overlay, JSON patches, language overlay, installer/manager GUI, diagnostics CLI, 0.5.1 API events/actions/content lookup, mobile APK patcher/runtime.
