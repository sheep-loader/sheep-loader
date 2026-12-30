[中文](README.md) | [English](README.en.md)

# Sheep Gauntlet Mixin 探针（PC 专属，0.1.0）

`id: sheep.gauntlet.mixin`，`schemaVersion: 3`、`environment: "pc"`、`mixins: [{config, environment: "pc"}]`。仅 PC 使用，Android 不支持 Mixin/ASM（ART 无运行时类转换；`environment: "pc"` 在 Android 被忽略且不触发 Mixin 拒绝）。

- 配置文件 `sheep.gauntlet.mixin.mixins.json`：`required:false`、`injectors.defaultRequire:0`，每个 `@Inject` 显式 `require=0`，当旧版本/不同构建的签名变化时尽量降级，不因缺失可选注入点而中止启动。
- 覆盖点：
  - `AA_Game.create()V` HEAD/RETURN、`render()V` RETURN、`dispose()V` HEAD/TAIL（虚拟方法、HEAD/RETURN/TAIL）；
  - `Game_Calendar.updateDateNextTurn()V` RETURN、`nextDays(I)V` HEAD（静态方法与 int 参数透传）；
  - `MenuManager.draw(SpriteBatch)V`、`draw(SpriteBatch;III)V`（重载）、`actionDown(II)Z`（`CallbackInfoReturnable<Boolean>` + `cancellable=true`）。
- 回调只做原子计数和日志（`[GAUNTLET][PASS] mixin.<point> ...`），**不会调用 `ci.cancel()` 或 `cir.setReturnValue()`**，不改变任何核心逻辑；`render`/`draw` 等高频点只在首次命中写日志，避免刷屏。
- 入口 `GauntletMixinMod` 仅初始化报告路径并写日志；`dispose()V` TAIL 时把各注入点命中计数/未触发 WARN 写入 `sheep-mod/.sheep/config/sheep.gauntlet.mixin/report.json` 并输出 `[GAUNTLET] SUMMARY phase=mixin ...`。
- 测试：`GauntletMixinAnnotationsTest` 用 ASM 读取 CLASS 保留策略的 Mixin 注解，校验目标类、重载/静态/虚拟、HEAD/RETURN/TAIL、`cancellable=true`、`CallbackInfoReturnable`、`require=0` 与 `mod.json`/mixin 配置；并验证探针有界计数与报告写入。
- 真实游戏注入命中需安装到 PC 游戏目录验证（本仓库持续集成不含游戏文件；`mixin.live_game_injection` 标 N/A）。`@Redirect`/`@Overwrite`/`@ModifyArg` 等会改核心行为的注解未纳入本探针。
- 构建：`./mvnw -pl examples/gauntlet-mixin-mod -am package -DskipTests`，产物 `target/sheep-gauntlet-mixin.jar`。验证命令与预期日志见 [RUNBOOK.md](../gauntlet-mod/RUNBOOK.md)。
