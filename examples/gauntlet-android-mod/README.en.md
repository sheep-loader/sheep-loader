[中文](README.md) | [English](README.en.md)

# Sheep Gauntlet Android DEX Probe (0.1.0)

`id: sheep.gauntlet.android`, `schemaVersion: 3`, `environment: "android"`; loaded on Android only. Code mods on mobile must be DEX packages (`mod.json` + `classes.dex`), so this module first builds a JVM JAR and then converts it with `sheep-mobile-patcher.jar pack-mod` from `sheep-loader-android`.

## Coverage

- Verifies the Android adapter `aoh3-android-*`, `LoaderContext.readResource`, and per-mod configuration directory isolation/saving/reading/cleanup;
- Shared `RuleEngine` rule loading (`rules/android_gauntlet.json` declared in `custom.sheep.rules` logs `[GAUNTLET][PASS]` on `loaderReady`/`gameReady`);
- Deliberately declares `scripts/unsupported_probe.js` in `custom.sheep.scripts` to verify that on Android without Nashorn the script is skipped/an error is logged while the mod still loads without crashing (`android.scripts.skipped_gracefully`);
- Event priority/cancellable event objects, invalid Actions returning failure, UI overlay/screen registries, and `ctx.reloadData()`;
- A hidden non-modal UI probe verifies the default CJK font and Chinese/empty Label in `createActor` on the first frame, appends `android.ui.widgets`, and rewrites the report;
- `android.resource.leading_slash` verifies that leading `/` resource paths are rejected (fixed in 0.9.5, expected PASS);
- `negative-fixtures/mixin-rejected/`: a negative test fixture with active `mixins` (`environment: "android"`) on Android; manually copy it to the phone's mod directory to verify the resolver rejection log (`Mixin configs are not supported on Android (ART); remove "mixins" from mod.json`); it is not loaded by default with the main module.

## Build / pack-mod

```bash
# Run from the repository root
./mvnw -pl examples/gauntlet-android-mod -am package -DskipTests

SHEEP_MOBILE_PATCHER=/path/to/sheep-mobile-patcher.jar \
  examples/gauntlet-android-mod/pack-mod.sh
```

`pack-mod.sh` runs `java -Djava.awt.headless=true -Xmx1g -jar "$SHEEP_MOBILE_PATCHER" pack-mod target/sheep-gauntlet-android.jar -o target/sheep-gauntlet-android-dex.jar` and checks that the output contains `classes.dex`, `mod.json`, rules, and script resources. Place the DEX package in `/storage/emulated/0/sheep-mod/` (for detailed phone installation/permissions/log locations, see [RUNBOOK.en.md](../gauntlet-mod/RUNBOOK.en.md) and `sheep-loader-android/docs/MOBILE.md`).

Manually test the script (not supported on Android): after `scripts/unsupported_probe.js` is compiled into the DEX package, it will not execute; logs should show a skip/no-Nashorn error message, and `android.scripts.skipped_gracefully` reports `PASS supported=no`.

Report path: `.sheep/config/sheep.gauntlet.android/report.json` (relative to the public mod directory).
