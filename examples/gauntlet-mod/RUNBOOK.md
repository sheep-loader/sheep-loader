[中文](RUNBOOK.md) | [English](RUNBOOK.en.md)

# Sheep Gauntlet 运行手册

## 1. PC 离线验证（不需要游戏文件）

在仓库根目录执行：

```bash
./mvnw -B clean test
./mvnw -pl examples/gauntlet-mod,examples/gauntlet-mixin-mod,examples/gauntlet-android-mod -am package -DskipTests
java -jar sheep-installer/target/sheep-installer.jar check-mod examples/gauntlet-mod/target/sheep-gauntlet.jar
java -jar sheep-installer/target/sheep-installer.jar check-mod examples/gauntlet-mixin-mod/target/sheep-gauntlet-mixin.jar
java -jar sheep-installer/target/sheep-installer.jar check-mod examples/gauntlet-android-mod/target/sheep-gauntlet-android.jar
```

说明：

- 运行 `examples/gauntlet-mod` 的 JUnit 会输出 `[GAUNTLET][PASS|WARN|FAIL]` 与 `[GAUNTLET] SUMMARY`，并把临时报告写到 JUnit 临时目录；它同时在模拟 `LoaderContext` 下加载本模组的 `mod.json`/规则/沙箱脚本/资源，验证 `report.json` 结构。
- `GauntletCoreProbeTest` 覆盖 `SemVer`/`Resolver`/`Overlay`/JSON 补丁/`LanguageProperties`/坏 JSON/超长路径/固定随机种子与压力模式门控。
- `GauntletScriptRuleTest` 覆盖空/缺失/语法错误脚本、运行时异常隔离、监听器移除、定时任务取消、日志/监听/调度配额、沙箱、规则多动作/占位符/取消/缺字段/热重载。`script.listener_error_disable_contract` 在 0.9.5 已修复，预期记录为 `PASS`；`manifest.semver.invalid_range`、`resource.read.leading_slash`、`config.filename_traversal`、`rules.manifest_loaded` 同样预期 `PASS`。
- 已知 WARN/低风险行为见 [README.md](README.md) 与 [COVERAGE.md](COVERAGE.md)；0.9.3 暴露并已在 0.9.5 修复的探针均预期 PASS。

## 2. 构建与安装到 PC 游戏

```bash
# 构建产物
./mvnw -pl examples/gauntlet-mod,examples/gauntlet-mixin-mod -am package -DskipTests

# 游戏目录示例（请替换为实际路径）
GAME="/path/to/Age of History 3"
cp examples/gauntlet-mod/target/sheep-gauntlet.jar "$GAME/sheep-mod/"
# 可选：PC 专属 Mixin 探针（确认当前游戏构建在 aoh3-win32-* 下）
cp examples/gauntlet-mixin-mod/target/sheep-gauntlet-mixin.jar "$GAME/sheep-mod/"

# 启动
"$GAME/sheep-mod/.sheep/bin/sheep-play.sh"   # Windows 使用 sheep-play.bat
```

确认：

1. `sheep-mod/.sheep/logs/latest.log` 出现 `[mod:sheep.gauntlet] [GAUNTLET] SUMMARY ...`；若加载 Mixin 探针：
   - `[GAUNTLET][PASS] mixin.manifest.loaded ...`、`mixin-mod.onLoad ...`、`lifecycle.create.head/return`、`render.return`、`dispose.head/tail` 等；
   - 退出时出现 `[GAUNTLET] SUMMARY phase=mixin ...` 并生成 `sheep-mod/.sheep/config/sheep.gauntlet.mixin/report.json`。
   注意 `calendar.*`/`menu.*` 注入点只有在本次会话真正触发（过回合/菜单绘制/点击）后才有 PASS，否则在退出摘要中为 `WARN`（`require=0` 可选降级，不代表崩溃）。
2. 报告：`sheep-mod/.sheep/config/sheep.gauntlet/report.json`；`summary` 含 `pass/warn/fail/na`，每个用例含预期、实际、异常摘要与堆栈摘要。延迟 UI/`reloadData` 用例在首帧后追加并重写同一文件。
3. 若 `lifecycle.*` 在日志中没有出现，先检查 `latest.log` 中是否出现 `Mod problem [sheep.gauntlet.mixin]`、`Mixin subsystem`/`Mixin transformation failed`（该模块默认 `required:false`/`require=0` 以尽量降级，但真实游戏若改签名仍以日志为准）。

## 3. 开启压力模式

方式 A：编辑 `sheep-mod/.sheep/config/sheep.gauntlet/config.json`：

```json
{
  "stress": true,
  "stressLoops": 200,
  "stressConcurrency": 2,
  "stressTimeoutMs": 500,
  "seed": 20261230
}
```

方式 B：启动前设置环境变量：

```bash
SHEEP_GAUNTLET_STRESS=1 SHEEP_GAUNTLET_LOOPS=100 SHEEP_GAUNTLET_CONCURRENCY=2 \
  SHEEP_GAUNTLET_TIMEOUT_MS=500 SHEEP_GAUNTLET_SEED=20261230 \
  "$GAME/sheep-mod/.sheep/bin/sheep-play.sh"
```

压力模式只增加有界事件突发、并发事件投递（1–4 线程）、配置往返、overlay 重建、UI overlay 反复创建销毁、固定种子 JSON 模糊测试；所有循环上限 2000、并发上限 4、超时上限 2000 毫秒，输出每用例一行并截断，不触碰存档/网络/游戏文件。

单独关闭/只跑某类用例：

```bash
SHEEP_GAUNTLET_DISABLE="config.*,ui.*" "$GAME/sheep-mod/.sheep/bin/sheep-play.sh"
SHEEP_GAUNTLET_ONLY="overlay.*" "$GAME/sheep-mod/.sheep/bin/sheep-play.sh"
```

## 4. Android 构建与真机验证

### 4.1 pack-mod 转换

在 PC 上（需要 `sheep-loader-android` 构建出的 `sheep-mobile-patcher.jar`，例如其源码仓库 `sheep-mobile-patcher/target/sheep-mobile-patcher.jar`）：

```bash
./mvnw -pl examples/gauntlet-android-mod -am package -DskipTests

SHEEP_MOBILE_PATCHER=/path/to/sheep-mobile-patcher.jar \
  examples/gauntlet-android-mod/pack-mod.sh

# 输出：examples/gauntlet-android-mod/target/sheep-gauntlet-android-dex.jar
# 应包含：mod.json、classes.dex、rules/android_gauntlet.json、
#         scripts/unsupported_probe.js、probe.txt、
#         game/sheep_gauntlet_android/overlay.txt
```

等价直接命令：

```bash
java -Djava.awt.headless=true -Xmx1g -jar /path/to/sheep-mobile-patcher.jar \
  pack-mod examples/gauntlet-android-mod/target/sheep-gauntlet-android.jar \
  -o examples/gauntlet-android-mod/target/sheep-gauntlet-android-dex.jar
```

注意：普通 JVM 包只有 `.class` 没有 `classes.dex`，Android 解析器会给出 `use sheep mobile pack-mod` 错误提示并跳过代码模组；这是平台预期行为，不是崩溃。主模组 `sheep-gauntlet.jar` 也需先 `pack-mod` 才能在 Android 运行其 Java API 探针（规则/数据/补丁/语言部分纯数据可直接用）。

### 4.2 放入手机

1. 用 `sheep-mobile-patcher.jar` 按 `sheep-loader-android/docs/MOBILE.md` 打补丁 APK（仅使用你合法拥有的游戏 APK；不要提交 APK 到本仓库）。
2. 把以下文件放入 `/storage/emulated/0/sheep-mod/`：
   - 主模组的 DEX 包（对 `sheep-gauntlet.jar` 运行 `pack-mod` 得到）
   - `examples/gauntlet-android-mod/target/sheep-gauntlet-android-dex.jar`
3. 启动游戏并授权“所有文件访问”；查看 `.sheep/logs/latest.log` 或 `adb logcat -s SheepMobile`。

### 4.3 Android 预期结果

- `sheep.gauntlet.android` 代码模组加载，日志出现 `[GAUNTLET][PASS] android.platform.detected ...`、`android.rules`、`android.events_actions_ui`、`android.reload_data`，摘要 `[GAUNTLET] SUMMARY phase=android ...`；报告在 `.sheep/config/sheep.gauntlet.android/report.json`。
- `android.scripts.skipped_gracefully`：日志可见 `Script mods skipped: no JavaScript (Nashorn) engine in this JRE`（或 `unable to create sandboxed JavaScript engine`），脚本未执行，模组继续运行，不崩溃。
- `android.resource.leading_slash` 预期为 `PASS`（0.9.5 已拒绝前导 `/`）。
- 可选负向验证 Mixin 拒绝：把 `examples/gauntlet-android-mod/negative-fixtures/mixin-rejected/` 文件夹复制到 `/storage/emulated/0/sheep-mod/` 后重启；预期日志出现 `Mod problem [sheep.gauntlet.android.mixin.rejected]: Mixin configs are not supported on Android (ART); remove "mixins" from mod.json`，该模组被禁用，其余模组与游戏正常启动、不崩溃。验证后请删除该负向测试样本。

## 5. 故障排查

- 看不到 `[GAUNTLET]`：确认 `sheep.gauntlet` 未被 `sheep-mod/config.json` 的 `disabled` 或 `SHEEP_DISABLE_MODS` 禁用，且 `sheep.api` 已加载；检查 `latest.log` 是否有 `Mod problem [sheep.gauntlet]`。默认模组依赖 `"sheep.api": ">=0.9.0, <2.0.0"`。
- 不要用安全模式验证（`SHEEP_SAFE_MODE=1` 会禁用所有模组，符合安全设计）。
- 报告无法写入：`report.json` 无法创建时日志有 `[GAUNTLET][WARN] harness.report_write ...`；测试其余部分继续，不阻塞启动。
- 若压力模式卡顿：把 `SHEEP_GAUNTLET_LOOPS` 调低（最低 1）或设置 `SHEEP_GAUNTLET_DISABLE=stress.*` 后重启。
