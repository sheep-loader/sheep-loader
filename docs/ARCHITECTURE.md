[中文](ARCHITECTURE.md) | [English](ARCHITECTURE.en.md)

# 实现范围与架构（1.0.0）

本文记录加载器与 API 的技术实现范围、平台边界和已知限制。API 具体签名见 [API 参考](API.md)，格式规范见 [Mod 格式](MOD_FORMAT.md)、[数据补丁格式](PATCH_FORMAT.md)、[语言覆盖格式](LANGUAGE_FORMAT.md)。

## 1. 实现范围（加载器与 sheep-api）

### 加载器（sheep-loader）

- `sheep.loader.api.ModInitializer` / `LoaderContext` / `ModInfo` / `LoaderInfo` / `SheepLogger`（加载器级最小入口）。
- 统一系统类加载：Agent 启动时用 `Instrumentation.appendToSystemClassLoaderSearch` 追加代码 mod jar；`sheep-agent.jar` 本身不再打包 Mixin/ASM，`.sheep/lib/` 下的 `sponge-mixin-0.15.5.jar`、`asm*-9.6.jar` 由 Agent 启动时追加。
- Mixin 子系统：自定义 `SheepMixinService`（`IClassProvider`/`IClassBytecodeProvider`/`IClassTracker`/`ITransformerProvider`）、`SheepGlobalPropertyService`、`SheepMixinServiceBootstrap`；`MixinBootstrap.init()` → 注册 `mod.json` 的 `mixins` 配置 → 推进 INIT/DEFAULT 阶段。
- 复合 `SheepTransformer`：类加载时先执行加载器核心 ASM Hook（文件覆盖、生命周期、Steam 兼容），再把结果交给 Mixin Transformer；出现 Mixin 异常时记录并在 `GameReady` 中止带 mod 启动，避免“看似加载实际未注入”。
- `mod.json` 使用 Fabric 风格 **`schemaVersion: 3`**：`custom.sheep` 保存 sheep 专属字段；`environment` 仅筛选 `*` / `pc` / `android`（不再按游戏构建版本过滤，适配器只用于 Hook 选择/字节码适配）；`entrypoints` 支持字符串或 `{value, adapter}` 数组并按 `main` + 平台键执行；`mixins` 支持字符串/数组/`{config, environment}`；依赖字段为 `depends`/`recommends`/`suggests`/`breaks`/`conflicts`/`provides`；`jars` 支持 PC 嵌套 JAR。旧 `schema: 2` 清单被明确拒绝并提示迁移。
- 解析阶段校验：Mixin 配置资源存在（仅生效环境）、入口类存在（`main` + 平台键）、禁止 `sheep/loader/**` 和（除 `sheep.api` 外的）`sheep/api/**`、嵌套 JAR 与 `embeddedCode` 校验、重复类冲突；`ModInitializer` 初始化失败会记录错误并移除该 Mod 及依赖者，其他 Mod 继续加载。
- 数据/资源覆盖层：**全部游戏相对路径可修改**（0.5.1 起不再限制顶层目录；除 `sheep-mod/**`、`.sheep/**` 外，包括 `settings/`、`saves/`、`statistics/`、`jre/`、`aoh3.exe` 与根目录文件）、整文件覆盖、宽松 JSON 补丁（`set/remove/merge/append`）、目录合并、JAR/目录 mod、依赖/排序/禁用；目录 mod 的 `mod.json`/`lib/`/`patches/`/`lang/` 与 JAR 的 `META-INF/`/`lib/`/`*.class` 不会被当作覆盖内容。详情见 [数据补丁格式](PATCH_FORMAT.md)。
- **语言覆盖**：mod 的 `lang/<语言代码>.properties`（如 `lang/cn_sp.properties`、`lang/default.properties`）按 key 合并到 `game/languages/Bundle*.properties`，无需复制整份语言文件；支持 `civilizations/`、`loading/` 子 bundle、多 mod 按顺序叠加、覆盖已有 key 与追加新 key、保留原版注释/续行/CRLF 风格。详情见 [语言覆盖格式](LANGUAGE_FORMAT.md)。
- 核心 Steam 兼容：Steam 客户端未运行（Wine 常见）或原生库失败时自动置 `SteamManager.initSteam=false` 并跳过原生 Steam/Workshop 初始化；Steam 运行时仍使用原逻辑。可用 `SHEEP_DISABLE_STEAM=1` 或 `-Dsheep.disableSteam=true` 强制关闭。
- **扩展核心 Hook（0.5.1）**：新增 ASM Hook 并由 `GameHooks`（`sheep.loader.api`）发布事件：回合推进前后（`Game_Calendar.nextDays`）、存档前后（`SaveGameManager.Save_1`）、读档前后（`Menu_LoadSavedGame.loadAction`）、原生界面切换（`MenuManager.setViewID` / `setViewIDWithoutAnimation`）、原版菜单元素点击（`Menu.actionElement`）、宣战（`DiplomacyManager.declareWar` 返回值确认）、白和（`whitePeace`）、外交条约/同盟/通行/保证/附庸、建造入队/完成、招兵入队、军队移动指令（`Civilization.newMove`）。所有 Hook 在两个受支持构建上通过离线 ASM 字节码校验。
- **新版游戏自动适配（0.5.1）**：`AdapterGenerator` 可分析任意 `aoh3.exe`：解析类文件校验 11 个 Hook 目标类与 35 个方法描述符，自动计算 exe/类哈希并生成 `aoh3-win32-auto-<sha12>` 适配器；安装器在 `payload/adapters/` 没有匹配项时自动生成并安装（必需 Hook 缺失会列出缺失类/方法并拒绝，可选 Hook 缺失会警告并禁用对应事件）；加载器和诊断 CLI/GUI 也支持读取 `sheep-mod/.sheep/adapters/<sha>.json` 或即时生成；新增 `gen-adapter <aoh3.exe> [--output <file>]` 命令。若最新版修改了核心类/方法签名，命令会明确报告需要适配的位置。
- **Mod 识别规则（0.5.1）**：`sheep-mod/` 直接子项只识别文件夹 mod（含 `mod.json`）和文件名以 `.jar` 结尾的 JAR mod；`xxx.jar.xxx`、`xxx.jar.bak`、`xxx.jar.disabled` 等带额外后缀的文件即使内含 `mod.json` 也不会被识别（`check-mod` 同样拒绝）。
- **图形管理器与体验（0.5.1，界面主题后续增强）**：Swing `sheep-manager` 图形界面（安装/更新、mod 列表启停/上下移动排序、打开 sheep-mod 目录、普通/调试/安全模式启动、doctor、检查更新、日志页、诊断页、中/繁/英界面切换）；使用 FlatLaf 与 GTK/libadwaita 风格主题，支持浅色/深色切换；`sheep-installer.jar` 无参数或 `gui` 子命令启动。`sheep-cli` 增加 `launch`、`gui`、`check-update`、`--lang`、`--headless`、`--disable-mod`、`--debug`、`--safe-mode`、`--disable-steam-api`、`--game-path` 参数。
- **日志体验（0.5.1）**：`AgentMain` 启动时通过 `ConsoleCapture` 把游戏与加载器的标准输出/错误镜像到 `.sheep/logs/game-output.log`（保留原控制台输出）；`SheepLog` 增加 500 行环形缓冲 `recentLines()` 与可选彩色控制台（`SHEEP_LOG_COLOR=1` / `-Dsheep.log.color=true`）；原 `latest.log` 继续使用。
- **启动恢复与诊断（0.5.1）**：`doctor` 增加启动失败记录检测（`.sheep/last-failure.json`）、mod 解析问题、覆盖层统计；新增 `check-mod` / `dump-overlay` / `explain-path` 子命令；支持 `SHEEP_SAFE_MODE=1`（禁用全部 mod/Mixin，独立 `sheep-safe-mode` 启动脚本）和 `SHEEP_DISABLE_MODS=id1,id2` 临时禁用指定 mod；启动状态记录在 `.sheep/last-run.json`。
- 覆盖层索引会输出构建耗时；整文件覆盖保持按需解析，启动不再读取未使用的覆盖文件内容。

### `sheep-api`（当前实现范围）

> 完整 API 参考见 [API 参考](API.md)，常见代码片段见 [API 示例手册](API_COOKBOOK.md)，规则见 [声明式规则](RULES.md)。

- 核心：`SheepApi` 门面、`EventBus`（优先级/取消/异常隔离）、`Scheduler`（主线程、延迟/重复帧任务）、`ModConfig`、`LoaderReadyEvent`、`GameReadyEvent`、`FrameEvent`、`GameShutdownEvent`、`DateChangedEvent`、`MonthChangedEvent`、`YearChangedEvent`、`EconomyIncomeEvent`（Mixin 接入 `Game.getIncomeFromEconomy(int)`，可修改返回值）。
- 0.5.1 核心 Hook 事件（由 `GameHooks` 桥接）：`TurnEndEvent`、`TurnStartEvent`、`SaveGameEvent`、`LoadGameEvent`、`MenuOpenEvent`、`MenuCloseEvent`、`NativeElementClickEvent`、`WarDeclaredEvent`、`PeaceMadeEvent`、`DiplomacyActionEvent`、`BuildingQueuedEvent`、`BuildingCompletedEvent`、`RecruitQueuedEvent`、`ArmyMoveOrderedEvent`。
- 访问器：`Calendar`（含 `hour()` / `nextDays()`）、`GameState`（难度、沙箱、观战、战争迷雾、玩家文明等）、`Civilization`（新增外交、政府、军团上限、研究、收支、战争/盟友、军队、经济等）、`Province`（新增名称、地形/资源、港口、海洋、占领、相邻省份、驻军）、`Army`（全军/按文明/玩家/省份查询）、`Diplomacy`、`Economy`。
- **任意能力逃生口（0.5.1）**：`sheep.api.raw.Raw` 可读写任意静态/实例字段、调用任意静态/实例方法、构造任意游戏类（自动匹配参数与基本类型包装），并提供 `getStaticSafe`/`callSafe` 等安全版本；`GameReflect` 同步增强（父类字段/方法查找、构造器调用、参数匹配）。配合标准 Mixin，可覆盖游戏内任意逻辑与数据。
- **通用 Hook 与全量事件（0.5.1）**：`SheepApi.hooks()`（`Hooks.on` / `onAny`）直接订阅核心 Hook 原始参数；EventBus 新增 `GameHookEvent(hook, args)`，每次核心 Hook 触发都会广播，未来新 Hook 无需等类型化事件即可使用。新增剧本/新游戏/读档生命周期 Hook：`ScenarioLoadedEvent(scenarioTag)`（`MapScenarios.loadScenario_64` RETURN）、`NewGameStartedEvent(scenarioTag, playerCivId)`（`NewGame.initNewGame` RETURN，新游戏路径）、`SaveLoadedEvent(scenarioTag, playerCivId, saveKey)`（读档完成并初始化后）；原 `LoadGameEvent` 的 before/after 修正为每次读档只触发一次。
- **内容查询与 UI 增强（0.5.1）**：`SheepApi.content()`（`ContentLookup`）读取建筑/科技/事件/文明/省份及任意静态 List/Map 内容表；`Ui.toast(message[, frames])` 自动消失的提示条；`NativeElement.wrap()` 返回 `NativeButton` / `NativeText` / `NativeSlider` 类型化包装，并增加 `rawField/setRawField/hasNativeMethod` 原生元素逃生口。
- 动作 API：`SheepApi.actions()`（`Actions`）提供宣战/白和/同盟/停战/互不侵犯/军事通行/保证/附庸、省份归属/控制/荒地、建造入队/完成/取消/拆除、招兵/解散军队、军队移动、关系设置、迁都、政府/稳定度/经济/省份修改、暂停/恢复/游戏速度/推进日期等（主线程调用，基于游戏原方法的反射封装；无法确定时可用 `Raw` 直接调用）。
- 服务：`SheepApi.resources()`（mod classpath 与游戏文件读取）、`SheepApi.mods()` / `modInfo()`、`SheepApi.log()`、`Localization`（程序化翻译注册与参数格式化）、`TextFormat`。
- UI：
  - `UiLayer`（HUD/WINDOW/MODAL/TOOLTIP/DEBUG）、`UiOverlay`、`UiContext`、`UiTheme`、`UiKit`（Label/Button/TextField/CheckBox/ProgressBar/Slider/SelectBox/ScrollPane/Window 等）、输入捕获（模态层阻断原版输入）。
  - **中文字体支持**：`FontManager`（基于游戏自带 FreeType 反射加载 TTF/OTF，支持按需字形生成、CJK 默认字体 `game/fonts/NotoSansCJKkr-Regular.otf` / `DOSGothic.ttf`、mod classpath 字体）与 `UiTheme.useDefaultCjkFont(size)` / `useFont(path, size)`；字体加载失败会回退默认 BitmapFont。
  - `ScreenRegistry` 整屏替换：`ScreenIds` 逻辑屏幕名 + `MixinMenuManager` 取消原版绘制/点击；支持 `captureAllInput()` 控制是否阻断地图输入；支持 `restore()` 恢复原版。修复切换首帧/初始化失败时的原生界面压制逻辑，避免黑屏。
  - `NativeUi` / `NativeMenu` / `NativeElement` 反射桥接：查看当前活动的原版菜单、读取/修改元素文本、位置、可见性、点击、删除/追加/替换元素；`NativeElement.wrap(raw)` 与 `NativeElementClickEvent`。
  - 事件：`ScreenOpenEvent`、`ScreenCloseEvent`、`NativeScreenChangedEvent`。
- 文档入口见 [文档索引](README.md)：[API 参考](API.md) 为完整接口参考，[API 示例手册](API_COOKBOOK.md) 为常见代码合集，[脚本 Mod 文档](SCRIPTING.md) 为 JavaScript 脚本 mod，[声明式规则](RULES.md) 为声明式 JSON 规则，[平台能力矩阵](PLATFORMS.md) 为 PC/Android 平台能力矩阵，[验收清单](TESTING.md) 为 1.0 手动验收清单；离线函数表网页为源码仓库中的 `site/sheep-api/index.html`（由 `scripts/generate-api-html.py` 生成）。mod 格式见 [Mod 格式](MOD_FORMAT.md)；数据补丁见 [数据补丁格式](PATCH_FORMAT.md)；语言覆盖见 [语言覆盖格式](LANGUAGE_FORMAT.md)。

---

## 2. 平台范围与共享核心

- **仅 PC 端**：本仓库只包含桌面端（Windows/Linux）加载器、API、安装器与桌面示例。手机端运行时/修改工具在**独立的私有仓库**开发，不在此仓库中；平台能力对比见 [平台能力矩阵](PLATFORMS.md)。
- **共享核心**：`sheep-core` 模块承载 `OverlayEngine`、JSON 补丁、`ModResolver`、`GameHooks`、日志等纯 Java 核心；`sheep-loader`（Agent）与 `sheep-installer` 的 shaded jar 内嵌这些类，`sheep-api` 通过 `sheep-loader` 依赖使用它们。

---

## 3. 已知限制（1.0.0）

- 事件系统已覆盖生命周期、时间/经济、外交、建造、招兵、移动、军队、省份归属/控制、科技、贷款、战斗起止、围城状态/进度、法案、事件决策；更细的战斗内部过程、AI 决策和事件选项结果尚需额外 Hook/适配。
- 自定义 UI 未设置 `UiTheme.fontPath` 时默认加载游戏自带 CJK 字体（`game/fonts/NotoSansCJKkr-Regular.otf`，回退 `DOSGothic.ttf`），中文可正常显示；也可用 `ui.theme().useDefaultCjkFont(26)` / `useFont(path, size)` 指定其他字体或字号。0.9.3 的字体渲染与新增 UI 交互已纳入作者及多名测试者的长时间实机验证；更细的分辨率/界面组合仍可按 [验收清单](TESTING.md) 清单回归。
- 原版 UI 桥接仍是反射适配：`NativeMenu.add/remove` 等直接修改列表，应通过 `NativeUi.enqueue` 在主线程帧边界执行；`ScreenIds` 已映射 Steam 全部 165 个视图字段，旧 2024 构建缺失的新字段运行时会自动忽略。
- 核心 Hook 与 `Actions` 依赖游戏方法签名/字段反射；0.9.3 新增功能（自测/恢复、热重载、声明式规则、沙箱、便携启动、安装/签名工具、手机图形界面）已由作者本人与多名受邀测试者完成长时间实机测试（未发现问题）；若特定环境某项失败应查看 `latest.log` 的 Hook/监听器错误，并用安全模式或 `SHEEP_DISABLE_MODS` 隔离。`GameContractTest` 会在构建期检查三个支持构建的反射目标。
- Mixin 子系统启动或字节码变换异常会中止带 Mod 启动（有意设计，避免 Mixin 半应用）；清单/解析级错误按 Mod 隔离禁用，`ModInitializer` 异常会移除该 Mod 及依赖它的 Mod，其他 Mod 继续。
- 已内置 2024-10-21 / 2024-10-25（`aoh3.exe`）与 2026-12-19 Steam `game.jar` 三个精确适配器；其他新版可用 `gen-adapter` 自动适配。Mixin 直接依赖游戏内部类名/方法，游戏更新后若签名变化需重新适配。
- 热重载仅覆盖数据/语言 overlay、脚本与声明式规则；Java 类字节码与 Mixin 热替换仍需重启游戏。
- `install-mod`/`registry-install` 仅做单包安装与可选 sha256 校验，不自动解析依赖树；`import-workshop` 只导入含 sheep `mod.json` 的 Workshop 项，官方 `mod.txt` 项由游戏/Steam 原生管理。
- 不提供原生 Linux 版或 macOS 入口；Linux 默认通过 Wine 运行 Windows 版游戏。含 `game.jar` 的构建在显式传入 `--linux-java` 时可改用原生 Linux Java 启动（`portable --linux-java` 同样支持），未传该参数时保持 Wine 行为。
