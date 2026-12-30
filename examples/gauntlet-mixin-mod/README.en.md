[中文](README.md) | [English](README.en.md)

# Sheep Gauntlet Mixin Probe (PC-only, 0.1.0)

`id: sheep.gauntlet.mixin`, `schemaVersion: 3`, `environment: "pc"`, `mixins: [{config, environment: "pc"}]`. For PC only; Android does not support Mixin/ASM (ART has no runtime class transformation; `environment: "pc"` is ignored on Android and does not trigger Mixin rejection).

- Configuration file `sheep.gauntlet.mixin.mixins.json`: `required:false`, `injectors.defaultRequire:0`, and every `@Inject` explicitly sets `require=0`, so the probe degrades gracefully when signatures change in older/different builds and does not abort startup due to missing optional injection points.
- Coverage points:
  - `AA_Game.create()V` HEAD/RETURN, `render()V` RETURN, `dispose()V` HEAD/TAIL (virtual methods, HEAD/RETURN/TAIL);
  - `Game_Calendar.updateDateNextTurn()V` RETURN, `nextDays(I)V` HEAD (static method and int parameter pass-through);
  - `MenuManager.draw(SpriteBatch)V`, `draw(SpriteBatch;III)V` (overloads), `actionDown(II)Z` (`CallbackInfoReturnable<Boolean>` + `cancellable=true`).
- Callbacks only perform atomic counting and logging (`[GAUNTLET][PASS] mixin.<point> ...`); they **never call `ci.cancel()` or `cir.setReturnValue()`** and do not change any core logic. High-frequency points such as `render`/`draw` log only on the first hit to avoid log spam.
- The entry point `GauntletMixinMod` only initializes the report path and writes logs; in `dispose()V` TAIL it writes per-injection-point hit counts/untriggered WARN entries to `sheep-mod/.sheep/config/sheep.gauntlet.mixin/report.json` and outputs `[GAUNTLET] SUMMARY phase=mixin ...`.
- Tests: `GauntletMixinAnnotationsTest` uses ASM to read Mixin annotations with CLASS retention and verifies target classes, overloads/static/virtual methods, HEAD/RETURN/TAIL, `cancellable=true`, `CallbackInfoReturnable`, `require=0`, and `mod.json`/mixin configuration; it also verifies bounded probe counting and report writing.
- Live-game injection hits must be verified by installing into a PC game directory (this repository's CI contains no game files; `mixin.live_game_injection` is marked N/A). Annotations that change core behavior, such as `@Redirect`/`@Overwrite`/`@ModifyArg`, are not included in this probe.
- Build: `./mvnw -pl examples/gauntlet-mixin-mod -am package -DskipTests`, producing `target/sheep-gauntlet-mixin.jar`. For verification commands and expected logs, see [RUNBOOK.en.md](../gauntlet-mod/RUNBOOK.en.md).
