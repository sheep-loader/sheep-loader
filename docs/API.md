# Sheep API 0.6.0

0.2.1 把架构拆成 Fabric 风格的三层：

```text
sheep-loader (Agent)     加载器核心、统一类加载、SpongePowered Mixin、版本适配、数据覆盖
Mod Mixins               任意 mod 可直接写 @Mixin 修改游戏字节码
sheep-api (mod)          普通 mod，id sheep.api：事件、游戏访问、UI API
```

`sheep-api.jar` 由安装器自动复制到 `sheep-mod/sheep-api.jar`，和普通 mod 一样参与依赖解析与加载顺序。使用 API 的 mod 在 `mod.json` 中声明：

```json
"dependencies": { "sheep.api": "^0.6.0" }
```

---

## 1. 加载器入口与 Mixin

### 1.1 `ModInitializer`（`sheep.loader.api`）

```java
public final class MyMod implements sheep.loader.api.ModInitializer {
    @Override
    public void onLoad(sheep.loader.api.LoaderContext ctx) throws Exception {
        ctx.logger().info("loading " + ctx.mod().id());
        ctx.runOnMainThread(() -> { ... });
    }
}
```

`mod.json`：

```json
{
  "schema": 2,
  "id": "example.my_mod",
  "version": "1.0.0",
  "loaderApi": "^0.6.0",
  "game": ["aoh3-win32-*"],
  "dependencies": { "sheep.api": "^0.6.0" },
  "entrypoints": { "main": "com.example.MyMod" },
  "mixins": ["example.my_mod.mixins.json"]
}
```

`LoaderContext` 提供：`mod()`、`logger()`、`configDir()`、`loader()`、`runOnMainThread()`、`isModLoaded(id)`、`modInfo(id)`。

加载顺序：解析/校验 mod → 把代码 mod 的 jar 追加到系统类加载器 → 启动 Mixin 并注册所有 Mixin 配置 → 注册复合 Transformer（核心 Hook → Mixin）→ 按加载顺序执行所有 `ModInitializer.onLoad` → 构建数据/资源覆盖层。

- Mixin 配置和入口类均已注册后才执行入口；Mixin 配置或初始化失败会中止带 mod 启动并写日志（不会半加载运行）。
- `mod.json` 的 `game` 支持精确适配器 ID、`*` 与前缀通配符（如 `aoh3-win32-*`）。

### 1.2 底层 Mixin mod

不需要依赖 `sheep-api`，在 `mod.json` 里声明 `mixins`，jar 根部放 Mixin 配置：

```json
{
  "required": true,
  "minVersion": "0.8",
  "package": "com.example.mixin",
  "compatibilityLevel": "JAVA_8",
  "mixins": ["ExampleLifecycleMixin"],
  "injectors": { "defaultRequire": 1 }
}
```

```java
@Mixin(targets = "aoc.kingdoms.lukasz.jakowski.AA_Game")
public abstract class ExampleLifecycleMixin {
    @Inject(method = "create()V", at = @At("RETURN"))
    private void afterCreate(CallbackInfo ci) {
        // 直接修改游戏逻辑；没有入口类也可以
    }
}
```

支持 SpongePowered Mixin 0.15.5 + Mixin 0.8.7 的注解（`@Inject`、`@Redirect`、`@ModifyArg`、`@ModifyVariable`、`@Overwrite`、`@Accessor`、`@Invoker` 等）。使用 Mixin 的 mod 建议在 `mod.json` 的 `game` 中精确限定受支持版本；通配符只适合 API 级 mod。

当前构建的 `AA_Game`、`Game_Calendar`、`MenuManager`、`Game` 等类名未混淆，不需要 refmap。

---

## 2. sheep-api 核心

入口类：`sheep.api.SheepApiMod`（`ModInitializer`）。初始化后可使用：

| API | 说明 |
|---|---|
| `SheepApi.events()` | 类型化同步事件总线，`on(type, listener)`、`on(type, priority, listener)`、`post(event)` |
| `SheepApi.scheduler()` | `runOnMainThread(Runnable)`、`runLater(frames, task)`、`repeat(delay, interval, task)`、`Cancellable.cancel()` |
| `SheepApi.config("file.json")` | 读写 `sheep-mod/.sheep/config/sheep.api/file.json`；`ModConfig` 支持 typed getter/setter/save |
| `SheepApi.ui()` | UI 注册表（见下） |
| `SheepApi.calendar()` | 只读日历：`turn()`、`day()`、`month()`、`year()`、`gameSpeed()` |
| `SheepApi.game()` | `GameState`：`inMainMenu()`、`inGame()`、`currentViewId()` |
| `SheepApi.playerCivilization()` / `civilizations()` / `civilization(id)` | 文明句柄 |
| `SheepApi.provinces()` / `province(id)` | 省份句柄 |
| `SheepApi.isModLoaded(id)`、`modId()`、`loaderVersion()`、`adapterId()`、`gameRoot()`、`configDir()` | 运行环境信息 |
| `SheepApi.actions()` | 动作 API：宣战/白和/同盟/停战/互不侵犯/军事通行/保证/附庸、省份归属/控制/荒地、建造入队/完成/取消/拆除、招兵/解散军队、军队移动、关系设置、迁都、政府/稳定度/经济/省份修改、暂停/恢复/游戏速度/推进日期（主线程） |
| `SheepApi.hooks()` | 原始核心 Hook 订阅：`on(hook, listener)`、`onAny(listener)`，返回可关闭 `Subscription`；所有 Hook 同时以 `GameHookEvent(hook, args)` 广播到 EventBus |
| `SheepApi.content()` | `ContentLookup`：读取建筑、科技、事件、文明、省份及任意静态 List/Map 内容表 |
| `sheep.api.raw.Raw` | 任意反射逃生口：`getStatic/setStatic/callStatic/create/get/set/call`，读写任意字段、调用任意方法、构造任意类；安全版本 `getStaticSafe/callSafe/callStaticSafe` | |
| `SheepApi.resources()` | 读取 mod classpath 资源或经覆盖层的游戏文件字节/UTF-8 |
| `SheepApi.mods()` / `modInfo(id)` / `log()` | 已加载 mod 列表/元数据与日志器 |
| `SheepApi.armies()` / `armiesOf(id)` / `playerArmies()` | 军队查询（`Army` 句柄） |
| `SheepApi.diplomacy(civId)` / `atWar(a,b)` / `allied(a,b)` / `economy(civId)` | 外交/经济读取 |
| `Localization`（`sheep.api.i18n`） | 程序化翻译注册、locale 查找与 `{0}` 参数格式化（不修改原生 Bundle） |
| 语言覆盖（数据层） | mod 的 `lang/*.properties` 按 key 合并到游戏 `game/languages/Bundle*.properties`；格式见 `LANGUAGE_FORMAT.md` |

### 2.1 已实现事件

| 事件 | 触发方式 | 说明 |
|---|---|---|
| `LoaderReadyEvent` | sheep-api `ModInitializer` 完成 | 游戏窗口创建前 |
| `GameReadyEvent` | Mixin `AA_Game.create()V` RETURN | 主线程 |
| `FrameEvent(frame)` | Mixin `AA_Game.render()V` RETURN | 主线程，每帧 |
| `GameShutdownEvent` | Mixin `AA_Game.dispose()V` HEAD | 关闭时 |
| `DateChangedEvent(turn, day, month, year)` | Mixin `Game_Calendar.updateDateNextTurn()V` RETURN | 日期推进后 |
| `MonthChangedEvent(turn)` | Mixin `GameThread.updateNewMonth()V` RETURN | 月度更新后 |
| `YearChangedEvent(turn)` | Mixin `GameThread.updateNewYear()V` RETURN | 年度更新后 |
| `EconomyIncomeEvent(civId, income)` | Mixin `Game.getIncomeFromEconomy(I)F` RETURN | **可写**：`setIncome()` / `multiply()` 修改返回值 |
| `ScreenOpenEvent(id)` / `ScreenCloseEvent(id)` | 自定义替换界面激活/退出 | 主线程 |
| `NativeScreenChangedEvent(viewId, screenId)` | 原生 View ID 变化 | 未映射的 view `screenId` 为 null |
| `TurnEndEvent(days, turn, day, month, year)` | 核心 Hook `Game_Calendar.nextDays` HEAD | 游戏线程，回合推进前 |
| `TurnStartEvent(days, turn, day, month, year)` | 核心 Hook `Game_Calendar.nextDays` RETURN | 游戏线程，回合推进后 |
| `SaveGameEvent(before)` | 核心 Hook `SaveGameManager.Save_1` | 存档前后 |
| `LoadGameEvent(before)` | 核心 Hook `Menu_LoadSavedGame.loadAction` | 读档前后 |
| `MenuOpenEvent(screen, viewId)` / `MenuCloseEvent(screen, viewId)` | 核心 Hook `MenuManager.setViewID*` | 界面切换时 |
| `NativeElementClickEvent(rawMenu, rawElement, index, text, type)` | 核心 Hook `Menu.actionElement` HEAD | 原版菜单元素点击前，`element()` 返回 `NativeElement` |
| `WarDeclaredEvent(attacker, defender)` | 核心 Hook `DiplomacyManager.declareWar` 返回 true | 宣战确认后 |
| `PeaceMadeEvent(warKey)` | 核心 Hook `DiplomacyManager.whitePeace` 返回 true | 白和确认后 |
| `DiplomacyActionEvent(action, civA, civB)` | 核心 Hook 外交条约/同盟/通行/保证/附庸方法 | `action` 如 `alliance.add` |
| `BuildingQueuedEvent(provinceId, building, buildingId)` | 核心 Hook `Province.addBuildingConstruction` 返回 true | 建造入队 |
| `BuildingCompletedEvent(provinceId, building, buildingId)` | 核心 Hook `Province.addNewBuilding` HEAD | 建筑完成时（进入新建筑添加前） |
| `RecruitQueuedEvent(civId, provinceId, unitId, armyId)` | 核心 Hook `Civilization.recruitArmy` 返回 true | 招兵入队 |
| `ArmyMoveOrderedEvent(civId, from, to, armyKey, arg4, arg5)` | 核心 Hook `Civilization.newMove` 返回 true | 军队移动指令成功 |
| `ScenarioLoadedEvent(scenarioTag)` | 核心 Hook `MapScenarios.loadScenario_64` RETURN | 剧本数据加载完成时（新游戏/读档/剧本加载） |
| `NewGameStartedEvent(scenarioTag, playerCivId)` | 核心 Hook `NewGame.initNewGame` RETURN（新游戏路径） | 新游戏初始化完成、进入游戏时 |
| `SaveLoadedEvent(scenarioTag, playerCivId, saveKey)` | 核心 Hook `NewGame.initNewGame` RETURN（读档路径） | 存档加载并初始化完成时 |

监听器异常隔离；连续 5 次异常后该监听器被移除并写日志。

### 2.2 文明/省份访问（当前实现）

`sheep.api.game.Civilization`：

- 静态：`find(id)`、`all()`、`player()`
- 实例：`id()`、`name()`、`tag()`、`gold()`、`legacy()`、`manpower()`、`maxManpower()`、`monthlyIncome()`、`monthlyExpenses()`、`armyMaintenance()`、`regiments()`、`provinceCount()`、`provinces()`、`capitalProvinceId()`、`stabilityLost()`、`isAlive()`
- 0.5.1 新增：`governmentId()`、`diplomacyPoints()`、`regimentsLimit()`、`researchPerMonth()`、`balance()`、`capital()`、`diplomacy()`、`economy()`、`atWarWith()`、`allies()`、`isAtWarWith(id)`、`isAlliedWith(id)`
- 修改：`addGold(float)`、`setGold(float)`、`addManpower(double)`、`setManpower(double)`、`addDiplomacyPoints(float)`、`unwrap()`

`sheep.api.game.Province`：

- 静态：`find(id)`、`all()`
- 实例：`id()`、`ownerCivId()`、`occupiedByCivId()`、`wastelandLevel()`、`isWasteland()`、`income()`、`maintenance()`、`population()`、`baseDevelopment()`、`baseGrowthRate()`、`isCapital()`、`buildingsCount()`、`constructionCount()`、`devastation()`、`loot()`、`taxEfficiency()`、`manpowerEfficiency()`、`isUnderSiege()`、`siegeProgress()`、`unwrapProvince()`
- 0.5.1 新增：`name()`、`terrainId()`、`resourceId()`、`levelOfPort()`、`isSea()`、`isOccupied()`、`controllerCivId()`、`neighbors()`、`armies()`
- 修改：`setTaxEfficiency(float)`、`setDevastation(float)`、`setLoot(float)`

新增句柄：

- `sheep.api.game.Army`：`all()`、`inProvince(id)`、`ofCiv(civId)`、`playerArmies()`、`key()`、`civId()`、`provinceId()`、`morale()`、`regiments()`、`inMovement()`、`inBattle()`、`inRetreat()`、`unwrap()`。
- `sheep.api.game.Diplomacy`：`of(civId)`、`relationTo(id)`、`isAtWarWith(id)`、`isAlliedWith(id)`、`haveTruce/haveNonAggressionPact/haveMilitaryAccess/haveGuarantee(id)`、`atWarWith()`、`allies()`、`truces()`、`nonAggressionPacts()`、`militaryAccessPartners()`、`guarantees()`；静态 `atWar(a,b)`、`allied(a,b)`、`relation(a,b)`。
- `sheep.api.game.Economy`：`of(civId)`、`income()`、`expenses()`、`balance()`、`treasury()`、`armyMaintenance()`、`loansCost()`、`loansCount()`。
- `sheep.api.action.Actions`（`SheepApi.actions()`）：`declareWar`、`makePeace`、`addAlliance/removeAlliance`、`addTruce`、`addNonAggressionPact`、`addMilitaryAccess`、`addGuarantee`、`addVassal`、`addBuildingConstruction(provinceId, building, buildingId)`、`recruitArmy(provinceId, unitId, armyId, toArmyKey)`、`moveArmy(...)`、`addGold/setGold/addManpower`、`setTaxEfficiency/setDevastation/setLoot`、`setGameSpeed`、`pauseGame/resumeGame`。均为主线程反射封装，未实机回归前请按返回值和日志确认。

> 这些方法通过反射/适配名称访问游戏字段，只在当前两个受支持构建上验证过。所有修改必须在主线程进行。

---

### 2.3 Raw 任意访问、Hook 与内容表（0.5.1）

```java
// 读取/写入任意游戏字段
Object gameThread = Raw.gameThread();
boolean playing = (Boolean) Raw.get(gameThread, "play");
Raw.set(gameThread, "play", Boolean.FALSE);
Raw.call(gameThread, "updateSpeedPlus");

// 调用任意静态方法 / 构造对象
Object val = Raw.callStatic(Raw.CALENDAR, "getCurrentDate");
Object recruit = Raw.create("aoc.kingdoms.lukasz.map.army.ArmyRecruit", 1, 2, 3, "");

// 通用 Hook：任何核心 Hook 及原始参数
Hooks.Subscription sub = SheepApi.hooks().onAny((hook, args) -> {
    // hook 如 Hooks.TURN_AFTER / Hooks.WAR_DECLARED
});
SheepApi.events().on(GameHookEvent.class, e -> {
    String hook = e.hook(); Object[] args = e.args();
});

// 内容表
List<?> buildings = SheepApi.content().buildings();
List<?> events = SheepApi.content().events();
```

- `Raw` 失败时抛出带目标/参数的 `IllegalStateException`；需要容错时使用 `getStaticSafe`、`callStaticSafe`、`callSafe`。
- `Raw` 与 `GameReflect` 都自动查找父类成员，并支持基本类型与包装类型参数匹配。
- `sheep-api` 注册了 `GameHooks.onAny` 监听器：每个核心 Hook 都会先广播 `GameHookEvent`，已有的类型化事件继续保留。
- 新增强类型化原生元素包装：`NativeButton`、`NativeText`、`NativeSlider`（`NativeElement.wrap` 自动按类型返回），并可 `rawField(name)` / `setRawField(name, value)` / `hasNativeMethod(name)` 直接穿透原生对象。
- UI 增加 `SheepApi.ui().toast("message")` / `toast(message, frames)` 自动消失提示。

---

## 3. UI API（`sheep.api.ui`）

当前实现基于游戏自带的 libGDX Scene2D（`aoh3.exe` 内已有，不需要额外分发 UI 库），逻辑视口为 **1920×1080**（`FitViewport`，随窗口等比缩放）。

### 3.1 自定义 HUD/叠加层/模态层

```java
SheepApi.ui().addOverlay("mymod.hud", UiLayer.HUD, new UiOverlay() {
    @Override
    public Actor createActor(UiContext ctx) {
        Table panel = ctx.kit().panel();
        Label title = ctx.kit().title("My Mod");
        title.setColor(ctx.theme().accent);
        panel.add(title).row();
        panel.add(ctx.kit().label("Custom HUD overlay")).row();
        panel.pack();
        ctx.placeTopLeft(panel, 24f, 96f);
        return panel;
    }
});
```

- `UiLayer`：`HUD` → `WINDOW` → `MODAL` → `TOOLTIP` → `DEBUG`，绘制顺序与输入优先级固定。
- 存在 `MODAL` 层 overlay 时，自定义输入处理器消费全部输入，阻断原版 UI；关闭/隐藏该 overlay 后恢复。
- `removeOverlay(id)`、`hasOverlay(id)`、`overlayIds()`。
- `UiKit` 当前提供的控件工厂（Scene2D）：
  - `label`、`mutedLabel`、`title`、`button`、`column`、`panel`
  - `textField`、`checkBox`、`progressBar`、`slider`、`selectBox`、`scrollPane`、`window`
  - `skin()`、`theme()`、`color()`
- `UiTheme` 当前可改颜色字段：`background`、`panel`、`panelBorder`、`text`、`mutedText`、`accent`、`button`、`buttonHover`、`buttonPressed`、`danger`、`pad`。
  - 在注册 overlay/屏幕前修改 `SheepApi.ui().theme()` 会在 UI 初始化时生效。
- **中文字体/自定义 TTF**：`FontManager`（`sheep.api.ui`）提供 `loadFont(path, size)`、`loadFont(path, size, characters, incremental)`、`loadDefaultCjkFont(size)`、`loadClasspathFont(resource, size, chars)`；基于游戏自带 FreeType 运行时反射实现。可在 UI 初始化前设置主题：
  ```java
  SheepApi.ui().theme().useDefaultCjkFont(26); // 或 .useFont("game/fonts/你的字体.ttf", 24)
  ```
  或直接 `FontManager.loadFont(...)` 取得 `BitmapFont` 使用。加载失败会回退默认 `BitmapFont`（拉丁字形）。

### 3.2 整屏替换

```java
SheepApi.ui().screens().replace(ScreenIds.MAIN_MENU, new UiScreen() {
    @Override public ScreenId id() { return ScreenIds.MAIN_MENU; }
    @Override public Actor createActor(UiContext ctx) {
        Table root = new Table(ctx.kit().skin());
        root.setFillParent(true);
        root.setBackground(ctx.kit().skin().newDrawable("white", new Color(0.03f,0.05f,0.08f,0.92f)));
        root.add(ctx.kit().title("CUSTOM MAIN MENU"));
        return root;
    }
});

SheepApi.ui().screens().restore(ScreenIds.MAIN_MENU); // 恢复原版界面
```

- `ScreenRegistry`：`replace(ScreenId, UiScreenFactory|UiScreen)`、`restore(id)`、`isReplaced(id)`。
- **状态**：整屏替换/原生菜单压制为实验性功能；Mixin 已能成功注入 `MenuManager`，默认示例不启用，建议逐屏幕手动验证后再用于正式 mod。
- `ScreenIds` 提供了一批稳定逻辑屏幕名（`MAIN_MENU`、`NEW_GAME`、`SETTINGS`、`IN_GAME`、`IN_GAME_ESCAPE`、`IN_GAME_BUILDINGS`、`IN_GAME_BUDGET`、`IN_GAME_TECHNOLOGY_TREE` 等，完整列表见 `ScreenIds.java`），由 `sheep-api.mixins.json` 的 `MixinMenuManager` 映射。
- 当替换了当前原生屏幕时：
  - Mixin 在 `MenuManager.draw(SpriteBatch)`、`draw(SpriteBatch,int,int,int)`、`drawToast` 入口取消原版绘制；
  - `actionDown/actionMove/actionUp` 返回 false，原版按钮不响应；
  - 自定义屏幕绘制在原版之上，原生 UI 不显示。
- `UiScreen.captureAllInput()`：
  - `true`（默认）：全部输入交给自定义层，地图/原版输入完全阻断（适合主菜单、完整重写界面）；
  - `false`：只有被自定义控件消费的输入被拦截，其余输入继续到达游戏地图（适合重写 In-Game HUD）。
- 当前已映射的 View 来自 `MenuManager` 的公共整数字段；未列出的 View 可通过 `NativeScreenChangedEvent` 观察，后续可继续补充 `ScreenIds`。

### 3.3 原版 UI 元素桥接（基础版）

```java
NativeMenu menu = NativeUi.topMenu();
for (NativeElement el : menu.elements()) {
    el.setText(el.text() + " [mod]");        // 原版元素支持 setText 时生效
}
el.setVisible(false);
el.setPosition(x, y);
el.setSize(w, h);
el.click();                                  // 触发原版点击逻辑
menu.remove(index);                          // 或 add(rawMenuElement) / clear()
```

- `NativeUi`：`currentScreen()`、`activeMenus()`、`topMenu()`、`allElements()`。
- `NativeMenu`：`unwrap()`、`isVisible()/setVisible()`、`size()`、`element(i)`、`elements()`、`set(i, raw)`、`add(raw)`、`remove(i)`、`clear()`。
- `NativeElement`：`unwrap()`、`type()`、`x/y/width/height`、`setPosition`、`setSize`、`isVisible/setVisible`、`isClickable/setClickable`、`text/setText`、`isHovered`、`current/setCurrent`、`checkboxState/setCheckboxState`、`click()`、`rightClick()`。
- 当前是反射基础适配：可读写常见字段、替换/删除/追加原生元素；元素列表修改须在主线程且不在原版迭代期间进行（建议在 `GameReadyEvent` 后或自定义屏幕的 `update` 中）。
- typed wrapper（`NativeButton`、`NativeText` 等）尚未实现；元素点击已由核心 Hook 提供 `NativeElementClickEvent`（无悬停/右键/取消事件）。

---

## 4. 示例 mod

- `examples/example-code-mod.jar`（依赖 `sheep.api`）：记录生命周期/经济事件；添加自定义 HUD overlay；设置 `SHEEP_EXAMPLE_CUSTOM_MENU=1` 时可选注册实验性的自定义主菜单替换。
- `examples/example-mixin-mod.jar`（不依赖 `sheep.api`）：纯 Mixin mod，在 `AA_Game.create()` RETURN 注入日志。
- `examples/example-data-mod.jar`：覆盖层 JSON 补丁，将第一个政府名称改为 `Democracy (Sheep Mod)`。

把三个 jar 和安装器自动放置的 `sheep-api.jar` 一起放在 `sheep-mod/`，日志应包含：

```text
Registered Mixin config sheep-api.mixins.json from sheep.api
Registered Mixin config sheep.example.mixin.mixins.json from sheep.example.mixin
Mixin subsystem ready
Mod initializer finished: sheep.api 0.5.1 (sheep.api.SheepApiMod)
Game ready (mods active=4, mixin configs=2)
[example-mixin] raw Mixin injected into AA_Game.create() RETURN
[mod:sheep.example.hello] FrameEvent: frames=1
```

## 5. 当前未实现（规划中）

- 更细的游戏逻辑事件与动作：建筑花费/时间修正、战斗/围城、科技、AI 决策、完整动作集合、失败原子性回滚。
- 按 id 查询静态内容、地图/剧本 API、命令注册、自定义事件结果/地图模式。
- UI：主题继承与数据化、更多原生元素 typed 适配（`NativeButton` 等）、鼠标悬停/右键元素事件、原生 UI 修改的完整安全队列、Mod 设置页/主菜单按钮注册、脚本 UI。
- 热重载、脚本逻辑 mod。

完整目标清单见 `.opencode/plan/sheep-api-api-checklist.md`（项目外规划文件）。
