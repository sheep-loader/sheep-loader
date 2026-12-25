# Sheep API Cookbook（0.7.0）

以下片段均假定 mod 在 `mod.json` 中依赖 `"sheep.api": "^0.7.0"`，并在 `ModInitializer.onLoad(LoaderContext ctx)` 中注册。

## 1. 按 mod 隔离的配置

```java
ModConfig cfg = SheepApi.config(ctx.mod().id(), "config.json");
boolean enabled = cfg.getBoolean("enabled", true);
if (!cfg.data().containsKey("enabled")) {
    cfg.set("enabled", true).set("interval", 120).save();
}
```

- 文件位于 `sheep-mod/.sheep/config/<modId>/config.json`。
- `SheepApi.config("config.json")` 只用于 `sheep.api` 自身配置，其他 mod 不要使用。
- `save()` 失败会抛出 `IllegalStateException`；不想处理异常时用 `trySave()`。

## 2. 读取本 mod 的资源（不再与其他 mod 冲突）

```java
byte[] icon = ctx.readResource("assets/icon.png");       // 仅本 mod 的 jar/目录
String json = new String(ctx.readResource("data/table.json"), StandardCharsets.UTF_8);

// 或通过 ResourceManager 读取指定 mod（含其他 mod 的公开资源）
String other = SheepApi.resources().readModUtf8("some.other.mod", "lang/en.properties");
```

## 3. 可取消事件（before hook）

```java
SheepApi.events().on(WarDeclareEvent.class, e -> {
    if (e.attackerCivId() == SheepApi.game().playerCivId()
            && SheepApi.civilization(e.defenderCivId()).tag().equals("ZZZ")) {
        e.cancel(); // 阻止这次宣战
        SheepApi.ui().toast("Alliance treaty forbids this war");
    }
});

SheepApi.events().on(BuildingQueueEvent.class, e -> {
    if (!allowed(e.provinceId(), e.building())) e.cancel();
});
SheepApi.events().on(RecruitEvent.class, e -> { if (e.unitId() == 99) e.cancel(); });
SheepApi.events().on(ArmyMoveEvent.class, e -> { if (forbidden(e)) e.cancel(); });
SheepApi.events().on(ProvinceOwnerChangeEvent.class, e -> { if (locked(e.provinceId())) e.cancel(); });
SheepApi.events().on(NativeElementClickEvent.class, e -> {
    if ("Quit".equals(e.text())) e.cancel();
});
```

## 4. 监听玩法事件

```java
SheepApi.events().on(BattleStartedEvent.class, e -> log("battle in " + e.provinceId()));
SheepApi.events().on(SiegeProgressEvent.class, e -> log("siege " + e.progress()));
SheepApi.events().on(TechnologyResearchedEvent.class, e -> log("tech " + e.techId()));
SheepApi.events().on(LawAdoptedEvent.class, e -> log("law " + e.lawId()));
SheepApi.events().on(EventDecisionEvent.class, e -> log("option " + e.optionIndex()));
SheepApi.events().on(LoanTakenEvent.class, e -> log("loan civ=" + e.civId()));

// 用 Dispatch.MAIN_THREAD 把游戏线程事件切回主线程处理（例如改 UI）
SheepApi.events().on(TurnEndEvent.class, Dispatch.MAIN_THREAD, e -> {
    SheepApi.ui().toast("Turn end: " + e.year() + "-" + e.month() + "-" + e.day());
});

// 通用观察任意当前/未来核心 Hook
SheepApi.hooks().onAny((hook, args) -> { ... });
Hooks.Subscription cancelSub = SheepApi.hooks().onCancellable(Hooks.WAR_DECLARE_BEFORE, (hook, args) -> {
    return shouldVeto(args);
});
```

## 5. 动作 API 与错误处理

```java
ActionResult r = SheepApi.actions().addGold(playerId, 500f);
if (!r.ok()) {
    SheepApi.log().warn("addGold failed: " + r.reason());
}
SheepApi.actions().takeLoan(playerId).reason();
SheepApi.actions().setActiveResearch(playerId, 12);
SheepApi.actions().declareWar(a, b).ok();
SheepApi.actions().setVassalTributeLevel(lord, vassal, 2);
```

- 所有动作必须在主线程调用；否则返回 `ok=false, reason="must be called on the game main thread"`。
- `cancelAllRecruits` 现在只有在游戏方法实际调用成功时才返回 `ok=true`。

## 6. 主线程调度

```java
// 从后台线程投递并等待结果（不要在游戏线程上阻塞等待主线程）
Future<Integer> f = SheepApi.scheduler().callOnMainThread(() -> SheepApi.provinces().size());
// 主线程上立即执行
int n = SheepApi.scheduler().submit(() -> SheepApi.provinces().size()).get();

SheepApi.scheduler().runLaterSeconds(2.5, () -> SheepApi.ui().toast("2.5s later"));
SheepApi.scheduler().repeatSeconds(1.0, 5.0, this::pollSomething);
```

## 7. 类型化内容查询

```java
ContentLookup content = SheepApi.content();

BuildingType farm = content.buildingById(3);
if (farm != null) log(farm.name() + " cost lvl0=" + farm.costGold()[0]);

TechnologyType tech = content.technologyById(7);
TechnologyType byIndex = content.technologyTypes().get(7);
log(tech.name() + " cost=" + tech.researchCost());

EventDefinition ev = content.eventById("my_event_id");
for (ScenarioInfo s : content.scenarios()) {
    if ("1440".equals(s.tag())) log(s.name() + " by " + s.author());
}
GovernmentType gov = content.governmentById(SheepApi.playerCivilization().governmentId());
ReligionType rel = content.religionById(0);
LawType law = content.lawById(1);
ArmyType unit = content.armyType(0, 0);
```

`ContentObject` 还提供 `field(name)`、`intField/floatField/booleanField/stringField`、`call/callSafe`，便于访问未包装字段。

## 8. 文明 / 省份 / 外交 / 军队

```java
Civilization civ = SheepApi.playerCivilization();
civ.warWeariness();
civ.hasTechnology(4);
civ.loans().size();
for (LoanInfo loan : civ.loans()) log(loan.remainingValue() + " due turn " + loan.expiresTurn());

Province p = SheepApi.province(10);
Object raw5 = p.data5();          // ProvinceData5..10 + populationData()
for (Province mine : Province.ownedBy(civ.id())) { ... }

Diplomacy d = civ.diplomacy();
for (VassalInfo v : d.vassals()) log(v.civId() + " tribute=" + v.tributeLevel());
int lord = d.overlordCivId();
d.rivals(); d.defensivePacts(); d.guaranteedBy();

Army army = Army.findByKey("some-key");
if (army != null) SheepApi.actions().moveArmy(army.key(), 42);
```

## 9. UI：快捷键、按钮、设置页、对话框

```java
Ui ui = SheepApi.ui();

ui.keybindings().bind(Input.Keys.F8, () -> ui.toast("F8"));
ui.menuButtons().add("mymod.about", "My Mod", () -> ui.toast("Hello!"));

ui.settings().register(ctx.mod().id(), "My Mod Settings", new SettingsPage() {
    @Override public Actor createActor(UiContext c) {
        ModConfig cfg = SheepApi.config(ctx.mod().id(), "config.json");
        Table panel = c.kit().panel();
        panel.add(c.kit().title("My Mod")).left().row();
        panel.add(c.kit().checkBox("Enabled", cfg.getBoolean("enabled", true), v ->
                cfg.set("enabled", v).save())).left().row();
        panel.add(c.kit().button("Reset", () -> {
            c.kit().showConfirmDialog("Reset", "Restore defaults?", "Reset", "Cancel",
                    () -> { cfg.set("enabled", true).save(); },
                    null);
        })).left().row();
        return panel;
    }
});
```

> `UiKit`/`UiContext` 只在首个 UI 帧后可用；在 `UiOverlay.createActor`、`SettingsPage.createActor` 或 `GameReadyEvent` 之后的主线程回调里通过 `ctx.kit()` 获取。

## 10. 原版 UI 安全修改

```java
NativeUi.enqueue(() -> {
    NativeMenu menu = NativeUi.topMenu();
    if (menu == null) return;
    for (NativeElement el : menu.elements()) {
        if (el.text().contains("Continue")) el.setText("Continue [mod]");
    }
});

NativeUi.enqueue(() -> {
    // NativeMenu.add/remove/set/clear 也可以放在这里
});

SheepApi.events().on(NativeElementHoverEvent.class, e -> {
    if (!e.isNone()) log("hover " + e.text());
});
SheepApi.events().on(NativeElementRightClickEvent.class, e -> {
    if ("Province".equals(e.text())) e.cancel();
});
```

修改原生列表/元素不要在游戏绘制或原版 `actionElement` 迭代内部直接执行；使用 `NativeUi.enqueue` 会延迟到下一帧 `UiRuntime.onFrame`（主线程安全边界）再运行。

## 11. 本地化

```java
Localization.register("cn_sp", "mymod.greet", "你好，{0}！");
Localization.register("mymod.greet", "Hello, {0}!");
String msg = Localization.format("mymod.greet", civ.name());
String locale = Localization.currentLocale(); // 自动读取游戏当前语言
```

## 12. 直接使用 Mixin（可选）

需要修改 API 未覆盖的字节码时，仍可在同一 mod 中提供 Mixin 配置；`sheep-api` 的事件系统与 Mixin 可共存。参见 `docs/API.md` 1.2。
