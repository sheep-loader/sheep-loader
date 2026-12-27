# Sheep Mod Loader 0.9.3 for Age of History 3

Fabric 风格的《文明时代 3 / Age of History 3》mod 加载器：

- **`sheep-loader`**：Java Agent、统一系统类加载、SpongePowered Mixin 0.15.5（Mixin 0.8.7）、版本适配器、数据/资源覆盖层、Steam 兼容处理。
- **Mixin mod**：任意 mod 可直接用 `@Mixin/@Inject/@Redirect/...` 修改游戏字节码，不需要依赖 `sheep-api`。
- **`sheep-api`**：普通 mod（id `sheep.api`），提供事件、文明/省份/日历访问、UI API（Scene2D overlay、整屏替换、原版 UI 元素桥接）。
- **全文件虚拟覆盖**：0.5.1 起除加载器自身 `sheep-mod/**`、`.sheep/**` 外，游戏目录下所有文件（含 `settings/`、`saves/`、`statistics/`、`jre/`、`aoh3.exe` 及 `selectedProvinces.txt` 等根目录文件）都可被 mod 整文件覆盖或打 JSON 补丁；原版文件本身只读、不写回磁盘，发行包不含任何游戏 class/资源/JRE。
- **双重许可证**：`GPL-3.0-or-later`（`LICENSE`）或经版权持有人书面授权的 `Sheep Authorized Closed-Source License`（`LICENSE-CLOSED-SOURCE.md`）；未授权闭源不被允许，下游闭源须另行取得授权。
- mod 目录：`./sheep-mod/`。

> **受支持的游戏构建（精确哈希）**
>
> 支持两种目录布局：旧版 fat jar `aoh3.exe`，以及 **Steam 新版 `game.jar` + `jre/`**（0.6.1 起）。
>
> | 构建 | 文件 | 大小 | SHA-256 | 适配器 |
> |---|---|---|---|---|
> | 2024-10-21 | `aoh3.exe` | 31,075,239 | `df18d075d69daa917696dbc1c39152310cd87a961786251dd64d656149af6153` | `aoh3-win32-20241021` |
> | 2024-10-25 | `aoh3.exe` | 28,748,676 | `7621b2a7874c507d5e1bd86ef0ff3edf017222e94e33fcd0eb37b94bbec5fecc` | `aoh3-win32-20241025` |
> | 2026-12-19（Steam） | `game.jar` | 22,480,739 | `d27fbd4db0c335be1e3ae532d06f1483984f22a9538c735b2d84f4773b5c496d` | `aoh3-win32-20261219` |
>
> 安装器/加载器自动识别 `game.jar`（优先）或 `aoh3.exe`；**22 个 Hook 目标类 / 67 条 Hook** 在三个构建上全部命中。其他版本会自动尝试 `AdapterGenerator`，必需 Hook 缺失则拒绝安装。

---

## 1. 发布包结构

```text
sheep-loader-0.9.3/
├─ install.bat / uninstall.bat      # Windows 安装/卸载
├─ install.sh  / uninstall.sh       # Linux（游戏由 Wine 运行）
├─ sheep-installer.jar              # GUI 管理器（双击）+ install/status/doctor/launch/check-update/gui 等命令
├─ payload/
│  ├─ loader/sheep-agent.jar        # 加载器核心（不含游戏文件）
│  ├─ api/sheep-api.jar             # sheep-api mod，安装到 sheep-mod/sheep-api.jar
│  ├─ lib/                          # Mixin/ASM 第三方运行库，安装到 sheep-mod/.sheep/lib/
│  └─ adapters/<exe-sha256>.json    # 版本适配规则
├─ docs/                            # API / API_COOKBOOK / MOD_FORMAT / PATCH_FORMAT / LANGUAGE_FORMAT / THIRD_PARTY
├─ README.md
└─ VERSION
```

> 发布包**不包含示例/测试 mod**，安装时也**不会安装**示例 mod；`sheep-mod/` 中默认只安装 API 必需的 `sheep-api.jar`。示例 mod 源码仍保留在源码仓库的 `examples/` 模块中，供开发和测试使用。

发布守卫 `scripts/verify-release.py` 会检查所有文件/apk/jar：拒绝游戏目录、`aoc/**`/`com/badlogic/**` 游戏类、图片/音频/字体等游戏资产；只允许白名单内的第三方运行库（`org/spongepowered/**`、`org/objectweb/asm/**`）。

---

## 2. 快速开始

### Windows

```bat
install.bat "D:\SteamLibrary\steamapps\common\Age of History 3"
```

或把发布包放到游戏目录（含 `aoh3.exe` 或 Steam `game.jar` 的层级）后双击 `install.bat`。安装器会把：

- 加载器安装到 `sheep-mod/.sheep/`（`loader/`、`lib/`、`adapters/`、`bin/`、`state.json`、`manifest.sha256`）；
- `sheep-api.jar` 作为普通 mod 安装到 `sheep-mod/sheep-api.jar`；
- 生成 `sheep-mod/.sheep/bin/` 下的 `sheep-play`、`sheep-play-debug`、`sheep-doctor`、`sheep-safe-mode`、`sheep-manager` 脚本（`.bat` / `.sh`）。

> Steam 新版（`game.jar` + `jre/`，无 `aoh3.exe`）：安装器会自动以 `game.jar` 的 SHA-256 选择适配器并在 `state.json` 记录 `launchFile`；启动脚本自动检测 `game.jar` 并用 `-cp game.jar aoc.kingdoms.lukasz.jakowski.desktop.DesktopLauncher` 启动。
> Linux 下通过 Wine 启动脚本同样支持 `game.jar`；正版 Steam 客户端运行时请保留 Steam 启动，或按需用脚本 + 已登录的 Steam。
- Windows 下也可直接双击 `sheep-installer.jar` 打开图形管理器；已安装后运行 `sheep-mod/.sheep/bin/sheep-manager.bat`（Linux 为 `.sh`）。

启动：

```bat
sheep-mod\.sheep\bin\sheep-play.bat          :: javaw，无控制台
sheep-mod\.sheep\bin\sheep-play-debug.bat    :: java，显示控制台/调试日志
sheep-mod\.sheep\bin\sheep-doctor.bat        :: 体检
sheep-mod\.sheep\bin\sheep-safe-mode.bat     :: 安全模式：禁用全部 mod/Mixin，排查启动崩溃
sheep-mod\.sheep\bin\sheep-manager.bat        :: 图形管理器（安装/更新、mod 启停/排序、日志、体检、启动）
```

诊断命令（系统 Java 或 `sheep-doctor` 使用的 `sheep-cli.jar` 均可）：

```bash
java -jar sheep-mod/.sheep/bin/sheep-cli.jar check-mod my-mod.jar --game-dir <游戏目录>
java -jar sheep-mod/.sheep/bin/sheep-cli.jar dump-overlay --game-dir <游戏目录> [--json]
java -jar sheep-mod/.sheep/bin/sheep-cli.jar explain-path game/Governments.json --game-dir <游戏目录>
```

安全模式 / 临时禁用单个 mod：

```bash
SHEEP_SAFE_MODE=1 "<游戏目录>/sheep-mod/.sheep/bin/sheep-play.sh"       # 禁用全部 mod
SHEEP_DISABLE_MODS=mod.a,mod.b "<游戏目录>/sheep-mod/.sheep/bin/sheep-play.sh"
```

Windows 可设置同名环境变量 `SHEEP_SAFE_MODE=1`、`SHEEP_DISABLE_MODS=mod.a,mod.b` 后运行 `sheep-play.bat`，或直接运行 `sheep-safe-mode.bat`。

`sheep-cli.jar` 还支持统一命令行参数（Linux 下可直接用系统 Java；Windows 用自带 `jre\bin\java.exe`）：

```bash
java -jar sheep-cli.jar launch --debug --game-dir <游戏目录>            # 通过脚本启动（--safe-mode / --disable-mod id / --disable-steam-api 可选）
java -jar sheep-cli.jar gui --lang zh_CN --game-dir <游戏目录>           # 打开图形管理器
java -jar sheep-cli.jar check-update --game-dir <游戏目录> [--force]    # 检查更新源
java -jar sheep-cli.jar gen-adapter <aoh3.exe|game.jar> [--output <adapter.json>] # 为未知/新版游戏自动生成适配器
```

更新检查默认不联网；配置更新源后启用（`-Dsheep.updateUrl=...`、环境变量 `SHEEP_UPDATE_URL` 或 `sheep-mod/.sheep/update-source.txt`），源返回 `{"version":"0.9.3","versionCode":903,"url":"...","notes":"..."}`，结果缓存 3 天。`versionCode` 是独立的单调递增数值代号（当前 `Adapter.VERSION_CODE = 903`，写入 `state.json`，`status`/`version` 可见）；有该字段时直接按数值大小判断更新，没有时回退 SemVer 逐段数字比较（`0.9.114514 < 0.10.1`）。

### Linux（Wine 运行 Windows 版游戏）

```bash
chmod +x install.sh uninstall.sh
./install.sh "/path/to/Age of History 3"
"/path/to/Age of History 3/sheep-mod/.sheep/bin/sheep-play.sh"
"/path/to/Age of History 3/sheep-mod/.sheep/bin/sheep-play-debug.sh"
"/path/to/Age of History 3/sheep-mod/.sheep/bin/sheep-doctor.sh"
./uninstall.sh "/path/to/Age of History 3" [--purge]
```

- 需要带 32/64 位支持的 Wine、`winepath`、X11/XWayland。
- 安装/doctor 脚本优先使用系统 Java 8+；没有系统 Java 时自动回退到 Wine 自带 Windows JRE（`SHEEP_INSTALLER_VIA=wine` 可强制）。
- 启动脚本始终通过 Wine 运行自带 `jre/bin/java.exe`；`SHEEP_WINE`、`WINEPREFIX`、`WINEDEBUG`、`SHEEP_DISABLE_STEAM`、`SHEEP_SAFE_MODE`、`SHEEP_DISABLE_MODS` 可覆盖。
- Steam 的“开始游戏”仍启动原版；带 mod 请走 `sheep-play` 入口。

诊断命令示例：

```bash
java -jar sheep-installer.jar doctor --game-dir "<game>"
java -jar sheep-installer.jar preflight --game-dir "<game>"
java -jar sheep-installer.jar report --game-dir "<game>" --output sheep-report.zip
java -jar sheep-installer.jar rollback --game-dir "<game>"      # 恢复上一版安装备份
java -jar sheep-installer.jar portable --game-dir "<game>" --payload "<release>/payload" [--dry-run]
```

Mod 开发/分发命令示例（详见 `--help`）：

```bash
java -jar sheep-installer.jar new-mod ./my-mod --id example.my_mod --type script
java -jar sheep-installer.jar install-mod ./my-mod.jar --sha256 <hex> [--force]
java -jar sheep-installer.jar registry-install my.mod --index registry-index.json
java -jar sheep-installer.jar import-workshop --game-dir "<game>"
java -jar sheep-installer.jar keygen --output-dir ./keys
java -jar sheep-installer.jar sign-mod ./my-mod.jar --key ./keys/sheep-private.key
java -jar sheep-installer.jar verify-mod ./my-mod.jar
```

游戏内按 **F10**（或主菜单 `Sheep` 工具栏 → **Mod Manager**）打开 Mod 管理器，可查看 mod、启停/上下调整加载顺序（下次启动生效）、筛选日志、运行 Self-Test、热重载 Data/Scripts。`SHEEP_DEV=1`（或 `-Dsheep.dev=true`）下 F11/F12 也可触发热重载。

### 默认安装与可选示例 mod

安装器只安装加载器本体、适配器和 API mod `sheep-api.jar`，**不会安装任何示例/测试 mod**，发布包中也不包含它们：

```text
sheep-mod/
├─ sheep-api.jar                  # sheep.api（API mod，必需）
└─ .sheep/                        # 加载器自身
```

首次启动日志应包含（未安装其他 mod 时）：

```text
Registered Mixin config sheep-api.mixins.json from sheep.api
Mixin subsystem ready
Mod initializer finished: sheep.api 0.9.3 (sheep.api.SheepApiMod)
Game ready (mods active=1, mixin configs=1)
FrameEvent: frames=1
```

如果确实需要示例 mod 做开发/调试，可在源码仓库中构建 `examples/` 下的模块并手动复制到 `sheep-mod/`；发布包和安装器不会提供或自动启用它们。

---

## 2.6 版本变更与源码仓库说明

- **0.6.1（Steam 正版支持）**：新增 `GameTarget` 自动识别 Steam `game.jar`（优先）或旧版 `aoh3.exe`；内置 `aoh3-win32-20261219` 适配器；安装器状态记录 `launchFile`；启动脚本/安装脚本自动适配 `game.jar`。
- **0.9.3（UI 输入、中文字体与宣战修复）**：修复自定义 UI 点击无反应（全屏图层 `Group` 改为 `Touchable.childrenOnly`，输入处理器每帧保活、多坐标映射兜底）；`UiTheme.fontPath` 未指定时默认加载游戏自带 CJK 字体，修复 Mod Manager 中文显示为方块；分辨率与屏幕分辨率明显不符时弹出模态确认框，选“是”保存配置并切换窗口分辨率，标题栏/边框小偏差不再误报；8218 窗口文案改为 `团协会-rainfall-8218不出品` 并支持任意左键/背景/OK/Esc/Enter/Space 关闭；修复宣战闪退（`onDeclareWarBefore` 注入描述符与 `SheepHooks` 不一致）并新增 Hook 调用签名回归校验。版本号、适配器、示例、文档、打包脚本与函数表站点同步到 **0.9.3**。
- **0.9.2（8218 彩蛋）**：新增隐藏元数据彩蛋：启用的 Mod 满足 `name` 为 `8218` 且带 `rainfall=true` 标记（支持布尔 `true`、字符串 `"true"`/`"1"`/`"yes"`、嵌套 `metadata.rainfall` 或任意字段值 `rainfall=true`）时，在 `GameReady` 后打开一个显示 `8218` 的居中模态窗口；安全模式/被禁用 Mod/其他名字不触发。版本号、适配器、示例、文档、打包脚本与函数表站点同步到 **0.9.2**。
- **0.9.1（版本同步、贡献要求与语言覆盖修复）**：PC 主仓库版本号从 0.9.0 同步到 0.9.1（`pom.xml`、加载器/API/安装器常量、适配器 `loaderApi`、示例、当前版本文档、打包脚本与函数表站点）；新增 `CONTRIBUTING.md`，明确大幅修改、核心加载器/Hook/Mixin 管线修改、路线修改前需通知 `sheep_mc`；修复 `OverlayEngine.affects()` 对 libGDX `I18NBundle` 无扩展名基础句柄（如 `game/languages/Bundle`）的覆盖检测，使 `Bundle.properties` / `Bundle_*.properties` 语言覆盖能被 locale 查找命中；无 API 签名变更，已有 `loaderApi: "^0.9.0"` mod 仍兼容。
- **0.9.0（1.0 就绪：自测/恢复、手机端 GUI、热重载与 mod 分发）**：
  - **自测与崩溃恢复**：内置 `SelfTest`（游戏内 Mod Manager 的 Self-Test 按钮或 `SheepApi.runSelfTest()`）写 `.sheep/reports/selftest-report.json`；加载器记录连续启动失败次数（`recovery.json`），连续 2 次失败后写 `recovery-needed`，`sheep-play`/`sheep-play-debug` 下次自动以安全模式启动并在成功后清除；安装升级前备份旧 `.sheep` 到 `.sheep/backup`，新增 `rollback` 命令恢复上一版；`doctor`/`report` 包含恢复与自测信息。
  - **手机端产品化**：`sheep-mobile-patcher` 新增独立 Swing GUI（无参数或 `gui` 启动）：选 APK/输出/keystore、检测兼容性、改包并签名、`pack-mod` 转换、打开密钥目录；手机端仓库版本线同步到 0.9.0。
  - **便携启动与开发闭环**：新增 `portable [--dry-run]`（缓存目录 `~/.sheep/portable/<sha12>/` 临时启动，不写入游戏目录，支持 Windows JRE / Linux Wine）；游戏内 Mod Manager 增加 Up/Dn 加载顺序调整、日志筛选、Self-Test、Reload Data/Scripts；`SHEEP_DEV=1`/`-Dsheep.dev=true` 绑定 F11/F12 热重载；新增 `SheepApi.reloadData/reloadScripts/reloadRules`；加载器支持 overlay 热替换；新增 `new-mod <dir> --type data|script|code|mixin` 脚手架。
  - **Mod 分发与签名**：`install-mod <path|url> [--sha256]`、`registry-install <id> [--index]`、`import-workshop`（Steam Workshop 2772750 中 sheep `mod.json` 项导入，官方 `mod.txt` 项报告由游戏原生管理）、`keygen` / `sign-mod` / `verify-mod`（RSA-2048 SHA256withRSA sidecar `.sheep.sig`，含文件清单哈希与密钥指纹）。
  - **声明式规则与脚本沙箱**：`mod.json` 的 `"rules": [...]` 由 `RuleEngine` 加载（事件、字段条件/操作符、概率、`cancel`、内置动作），详见 `docs/RULES.md` 与源码示例 `examples/example-rules-mod/`；脚本支持 `"scriptSandbox": true`（Nashorn ClassFilter 白名单）；无脚本时不创建 JS 引擎。
  - **性能与预检**：`EventBusImpl.hasListeners` 让无监听器时不再每帧分配 `FrameEvent`；`preflight` 校验解析后的 `.json` overlay 结果；`report` 新增 `workshop.txt`、恢复/备份/自测文件。
  - 发布包仍不包含、不安装任何示例/测试 mod；版本号 **0.9.0**。
- **0.8.5（数据/脚本工具链与大型玩法 API 补齐）**：
  - **脚本 mod（JavaScript / Nashorn）**：`mod.json` 可声明 `"scripts": ["scripts/main.js"]`（路径相对 mod 根目录），`sheep-api` 在 `LoaderReadyEvent` 前加载；提供 `Sheep` 门面（全部类型化事件/可取消事件、Hook、调度、独立配置、Actions、ContentLookup、UI、世界访问）；脚本错误隔离并写入 `[script:mod:file]` 日志；`scripts/` 不计入 overlay；新增 `docs/SCRIPTING.md` 与源码示例 `examples/example-script-mod/`（发布包不包含示例）。
  - **Overlay/补丁预检增强**：`OverlayEngine` 记录无效补丁/缺失基础文件/补丁应用失败诊断；`preflight` 输出诊断与多 mod 覆盖冲突；`doctor` 提示冲突数。
  - **大型玩法 Hook（67 条 / 22 个目标类）**：
    - AI：`AiUpdateEvent`（`AI_Manager.updateAll`）与 6 类可取消 `AiDecisionEvent`（建造/招兵/将领/核心宗教/移动/和平整编）；
    - 战斗：`BattleCreatedEvent`（`BattleManager.addBattle`）、`BattleUpdateEvent`（`Battle.updateBattle`）及 `BattleView`；
    - 和平条约：可取消 `PeaceTreatyEvent`（`PeaceTreaty.enforceDemands` 前）与 `PeaceTreatyView`（战争 key、双方、索要省份、赔款/附庸/改政府/改宗教/军通/羞辱/归还省份、分数等）；
    - 事件：`EventTriggerEvent`（`Event.runTriggers` 条件结果）、可取消 `EventOutcomeEvent`（`EventOption.executeOutcome` 前）。
  - **原生菜单按钮注入**：`NativeMenu.addButton(...)` 一次性注入、`NativeUi.addButton(ScreenId, ...)` 按界面持久注入（ASM 运行时生成 `Button` 子类 + 安全帧边界注入 + 回调注销）；新增生成器测试。
  - 版本保持 **0.8.5**（不升 1.0，等待实机验收）。
- **0.8.0（1.0 加固：诊断与游戏内管理器）**：
  - 新增 `sheep-installer.jar report [--output <zip>]`（别名 `bugreport`）与 GUI“导出诊断包”按钮：打包环境、status、doctor、overlay、mod 清单、state/config、日志尾部与适配器摘要，不含游戏文件/密钥；
  - 新增 `preflight` 命令：mod 解析/overlay 干跑校验与多 mod 覆盖同一目标的加载顺序冲突报告；`doctor` 也会提示冲突数；
  - 内置**游戏内 Mod 管理器**：主菜单 `Sheep` 工具栏 **Mod Manager** 或快捷键 **F10** 打开；查看 loader/API/adapter、已安装 mod、日志尾部；可勾选启停 mod（写入 `sheep-mod/config.json`，下次启动生效，`sheep.api` 锁定启用）；新增 `Ui.openModManager()/closeModManager()/isModManagerOpen()` 与 `SheepApi.sheepHome()`；
  - 新增 `docs/TESTING.md` 1.0 手动验收清单与 `docs/CHANGELOG.md`；`ModManagerData` 带单元测试。
- **0.7.1（发布包精简）**：安装器与发布包不再包含/安装默认示例测试 mod（发布包移除 `examples/`，`sheep-mod/` 默认仅安装 `sheep-api.jar`）；发布守卫拒绝出现 `examples/`。
- **0.7.0（sheep-api 全面增强）**：
  - 每 mod 独立配置 `SheepApi.config(modId, file)` / `configDir(modId)`；`ModConfig.save()` 失败抛出异常，新增 `trySave()`；
  - `ActionResult`：所有 `Actions` 返回结果对象（`ok/reason/error`），带参数校验、主线程检查与失败日志；修复 `cancelAllRecruits` 误报成功；
  - 事件总线支持 `Dispatch.MAIN_THREAD`、参数数组克隆、`Cancellable` 可取消事件；`Hooks.onCancellable`；
  - 新增 14 类玩法 Hook（宣战前/建造前/取消/拆除/招兵前/移动前/贷款/科技/省份归属与占领/右键/悬停/战斗起止/围城状态与进度/法案/事件决策），核心 Hook 总数 55；类型化事件覆盖战斗、围城、科技、贷款、法案、事件决策、省份归属/控制等；
  - 新增 `Hooks` 参数克隆、`GameHookEvent` 类型化读取器（long/float/double/boolean）；
  - `ContentLookup` 类型化包装与按 id/tag 查询：建筑/科技/事件/政府/宗教/法案/单位/军队/剧本；`Province` 补齐 `ProvinceData5`–`10` 与人口数据；
  - `Diplomacy` 补齐附庸/宗主/宿敌/防御条约/被保证/关系改善列表；`Civilization` 补齐科技、贷款（`LoanInfo`）与厌战度；`Economy` 增加贷款列表；
  - 性能：`Civilization.all`/`Province.all`/`Army.all` 按帧快照缓存，新增 `findByTag/findByName/findByKey/ownedBy/controlledBy`；
  - UI：`ScreenIds` 覆盖 Steam `MenuManager` 全部 165 个视图字段；新增快捷键 `Ui.keybindings()`、主菜单工具栏按钮 `Ui.menuButtons()`、Mod 设置页中心 `Ui.settings()`、确认/输入对话框；`NativeUi.enqueue()` 安全修改队列；原生元素右键/悬停与可取消点击事件；`NativeButton/NativeText/NativeSlider` 补全类型化方法；
  - 每 mod 资源读取 `LoaderContext.readResource` / `ResourceManager.readModBytes/readModUtf8/modResourceExists`；`Localization.currentLocale()` 读取游戏当前语言；`Scheduler` 新增 `submit`/`callOnMainThread`/按秒任务；修复 `ModConfig` 静默失败、`FontManager` 流泄漏、`TextFormat` 本地化格式；
  - libGDX 编译基线降到 1.10.0（Steam 运行时版本），兼容旧版 1.13.0；新增 `GameContractTest` 对三个游戏构建做反射契约校验；`HookTransformerTest`/`AdapterGeneratorTest` 在 0.7.0 时覆盖 16 个目标类 / 55 条 Hook（0.8.5 起已扩展到当前 22 个目标类 / 67 条 Hook）；详细说明见 `docs/API.md` 与 `docs/API_COOKBOOK.md`。
- **仅 PC 端**：本仓库只包含桌面端（Windows/Linux）加载器、API、安装器与桌面示例。手机端运行时/修改工具在**独立的私有仓库**开发，不在此仓库中。
- **共享核心**：`sheep-core` 模块承载 `OverlayEngine`、JSON 补丁、`ModResolver`、`GameHooks`、日志等纯 Java 核心；`sheep-loader`（Agent）与 `sheep-installer` 的 shaded jar 内嵌这些类，`sheep-api` 通过 `sheep-loader` 依赖使用它们。

### 获取 `runtime-libs/`（不随源码仓库提交）

`runtime-libs/` 中是第三方 Mixin/ASM jar，受各自许可证约束，不纳入源码仓库。运行 `scripts/package.sh` 前需先放入以下 6 个文件：

```text
runtime-libs/
├─ sponge-mixin-0.15.5.jar      # net.fabricmc:sponge-mixin:0.15.5+mixin.0.8.7
├─ asm-9.6.jar                  # org.ow2.asm:asm:9.6
├─ asm-tree-9.6.jar
├─ asm-commons-9.6.jar
├─ asm-util-9.6.jar
└─ asm-analysis-9.6.jar
```

获取方式（需要可访问 Maven Central 与 FabricMC Maven）：

```bash
cd sheep-loader-repo   # 仓库根目录
mkdir -p runtime-libs
mvn -q dependency:get -Dartifact=net.fabricmc:sponge-mixin:0.15.5+mixin.0.8.7
cp "$HOME/.m2/repository/net/fabricmc/sponge-mixin/0.15.5+mixin.0.8.7/sponge-mixin-0.15.5+mixin.0.8.7.jar" \
   runtime-libs/sponge-mixin-0.15.5.jar
for a in asm asm-tree asm-commons asm-util asm-analysis; do
  mvn -q dependency:get -Dartifact=org.ow2.asm:$a:9.6
  cp "$HOME/.m2/repository/org/ow2/asm/$a/9.6/$a-9.6.jar" runtime-libs/
done
```

也可以直接从本机已有的 0.9.3 发布包 `payload/lib/` 复制这 6 个 jar 到 `runtime-libs/`。详细依赖与许可证见 [docs/THIRD_PARTY.md](docs/THIRD_PARTY.md)。

## 3. 0.5.1 已实现能力

### 加载器

- `sheep.loader.api.ModInitializer` / `LoaderContext` / `ModInfo` / `LoaderInfo` / `SheepLogger`（加载器级最小入口）。
- 统一系统类加载：Agent 启动时用 `Instrumentation.appendToSystemClassLoaderSearch` 追加代码 mod jar；`sheep-agent.jar` 本身不再打包 Mixin/ASM，`.sheep/lib/` 下的 `sponge-mixin-0.15.5.jar`、`asm*-9.6.jar` 由 Agent 启动时追加。
- Mixin 子系统：自定义 `SheepMixinService`（`IClassProvider`/`IClassBytecodeProvider`/`IClassTracker`/`ITransformerProvider`）、`SheepGlobalPropertyService`、`SheepMixinServiceBootstrap`；`MixinBootstrap.init()` → 注册 `mod.json` 的 `mixins` 配置 → 推进 INIT/DEFAULT 阶段。
- 复合 `SheepTransformer`：类加载时先执行加载器核心 ASM Hook（文件覆盖、生命周期、Steam 兼容），再把结果交给 Mixin Transformer；出现 Mixin 异常时记录并在 `GameReady` 中止带 mod 启动，避免“看似加载实际未注入”。
- `mod.json` 新增 `mixins`（字符串或数组，配置必须位于代码 jar 根部）；`schema: 2`；`game` 支持精确值、`*`、前缀通配符（如 `aoh3-win32-*`）。
- 解析阶段校验：Mixin 配置资源存在、入口类存在（有入口时）、禁止 `sheep/loader/**` 和（除 `sheep.api` 外的）`sheep/api/**`、重复类冲突；代码 mod 初始化失败会中止启动并输出明确日志。
- 数据/资源覆盖层：**全部游戏相对路径可修改**（0.5.1 起不再限制顶层目录；除 `sheep-mod/**`、`.sheep/**` 外，包括 `settings/`、`saves/`、`statistics/`、`jre/`、`aoh3.exe` 与根目录文件）、整文件覆盖、宽松 JSON 补丁（`set/remove/merge/append`）、目录合并、JAR/目录 mod、依赖/排序/禁用；目录 mod 的 `mod.json`/`lib/`/`patches/`/`lang/` 与 JAR 的 `META-INF/`/`lib/`/`*.class` 不会被当作覆盖内容。详情见 [docs/PATCH_FORMAT.md](docs/PATCH_FORMAT.md)。
- **语言覆盖**：mod 的 `lang/<语言代码>.properties`（如 `lang/cn_sp.properties`、`lang/default.properties`）按 key 合并到 `game/languages/Bundle*.properties`，无需复制整份语言文件；支持 `civilizations/`、`loading/` 子 bundle、多 mod 按顺序叠加、覆盖已有 key 与追加新 key、保留原版注释/续行/CRLF 风格。详情见 [docs/LANGUAGE_FORMAT.md](docs/LANGUAGE_FORMAT.md)。
- 核心 Steam 兼容：Steam 客户端未运行（Wine 常见）或原生库失败时自动置 `SteamManager.initSteam=false` 并跳过原生 Steam/Workshop 初始化；Steam 运行时仍使用原逻辑。可用 `SHEEP_DISABLE_STEAM=1` 或 `-Dsheep.disableSteam=true` 强制关闭。
- **扩展核心 Hook（0.5.1）**：新增 ASM Hook 并由 `GameHooks`（`sheep.loader.api`）发布事件：回合推进前后（`Game_Calendar.nextDays`）、存档前后（`SaveGameManager.Save_1`）、读档前后（`Menu_LoadSavedGame.loadAction`）、原生界面切换（`MenuManager.setViewID` / `setViewIDWithoutAnimation`）、原版菜单元素点击（`Menu.actionElement`）、宣战（`DiplomacyManager.declareWar` 返回值确认）、白和（`whitePeace`）、外交条约/同盟/通行/保证/附庸、建造入队/完成、招兵入队、军队移动指令（`Civilization.newMove`）。所有 Hook 在两个受支持构建上通过离线 ASM 字节码校验。
- **新版游戏自动适配（0.5.1）**：`AdapterGenerator` 可分析任意 `aoh3.exe`：解析类文件校验 11 个 Hook 目标类与 35 个方法描述符，自动计算 exe/类哈希并生成 `aoh3-win32-auto-<sha12>` 适配器；安装器在 `payload/adapters/` 没有匹配项时自动生成并安装（必需 Hook 缺失会列出缺失类/方法并拒绝，可选 Hook 缺失会警告并禁用对应事件）；加载器和诊断 CLI/GUI 也支持读取 `sheep-mod/.sheep/adapters/<sha>.json` 或即时生成；新增 `gen-adapter <aoh3.exe> [--output <file>]` 命令。若最新版修改了核心类/方法签名，命令会明确报告需要适配的位置。
- **Mod 识别规则（0.5.1）**：`sheep-mod/` 直接子项只识别文件夹 mod（含 `mod.json`）和文件名以 `.jar` 结尾的 JAR mod；`xxx.jar.xxx`、`xxx.jar.bak`、`xxx.jar.disabled` 等带额外后缀的文件即使内含 `mod.json` 也不会被识别（`check-mod` 同样拒绝）。
- **图形管理器与体验（0.5.1）**：Swing `sheep-manager` GUI（安装/更新、mod 列表启停/上下移动排序、打开 sheep-mod 目录、普通/调试/安全模式启动、doctor、检查更新、日志页、诊断页、中/繁/英界面切换）；`sheep-installer.jar` 无参数或 `gui` 子命令启动。`sheep-cli` 增加 `launch`、`gui`、`check-update`、`--lang`、`--headless`、`--disable-mod`、`--debug`、`--safe-mode`、`--disable-steam-api`、`--game-path` 参数。
- **日志体验（0.5.1）**：`AgentMain` 启动时通过 `ConsoleCapture` 把游戏与加载器的 stdout/stderr 镜像到 `.sheep/logs/game-output.log`（保留原控制台输出）；`SheepLog` 增加 500 行环形缓冲 `recentLines()` 与可选彩色控制台（`SHEEP_LOG_COLOR=1` / `-Dsheep.log.color=true`）；原 `latest.log` 继续使用。
- **启动恢复与诊断（0.5.1）**：`doctor` 增加启动失败记录检测（`.sheep/last-failure.json`）、mod 解析问题、覆盖层统计；新增 `check-mod` / `dump-overlay` / `explain-path` 子命令；支持 `SHEEP_SAFE_MODE=1`（禁用全部 mod/Mixin，独立 `sheep-safe-mode` 启动脚本）和 `SHEEP_DISABLE_MODS=id1,id2` 临时禁用指定 mod；启动状态记录在 `.sheep/last-run.json`。
- 覆盖层索引会输出构建耗时；整文件覆盖保持按需解析，启动不再读取未使用的覆盖文件内容。

### `sheep-api`（当前实现范围）

> 0.9.3 当前文档与变更详见 [docs/API.md](docs/API.md)、[API_COOKBOOK.md](docs/API_COOKBOOK.md)、[RULES.md](docs/RULES.md) 及上方版本记录。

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
- 0.9.3 文档：`docs/API.md` 为完整接口参考，`docs/API_COOKBOOK.md` 为常见任务代码合集，`docs/SCRIPTING.md` 为 JavaScript 脚本 mod，`docs/RULES.md` 为声明式 JSON 规则，`docs/PLATFORMS.md` 为 PC/Android 平台能力矩阵，`docs/TESTING.md` 为 1.0 手动验收清单；离线函数表网页为 `site/sheep-api/index.html`（由 `scripts/generate-api-html.py` 生成）；mod 格式见 [docs/MOD_FORMAT.md](docs/MOD_FORMAT.md)；数据补丁见 [docs/PATCH_FORMAT.md](docs/PATCH_FORMAT.md)；语言覆盖见 [docs/LANGUAGE_FORMAT.md](docs/LANGUAGE_FORMAT.md)。

---

## 4. 验证记录

环境：Linux + Wine 11.23 + Xvfb + 自带 Windows JRE（2024-10-25 构建为 amd64 JRE 8u191；2024-10-21 构建为 x86 JRE 8u472）。

已验证：

- 单元测试（Maven）：loader + sheep-api 全部测试通过（JSON/补丁/依赖/覆盖层/全文件路径覆盖/SheepFiles/适配器/Mixin 配置校验/语言 properties 合并/EventBus 优先级与主线程分发/ModConfig 隔离与失败处理/Scheduler 帧与秒任务/ScreenIds 165 个映射/GameHooks 可取消与参数克隆/SheepCli/Hook 变换/新事件桥接/Localization/ActionResult/按 mod 资源读取/日志环形缓冲，以及新增 `GameContractTest` 对三个游戏构建的反射契约校验）。0.8.5 仅做主机侧单元测试与离线字节码校验，未启动游戏。
- 0.5.1 体验功能主机侧验证：`gui` 编译/打包通过；`check-update` 用本地 HTTP 更新源验证版本比较/URL/备注输出；安装脚本模板 bash 语法检查；未打开 GUI 实机交互测试。
- 离线字节码校验（不启动游戏）：`HookTransformerTest` 对 2024-10-21 / 2024-10-25 两个 `aoh3.exe` 以及 2026-12-19 Steam `game.jar` 中全部 22 个被 Hook 的目标类执行变换（含新增 `AI_Manager`、`BattleManager`、`Battle`、`PeaceTreaty`、`Event`、`EventOption` 等），并用 ASM `CheckClassAdapter` 校验通过。`AdapterGeneratorTest` 同时校验三个构建的 22 个目标类 / 67 条 Hook 全部命中。
- 反射契约校验（不启动游戏）：`GameContractTest` 使用 ASM 直接读取三个构建的 class 文件，检查 `sheep-api` 硬编码的所有类/字段/方法签名（含 165 个 `ScreenIds` 原生字段、内容表、外交/附庸、科技/贷款、战斗/围城/法案/事件决策、AI/和平条约/事件触发与结果、原生按钮构造等）；Steam 构建严格校验全部 `ScreenIds`，旧构建对新增视图字段按可选处理。
- CLI 主机侧验证：在本地游戏目录上执行 `dump-overlay`、`explain-path game/Governments.json`、`check-mod`（示例 data mod）、`doctor` 均返回预期结果；未启动游戏。
- 0.8.5 工具主机侧验证：`report` 成功生成诊断 zip 并核对 `report.txt`/`env.txt`/`status.txt`/`doctor.txt`/`overlay.txt`/`mods.txt`/`state/*`/`adapters/index.txt` 内容；`preflight` 返回 `Result: OK`；`doctor` 继续通过；`ModManagerDataTest` 通过（扫描/启停 config.json/日志尾部/拒绝覆盖损坏配置）；GUI 与报告按钮编译通过但未打开 GUI 交互测试；游戏内 Mod Manager 尚未实机显示。
- 语言覆盖主机侧验证（不启动游戏）：用 `LanguageProperties` 对真实 `Bundle.properties`、`Bundle_cn_sp.properties`、`civilizations/Bundle_cn_sp.properties` 做合并，所有原 key 均保留，覆盖 key 生效，新 key 正确追加。示例语言覆盖未做游戏内实机验证。
- 2024-10-25 构建通过 Wine + 新加载器启动：
  - 适配器 `aoh3-win32-20241025` 校验通过；`.sheep/lib` 的 Mixin/ASM 库加载成功；两个 Mixin 配置（`sheep-api.mixins.json`、`sheep.example.mixin.mixins.json`）注册并完成变换；
  - `sheep.api`、示例 API mod 初始化完成；无入口的纯 Mixin 示例 mod 成功注入 `AA_Game.create()` RETURN；
  - 事件 `LoaderReadyEvent`/`GameReadyEvent`/`FrameEvent` 由 `sheep-api` Mixin 正常触发；数据补丁应用并被 `FileManager.loadFile` 命中；
  - Steam 未运行时自动跳过原生初始化，未出现 `steamworks4j64.dll` 崩溃；
  - `MixinMenuManager` 注入成功；自定义 HUD 叠加层经实机截图确认显示在原版界面之上；`EconomyIncomeEvent` 在旧构建场景加载时实际触发；整屏替换/原生菜单压制 API 已实现并通过 Mixin 注入，但完整交互验收仍需后续手动验证，默认示例不启用。
- 2024-10-21 旧构建回归：加载器 0.2.0 + Mixin 子系统 + 示例 mod 通过启动验证（0.2.1 仅增加纯数据语言覆盖层，未再次启动游戏）。
- 0.5.1 新增功能（GUI 管理器、多语言界面、更新检查、日志捕获、CLI 参数、扩展核心 Hook、安全模式与启动恢复、诊断 CLI、sheep-api 新事件/访问器/动作/字体等）只做了主机侧单元测试、离线字节码校验、CLI 和本地 HTTP 更新源验证，**未启动游戏实机验证**（按约定不再自动启动游戏）。
- 0.5.1 发布包 SHA-256 见 `dist/sheep-loader-0.5.1-windows-linux.zip.sha256`。
- 0.8.5 新能力主机侧验证：Maven 53 个测试全部通过（新增 `ScriptRuntimeTest`：脚本清单读取、目录/JAR 脚本资源、Nashorn 注册事件并取消宣战；`NativeMenuButtonRegistryTest`：ASM 生成原生按钮子类并执行回调）；`HookTransformerTest`/`AdapterGeneratorTest` 覆盖三个构建的 22 个目标类 / 67 条 Hook；`GameContractTest` 扩充 AI/战斗/和平条约/事件触发与结果/原生按钮构造契约；`preflight` 实测能报告无效 JSON 补丁诊断与多 mod 加载顺序冲突；`examples/example-script-mod` 通过 `check-mod`；脚本运行时与原生按钮注入尚未实机验证。
- 0.9.0 主机侧验证：Maven 56 个测试全部通过（新增 `RuleEngineTest`、`SelfTestTest`、脚本沙箱/Nashorn 测试、ModManagerData 排序测试等）；CLI 实测 `new-mod` 四类型、`check-mod` 脚本/规则示例（0 overlay candidate）、`install-mod`/`registry-install`（含 sha256 校验拒绝）、`keygen`/`sign-mod`/`verify-mod`（篡改后验签失败）、`portable --dry-run`、安装备份/`rollback` 往返与 `doctor` 均符合预期；`preflight` 对非法 JSON 覆盖结果报错；`report` 包含 `workshop.txt`/恢复/备份/自测条目；手机端 `sheep-mobile-patcher` 测试通过（独立 GUI 编译通过，未在桌面/真机上点击验证）。
- 0.9.0 发布包 SHA-256 见 `dist/sheep-loader-0.9.0-windows-linux.zip.sha256`；Steam 正版目录 `Age_of_History_3_steam/` 已完成安装（`launchFile=game.jar`、`adapter=aoh3-win32-20261219`），`doctor` 返回 `Result: OK`；未自动启动游戏，Steam 版实机启动与新增 Hook/UI/脚本/规则/手机端功能实机交互待用户手动验证。
- 0.9.1 版本同步验证：Maven 58 个测试全部通过；加载器/API/安装器/适配器/示例/文档/函数表站点版本号统一为 0.9.1；未重新打发布包。
- 0.9.2 彩蛋验证：Maven 61 个测试全部通过；新增 `name="8218"` + `rainfall=true` 元数据解析、触发条件匹配和 8218 模态窗口 overlay 测试；版本号统一为 0.9.2；未重新打发布包。
- 0.9.3 修复验证：Maven 62 个测试全部通过；覆盖 UI 输入链修复、CJK 字体默认加载、分辨率提示、8218 文案/关闭逻辑、`GameReady` 自动触发集成测试，以及宣战 `NoSuchMethodError` 修复（`HookTransformerTest` 校验转换后字节码里所有 `SheepHooks` 静态调用签名）；已重新打包 0.9.3 并同步到两个工作区游戏目录。
- 安装/启动/doctor 流程未修改原版 `aoh3.exe`、`jre/`、`game/`、`gfx/`、`ui/`、`audio/`、`map/`、`settings/`；发布包通过 `verify-release.py`（无游戏文件/类/资产）。

---

## 5. 已知限制（0.9.3）

- 事件系统已覆盖生命周期、时间/经济、外交、建造、招兵、移动、军队、省份归属/控制、科技、贷款、战斗起止、围城状态/进度、法案、事件决策；更细的战斗内部过程、AI 决策和事件选项结果尚需额外 Hook/适配。
- 自定义 UI 未设置 `UiTheme.fontPath` 时默认加载游戏自带 CJK 字体（`game/fonts/NotoSansCJKkr-Regular.otf`，回退 `DOSGothic.ttf`），中文可正常显示；也可用 `ui.theme().useDefaultCjkFont(26)` / `useFont(path, size)` 指定其他字体或字号。0.9.3 未实机验证字体渲染与新增 UI 交互。
- 原版 UI 桥接仍是反射适配：`NativeMenu.add/remove` 等直接修改列表，应通过 `NativeUi.enqueue` 在主线程帧边界执行；`ScreenIds` 已映射 Steam 全部 165 个视图字段，旧 2024 构建缺失的新字段运行时会自动忽略。
- 核心 Hook 与 `Actions` 依赖游戏方法签名/字段反射；0.9.3 新增功能（自测/恢复、热重载、声明式规则、沙箱、便携启动、安装/签名工具、手机 GUI）尚未实机/真机回归，若某项失败应查看 `latest.log` 的 Hook/监听器错误，并用安全模式或 `SHEEP_DISABLE_MODS` 隔离。`GameContractTest` 会在构建期检查三个支持构建的反射目标。
- Mixin/入口类初始化失败会中止带 mod 启动（有意设计，避免 Mixin 半应用）；数据/解析级错误仍按 mod 隔离禁用。
- 已内置 2024-10-21 / 2024-10-25（`aoh3.exe`）与 2026-12-19 Steam `game.jar` 三个精确适配器；其他新版可用 `gen-adapter` 自动适配。Mixin 直接依赖游戏内部类名/方法，游戏更新后若签名变化需重新适配。
- 热重载仅覆盖数据/语言 overlay、脚本与声明式规则；Java 类字节码与 Mixin 热替换仍需重启游戏。
- `install-mod`/`registry-install` 仅做单包安装与 optional sha256 校验，不自动解析依赖树；`import-workshop` 只导入含 sheep `mod.json` 的 Workshop 项，官方 `mod.txt` 项由游戏/Steam 原生管理。
- 不提供原生 Linux 版或 macOS 入口；Linux 通过 Wine 运行 Windows 版游戏（`portable` 同样依赖 Wine）。

---

## 6. 构建

```bash
cd sheep-loader
mvn test                         # 单元测试
bash scripts/package.sh          # mvn package + 组装 dist/sheep-loader-0.9.3 + 发布守卫
```

模块：

| 模块 | 作用 |
|---|---|
| `sheep-loader` | Agent、Mixin 集成、核心 Hook、覆盖层、mod 解析、适配器资源 |
| `sheep-api` | API mod（事件/访问器/UI/Mixins） |
| `sheep-installer` | 安装/体检/卸载 + 启动脚本模板 |
| `examples/example-code-mod` | 依赖 sheep-api 的 API 示例（仅源码仓库，不随发布包分发） |
| `examples/example-mixin-mod` | 纯 Mixin 示例（仅源码仓库，不随发布包分发） |
| `examples/example-data-mod` | 数据补丁示例（仅源码仓库，不随发布包分发） |
| `runtime-libs/` | 打包进 `payload/lib/` 的 Mixin/ASM 运行库 |
| `adapters/` | 版本适配器 JSON |

第三方声明见 [docs/THIRD_PARTY.md](docs/THIRD_PARTY.md)。

---

## 7. License / 许可证

Copyright (C) 2026 sheep-loader 项目作者（版权持有人）

This program is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.

You should have received a copy of the GNU General Public License
along with this program.  If not, see <https://www.gnu.org/licenses/>.

本项目采用**双重许可证（Dual License）**，使用者可任选其一，但闭源选项**必须事先取得授权**：

1. **GPL-3.0-or-later**（GNU 通用公共许可证第 3 版或更高版本），完整条款见根目录 `LICENSE`。
2. **Sheep Authorized Closed-Source License（授权闭源许可）**，完整条款见根目录 `LICENSE-CLOSED-SOURCE.md`：
   - **必须取得版权持有人（sheep-loader 项目作者）的事前书面授权**，才可闭源使用、修改、分发，无需公开源码；
   - 必须保留版权声明并按要求署名（如 `Based on sheep-loader` + `Copyright (C) 2026 sheep-loader 项目作者`）；
   - 授权仅限被授权方本人，**不自动传给下游**；下游如要闭源必须自行另行取得版权持有人的书面授权；
   - 下游没有取得书面授权而继续分发/修改的，**必须遵守 GPL-3.0-or-later 进行开源**，不得闭源再分发；
   - 没有书面授权的主体不能选择该闭源许可，只能使用 GPL-3.0-or-later。

第三方运行库（SpongePowered Mixin、ASM）与编译期依赖 libGDX 仍遵循各自许可证，详见 `docs/THIRD_PARTY.md`。
