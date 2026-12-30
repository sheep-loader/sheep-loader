[中文](RUNBOOK.md) | [English](RUNBOOK.en.md)

# Sheep Gauntlet Runbook

## 1. PC Offline Verification (No Game Files Required)

Run from the repository root:

```bash
./mvnw -B clean test
./mvnw -pl examples/gauntlet-mod,examples/gauntlet-mixin-mod,examples/gauntlet-android-mod -am package -DskipTests
java -jar sheep-installer/target/sheep-installer.jar check-mod examples/gauntlet-mod/target/sheep-gauntlet.jar
java -jar sheep-installer/target/sheep-installer.jar check-mod examples/gauntlet-mixin-mod/target/sheep-gauntlet-mixin.jar
java -jar sheep-installer/target/sheep-installer.jar check-mod examples/gauntlet-android-mod/target/sheep-gauntlet-android.jar
```

Notes:

- Running the JUnit tests for `examples/gauntlet-mod` outputs `[GAUNTLET][PASS|WARN|FAIL]` and `[GAUNTLET] SUMMARY`, and writes temporary reports to the JUnit temporary directory; it also loads this mod's `mod.json`/rules/sandboxed scripts/resources under a fake `LoaderContext` to verify the `report.json` structure.
- `GauntletCoreProbeTest` covers `SemVer`/`Resolver`/`Overlay`/JSON patches/`LanguageProperties`/bad JSON/overlong paths/fixed random seeds and stress-mode gating.
- `GauntletScriptRuleTest` covers empty/missing/syntax-error scripts, runtime exception isolation, listener removal, scheduled task cancellation, log/listener/scheduler quotas, sandboxing, rule multiple actions/placeholders/cancellation/missing fields/hot reload. `script.listener_error_disable_contract` was fixed in 0.9.5 and is expected to record `PASS`; `manifest.semver.invalid_range`, `resource.read.leading_slash`, `config.filename_traversal`, and `rules.manifest_loaded` are likewise expected to be `PASS`.
- For known WARN/low-risk behavior, see [README.en.md](README.en.md) and [COVERAGE.en.md](COVERAGE.en.md); all probes that exposed defects in 0.9.3 and were fixed in 0.9.5 are expected to be PASS.

## 2. Building and Installing into the PC Game

```bash
# Build artifacts
./mvnw -pl examples/gauntlet-mod,examples/gauntlet-mixin-mod -am package -DskipTests

# Example game directory (replace with the actual path)
GAME="/path/to/Age of History 3"
cp examples/gauntlet-mod/target/sheep-gauntlet.jar "$GAME/sheep-mod/"
# Optional: PC-only Mixin probe (confirm the current game build is under aoh3-win32-*)
cp examples/gauntlet-mixin-mod/target/sheep-gauntlet-mixin.jar "$GAME/sheep-mod/"

# Launch
"$GAME/sheep-mod/.sheep/bin/sheep-play.sh"   # Use sheep-play.bat on Windows
```

Verify:

1. `sheep-mod/.sheep/logs/latest.log` shows `[mod:sheep.gauntlet] [GAUNTLET] SUMMARY ...`; if the Mixin probe is loaded:
   - `[GAUNTLET][PASS] mixin.manifest.loaded ...`, `mixin-mod.onLoad ...`, `lifecycle.create.head/return`, `render.return`, `dispose.head/tail`, etc.;
   - on exit, `[GAUNTLET] SUMMARY phase=mixin ...` appears and `sheep-mod/.sheep/config/sheep.gauntlet.mixin/report.json` is generated.
   Note that `calendar.*`/`menu.*` injection points only become PASS after actually being triggered in this session (ending a turn/menu drawing/clicks); otherwise they appear as `WARN` in the exit summary (`require=0` optional degradation, not a crash).
2. Report: `sheep-mod/.sheep/config/sheep.gauntlet/report.json`; `summary` contains `pass/warn/fail/na`, and each case contains expected, actual, exception summary, and stack summary. Deferred UI/`reloadData` cases are appended after the first frame and rewrite the same file.
3. If `lifecycle.*` does not appear in the logs, first check `latest.log` for `Mod problem [sheep.gauntlet.mixin]`, `Mixin subsystem`/`Mixin transformation failed` (this module defaults to `required:false`/`require=0` to degrade where possible, but if the real game changes signatures, the logs are authoritative).

## 3. Enabling Stress Mode

Option A: edit `sheep-mod/.sheep/config/sheep.gauntlet/config.json`:

```json
{
  "stress": true,
  "stressLoops": 200,
  "stressConcurrency": 2,
  "stressTimeoutMs": 500,
  "seed": 20261230
}
```

Option B: set environment variables before launch:

```bash
SHEEP_GAUNTLET_STRESS=1 SHEEP_GAUNTLET_LOOPS=100 SHEEP_GAUNTLET_CONCURRENCY=2 \
  SHEEP_GAUNTLET_TIMEOUT_MS=500 SHEEP_GAUNTLET_SEED=20261230 \
  "$GAME/sheep-mod/.sheep/bin/sheep-play.sh"
```

Stress mode only adds bounded event bursts, concurrent event delivery (1–4 threads), configuration round-trips, overlay rebuilding, UI overlay churn, and fixed-seed JSON fuzzing; all loops are capped at 2000, concurrency at 4, and timeouts at 2000 ms, output is one line per case and truncated, and it never touches saves/network/game files.

To disable or run only selected case groups:

```bash
SHEEP_GAUNTLET_DISABLE="config.*,ui.*" "$GAME/sheep-mod/.sheep/bin/sheep-play.sh"
SHEEP_GAUNTLET_ONLY="overlay.*" "$GAME/sheep-mod/.sheep/bin/sheep-play.sh"
```

## 4. Android Build and Real-Device Verification

### 4.1 pack-mod Conversion

On a PC (requires `sheep-mobile-patcher.jar` built from `sheep-loader-android`, for example `sheep-mobile-patcher/target/sheep-mobile-patcher.jar` in its source repository):

```bash
./mvnw -pl examples/gauntlet-android-mod -am package -DskipTests

SHEEP_MOBILE_PATCHER=/path/to/sheep-mobile-patcher.jar \
  examples/gauntlet-android-mod/pack-mod.sh

# Output: examples/gauntlet-android-mod/target/sheep-gauntlet-android-dex.jar
# Should contain: mod.json, classes.dex, rules/android_gauntlet.json,
#                 scripts/unsupported_probe.js, probe.txt,
#                 game/sheep_gauntlet_android/overlay.txt
```

Equivalent direct command:

```bash
java -Djava.awt.headless=true -Xmx1g -jar /path/to/sheep-mobile-patcher.jar \
  pack-mod examples/gauntlet-android-mod/target/sheep-gauntlet-android.jar \
  -o examples/gauntlet-android-mod/target/sheep-gauntlet-android-dex.jar
```

Note: a plain JVM JAR has only `.class` files and no `classes.dex`; the Android resolver reports the `use sheep mobile pack-mod` error and skips the code mod. This is expected platform behavior, not a crash. The main mod `sheep-gauntlet.jar` also needs `pack-mod` first to run its Java API probe on Android (the rules/data/patch/language portions are pure data and can be used directly).

### 4.2 Installing on the Phone

1. Use `sheep-mobile-patcher.jar` to patch the APK according to `sheep-loader-android/docs/MOBILE.md` (only use a game APK you legally own; do not commit APKs to this repository).
2. Copy the following files to `/storage/emulated/0/sheep-mod/`:
   - the DEX package of the main mod (obtained by running `pack-mod` on `sheep-gauntlet.jar`)
   - `examples/gauntlet-android-mod/target/sheep-gauntlet-android-dex.jar`
3. Launch the game and grant "All files access"; check `.sheep/logs/latest.log` or `adb logcat -s SheepMobile`.

### 4.3 Expected Android Results

- The `sheep.gauntlet.android` code mod loads, and logs show `[GAUNTLET][PASS] android.platform.detected ...`, `android.rules`, `android.events_actions_ui`, `android.reload_data`, with summary `[GAUNTLET] SUMMARY phase=android ...`; the report is at `.sheep/config/sheep.gauntlet.android/report.json`.
- `android.scripts.skipped_gracefully`: logs show `Script mods skipped: no JavaScript (Nashorn) engine in this JRE` (or `unable to create sandboxed JavaScript engine`), the script is not executed, and the mod continues running without crashing.
- `android.resource.leading_slash` is expected to be `PASS` (0.9.5 rejects leading `/`).
- Optional negative test for Mixin rejection: copy the `examples/gauntlet-android-mod/negative-fixtures/mixin-rejected/` folder to `/storage/emulated/0/sheep-mod/` and restart; expected log: `Mod problem [sheep.gauntlet.android.mixin.rejected]: Mixin configs are not supported on Android (ART); remove "mixins" from mod.json`, that mod is disabled, and other mods and the game start normally without crashing. Delete this negative test fixture after verification.

## 5. Troubleshooting

- No `[GAUNTLET]` visible: confirm that `sheep.gauntlet` is not disabled by `disabled` in `sheep-mod/config.json` or by `SHEEP_DISABLE_MODS`, and that `sheep.api` is loaded; check `latest.log` for `Mod problem [sheep.gauntlet]`. The default mod dependency is `"sheep.api": ">=0.9.0, <2.0.0"`.
- Do not verify in safe mode (`SHEEP_SAFE_MODE=1` disables all mods, as designed for safety).
- Report cannot be written: if `report.json` cannot be created, the log contains `[GAUNTLET][WARN] harness.report_write ...`; the rest of the tests continue without blocking startup.
- If stress mode causes lag: lower `SHEEP_GAUNTLET_LOOPS` (minimum 1) or set `SHEEP_GAUNTLET_DISABLE=stress.*` and restart.
