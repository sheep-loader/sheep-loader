# Sheep Loader 1.0 验收清单（手动）

自动测试只能证明静态/离线逻辑正确；本清单用于 1.0 发布前的实机验收。**不要自动启动游戏**，由测试者手动执行并记录结果。

## 0. 自动检查（每次发布必跑）

```bash
cd sheep-loader
mvn test
bash scripts/package.sh
python3 scripts/verify-release.py dist/sheep-loader-<version>
```

通过标准：
- Maven 全部测试通过（含 `GameContractTest` 对三个构建的反射契约检查、`HookTransformerTest` / `AdapterGeneratorTest` 22 类 / 67 Hook、`ModManagerDataTest`、`ScriptRuntimeTest`、`NativeMenuButtonRegistryTest`、`RuleEngineTest`、`SelfTestTest`）。
- `verify-release.py` 输出 `Release verification OK`，且包内**无** `examples/`、无游戏 class/资源。
- 结果包 zip + `.sha256`、源码 zip + `.sha256` 生成。

## 1. 环境矩阵

| 环境 | 版本 | 必测 |
|---|---|---|
| Steam 正版 `game.jar` | 2026-12-19 构建（sha256 `d27fbd…c496d`） | 是 |
| 旧版 `aoh3.exe` | 2024-10-25（sha256 `7621b2…fecc`） | 是 |
| 旧版 `aoh3.exe` | 2024-10-21（sha256 `df18d0…6153`） | 建议 |
| Windows 10/11 实机 | — | 是 |
| Linux + Wine（可选） | — | 建议 |
| Android 真机（手机端发布时） | ARM64 Android 8+ | 是（手机端） |

## 2. 安装/升级检查

- [ ] 解压发布包，确认没有 `examples/` 目录；`sheep-mod/` 初始只安装 `sheep-api.jar`（以及 `.sheep/`）。
- [ ] Windows 运行 `install.bat`，或 Linux 运行 `./install.sh <game-dir>`；安装器输出 `Original game files were not modified.`。
- [ ] `java -jar sheep-installer.jar doctor --game-dir <game>` 返回 `Result: OK`；`status` 显示 `Game matches: yes`、`Mods: 1`。
- [ ] 原版游戏文件校验：安装前后 `game.jar` / `aoh3.exe` 的 sha256 不变，游戏目录未新增除 `sheep-mod/` 外的文件。
- [ ] 升级安装覆盖旧版后，旧 `config.json` 与用户 mod 保留；`sheep-mod/` 中没有被自动加入的示例测试 mod。
- [ ] 卸载：`uninstall.bat/.sh`（不带 `--purge`）只删除 `.sheep`，保留 mod 和配置；`--purge` 删除整个 `sheep-mod/`。

## 2.5 0.8.5 新增能力预检（静态/主机侧）

- [ ] 三个构建的 `HookTransformerTest` / `AdapterGeneratorTest` 通过：22 个目标类 / 67 条 Hook。
- [ ] `preflight` 对无效 JSON 补丁输出 `[problem] invalid patch ...`；构造两个 mod 覆盖同一目标输出 `[conflict]`；`scripts/` 目录不出现在 overlay targets。
- [ ] 从源码 `examples/example-script-mod/` 复制脚本 mod 到 `sheep-mod/`（或自写），用 `check-mod` 通过；启动日志出现 `Loaded script mod script <mod>:scripts/main.js`；原生按钮/脚本事件在实机按 3.2 项验证。
- [ ] 原生按钮注入：使用测试 mod 在 `MAIN_MENU` 注册 `NativeUi.addButton`，实机确认按钮出现并可点击；关闭后按钮从当前菜单移除。

## 2.6 0.9.2 新增能力预检

- [ ] `report` 生成包包含 `state/recovery.json`（存在时）、`reports/selftest-report.json`（运行过自测后）、`workshop.txt`；`doctor` 对 `recovery-needed` 给出提示。
- [ ] 安装升级后 `.sheep/backup/state.json` 存在；`java -jar sheep-installer.jar rollback --game-dir <game>` 能恢复上一版并 `doctor` 通过。
- [ ] 手动在 `.sheep/` 放置 `recovery-needed` 后，用 `sheep-play` 启动应自动进入安全模式（日志有 SAFE MODE），成功 ready 后 marker 被删除。
- [ ] 游戏内 Mod Manager：Up/Dn 调整顺序会写 `config.json.order` 且下次启动生效；日志筛选框可过滤 latest.log；Self-Test 生成 `selftest-report.json` 且全部通过；Reload Data/Reload Scripts 后日志出现 reload 记录。
- [ ] `portable --game-dir <game> --payload <release>/payload --dry-run` 打印便携目录与命令，且游戏目录内未新增文件；实际启动（可选）能进入游戏。
- [ ] `new-mod` 四种类型（data/script/code/mixin）生成后可 `check-mod` 通过（code/mixin 需 Maven 构建）。
- [ ] `keygen` → `sign-mod <mod> --key ...` → `verify-mod <mod>` 成功；修改 mod 文件后 `verify-mod` 失败。
- [ ] `install-mod <local jar/folder>` 成功放入 `sheep-mod/` 且 `doctor` 可见；sha256 不匹配时拒绝；`registry-install` 配合本地 `registry-index.json` 成功；`import-workshop` 在存在 Steam Workshop 目录时正确识别 sheep 格式与官方 mod.txt 格式。
- [ ] 声明式规则：从源码复制/构建 `examples/example-rules-mod/` 到 `sheep-mod/`，启动日志含 `[rules:sheep.example.rules:rules/main.json] loaded 2 rule(s)`；`turnStart` 日志出现。
- [ ] 脚本沙箱：脚本 mod 声明 `"scriptSandbox": true` 时 `Java.type('java.io.File')` 被拦截，`Sheep` 门面与白名单类可用；未声明时行为不变。
- [ ] 无效 JSON 覆盖结果（例如 full-file 覆盖一个 `.json` 为非法内容）时 `preflight` 报 `invalid JSON overlay result`。

## 3. PC 实机 smoke test（每个构建）

启动前清空或备份旧 `latest.log` 便于检查。

### 3.1 启动与生命周期
- [ ] 普通启动（`sheep-play.bat` / `sheep-play.sh`）可进入主菜单，标题/版本正常。
- [ ] `.sheep/logs/latest.log`：`Game ready` 出现；无 `[ERROR]`、无 `required hook was not applied`、无 Mixin 注入失败。
- [ ] `.sheep/state.json` 的 `adapterId` / `launchFile` 与实际游戏构建匹配（Steam 应为 `aoh3-win32-20261219` / `game.jar`）。
- [ ] 新游戏 → 选择剧本 → 进入地图；`ScenarioLoadedEvent`、`NewGameStartedEvent` 正常触发（可看日志或示例测试 mod）。
- [ ] 存档 → 读档；`SaveGameEvent`、`LoadGameEvent`、`SaveLoadedEvent` 正常。
- [ ] 退出游戏；无残留崩溃窗口；`GameShutdownEvent` 日志正常。
- [ ] 调试启动（`sheep-play-debug`）与控制台日志正常；安全模式（`sheep-safe-mode`）禁用所有 mod 后仍可进入游戏。
- [ ] 卸载/禁用 `sheep-api.jar` 后，依赖 `sheep.api` 的 mod 被拒绝且日志给出明确依赖错误。

### 3.2 核心 Hook 与可取消事件
在临时测试 mod（从源码 `examples/` 构建，或自写 Mixin/API 测试 mod）中验证：
- [ ] `WarDeclareEvent.cancel()` 阻止宣战且无后续 `WarDeclaredEvent`；不取消时正常宣战并触发事后事件。
- [ ] `BuildingQueueEvent.cancel()` 阻止入队；不取消时触发 `BuildingQueuedEvent` 并正常扣费/排队。
- [ ] `RecruitEvent.cancel()`、`ArmyMoveEvent.cancel()` 同理。
- [ ] `ProvinceOwnerChangeEvent.cancel()` 阻止 `setProvinceOwner`；不取消时省份归属变化且原版行为正常。
- [ ] `NativeElementClickEvent.cancel()` 阻止原版按钮逻辑；`NativeElementRightClickEvent` 可拦截右键；悬停事件只在元素变化时触发，不刷屏。
- [ ] 新通知事件抽测：`BattleStartedEvent`/`BattleEndedEvent`、`BattleCreatedEvent`/`BattleUpdateEvent`、`SiegeStatusEvent`/`SiegeProgressEvent`、`TechnologyResearchedEvent`、`LoanTakenEvent`/`LoanRepaidEvent`、`LawAdoptedEvent`、`EventDecisionEvent`、`EventTriggerEvent`、`AiUpdateEvent`、`ProvinceControllerChangedEvent`（各至少触发 1 次，参数合理）。
- [ ] `AiDecisionEvent.cancel()` 跳过对应 AI 决策步骤（按需测试一项）；`PeaceTreatyEvent.cancel()` 阻止 `enforceDemands`；`EventOutcomeEvent.cancel()` 跳过事件选项结果执行。
- [ ] 脚本 mod：`Sheep.on(...)`/`onCancellable` 事件、`Sheep.actions()`、`Sheep.ui().toast()`、`Sheep.config()`、`Sheep.scheduleSeconds` 正常；脚本抛异常仅禁用该脚本并写日志，不影响其他 mod。
- [ ] `TurnEndEvent`/`TurnStartEvent` 游戏线程触发；在监听器里用 `Dispatch.MAIN_THREAD` 或 `scheduler().submit` 修改 UI 不崩溃。

### 3.3 Actions 与数据访问
- [ ] `addGold` / `setGold` / `addManpower`：状态与 `ActionResult.ok()` 一致；不合法 civId 返回 `ok=false` 且不崩溃。
- [ ] `addBuildingConstruction` / `completeBuilding` / `destroyBuilding` / `cancelBuildingConstruction`。
- [ ] `declareWar` / `makePeace` / `addAlliance` / `addTruce` / `setRelation` / `addVassal` / `setVassalTributeLevel`。
- [ ] `recruitArmy` / `moveArmy` / `disbandArmy` / `moveCapital`。
- [ ] `setActiveResearch` / `takeLoan` / `repayLoan` / `setWarWeariness` / `advanceDays` / `setGameSpeed`（检查速度限制在 MIN/MAX）。
- [ ] 非主线程调用 Action 返回失败原因 `must be called on the game main thread`。
- [ ] `ContentLookup` 抽测：`buildingById`、`technologyById`、`eventById`、`governmentById`、`religionById`、`lawById`、`armyType`、`scenarioByTag` 字段合理；`Province.data5()`–`data10()`、`populationData()` 非空（如该构建有数据）。
- [ ] `Diplomacy.vassals()`/`overlordCivId()`/`rivals()`/`defensivePacts()`/`guaranteedBy()` 与游戏内检查一致。
- [ ] `Civilization.hasTechnology/researchProgress/loans/warWeariness` 与 UI 显示一致。
- [ ] `WorldCache`：同一帧重复查询结果一致；跨回合、读档、新剧本后刷新（如省份列表/文明金币变化可见）。

### 3.4 游戏内 Mod Manager 与 UI
- [ ] 主菜单左下出现 `Sheep` 工具栏，点击 **Mod Manager** 打开面板；按 **F10** 同样能打开/刷新。
- [ ] Mod Manager 显示 loader/API/adapter、`sheep-mod` 路径、已安装 mod（id/名称/版本/来源/loaded 状态）；`sheep.api` 复选框禁用。
- [ ] 取消勾选某个 mod（非 `sheep.api`）→ `sheep-mod/config.json` 的 `disabled` 更新且保留 `order`/其他键；重启后该 mod 不再加载；重新勾选后恢复。
- [ ] Mod Manager 底部显示 `latest.log` 最近约 18 行；无日志时显示占位文字。
- [ ] 主菜单工具栏按钮（`Ui.menuButtons()`）、Mod Settings 页（`Ui.settings()`）、确认/输入对话框、toast、快捷键（F10 与自定义键）在主菜单/游戏内均可用；关闭后原版主菜单输入恢复正常。
- [ ] 整屏替换（如示例的 `SHEEP_EXAMPLE_CUSTOM_MENU=1` 测试）：进入替换屏幕，原版绘制/输入被压制；“Restore native menu”恢复原版。
- [ ] `NativeUi.enqueue` 在 `GameReadyEvent`/按钮回调中修改原版菜单元素文字/可见性，不抛 `ConcurrentModificationException`。
- [ ] 自定义字体/CJK：`UiTheme.useDefaultCjkFont(26)` 渲染中文正常，加载失败时回退默认字体不崩溃。

### 3.5 诊断与发布工具
- [ ] `java -jar sheep-installer.jar preflight --game-dir <game>` 返回 0 并列出 overlay 目标；构造两个 mod 覆盖同一路径时报告 load-order conflict。
- [ ] `java -jar sheep-installer.jar report --game-dir <game>` 生成 zip；解压检查 `report.txt`、`env.txt`、`status.txt`、`doctor.txt`、`overlay.txt`、`mods.txt`、`state/*`、`logs/*`、`adapters/index.txt` 均存在且内容合理；不应包含游戏 class/资源或密钥。
- [ ] GUI 诊断页“导出诊断包”按钮成功生成并显示路径。
- [ ] 手动把 `sheep-mod` 中的 `sheep-api.jar` 删除后（或在未安装目录）运行 `report`，报告仍能生成且明确说明缺失状态。
- [ ] `check-mod`、`dump-overlay`、`explain-path` 对用户 mod 仍正常。
- [ ] 手机端独立 GUI：`java -jar sheep-mobile-patcher.jar gui`（或 JAR 双击无参数）打开窗口，可选择 APK/输出/keystore，执行兼容性检查、改包并签名、`pack-mod` 转换；原 APK 不被修改。
- [ ] `new-mod`、`keygen`、`sign-mod`、`verify-mod`、`install-mod`、`registry-install`、`import-workshop` CLI 按 `README` 示例运行通过。

## 4. 手机端验收（手机端随 1.0 发布时必做）

- [ ] `sheep-mobile-patcher.jar info <apk>` 识别 PairIP 状态与目标版本；启用 PairIP 的 APK 被拒绝。
- [ ] `patch <apk> -o <out.apk>` 成功；`apksigner verify` 通过（v2）；`zipalign -c` 通过；`classes2.dex` 与 `META-INF/sheep-mobile.json` 存在；`info` 对输出识别 `already patched: true`。
- [ ] 真机卸载旧版 → 安装输出 APK → 授予“所有文件访问”权限。
- [ ] 把数据 mod（`example-mobile-data-mod/`）和 DEX 代码 mod（`pack-mod` 输出）放入 `/storage/emulated/0/sheep-mod/`，启动游戏确认 mod 生效；日志写入 `.sheep/logs/latest.log` 或 `adb logcat -s SheepMobile`。
- [ ] 在未授予权限/目录不存在/空目录时应用不崩溃，并给出可读提示。
- [ ] 手机端工具签名密钥（默认 `~/.sheep/mobile/keystore.p12` + `keystore.properties`）在升级打包后保持不变，可覆盖安装旧版修改包。
- [ ] 手机端不包含任何游戏 class/资源/JRE；发布包只包含工具与示例 mod 时确认不分发游戏内容。

## 5. 通过标准

- 所有“必测”环境 + 所有阻断项勾选通过；
- 无新增崩溃/阻断 bug；`latest.log` 无未知 `[ERROR]`；
- 发布包校验通过且 docs/CHANGELOG.md 与本清单已更新；
- 才可将版本标记为 1.0.0（建议先打 1.0.0-rc.1 让社区小范围验证）。
