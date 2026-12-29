# Sheep Gauntlet 雷区测试 Mod（sheep.gauntlet 0.1.0）

> **仅用于暴露 sheep-loader 0.9.3 的边界缺陷，不是给玩家使用的 Mod。**
> 默认安全：不修改游戏原文件/存档、不访问网络、不读私钥、不引入运行时外部依赖、不注册 MODAL/焦点/全局按键；所有异常由测试 Mod 捕获。高风险压力用例必须显式开启。

## 组成

| 目录 | Mod ID | 平台 | 说明 |
|---|---|---|---|
| `examples/gauntlet-mod` | `sheep.gauntlet` | PC + Android（Android 需 `pack-mod` 转为 DEX jar） | 共享数据/补丁/语言/规则/脚本探针 + 安全运行时 API 探针 + `report.json` |
| `examples/gauntlet-mixin-mod` | `sheep.gauntlet.mixin` | **仅 PC**（`game: ["aoh3-win32-*"]`） | 可选 Mixin 探针（`require=0` / `required:false`，只计数+日志，不改返回值/不取消动作） |
| `examples/gauntlet-android-mod` | `sheep.gauntlet.android` | **仅 Android**（`game: ["aoh3-android-*"]`、需 `pack-mod`） | Android DEX 探针：共享 API/规则/UI 注册表 + 验证 `scripts` 在 Android 被跳过；`negative-fixtures/mixin-rejected` 为 Mixin 拒绝负向 fixture |

覆盖矩阵与“是否支持/依据”见 [COVERAGE.md](COVERAGE.md)。构建与实机步骤见 [RUNBOOK.md](RUNBOOK.md)。

## 快速构建（仓库根目录）

```bash
./mvnw -pl examples/gauntlet-mod,examples/gauntlet-mixin-mod,examples/gauntlet-android-mod -am test
./mvnw -pl examples/gauntlet-mod,examples/gauntlet-mixin-mod,examples/gauntlet-android-mod -am package -DskipTests
```

产物：

- `examples/gauntlet-mod/target/sheep-gauntlet.jar`
- `examples/gauntlet-mixin-mod/target/sheep-gauntlet-mixin.jar`（可选，PC 专属）
- `examples/gauntlet-android-mod/target/sheep-gauntlet-android.jar`（JVM 中间产物）
- Android DEX jar 必须用 `sheep-loader-android` 的 `pack-mod` 生成：

```bash
SHEEP_MOBILE_PATCHER=/path/to/sheep-mobile-patcher.jar \
  examples/gauntlet-android-mod/pack-mod.sh
# 等价命令：
java -Djava.awt.headless=true -Xmx1g -jar /path/to/sheep-mobile-patcher.jar \
  pack-mod examples/gauntlet-android-mod/target/sheep-gauntlet-android.jar \
  -o examples/gauntlet-android-mod/target/sheep-gauntlet-android-dex.jar
```

## 放入 sheep-mod

1. PC 默认安全加载：把 `examples/gauntlet-mod/target/sheep-gauntlet.jar` 复制到 `<游戏目录>/sheep-mod/`。启动后日志出现 `[GAUNTLET] SUMMARY ...`。
2. PC Mixin 探针（可选）：把 `examples/gauntlet-mixin-mod/target/sheep-gauntlet-mixin.jar` 复制到 `sheep-mod/`；它只在 `aoh3-win32-*` 下加载，报告写入 `sheep-mod/.sheep/config/sheep.gauntlet.mixin/report.json`。
3. Android：使用 `pack-mod` 生成的 DEX jar（含 `classes.dex` + `mod.json`）复制到 `/storage/emulated/0/sheep-mod/`；不要把普通 JVM jar 直接放到手机（Android 解析器会提示 `pack-mod` 并跳过该代码 Mod）。主 Mod 的共享数据/规则部分与 Android 专用模块可分别放入。

## 报告与日志

- 每个用例日志前缀：`[GAUNTLET][PASS]` / `[GAUNTLET][WARN]` / `[GAUNTLET][FAIL]`（运行时加载器会在前面加 `[mod:sheep.gauntlet] `）。
- 末尾摘要：`[GAUNTLET] SUMMARY phase=... pass=N warn=N fail=N total=N na=N disabled=N filtered=N skippedStress=N stress=false|true seed=... platform=... adapter=... report=...`
- 报告文件：`sheep-mod/.sheep/config/sheep.gauntlet/report.json`（Android 在公共 mod 目录下同名相对路径）。
- 字段：`tool`、`mod`、`version`、`generatedAt`、`stress`、`seed`、`settings`、`summary`、`skippedStress`、`cases[]`；每条 case 含 `id/area/name/status/supported/expected/actual/detail/exception/stack/stressOnly/durationMs`。延迟 UI/`reloadData` 用例会在首帧/后续帧追加并重写同一文件，日志再输出一次 `phase=deferred` 摘要。

## 配置与压力模式

配置文件：`sheep-mod/.sheep/config/sheep.gauntlet/config.json`（首次启动自动写入默认值；不会覆盖已存在/损坏的文件）。

```json
{
  "enabled": true,
  "stress": false,
  "stressLoops": 200,
  "stressConcurrency": 2,
  "stressTimeoutMs": 500,
  "seed": 20261230,
  "disabled": [],
  "only": []
}
```

- 默认仅执行安全边界用例（`stress=false`）；压力用例只出现在 `skippedStress` 列表。
- 开启压力模式（任一）：配置 `"stress": true`；环境变量 `SHEEP_GAUNTLET_STRESS=1`；系统属性 `-Dsheep.gauntlet.stress=true`。
- 边界：`stressLoops` 1–2000、`stressConcurrency` 1–4、`stressTimeoutMs` 50–2000（硬上限）；随机用例固定 `seed`（默认 `20261230`）；输出字段/堆栈截断；所有压力循环/线程/文件操作有界并在结束后清理。
- 单独关闭/只跑部分用例：`disabled: ["config.*","ui.*"]` 或 `SHEEP_GAUNTLET_DISABLE=config.*,ui.*`；`only: ["overlay.*"]` 或 `SHEEP_GAUNTLET_ONLY=overlay.*`；也支持系统属性 `-Dsheep.gauntlet.disable=...`、`-Dsheep.gauntlet.only=...`。禁用用例会以 `[GAUNTLET][WARN] ... actual="disabled by filter"` 记录。
- 环境变量数值覆盖：`SHEEP_GAUNTLET_LOOPS`、`SHEEP_GAUNTLET_CONCURRENCY`、`SHEEP_GAUNTLET_TIMEOUT_MS`、`SHEEP_GAUNTLET_SEED`（会再按硬上限裁剪）。

## 预期会“故意失败”的用例（不是测试脚本错误）

| 用例 ID | 原因 / 最小复现 | 影响 |
|---|---|---|
| `manifest.semver.invalid_range` | `mod.json` 写非法范围如 `"loaderApi": ">=abc"` 或依赖 `">=abc"`；`SemVer.satisfies` 对非法 requirement 抛 `IllegalArgumentException`，`ModResolver.resolve` 未捕获导致解析阶段异常，而不是禁用该 Mod 并记录 error。 | 一个坏 manifest 可能让整个启动解析失败（与本 Mod 无关的 Mod 也会受影响）。 |
| `resource.read.leading_slash` | `LoaderContextImpl.readResource` 与 `ResourceManager.normalizeResourcePath` 在检查前把前导 `/` 剥掉；`ctx.readResource("/game/...")` 返回字节，而 `API.md` §4 称拒绝绝对路径。 | 文档/实现不一致，可能掩盖调用方误传绝对路径的问题。 |
| `config.filename_traversal` | `SheepApi.config(modId, "../x.json")` / 绝对 `fileName` 经 `configDir.resolve(fileName)` 逃逸到本 Mod 配置目录之外（测试只检查路径，不写入）。 | 破坏按 Mod 配置隔离；恶意/误写文件名可覆盖其他配置路径（受进程权限约束）。 |
| `script.listener_error_disable_contract`（JUnit 报告） | `SCRIPTING.md` / `API.md` 称脚本监听器抛异常会禁用该脚本；实际 `ScriptFacade` 捕获异常仅增加 `errorCount`，脚本保持 `active=1`。 | 文档/实现不一致；脚本可能持续产生运行时错误（但不会崩溃游戏）。 |
| `rules.manifest_loaded` / `script.loaded_or_skipped`（PC 真实启动） | `SheepRuntime.initMods()` 在调用 `sheep.api` 的 `onLoad` 时 `activeMods` 仅有 `sheep.api`；`RuleEngine.loadAll`/`ScriptRuntime.loadAll` 遍历 `loadedMods()` 看不到后续 Mod，因此 PC 启动时其他 Mod 的 rules/scripts 不会被加载（`reloadRules()`/`reloadScripts()` 后才加载）。JUnit 模拟测试见 `GauntletRuntimeHeadlessTest`。 | 文档/验收描述与 PC 实际启动不符；主 Mod 的规则/脚本探针在真实 PC 上会 FAIL/WARN，但 Mod 仍安全运行。 |
| `android.resource.leading_slash`（Android 模块） | `MobileLoaderContext.readResource` 与桌面端相同，前导 `/` 被剥离后读取。 | 与桌面端同类 bug。 |

`WARN`/`N/A`（已知限制/未文档化行为，不算崩溃）：重复 JSON 键静默后值覆盖；GBK 非 UTF-8（文档要求 UTF-8）；未知 patch op 延迟到 resolve 才报错；`readResource` 反斜杠被规范化；`ModConfig.load` 对损坏 JSON 静默回退默认值且无诊断；规则格式无 `priority` 字段；规则 `when`/`do` 类型错误被静默当作空；Android 无 Nashorn 时 scripts 跳过；未激活的自定义 `UiScreen` restore 不调用 `dispose()`；Mixin 探针中未在本次会话触发但因 `require=0` 的注入点标 `WARN`。

## PC / Android 平台差异（依据 `docs/PLATFORMS.md`）

| 能力 | PC | Android | Gauntlet 处理 |
|---|---|---|---|
| 数据/补丁/语言/规则 | ✅ | ✅ | 主 Mod 共享资源与规则；Android 模块额外验证规则与 `reloadData` |
| Java API 代码 Mod | ✅ | ✅（需 `pack-mod`） | 主 Mod 与 Android 模块均只使用公开 API；Android 必须转 DEX |
| `scripts` / `scriptSandbox` | ✅ JRE 8 Nashorn | ❌ 记录并跳过 | 主 Mod 声明沙箱脚本；Android 模块声明 `unsupported_probe.js` 验证跳过不崩溃 |
| Mixin / ASM | ✅ | ❌（ART 不支持运行时转换，带 `mixins` 的 Mod 被拒绝） | 单独 `gauntlet-mixin-mod` 仅声明 `aoh3-win32-*`；`negative-fixtures/mixin-rejected` 供真机验证拒绝日志 |
| 可取消事件 `.cancel()` | ✅ | ⚠️ 仅部分接入 | 主 Mod 验证事件总线/可取消桥接；Android 模块只验证事件对象 cancel，不断言完整 Hook 取消 |
| `reloadData` | ✅ | ✅ | 主 Mod 延迟帧验证；Android 模块 onLoad 验证 |
| `reloadScripts`/`reloadRules` | ✅/✅ | ❌/✅ | 桌面 JUnit 覆盖脚本/规则热重载；Android 不测试脚本热重载 |

## 已知限制 / N/A

- 本仓库不包含游戏文件，Mixin 的真实游戏字节码应用/注入命中需按 [RUNBOOK.md](RUNBOOK.md) 在游戏目录验证；自动化只校验公开 API、注解/描述符、`require=0`、`required:false`、`defaultRequire:0` 与禁用危险行为（不 cancel/不 setReturnValue）。
- `@Redirect` / `@Overwrite` / `@ModifyArg` 等 Sponge Mixin 注解虽在文档支持范围，但会改核心逻辑，本测试 Mod 不纳入自动化注入，标 N/A。
- Android 端 Mixin/ASM 的拒绝行为由 `sheep-loader-android` 的 `ModResolver.validateAndroidCodeMod` 实现（提示 `Mixin configs are not supported on Android (ART); remove "mixins" from mod.json`）；本 Mod 提供负向 fixture 与预期日志，未在本仓库 CI 中启动 Android 运行时。
- 不测试需要真实游戏状态的玩法结果（例如真实宣战/建造后世界变化）；只验证非法输入返回 failure、事件/取消/监听器/查询的安全边界。
- 不访问网络、不读取存档/私钥，不修改游戏原始文件；测试临时数据全部位于 Mod 自己配置目录下并在结束时清理。
