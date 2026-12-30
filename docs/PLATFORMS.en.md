[中文](PLATFORMS.md) | [English](PLATFORMS.en.md)

# Platform Capability Matrix (PC vs Android)

This table helps avoid writing Mods from PC docs that cannot run on mobile. The "Platform Capability Matrix" in the function table page `site/sheep-api/index.html` is kept in sync with this document.

| Capability / Feature | PC | Android | Notes |
|---|---|---|---|
| Mod format (`schemaVersion: 3`) | ✅ | ✅ | Fabric-style top-level fields and `custom.sheep`; legacy `schema: 2` is rejected outright |
| Platform filter (`environment`) | ✅ | ✅ | `"*"` / `"pc"` / `"android"`; no longer filters by game build (adapters only select hooks) |
| Data Mods / JSON patches / language overrides | ✅ | ✅ | Shared `sheep-core` overlay and language merge pipeline |
| Declarative JSON rules (`custom.sheep.rules`) | ✅ | ✅ | On mobile, only events triggered by connected hooks work; `cancel` is available only for some events |
| Java API code Mods | ✅ | ✅ | On Android, convert to a DEX jar with `pack-mod` before loading; supports `entrypoints.main` + platform keys (`pc`/`android`) |
| Nested JARs (`jars`) | ✅ | ❌ | PC directory Mods use relative paths; JAR Mods are extracted to `.sheep/cache/nested/<modId>`; Android rejects nested JARs and requires `pack-mod` to merge them |
| Script Mods (`custom.sheep.scripts` / `scriptSandbox`) | ✅ | ❌ | PC JVM Nashorn only; mobile logs an error and skips them |
| Mixin / ASM arbitrary bytecode injection | ✅ | ❌ | PC Agent + Mixin; ART does not support runtime class transformation |
| ASM native button injection (`NativeUi.addButton`) | ✅ | ❌ | Mobile can use the shared Scene2D `Ui` API |
| Scene2D custom UI (overlay / screen / settings page) | ✅ | ✅ | Shared API; mobile rendering and input have undergone long real-device verification |
| Native UI bridge / Mod Manager panel | ✅ | ✅ | Shared API; mobile native View/menu mapping has undergone long real-device verification |
| Cancellable events `.cancel()` | ✅ | ⚠️ | Mobile `MobileHooks` does not yet fully support cancellable wrappers |
| Core Hook coverage | ✅ 67 hooks / 22 classes | ⚠️ Fixed 33 DEX wrapper points | New hooks require repatching the APK / updating the runtime DEX |
| Generic method hooks (`MethodHooks`) | ✅ ASM wrappers generated at startup | ✅ smali wrappers generated during patching via `--hook` / `--hook-file` / index | Both platforms share the `MethodHooks` runtime and `MethodHookBridge` dispatch; the 30 built-in native settlement entries generate wrappers automatically (optional on Android; old patched APKs must be repatched) |
| Native object access / save sidecar / UI input interception / map camera / editor / UFMS reservation | ✅ | ✅ | Shared `sheep-api` source; `MapView` degrades safely when the old 2024 build lacks `MapCamera` |
| APK index and version diff (`index-apk` / `diff-index`) | — | ✅ | Exports class/method/field and Hook capabilities; detects signature drift after game updates |
| Overlay data hot reload `reloadData()` | ✅ | ✅ | Available on mobile; DEX classes do not support hot reload |
| Script hot reload `reloadScripts()` | ✅ | ❌ | Requires Nashorn |
| Rule hot reload `reloadRules()` | ✅ | ✅ | Shared `RuleEngine` |
| Built-in self-test `runSelfTest()` | ✅ | ✅ | Shared `SelfTest`; verified in long real-device testing |
| Built-in `sheep.api` dependency | ✅ | ✅ | Android automatically satisfies `depends.sheep.api` (virtual built-in API); PC uses the actual `sheep-api.jar` |
| PC / Android real-device acceptance | ✅ Verified on real hardware | ✅ Verified on real hardware | Long real-device testing by the author and multiple invited testers found no issues (recorded 2026-12-28) |

> Android modification tools and runtime live in the separate repository `sheep-loader-android`; the PC release package only contains the desktop loader. See `docs/MOBILE.md` in the mobile repository for details.
