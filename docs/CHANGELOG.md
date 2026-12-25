# Changelog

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
