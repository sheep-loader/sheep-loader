[中文](CHANGELOG.md) | [English](CHANGELOG.en.md)

# 更新日志

## 未发布 — Linux 默认原生 Java 与 `-wine` 回退

- Linux 启动脚本（`sheep-play*.sh` / `sheep-safe-mode.sh`）与安装器 `launch` / `portable` 改为默认使用系统 Java 8+ 直接运行 `game.jar` 或 `aoh3.exe`；两者都是带 `DesktopLauncher` 的 fat jar，并包含 Linux 原生库。
- 新增 `-wine` / `--wine` 参数用于显式回退到 Wine + 游戏自带 Windows JRE；保留 `--linux-java` 作为原生 Java 的兼容别名。
- 统一 Java 运行时解析优先级：`SHEEP_JAVA` → `SHEEP_JAVA_HOME` → `JAVA_HOME` → `PATH` 中的 `java`；安装输出在 Linux 上显示 `sheep-play.sh`，不再误报 Windows JRE 缺失。
- 更新启动脚本、安装器与 Linux 参数测试；`exit` 错误信息补充 `-wine` 回退提示。

## 1.0.0 — GTK/libadwaita 风格图形管理器与首个 1.0 正式版

- **1.0 正式发布**：版本号同步到 **1.0.0**（`pom.xml`、`Adapter.LOADER_VERSION/API_VERSION = 1.0.0`、`Adapter.VERSION_CODE = 1000`、`SheepApi.API_VERSION`、安装器常量、适配器 `loaderApi`、示例、打包脚本、CI、文档与函数表站点）；已冻结 Java API 保持兼容。
- **图形管理器主题**：图形安装器/管理器改用 FlatLaf 3.8.1 + GTK/libadwaita 风格主题：浅色/深色主题切换（主题菜单，或 `SHEEP_THEME=light|dark` / `-Dsheep.theme=light|dark`）、卡片式标题/目录/操作区、统一表格/日志/对话框样式；保持 Java 8 与单 `sheep-installer.jar` 发布，CLI 行为不变。
- **发布与许可**：仓库按 GPL-3.0-or-later / Sheep Authorized Closed-Source License 双许可公开发布；发布包由 GitHub Actions 自动构建、校验并上传。
- 更新 `docs/THIRD_PARTY`（FlatLaf，Apache-2.0）与发布守卫，允许安装器内嵌 `com/formdev/flatlaf/` 类。

## 0.9.7 — 共享基线版本同步

- **版本同步**：版本号同步到 **0.9.7**（`pom.xml`、`Adapter.LOADER_VERSION/API_VERSION = 0.9.7`、`Adapter.VERSION_CODE = 907`、`SheepApi.API_VERSION`、安装器常量、适配器 `loaderApi`、示例、打包脚本、CI 与函数表站点）；PC 端功能与 0.9.6 保持一致，已冻结 Java API 不变。
- **Android 端**：0.9.7 的 Android 端变更记录见 `sheep-loader-android` 仓库的[更新日志](https://github.com/sheep-loader/sheep-loader-android/blob/main/docs/CHANGELOG.md)。

## 0.9.6 — 通用方法 Hook、对象/存档扩展、UI/地图/编辑器与 UFMS 预留

- **通用方法级 Hook（PC 与 Android）**：新增 `MethodHooks` / `MethodHook` / `MethodHookContext` / `MethodInfo` / `HookOperation` / `HookRegistration`，支持 `before/after`、改参数、改返回值、跳过原方法、`self` 引用、异常隔离、优先级排序、稳定 ID 别名、方法索引 JSON 加载与能力查询；`SheepApi.methodHooks()` 为公开入口，启动时自动读取 `sheep-mod/.sheep/method-index.json`。
  - PC 新增 `GenericMethodHookTransformer` 接入 `SheepTransformer`，按描述符为任意已注册方法生成 ASM wrapper（支持基本类型/宽类型/实例/私有/静态方法）。
  - Android 新增 `GenericHookSpec` / `GenericSmaliPatcher`，改包阶段支持 `--hook owner#method(descriptor)`、`--hook-file <json>`、`--hook-all-hookable`；运行时统一经 `MethodHookBridge` → `MethodHooks` 分发，无需修改加载器 Java 代码。
  - `Save_1` 抛异常时原异常继续抛出，同时通过 `GameHooks.SAVE_FAILED` 触发 `SaveDataEvent.SAVE_FAILURE`。
- **原生对象访问与主线程任务**：新增 `GameObject`、`GameObjects`（`of/wrapAll/listStatic/listField/mapValues/query/find/civilizations/provinces/armies/refreshWorld`）与 `GameTasks`；`SheepApi.refreshWorld()` 刷新按帧世界缓存。
- **存档扩展**：新增 `SaveData`、`SaveDataStore`、`SaveDataEvent`（`BEFORE_SAVE/SAVE_SUCCESS/SAVE_FAILURE/LOAD_COMPLETE`），按存档槽 + modId 隔离为 `sheep-mod/.sheep/save-data/<slot>/<modId>.json` 旁车文件，原子写入，mod 禁用后保留；PC/Android 存档 Hook 事件参数带上当前 `saveKey`。
- **UI 输入拦截与地图相机**：新增 `UiInput` 与 `Ui.input()` 拦截器链（优先级、消费后阻止传播、异常隔离、覆盖全部输入事件），接入自定义 UI Stage 之前；新增 `MapView` / `SheepApi.mapView()`（屏幕/视图/地图/省份坐标转换、相机角度/高度/倾斜/矩阵、地图位置与缩放、移动/缩放开关、可见范围、`Map.drawMap/drawMapBorder` Hook）；旧 2024 构建缺少 `MapCamera` 时安全降级。
- **剧本编辑器接口**：新增 `ScenarioEditor` / `EditorData` / `EditorDataStore`；读取当前编辑 Details/tag/campaign/当前省份，支持以 MODAL overlay 挂自定义页面、向编辑器原生画面注入入口按钮、整屏替换/恢复，以及按 mod + 剧本隔离的旁车数据保存/读取/复制/导出/导入（`.sheep/editor-data/<modId>/<scenarioTag>.json`）。
- **UFMS 预留接口**：新增 `Ufms`，提供指令注册/拦截/分发、参与者身份/顺序、时间暂停/恢复/速度/推进天数/回合推进占位、世界快照采集与恢复占位，以及 `UfmsProvider` 扩展点；完整联机传输与世界状态快照恢复留给后续实现。
- **Android 版本索引/差异工具**：新增 `ApkIndexer`（`index-apk`）与 `IndexDiff`（`diff-index`）；`PatchOptions`/`MobilePatcherMain` 增加通用 Hook 选项。
- **文档与测试**：更新 API、示例手册、平台矩阵、测试文档与生成站点；新增方法 Hook、通用 wrapper、索引、对象访问、存档、UI 输入、编辑器数据、UFMS 预留等测试，并扩展真实签名契约校验。
- **版本同步**：版本号同步到 **0.9.6**（`pom.xml`、`Adapter.VERSION_CODE = 906`、加载器/API/安装器常量、适配器 `loaderApi`、示例、打包脚本与函数表站点）；已冻结 Java API 只做加法。

### 0.9.6 追加 — 原生结算 Hook 事件目录（版本号不变）

- 新增 `SettlementHookCatalog`、`SettlementHooks`、`SettlementCatalog` 与 9 类类型化事件：`EconomySettlementEvent`、`FinanceSettlementEvent`、`ResearchSettlementEvent`、`ConstructionSettlementEvent`、`ArmyArrivalEvent`、`CasualtyEvent`、`CountryEliminatedEvent`、`SurrenderEvent`、`VictoryDefeatEvent`；共映射 30 个原生方法入口。
- PC 启动时通过 `MethodHooks` 自动生成 ASM wrapper，Android 改包时自动生成可选 smali wrapper；`SheepApiRuntime` 启动时注册目录并把 before/after 调用转发为类型化事件与 `GameHookEvent`；`Hooks` 增加 `SETTLEMENT_*_BEFORE/AFTER` 常量。
- `SurrenderEvent` 在 before 阶段可取消（跳过 `DiplomacyManager.surrenderWar` 并返回 `false`）；`CasualtyEvent` 覆盖战斗伤亡/军队摧毁/战争统计；`CountryEliminatedEvent` 涵盖 `Game.removeCivilization` 与外交清理；`VictoryDefeatEvent` 读取玩家失败判定、存活文明数与 `GAME_LOST` 画面。
- Android `ApkPatcher` 自动附加目录内 30 个可选 generic wrapper，缺失入口跳过并写入 notes；脚本/规则新增 9 个结算事件名；函数表站点与相关文档同步。本次追加未修改版本号（仍为 0.9.6 / versionCode 906），未创建新 tag 或 Release。

## 0.9.5 — Fabric 风格 schemaVersion 3 与 Gauntlet 修复

- **Mod 格式升级（硬切 `schemaVersion: 3`）**：`mod.json` 采用 Fabric 风格顶层字段（`schemaVersion`、`id`、`version`、`name`、`description`、`authors`、`contributors`、`contact`、`license`、`icon`、`environment`、`entrypoints`、`mixins`、`depends`、`recommends`、`suggests`、`breaks`、`conflicts`、`provides`、`jars`、`custom`）；旧 `schema: 2` 不再兼容并返回明确的迁移错误；保留 `sheeploader` 为虚拟加载器 Mod id。
- **移除游戏构建版本限制**：删除 `game`/`gameVersions`/`gameMatches` 筛选；平台筛选用 `environment`；`entrypoints` 支持字符串与 `{value, adapter}` 对象数组，按 `main` + 当前平台键执行；`mixins` 支持字符串/数组/`{config, environment}`；Android 拒绝生效的 Mixin 配置。
- **sheep 专属字段迁移到 `custom.sheep`**：`loadAfter`、`priority`、`rules`、`scripts`、`scriptSandbox`、`embeddedCode`、`encryptedArchive`、`rainfall`。
- **依赖/别名/冲突语义**：`depends` 支持字符串或数组，空格/逗号 AND、`||` OR；`recommends`/`suggests` 仅排序与日志；`breaks`/`conflicts` 命中启用目标时禁用声明方并传播依赖失败；`provides` 支持别名；Android 内置 `sheep.api` 自动满足依赖；非法 SemVer 范围只禁用对应 Mod。新增 Fabric 风格 `VersionRequirement` 解析器。
- **嵌套 JAR（`jars`）**：PC 目录 Mod 按相对路径加载，PC JAR Mod 提取到 `sheep-mod/.sheep/cache/nested/<modId>/`；嵌套类参与入口/Mixin/重复类/禁止核心类校验；Android 拒绝嵌套 JAR 并提示使用 `pack-mod`；加密归档不支持嵌套 JAR。
- **Gauntlet 暴露缺陷修复**：先注册全部启用 Mod/上下文再执行 `onLoad`；单入口异常隔离该 Mod 与依赖者；非法版本范围不拖垮解析；配置文件名与资源读取拒绝路径穿越和前导 `/`；脚本监听器异常后禁用并移出 loaded/active，`dispose` 幂等且热重载状态正确重置。
- **工具与示例**：`new-mod` 生成新清单，诊断/CLI 输出新字段，全部内置示例与 `examples/gauntlet-*` 迁移到新格式，`sheep-crypto` 同步适配。
- **版本同步**：版本号同步到 **0.9.5**（`Adapter.VERSION_CODE = 905`）；冻结的 Java API 签名保持不变。

## 0.9.4 — 工程化与加密 Mod 支持

- **版本同步**：版本号同步到 **0.9.4**（`Adapter.VERSION_CODE = 904`）；新增 `examples/gauntlet-*` 雷区测试 Mod。
- **加密 Mod（`sheep-crypt-v1`）**：新增 `encryptedArchive` 外层声明与加载器解析前解密流程；配套独立工程 `sheep-crypto`（PC/Android 运行时与 `sheep-encrypt` 工具）。归档使用 ZIP STORE，对每个文件独立 AES-256-GCM 加密，真实路径隐藏在加密清单中；代码、overlay、语言与 `ctx.readResource` 均通过解密条目加载；PC 使用内存 ClassLoader，Android 使用 `InMemoryDexClassLoader`。
- **双密钥模式**：`keyMode: "offline" | "server"`；离线模式用内置离线公钥包装随机 DEK（`wrappedKey`/`ephemeralPublicKey`/`keySalt`），服务器模式通过 token 校验 + ECDH/HKDF 下发；第一版不支持加密 Mixin/嵌入代码/Android 权限声明。
- **保护与签名增强**：解密资源改为纯内存 overlay 句柄，不写入明文缓存；自动验证可选 `.sheep.sig` 签名，篡改则禁用并报 `signature invalid`，未签名 Mod 仍可加载；`sheep-crypto` 产物经 R8 混淆去调试信息，并增加编译期接口 stub。
- **工程化与构建修复**：干净源码构建关闭 Sponge Mixin 注解处理器；补充 JDK 17、Maven Wrapper 与 GitHub Actions CI；新增纯 Python 归档脚本生成 zip 与 `.sha256`。
- **声明式冲突 `conflicts`**：`mod.json` 新增可选 `conflicts`，冲突目标启用且版本匹配时禁用声明方并传播依赖失败，可在配置中禁用目标解除。
- **测试与站点**：核心测试迁入 `sheep-core/src/test`，补充安装/升级/回滚/卸载、签名/验签/篡改与本地安装测试，fixture 测试支持环境变量并在显式配置无效时失败；站点生成改为确定性并支持 `--check`。
- **许可证主体明确**：闭源许可证与 README 的版权持有人统一为 `sheep_mc`（GitHub `@sheep-mc`），与 CLA 一致。

## 0.9.3 — UI 输入、中文字体与宣战崩溃修复

- 修复自定义 UI 在根层点击无反应的问题：全屏 `screenLayer` 与 `UiLayer` 组改为 `Touchable.childrenOnly`，工具栏/Mod Manager 根表格不再阻挡下层；输入处理器每帧保活并递归检查 `InputMultiplexer` 防止重复包装，指针输入使用指针粘滞的多坐标映射并记录命中类型，8218 模态支持任意左键与 Esc/Enter/Space 关闭。
- 自定义 UI 在未设置 `UiTheme.fontPath` 时默认加载游戏自带 CJK 字体（`game/fonts/NotoSansCJKkr-Regular.otf`，回退 `DOSGothic.ttf`），修复中文显示为方块；字体选择与失败记录到 `[sheep-ui]`。
- 8218 窗口文案改为 `团协会-rainfall-8218不出品`，使用游戏自带 CJK 字体并从 OK、背景、任意左键、Esc、Enter 或 Space 关闭。
- UI 初始化时若窗口分辨率与屏幕分辨率明显不符（超出标题栏/边框装饰误差），弹出模态确认框；选择“是”保存并切换窗口分辨率，选择“否”保持当前尺寸并依赖多坐标映射输入。
- 修复宣战闪退（注入字节码描述符与 `SheepHooks.onDeclareWarBefore` 不一致导致的 `NoSuchMethodError`），并新增对所有转换后 `SheepHooks` 静态调用签名的回归校验。
- 新增单调递增数值版本代号 `Adapter.VERSION_CODE = 903`（同时写入 `state.json` 并显示于 `status`/`version`）；更新检查支持 `versionCode` 并按数值比较，否则回退 SemVer 逐段数字比较（`0.9.114514 < 0.10.1`）。
- 新增贡献者许可协议 `CLA.md`，明确双许可与贡献授权；新增 API 冻结与兼容规范文档，推荐使用 `>=0.9.0, <2.0.0` 替代 `^0.9.x`。
- 新增显式按需嵌入代码 `embeddedCode`（PC `.jar` / Android `.dex`），仅由 Mod 通过 `LoaderContext.hasEmbeddedCode()/runEmbeddedCode(args...)` 调用，加载器不自动执行。
- 版本号同步到 **0.9.3**；作者与多名受邀测试者完成长时间实机验证，未发现问题。

## 0.9.2 — 元数据触发的 8218 彩蛋

- 新增隐藏元数据彩蛋：启用的 Mod 满足 `name` 为 `8218` 且带真值 `rainfall` 标记（布尔 `true`、字符串 `"true"`/`"1"`/`"yes"`、嵌套 `metadata.rainfall` 或字段值 `rainfall=true`）时，在 `GameReady` 后打开一次显示 `8218` 的居中模态窗口；禁用/安全模式/其他名称不触发。
- 版本号及文档、适配器、示例、打包脚本与函数表站点同步到 **0.9.2**，未重新打发布包。

## 0.9.1 — 版本同步、贡献要求与语言覆盖修复

- 版本号同步到 **0.9.1**（`pom.xml`、加载器/API/安装器常量、适配器 `loaderApi`、示例、文档、打包脚本与函数表站点）。
- 新增 `CONTRIBUTING.md`：大幅修改、核心加载器/Hook/Mixin 管线修改或路线/架构修改前需通知 `sheep_mc`。
- 修复 `OverlayEngine.affects()` 对 libGDX `I18NBundle` 无扩展名基础句柄（如 `game/languages/Bundle`）的覆盖检测，使 `Bundle.properties` / `Bundle_*.properties` 语言覆盖能被 locale 查找命中；补充回归测试。
- 无 API 签名变更，已有 mod 保持兼容。

## 0.9.0 — 1.0 就绪：自测/恢复、手机端图形界面、热重载与 Mod 分发

- **自测与崩溃恢复**：内置 `SelfTest` 写入 `.sheep/reports/selftest-report.json`；加载器记录连续初始化失败次数，连续 2 次失败后写 `recovery-needed`，`sheep-play`/`sheep-play-debug` 下次自动以安全模式启动；安装升级前备份旧 `.sheep` 到 `.sheep/backup` 并新增 `rollback`；`doctor`/`report` 包含恢复与自测信息。
- **手机端产品化**：`sheep-mobile-patcher` 新增独立 Swing 图形界面（文件选择、兼容性检查、改包并签名、`pack-mod` 转换、密钥目录），版本线同步到 0.9.0。
- **便携启动与开发闭环**：新增 `portable [--dry-run]` 准备缓存的只读便携 sheep 目录并通过自带 JRE/Wine 启动；Mod Manager 增加 Up/Dn 加载顺序、日志筛选、Self-Test、Reload Data/Scripts；`SHEEP_DEV=1` 绑定 F11/F12 热重载；新增 `SheepApi.reloadData/reloadScripts/reloadRules`、overlay 热替换与 `new-mod` 脚手架。
- **Mod 分发与签名**：新增 `install-mod`、`registry-install`、`import-workshop`、`keygen`、`sign-mod`、`verify-mod`（RSA-2048/SHA256withRSA 旁车 `.sheep.sig`，含清单哈希与密钥指纹）。
- **声明式规则与脚本沙箱**：`mod.json` 的 `rules` 由 `RuleEngine` 加载（事件、字段条件/操作符、概率、`cancel`、内置动作）；脚本支持 `"scriptSandbox": true`（Nashorn ClassFilter 白名单）；无脚本时不创建 JS 引擎（懒加载）。
- **性能与预检**：无监听器时不再每帧分配 `FrameEvent`；`preflight` 校验解析后的 JSON 覆盖结果并报告冲突；`report` 新增 `workshop.txt`、恢复/备份/自测文件。发布包仍不包含示例 mod。
- **修订（2026-12-26）**：统一脚本路径为相对 Mod 根目录的 `scripts/main.js`；`check-mod` 校验 `scripts`/`rules` 文件存在性、路径合法性与规则 JSON 语法；Linux 图形界面自动设置 `_JAVA_AWT_WM_NONREPARENTING=1` 修复空白窗口；新增独立 API 函数表生成器、平台能力矩阵与构建元数据；脚本增加订阅/任务/日志配额与诊断汇总，并明确沙箱不是强安全边界。

## 0.8.5 — 数据/脚本工具链与大型玩法 API 补齐

- **脚本 Mod 运行时（JavaScript / Nashorn）**：`mod.json` 支持声明脚本，`sheep-api` 在 `LoaderReadyEvent` 前加载并绑定 `Sheep` 门面（事件、可取消事件、Hook、调度、独立配置、Actions、ContentLookup、UI、世界访问）；错误按脚本隔离并记录 `[script:mod:file]`；`scripts/` 不计入 overlay 目标。
- **覆盖层/补丁预检增强**：`OverlayEngine` 记录无效补丁、缺失基础文件与补丁应用失败诊断；`preflight` 输出诊断和多 mod 覆盖冲突；`doctor` 展示冲突数。
- **AI Hook**：`AI_Manager.updateAll()` 触发 `AiUpdateEvent`，6 类可取消 `AiDecisionEvent`（建造/招兵/将领/核心宗教/移动/和平整编）。
- **战斗内部**：`BattleCreatedEvent`（`BattleManager.addBattle`）与 `BattleUpdateEvent`（`Battle.updateBattle`）及 `BattleView` 元数据。
- **和平条约**：可取消 `PeaceTreatyEvent`（`PeaceTreaty.enforceDemands` 前）与 `PeaceTreatyView`（战争 key、双方、索要省份、赔款、附庸、改政府/宗教、军通、羞辱、归还省份、分数等）。
- **事件条件/结果 Hook**：`EventTriggerEvent`（条件求值结果）与可取消 `EventOutcomeEvent`（选项结果执行前）。
- **原生菜单按钮注入**：ASM 运行时生成 `Button` 子类并提供 Java 回调注册表；`NativeMenu.addButton(...)` 一次性注入，`NativeUi.addButton(...)` 按界面持久注入并在安全帧边界执行，移除时注销回调。
- 核心 Hook 达到 **67 条 / 22 个目标类**，三构建离线校验通过；保持版本 **0.8.5**，等待实机验收。

## 0.8.0 — 1.0 加固：诊断与游戏内管理器

- **诊断报告**：新增 `sheep-installer.jar report [--output <zip>]`（别名 `bugreport`）与图形界面“导出诊断包”按钮；打包环境、状态、doctor、overlay 诊断、适配器摘要、Mod 清单、state/config 与日志尾部（每个日志最多 512 KB），不含游戏文件或签名密钥。
- **预检校验**：新增 `preflight` 干跑覆盖层，报告 Mod 解析错误、未解析覆盖目标与多 Mod 加载顺序冲突；`doctor` 提示冲突并指向 `preflight`。
- **游戏内 Mod 管理器**：按 **F10**、主菜单 `Sheep` 工具栏的 **Mod Manager** 或 `SheepApi.ui().openModManager()` 打开，显示加载器/API/适配器、已安装 Mod、日志尾部，可勾选启停 Mod 并写入 `sheep-mod/config.json`（保留 `order` 与其他键，`sheep.api` 锁定启用），下次启动生效。
- 新增 `SheepApi.sheepHome()`、`Ui.openModManager()`、`Ui.closeModManager()`、`Ui.isModManagerOpen()` 与 `ModManagerData` 工具类（含单元测试）。
- 新增 `docs/TESTING.md` 1.0 手动验收清单与本更新日志。

## 0.7.1 — 发布包清理

- 从 PC 发布包与安装器安装集合中移除示例/测试 Mod；`sheep-mod/` 默认只安装 `sheep-api.jar`。
- 发布守卫拒绝包内出现任何 `examples/` 目录或示例 jar。

## 0.7.0 — sheep-api 全面增强

- **配置与错误处理**：每 Mod 独立配置 `SheepApi.config(modId, fileName)`；`ModConfig.save()` 失败抛出异常，新增 `trySave()`。
- **动作与事件**：`Actions` 全部返回带校验、主线程检查与失败日志的 `ActionResult`，修复 `cancelAllRecruits` 误报成功；`EventBus` 支持 `Dispatch.MAIN_THREAD`、参数克隆与 `Cancellable` 可取消事件。
- **核心 Hook**：新增 20 条核心 Hook（共 55 条 / 16 个目标类），覆盖可取消宣战/建造/招兵/移动/省份归属/菜单点击/右键，以及建造取消/拆除、贷款、科技/研究、省份控制、战斗起止、围城状态/进度、法案、事件决策、悬停。
- **内容与访问器**：新增类型化内容包装（建筑/科技/事件/政府/宗教/法案/单位/军队/剧本）及按 id/tag 查询；`Province` 补齐 `ProvinceData5`–`10` 与人口数据；`Diplomacy` 补齐附庸/宗主/宿敌/防御条约/被保证/关系改善列表；`Civilization` 补齐科技、贷款 `LoanInfo` 与厌战度；`Economy` 增加贷款列表。
- **缓存与查询**：`Civilization.all`/`Province.all`/`Army.all` 使用按帧快照缓存；新增 `findByTag/findByName/findByKey/ownedBy/controlledBy`。
- **UI**：`ScreenIds` 覆盖 Steam `MenuManager` 全部 165 个视图字段；新增快捷键、主菜单工具栏按钮、Mod 设置页中心、确认/输入对话框；`NativeUi.enqueue` 安全修改队列；原生元素右键/悬停与可取消点击事件；补全 `NativeButton/NativeText/NativeSlider` 类型化方法。
- **资源与本地化**：每 Mod 资源读取；`Localization.currentLocale()` 读取游戏当前语言；`Scheduler` 新增 `submit`/`callOnMainThread`/按秒任务；`TextFormat` 本地化格式稳定；修复 `FontManager` 流泄漏。
- **构建基线**：libGDX 编译基线降至 1.10.0（Steam 运行时），兼容旧版 1.13.0；新增 `GameContractTest` 对三个构建做反射契约校验；重写 API 参考与示例手册。

## 0.6.1 — Steam `game.jar` 支持

- `GameTarget` 自动识别 Steam `game.jar`（优先）或旧版 `aoh3.exe`；内置 `aoh3-win32-20261219` 适配器。
- 安装器记录 `launchFile`；状态/doctor/图形界面/CLI/启动脚本支持 `game.jar`；安装/卸载脚本自动适配两种目录布局。

## 0.6.0 及更早

- PC 与手机端拆分、`sheep-core` 抽取、Mixin 0.15.5 集成、数据/资源虚拟覆盖层、JSON 补丁、语言覆盖、安装器/管理器图形界面、诊断 CLI、0.5.1 的 API 事件/动作/内容查询，以及手机端 APK 改包工具与运行时。
