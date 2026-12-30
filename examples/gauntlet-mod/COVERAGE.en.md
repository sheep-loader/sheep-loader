[中文](COVERAGE.md) | [English](COVERAGE.en.md)

# Sheep Gauntlet Coverage Matrix (sheep.gauntlet 0.1.0)

> Basis: repository [README.en.md](../../README.en.md), [docs/MOD_FORMAT.en.md](../../docs/MOD_FORMAT.en.md), [docs/API.en.md](../../docs/API.en.md), [docs/API_COOKBOOK.en.md](../../docs/API_COOKBOOK.en.md), [docs/RULES.en.md](../../docs/RULES.en.md), [docs/SCRIPTING.en.md](../../docs/SCRIPTING.en.md), [docs/ARCHITECTURE.en.md](../../docs/ARCHITECTURE.en.md), [docs/PLATFORMS.en.md](../../docs/PLATFORMS.en.md), [docs/PATCH_FORMAT.en.md](../../docs/PATCH_FORMAT.en.md), [docs/LANGUAGE_FORMAT.en.md](../../docs/LANGUAGE_FORMAT.en.md), plus the `sheep-core` / `sheep-api` / `sheep-loader` source code and existing tests.
> Conventions: `PASS` = matches documentation/safety expectations; `WARN` = undocumented compatibility behavior, currently N/A on this platform, or a known limitation; `FAIL` = conflicts with the documented contract or may expose a loader defect (the test mod itself never crashes the game; it only records to logs and `report.json`).
> `supported` column: `yes` = supported by the current loader; `partial` = supported only on some platforms/in some capabilities; `na` = explicitly unsupported in the current version/platform (N/A).

## 0. Module Split

| Module | Platform | Purpose | N/A Notes |
|---|---|---|---|
| `examples/gauntlet-mod` (id `sheep.gauntlet`) | PC + Android (Android requires `pack-mod` conversion to DEX) | Shared data/patch/language/rules + safe API runtime probes + report | — |
| `examples/gauntlet-mixin-mod` (id `sheep.gauntlet.mixin`) | **PC only** (`environment: "pc"`) | Mixin/ASM annotations, injection points, optional compatibility probe | Android does not support Mixin/ASM (ART has no runtime class transformation), so this module does not ship to Android; the Android resolver rejects it and gives the reason |
| `examples/gauntlet-android-mod` (id `sheep.gauntlet.android`) | **Android only** (`environment: "android"`) | Android DEX code-mod probe (runs after `pack-mod` conversion), verifying shared APIs, rules, configuration, UI registries, and that `scripts` are skipped on Android | `environment: "pc"` is not loaded on Android |

## 1. Manifest / Dependencies / Ordering

| Feature | Case ID | Expected Result | Supported / Basis |
|---|---|---|---|
| SemVer `^` boundary | `manifest.semver.caret` | `^0.9.3` accepts 0.9.3/0.9.114514 and rejects 0.10.1/1.0.0; `^1.2.3` rejects 2.0.0 | yes (`SemVer.java`, [API_STABILITY.en.md](../../docs/API_STABILITY.en.md)) |
| SemVer `~` boundary | `manifest.semver.tilde` | `~1.2.3` accepts 1.2.9 and rejects 1.3.0 | yes |
| Prerelease versions | `manifest.semver.prerelease` | `1.0.0-beta < 1.0.0`, compared lexicographically | yes ([MOD_FORMAT.en.md](../../docs/MOD_FORMAT.en.md) §Version Range Syntax) |
| Lower/upper bound AND combination | `manifest.semver.and_bounds` | `>=1.0.0, <2.0.0` accepts 1.9.9 and rejects 2.0.0 and 0.9.9 | yes |
| Invalid version range | `manifest.semver.invalid_range` | An invalid dependency range should disable that mod and record an error instead of letting the resolution process throw an uncaught exception (fixed in 0.9.5) | yes (`VersionRequirement` validation; per-package parsing isolation) |
| Dependency order/priority/loadAfter | `manifest.resolve.order` | Dependencies load before their declarers, `loadAfter` takes effect, lower `priority` loads first, ties are broken by id | yes (`ModResolver.java`) |
| Duplicate mod ID | `manifest.resolve.duplicate_id` | Duplicate ids report an error; the first one discovered is kept and the other is disabled | yes (`ModResolverTest`) |
| Missing dependency/cycle/conflict | `manifest.resolve.missing_cycle_conflict` | Missing dependencies, dependency cycles and nodes blocked by cycles, and declarative conflicts all record errors and disable the involved parties | yes |
| Missing/unknown fields | `manifest.manifest.unknown_missing_fields` | Unknown top-level fields are ignored with a warning; missing `schemaVersion`/id/version, invalid ids, non-numeric priority, and old schema 2 are rejected | yes (`ModManifest.java`, `schemaVersion: 3`) |
| Duplicate JSON keys | `manifest.manifest.duplicate_json_keys` | Records the current "later value overrides earlier value" behavior (not specified in docs, marked WARN) | partial (`Json.java` LinkedHashMap.put silently overwrites) |
| Directory mod vs JAR mod | `manifest.package.dir_jar_rules` | Both a directory `mod.json` and a jar-root `mod.json` are discoverable; jars without `mod.json` are ignored with a warning; `.jar.bak/.jar.disabled` are ignored; `.JAR` casing is accepted per implementation | yes ([MOD_FORMAT.en.md](../../docs/MOD_FORMAT.en.md) §1) |
| Resource filename casing/spaces/Chinese/empty files | `manifest.resource_names_empty` | The overlay indexes and resolves `CaseProbe.txt`, `with space.txt`, `中文.txt`, and 0-byte files; paths remain relatively normalized | yes (`OverlayEngine` accepts any relative path; casing depends on the underlying filesystem) |

## 2. Overlay / JSON Patches / Language

| Feature | Case ID | Expected Result | Supported / Basis |
|---|---|---|---|
| Whole-file override priority | `overlay.full_file.winner` | A whole-file override from the higher load order takes effect | yes |
| JSON `set/merge/remove/append` | `overlay.patch.ops_set_merge_remove_append` | Object/array paths, `$` root, dot/bracket/`.0` indices all conform to [PATCH_FORMAT.en.md](../../docs/PATCH_FORMAT.en.md) | yes |
| Missing path | `overlay.patch.missing_path_atomic` | If any patch operation fails, the whole patch rolls back and the previous content is retained | yes (overlay layer rolls back atomically; calling `JsonPatchEngine` directly modifies the passed object, see suspected defect) |
| Type mismatch | `overlay.patch.type_mismatch` | Append to a non-array, setting a child member on a non-object, etc. fail and roll back | yes |
| `null` and root replacement | `overlay.patch.null_root` | `set $.x = null` writes JSON `null`; `set $` replaces the root document; `remove $` is rejected | yes |
| Array bounds | `overlay.patch.array_bounds` | Out-of-range set/remove/append fail and roll back; negative-index paths are rejected by syntax | yes |
| Duplicate keys (JSON) | `overlay.patch.duplicate_keys` | The current parser lets later values override earlier ones (not specified in docs, marked WARN) | partial |
| CRLF / BOM / UTF-8 / GBK | `overlay.patch.encodings_utf8_bom_crlf`, `overlay.patch.gbk` | UTF-8, BOM, and CRLF work normally; GBK is not UTF-8, and docs specify UTF-8 only, so marked WARN/N/A | yes (UTF-8) / na (GBK; docs require UTF-8) |
| Unknown op / missing op or path | `overlay.patch.unknown_op` | Missing op/path causes the whole patch to be ignored at registration; an unknown op does not take effect and records an error (current implementation reports the error at resolve time, recorded as WARN) | yes (equivalent result; timing difference marked WARN) |
| Multiple overrides of the same target | `overlay.same_target.multi_override` | Whole-file → patch composition follows load order; a higher-priority whole file resets lower-priority results (documented semantics) | yes |
| Consistency after `reloadData` | `overlay.reload.consistency` | Rebuilding `OverlayEngine` yields identical parse results for the same input; after modifying resources on disk, rebuilding reads the new values; caches are cleared | yes (JUnit/sandbox + deferred runtime re-verification) |
| Language file missing key / duplicate key / escapes | `overlay.lang.merge_missing_duplicate_escape` | Missing keys retain original values; new keys are appended after group comments; duplicate keys in the base file are all replaced; `\uXXXX` is preserved as-is; continuation lines are preserved | yes (`LanguageProperties`) |
| Language file CRLF / BOM | `overlay.lang.crlf_bom` | Preserves the base CRLF style; the override file's BOM is stripped; comments/blank lines are preserved | yes |
| Path safety | `overlay.path.safety` | Rejects `..`, absolute paths, drive letters, backslashes, duplicate `/`, `sheep-mod/**`, `.sheep/**`; request paths are normalized | yes (`OverlayEngineTest`) |

## 3. Resources and Configuration

| Feature | Case ID | Expected Result | Supported / Basis |
|---|---|---|---|
| `readResource` normal/binary | `resource.read.normal_types` | Reads text, Chinese/space/case-variant paths, binary bytes match exactly, and empty files return 0 bytes | yes |
| Leading slash | `resource.read.leading_slash` | API docs require rejecting absolute paths; since 0.9.5 it throws `IllegalArgumentException`, and accepting it is a FAIL | yes (fixed in 0.9.5) |
| `../` path traversal | `resource.read.traversal` | Throws `IllegalArgumentException` without reading the resource | yes |
| Backslash | `resource.read.backslash` | Normalizes to `/` before reading (safe but not a documented promise, marked WARN to record current behavior) | partial |
| Missing path | `resource.read.missing` | Returns `null`; `hasResource` returns `false` | yes |
| `hasResource` mirror | `resource.has.mirror` | Normal/missing/traversal paths do not crash; traversal paths are explicitly rejected (throw or false) | yes |
| Per-mod configuration isolation | `config.isolation` | `configDir()` and `SheepApi.configDir(id)` are isolated; invalid modIds (`/`, `\`, `..`) are rejected | yes |
| `config(modId, fileName)` filename traversal | `config.filename_traversal` | Filenames must not escape the mod's config directory; since 0.9.5 `../` and absolute paths are explicitly rejected | yes (fixed in 0.9.5) |
| Corrupt JSON | `config.corrupt_json` | `ModConfig.load` does not crash and uses defaults (records WARN: no diagnostic log) | partial (source comment explains fallback; not documented in API docs) |
| Save failure | `config.save_failure` | `save()` throws `IllegalStateException`, and `trySave()` returns `false` | yes ([API.en.md](../../docs/API.en.md) §4) |
| Reload round-trip | `config.reload_roundtrip` | After `set/save`, reloading reads back string/int/long/double/boolean | yes |
| Unwritable path | `config.unwritable_path` | When the target is unwritable, `trySave=false` and `save()` throws without corrupting the config | yes (WARN/N/A when a read-only scenario cannot be constructed) |
| Overlong path | `config.overlong_path` | Saving with overlong filenames/paths safely returns false or throws without crashing | yes |
| Missing files/directories | `resource.read.missing` / `negative.long_path` | Missing returns null/false; overlong paths do not crash | yes |

## 4. API / Events / Actions

| Feature | Case ID | Expected Result | Supported / Basis |
|---|---|---|---|
| Event priority | `event.priority_order` | Higher priority runs first; equal priority preserves registration order | yes (`EventBusImpl`) |
| Synchronous dispatch | `event.sync_thread` | `Dispatch.SYNC` executes synchronously on the firing thread | yes |
| Main-thread dispatch | `event.main_thread_dispatch` | Firing `Dispatch.MAIN_THREAD` from a background thread enqueues asynchronously to the main thread; firing from the main thread executes immediately | yes (verified with JUnit fake context) |
| Exception isolation and removal | `event.exception_isolation` | A listener throwing does not affect other listeners; after 5 consecutive failures it is removed automatically | yes (`EventBusImpl`) |
| Listener removal | `event.listener_removal` | After `Subscription.close()`, the listener no longer fires | yes |
| Cancellable event bridge | `event.cancellable_bridge` | `GameHooks.fireCancellable` fires `WarDeclareEvent`; `cancel()` returns true; after closing listeners it returns false | yes |
| Hook argument copy | `hooks.args_copy` | One listener modifying `args` does not affect other listeners/subsequent events | yes (`GameHooks`) |
| Invalid IDs/empty input/out-of-range args | `action.invalid_ids` | All action APIs return `ActionResult.ok()==false` for invalid civilization/province/army IDs, empty strings, NaN/negative/out-of-range values, without throwing | yes (`Actions.java`) |
| Action called off the main thread | `action.off_main_thread` | Calls from background threads return failure with a reason mentioning the main thread | yes |
| Main UI/window uninitialized queries | `world.pre_init_queries` | `playerCivilization()==null`, `inGame()==false`, content table queries safely return null/empty lists, and calendar does not crash | yes |
| Content table bounds | `content.bounds` | `buildingById(-1/huge)`, `eventById(null)`, `scenarioByTag(null)`, etc. safely return null/empty | yes |
| Repeated initialization | `runtime.repeated_init` | Calling `SheepApiRuntime.init` again does not create a second bus/scheduler (no-op) | yes (source deduplication; internal API used only by tests) |
| Calls after shutdown | `runtime.after_shutdown` | `onShutdown` cleans up schedulers and fires shutdown events; subsequent event publishing/queries do not crash | yes (JUnit fake context) |

## 5. Rules and Scripts

| Feature | Case ID | Expected Result | Supported / Basis |
|---|---|---|---|
| Rules manifest loading | `rules.manifest_loaded` | `custom.sheep.rules` files are loaded, and `RuleEngine.loadedRules()` contains `sheep.gauntlet:rules/gauntlet.json` | yes (initialization order fixed in 0.9.5) |
| Multiple actions / placeholders / cancel | `rules.multi_action_placeholder_cancel` | Multiple `do` entries execute in order; `{event.x}`, `$event.x`, `$player` are substituted; `cancel:true` cancels `Cancellable` events; missing placeholders are replaced with empty or preserved (actual behavior recorded) | yes |
| Missing fields/type errors | `rules.missing_fields_type` | Missing `on`, unknown events, invalid JSON/empty files/missing files only log `[rules:...]` errors and do not affect valid rules; the loaded list may include valid files with 0 rules | yes |
| Rule `when`/`do` type errors | `rules.priority` (recorded alongside) | Non-object `when` is treated as unconditional and non-array `do` as an empty array (current implementation silently accepts, marked WARN) | partial (`RuleEngine` source behavior, not specified in docs) |
| Empty rule/missing/syntax error | `rules.empty_missing_syntax` | Empty/missing/syntax-error rule files are skipped with an error logged, without crashing | yes |
| Unknown action | `rules.unknown_action` | Logs a warning and skips that action while continuing with the remaining actions | yes ([RULES.en.md](../../docs/RULES.en.md) §3) |
| Rule priority | `rules.priority` | [RULES.en.md](../../docs/RULES.en.md) has no `priority` field; rules are registered only in declaration order; marked WARN/N/A without inventing syntax | na (per [RULES.en.md](../../docs/RULES.en.md) field table) |
| Rule hot reload | `rules.hot_reload_idempotent` | After `reloadAll`, old listeners are released and new rules load once and take effect without duplicate firing/counting | yes |
| Script loading/Android skip | `script.loaded_or_skipped` | PC+Nashorn loads `scripts/gauntlet.js`; Android without Nashorn logs a skip and the mod keeps running | yes (PC) / partial (Android skips, see [PLATFORMS.en.md](../../docs/PLATFORMS.en.md)) |
| Empty/missing/syntax-error script | `script.empty_missing_syntax` | An empty script loads successfully; missing/syntax-error scripts log `[script:...]` errors and count toward loadFailure without affecting other scripts/mods | yes |
| Runtime exception | `script.runtime_exception_isolation` | Listener exceptions are caught by `ScriptFacade` and logged as errors without affecting other listeners/the event bus | yes |
| Disabling a script after listener exception | `script.listener_error_disable_contract` | After a listener throws, the script is disabled and removed from loaded/active state while runtime error counts are retained | yes (fixed in 0.9.5) |
| Listener removal | `script.listener_removal` | After a script closes its `Subscription`, it no longer fires and quota counts are released | yes |
| Scheduled task cancellation | `script.scheduler_cancel` | Handles returned by `scheduleFrames/Seconds` support `cancel()`; cancelled tasks no longer execute; `dispose` cleans up tasks | yes |
| Log/listener/scheduler quotas | `script.log_quota` | After exceeding the log quota, logs are suppressed with only one warning; exceeding listener/scheduler quotas throws `IllegalStateException` | yes ([SCRIPTING.en.md](../../docs/SCRIPTING.en.md) §6) |
| Sandbox boundary | `script.sandbox_boundary` | `Java.type('java.io.File')` is blocked by `ClassFilter`; whitelisted `java.lang.Math` and `Sheep` are available | yes (PC; Android N/A) |
| Script hot reload idempotency | `script.hot_reload_idempotent` | `reloadAll` releases old listeners/tasks; after reloading, listeners fire only once and `loadFailureCount` is reset | yes |

## 6. UI

| Feature | Case ID | Expected Result | Supported / Basis |
|---|---|---|---|
| Overlay duplicate ID / show-close-reopen | `ui.overlay.registry_duplicate_reopen` | Same id replaces the old overlay and calls the old `dispose`; after removal `hasOverlay=false`; reopening succeeds | yes |
| Invalid arguments | `ui.overlay.invalid_args` | Empty/`null` id and `null` layer/overlay are explicitly rejected (thrown exceptions are caught by the test) | yes |
| Coexistence with the F10 Mod Manager | `ui.overlay.modmanager_coexist` | Programmatically opening/closing ModManager leaves no residual overlay; after initialization the F10 shortcut is held by the built-in binding | yes ([API.en.md](../../docs/API.en.md) §3.5) |
| Screen replace/restore | `ui.screen.replace_restore` | Replacing/restoring while inactive does not crash and state is queryable; the real main menu is not replaced to avoid stealing focus (an inactive standalone `UiScreen` is not disposed, only recorded) | yes ([API.en.md](../../docs/API.en.md) only requires replace/restore; inactive dispose is a current implementation detail) |
| Default font/CJK/missing font/long text/empty text/size | `ui.widgets.font_text_sizes` | Default CJK font path is configured; empty text, overlong Chinese text (length-capped), and widgets with 0/negative/huge sizes construct without crashing; missing fonts throw catchable exceptions | yes (`UI` deferred to first-frame probe execution) |
| Click/focus boundary | `ui.widgets.click_focus_boundary` | Probe overlays are placed on HUD/DEBUG, invisible, and do not intercept input; no MODAL is added; `NativeUi.queuedMutations` is not polluted by probes | yes |
| Old controls left after hot reload | `ui.overlay.old_controls_cleanup`, `ui.reload.old_controls_cleanup` | After replacing/removing an overlay, old actors are removed from the layer and `dispose` is called; after `reloadData`, active overlays are not duplicated and are properly cleaned up by later removal | yes |
| `reloadData` consistency (runtime) | `overlay.reload.consistency` (deferred phase) | Calling `reloadData()` again after the first frame still consistently reads this mod's overlay virtual files/patch results | yes |
| Heavy/dangerous UI (modal steals focus) | `ui.focus_default_safe` | By default no MODAL/input capture/real key bindings are registered, only an invisible non-modal probe; startup is not blocked | yes (design constraint) |

## 7. Mixin / ASM (PC Only)

| Feature | Case ID | Expected Result | Supported / Basis |
|---|---|---|---|
| Manifest/mixin configuration | `mixin.manifest_config` | `environment: "pc"`, mixin config is at the jar root, `required:false`, `defaultRequire:0` | yes |
| Overloaded / static / virtual methods | `mixin.annotations.overloads_static_virtual` | Both `MenuManager.draw` overloads, static `Game_Calendar.updateDateNextTurn()V`, and virtual `AA_Game.create/render/dispose` are annotated with descriptors matching real signatures | yes (descriptors from adapters/HookTransformer) |
| HEAD / RETURN / TAIL | `mixin.annotations.head_return_tail` | `create` HEAD/RETURN, `dispose` HEAD/TAIL, and `render` RETURN injection points are all present | yes (Sponge Mixin 0.8.7) |
| Cancellable / arguments / return value | `mixin.annotations.cancellable_args_return` | `MenuManager.actionDown(II)Z` uses `CallbackInfoReturnable<Boolean>` + `cancellable=true`; `MenuManager.draw(SpriteBatch)`/int arguments and `nextDays(int)` arguments are passed through; **does not call cancel/setReturnValue or alter dangerous logic** | yes |
| Optional compatibility / degradation | `mixin.optional_require_zero` | Every `@Inject` explicitly uses `require = 0` and the config has `required:false`/`defaultRequire:0`, so startup is not aborted when older versions lack targets | yes |
| Core classes not packaged | `mixin.package_no_core_classes` | The jar contains no `sheep/loader/**`, `sheep/api/**`, game classes/assets | yes (release guard/Maven configuration) |
| Live game injection verification | `mixin.live_game_injection` | Requires a legitimate game fixture for live/offline verification of injection hits and logs | na (this repository's CI has no game files; only static annotation/manifest checks, live verification is done by testers in a game directory per [RUNBOOK.en.md](RUNBOOK.en.md)) |
| `@Redirect`/`@Overwrite`/`@ModifyArg`, etc. | `mixin.other_annotations` | Docs state Sponge Mixin support, but this test mod does not change core behavior; not included in automated injection | na (recorded only; no unverified behavior invented) |

## 8. Android Platform Boundaries

| Feature | Case ID | Expected Result | Supported / Basis |
|---|---|---|---|
| Platform capability distinction | `android.platform.detected` | Main mod `environment: "*"`; PC Mixin module `environment: "pc"`; Android DEX module `environment: "android"` | yes |
| Shared data/rules/API | `android.resource_config`, `android.rules` | `readResource`, configuration isolation, and rule loading/log actions work on Android | yes ([PLATFORMS.en.md](../../docs/PLATFORMS.en.md)) |
| Leading-slash resource path (Android) | `android.resource.leading_slash` | `MobileLoaderContext.readResource("/probe.txt")` rejects the leading `/`; accepting it is a FAIL | yes (fixed in 0.9.5) |
| `scripts` unsupported | `android.scripts.skipped_gracefully` | The Android module declares scripts but has no Nashorn; logs record a skip/error and the mod keeps loading without crashing | yes (skip/error, [PLATFORMS.en.md](../../docs/PLATFORMS.en.md)) |
| Mixin/ASM unsupported | `android.mixin_rejected` | The Android resolver reports "Mixin configs are not supported on Android (ART)" for `mixins` and disables that mod; this repository provides negative test fixture instructions and does not package it into the Android main module | yes (code path `ModResolver.validateAndroidCodeMod`); live-device verification is manual via the negative fixture |
| DEX conversion | `android.dex.pack_mod` | `./mvnw -pl examples/gauntlet-android-mod -am package` produces a JVM JAR; `sheep-mobile-patcher.jar pack-mod` from `sheep-loader-android` produces a DEX package containing `classes.dex` + `mod.json` | yes (verified by actually running `pack-mod` in an available environment) |
| Full cancellable-event support | `android.cancel_partial` | The platform matrix marks Android `.cancel()` as only partially wired; full cancellation is not forcefully asserted | na/partial (per [PLATFORMS.en.md](../../docs/PLATFORMS.en.md)) |

## 9. Negative / Fault Injection and Stress Mode

| Feature | Case ID | Expected Result | Supported / Basis |
|---|---|---|---|
| Bad JSON | `negative.json.malformed` | Truncation, empty strings, missing quotes, and unclosed comments/arrays all throw `JsonException` without silently producing wrong data | yes |
| Unicode / control characters | `negative.unicode_control` | `\uXXXX` parses; control characters are escaped on output and round-trip | yes |
| Overlong paths/missing files | `negative.long_path` | Overlong resource/config names return null/false or controlled exceptions without crashing | yes |
| Unwritable path | `negative.permission` | For unwritable targets `trySave=false`/`save()` throws `IllegalStateException`; WARN/N/A when it cannot be constructed | yes |
| Repeated load / calls after unload | `negative.repeated_load`, `runtime.after_shutdown` | Repeated resolution order is consistent; events/queries after shutdown do not crash | yes |
| Main-thread/background-thread boundary | `negative.thread_boundary` | Background Action calls return failure; `Dispatch.MAIN_THREAD` enqueues without blocking | yes |
| Fixed random seed | `negative.random_seeded` | The same seed generates identical sequences twice | yes (the test itself uses a fixed seed) |
| Stress mode gating | `stress.gate` | Default `stress=false`; stress cases run only when `config.json` has `stress=true` or `SHEEP_GAUNTLET_STRESS=1` | yes |
| Stress events/concurrency | `stress.event_burst`, `stress.concurrent_events` | Bounded loops/threads (configurable with hard caps), fixed seed, timeout waits, no log flooding | yes (test implementation constraint) |
| Stress config/UI/JSON/reload | `stress.config_roundtrip`, `stress.ui_overlay_churn`, `stress.fuzz_json_seeded`, `stress.overlay_reload` | All bounded, recoverable, and individually disableable; no access to saves/game files/network | yes |
| All cases individually disableable | `harness.disable_filter` | Configuration `disabled` / environment variables `SHEEP_GAUNTLET_DISABLE` / `SHEEP_GAUNTLET_ONLY` can disable or run only cases with specified prefixes | yes |

## 10. Defects Exposed by Gauntlet and Fixed in 0.9.5

1. **Invalid version ranges crashed ModResolver (fixed in 0.9.5)**: `VersionRequirement` now validates ranges during manifest parsing and attributes errors to the specific mod/dependency, so invalid ranges only disable that mod and no longer break resolution. `manifest.semver.invalid_range` is now PASS.
2. **PC initialization order prevented rules/scripts from loading at startup (fixed in 0.9.5)**: `SheepRuntime.initMods()` now first registers all enabled mods and their `LoaderContext`s, then runs `ModInitializer.onLoad` in order; `GauntletRuntimeHeadlessTest.desktopInitRegistersAllModsBeforeApiLoadsRulesAndScripts` verifies that `sheep.api` can load `custom.sheep.rules` / `custom.sheep.scripts` from later mods on its first initialization.
3. **`config(modId, fileName)` filenames could escape the config directory (fixed in 0.9.5)**: `SheepApi.config` / `ModConfig.load(configDir, fileName)` now reject `../`, absolute paths, and path separators.
4. **`readResource` did not reject leading `/` (fixed in 0.9.5)**: Desktop `LoaderContextImpl`/`ResourceManager` and Android `MobileLoaderContext` now all explicitly reject leading `/`.
5. **Script listener exceptions did not disable the script (fixed in 0.9.5)**: After catching a listener exception, `ScriptFacade` closes listeners/tasks and removes the script from `ScriptRuntime` loaded/active state.
6. **Undocumented/low-risk behaviors still retained as WARN/recorded**: Duplicate JSON keys silently keep the later value; unknown patch operations report errors only at resolve time; `JsonPatchEngine.apply` leaves the passed root modified on failure (the overlay layer still rolls back atomically because it re-parses each time); restoring an inactive `UiScreen` does not dispose it; `ModConfig.load` silently falls back for corrupt JSON without diagnostics; rule `when`/`do` type errors are silently treated as empty.
