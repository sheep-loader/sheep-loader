[中文](API.md) | [English](API.en.md)

# Sheep API 0.9.7

> The public Java API has been frozen since **0.9.3**, and 1.0.0 contains no breaking changes; `mod.json` switched hard to the Fabric-style **`schemaVersion: 3`** in **0.9.5**; for `depends.sheeploader` / `depends["sheep.api"]` syntax spanning 0.9.0+ / 1.0+ and migration rules, see the [API stability guide](API_STABILITY.en.md); for the complete format see the [Mod format](MOD_FORMAT.en.md).
> For the platform capability matrix (PC vs Android, script/Mixin/native button/real-device verification status), see the [Platform capability matrix](PLATFORMS.en.md); for the function table page, see `site/sheep-api/index.html`.

`sheep-api` uses a three-layer structure similar to Fabric:

```text
sheep-loader (Agent)     loader core, unified class loading, SpongePowered Mixin, version adaptation, data overlays, core hooks
Mod Mixins               any mod can directly write @Mixin to modify game bytecode
sheep-api (mod)          normal mod, id sheep.api: events, game access, actions, content lookup, UI API
```

`sheep-api.jar` is copied automatically by the installer to `sheep-mod/sheep-api.jar` and participates in dependency resolution and load order like any normal mod. Mods using the API declare in `mod.json`:

```json
"depends": { "sheep.api": ">=0.9.0, <2.0.0" }
```

---

## 1. Loader Entry Points and Mixin

### 1.1 `ModInitializer` (`sheep.loader.api`)

```java
public final class MyMod implements sheep.loader.api.ModInitializer {
    @Override
    public void onLoad(sheep.loader.api.LoaderContext ctx) throws Exception {
        ctx.logger().info("loading " + ctx.mod().id());
        ctx.runOnMainThread(() -> { ... });
    }
}
```

`mod.json`:

```json
{
  "schemaVersion": 3,
  "id": "example.my_mod",
  "version": "1.0.0",
  "environment": "pc",
  "depends": {
    "sheeploader": ">=0.9.0, <2.0.0",
    "sheep.api": ">=0.9.0, <2.0.0"
  },
  "entrypoints": {
    "main": ["com.example.MyMod"]
  },
  "mixins": [
    { "config": "example.my_mod.mixins.json", "environment": "pc" }
  ]
}
```

`LoaderContext` provides: `mod()`, `logger()`, `configDir()` (dedicated directory `sheep-mod/.sheep/config/<modId>/`), `loader()`, `isMainThread()`, `runOnMainThread()`, `isModLoaded(id)`, `modInfo(id)`, `readResource(relativePath)` / `hasResource(relativePath)` (reads only resources inside this mod's jar/directory, rejecting leading `/` absolute paths and `..` to avoid same-name resource conflicts between mods).

- **On-demand embedded code execution (`custom.sheep.embeddedCode`)**: if `mod.json` explicitly declares `embeddedCode` (PC `.jar` / Android `.dex`) under `custom.sheep`, `ctx.hasEmbeddedCode()` returns true; the Mod calls `ctx.runEmbeddedCode(args...)` when needed to execute the declared `entry`/`method` static method (`method(String[])` or `method()`, returning the method's return value). The loader **never executes it automatically**; calling it when undeclared or when the current platform lacks the corresponding file throws. See the embedded code section of the [Mod format](MOD_FORMAT.en.md) for the format and declaration example.

Load order: resolve/validate mods → append code mod jars (including nested JARs) to the system class loader → start Mixin and register all active Mixin configs → register the composite transformer (core hooks → Mixin) → **register all enabled Mods and their `LoaderContext` first, then run `ModInitializer.onLoad` for all entrypoint classes (`main` + platform keys) in load order** → build data/resource overlays.

- Entrypoints run only after Mixin configs and entrypoint classes are registered; Mixin config or initialization failure aborts modded startup and logs an error (no half-loaded run).
- `mod.json` platform filtering uses `environment` (`"*"` / `"pc"` / `"android"`); the loader no longer filters Mods by game build version, and adapters are only used for Hook selection and bytecode adaptation.

### 1.2 Low-Level Mixin Mods

No dependency on `sheep-api` is required: declare `mixins` in `mod.json` and place the Mixin config at the jar root:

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

Supports SpongePowered Mixin 0.15.5 + Mixin 0.8.7 annotations (`@Inject`, `@Redirect`, `@ModifyArg`, `@ModifyVariable`, `@Overwrite`, `@Accessor`, `@Invoker`, etc.). Class names such as `AA_Game`, `Game_Calendar`, `MenuManager`, and `Game` in current builds are unobfuscated, so no refmap is needed.

---

## 2. sheep-api Core

Entry class: `sheep.api.SheepApiMod`. Once initialized, the following are available:

| API | Description |
|---|---|
| `SheepApi.events()` | Typed synchronous event bus; `on(type, listener)`, `on(type, priority, listener)`, `on(type, Dispatch.MAIN_THREAD, listener)`, `on(type, priority, dispatch, listener)`, `post(event)`; listener exception isolation (removed after 5 consecutive failures) |
| `SheepApi.scheduler()` | `runOnMainThread(task)`, `submit(Callable)` / `callOnMainThread(Callable)` returning `Future`, `runLater(frames, task)`, `repeat(delay, interval, task)`, `runLaterSeconds(seconds, task)`, `repeatSeconds(...)`, `Cancellable.cancel()`, `clear()` |
| `SheepApi.configDir()` / `SheepApi.config(file)` | `sheep.api`'s own config directory/file (kept for compatibility) |
| `SheepApi.configDir(modId)` / `SheepApi.config(modId, file)` | **Per-mod isolated** config directory/file: `sheep-mod/.sheep/config/<modId>/<file>`; both `modId` and `file` validate path traversal, absolute paths, and path separators |
| `SheepApi.sheepHome()` | Mod root directory (usually `<gameDir>/sheep-mod`) |
| `SheepApi.isMainThread()` | Whether the current thread is the main thread |
| `SheepApi.ui()` | UI registry (see below) |
| `SheepApi.calendar()` | Calendar: `turn()`, `day()`, `month()`, `year()`, `hour()`, `gameSpeed()`, `nextDays(int)` |
| `SheepApi.game()` | `GameState`: `inMainMenu()`, `inGame()`, `currentViewId()`, `scenarioId()`, `difficultyId()`, `sandbox()`, `spectatorMode()`, `fogOfWar()`, `playerCivId()` |
| `SheepApi.playerCivilization()` / `civilizations()` / `civilization(id)` | Civilization handles; `Civilization.findByTag(tag)` / `findByName(name)` |
| `SheepApi.provinces()` / `province(id)` | Province handles; `Province.ownedBy(civId)` / `controlledBy(civId)` |
| `SheepApi.actions()` | Actions API; all return `ActionResult` (see 2.3) |
| `SheepApi.hooks()` | Raw core Hook subscriptions: `on(hook, listener)`, `onCancellable(hook, listener)`, `onAny(listener)`; argument arrays are copied before passing to listeners |
| `SheepApi.methodHooks()` | Generic method-level Hook registration/index/capability queries (`MethodHooks`, see §8.1) |
| `SheepApi.saveData(modId)` | Save-slot and per-mod isolated sidecar JSON data (`SaveData`, see §8.3) |
| `SheepApi.mapView()` / `MapView` | Map camera coordinates, zoom, visible bounds, and map draw hooks (see §8.5) |
| `SheepApi.editor()` / `ScenarioEditor` | Current scenario editor object access, custom page/entry attachment, and editor sidecar data (see §8.6) |
| `SheepApi.ufms()` / `Ufms` | Reserved UFMS command, identity/order, time, and snapshot interfaces (see §8.7) |
| `SheepApi.content()` | Content lookup/typed wrappers (see 2.5) |
| `SheepApi.armies()` / `armiesOf(id)` / `playerArmies()` | Army queries; `Army.findByKey(key)` |
| `SheepApi.diplomacy(civId)` / `atWar(a,b)` / `allied(a,b)` / `economy(civId)` | Diplomacy/economy reads |
| `SheepApi.resources()` | Classpath / overlay / **per-mod isolated** resource reads: `readModBytes(modId, path)`, `readModUtf8`, `modResourceExists` |
| `SheepApi.mods()` / `modInfo(id)` / `log()` | Loaded mod list/metadata and logger |
| `Localization` (`sheep.api.i18n`) | Programmatic translation registration, locale lookup (forced value → `sheep.locale` → game `SettingsManager.LANGUAGE_TAG`/`LanguageManager` → JVM locale), and `{0}` argument formatting |
| Language overrides (data layer) | Mod `lang/*.properties` merged by key into game `game/languages/Bundle*.properties`; see the [Language override format](LANGUAGE_FORMAT.en.md) |

### 2.1 Events

`EventBus` executes synchronously on the firing thread by default; `Dispatch.MAIN_THREAD` posts listeners to the main-thread queue when fired from a non-main thread. Event object arguments are copied so listeners do not contaminate each other.

#### Lifecycle and Time

| Event | Trigger | Thread/Notes |
|---|---|---|
| `LoaderReadyEvent` | sheep-api initialization complete | Before game window creation |
| `GameReadyEvent` | Mixin `AA_Game.create()V` RETURN | Main thread |
| `FrameEvent(frame)` | Mixin `AA_Game.render()V` RETURN | Main thread, every frame |
| `GameShutdownEvent` | Mixin `AA_Game.dispose()V` HEAD | On shutdown |
| `DateChangedEvent(turn, day, month, year)` | Mixin `Game_Calendar.updateDateNextTurn()V` RETURN | After date advances |
| `MonthChangedEvent(turn)` / `YearChangedEvent(turn)` | Mixin `GameThread.updateNewMonth/Year()V` RETURN | After monthly/yearly update |
| `TurnEndEvent(days, turn, day, month, year)` | Core Hook `Game_Calendar.nextDays` HEAD | Game thread, before turn advance |
| `TurnStartEvent(...)` | Core Hook `Game_Calendar.nextDays` RETURN | Game thread, after turn advance |
| `EconomyIncomeEvent(civId, income)` | Mixin `Game.getIncomeFromEconomy(I)F` RETURN | **Writable**: `setIncome()` / `multiply()` |
| `SaveGameEvent(before)` / `LoadGameEvent(before)` | Core Hook `Save_1` / `loadAction` | Before/after save/load |
| `ScenarioLoadedEvent(tag)` / `NewGameStartedEvent(tag, playerCivId)` / `SaveLoadedEvent(tag, playerCivId, saveKey)` | Core Hook | Scenario/new game/save load complete |

#### UI Events

| Event | Description |
|---|---|
| `ScreenOpenEvent(id)` / `ScreenCloseEvent(id)` | Custom replacement screen activated/exited (main thread) |
| `NativeScreenChangedEvent(viewId, screenId)` | Native View ID changed; `screenId=null` when unmapped |
| `MenuOpenEvent(screen, viewId)` / `MenuCloseEvent(screen, viewId)` | Native screen switched |
| `NativeElementClickEvent(rawMenu, rawElement, index, text, type)` | **Cancellable**: `element()` returns `NativeElement`; `cancel()` blocks native click logic |
| `NativeElementRightClickEvent(...)` | **Cancellable**: before native right-click action |
| `NativeElementHoverEvent(rawMenuManager, rawElement, text, type)` | When the hovered native element changes (`element()==null` when leaving) |

#### Cancellable (Before) Events

Implement `Cancellable` (`isCancelled()` / `cancel()`); after a client calls `cancel()`, the core Hook returns early and blocks the original game method:

| Event | Hook / Game Method | Fields |
|---|---|---|
| `WarDeclareEvent` | `DiplomacyManager.declareWar(int,int,boolean,List,boolean)` ENTRY | `attackerCivId()`, `defenderCivId()` |
| `BuildingQueueEvent` | `Province.addBuildingConstruction(int,int)` ENTRY | `provinceId()`, `building()`, `buildingId()` |
| `RecruitEvent` | `Civilization.recruitArmy(ArmyRecruit)` ENTRY | `civId()`, `provinceId()`, `unitId()`, `armyId()` |
| `ArmyMoveEvent` | `Civilization.newMove(int,int,String,int,boolean)` ENTRY | `civId()`, `fromProvinceId()`, `toProvinceId()`, `armyKey()`, `arg4()`, `arg5()` |
| `ProvinceOwnerChangeEvent` | `Province.setCivID_RemoveOldAddNewToCiv(int)` ENTRY | `provinceId()`, `oldCivId()`, `newCivId()` |
| `NativeElementClickEvent` | `Menu.actionElement(int)` ENTRY | Same as above |
| `NativeElementRightClickEvent` | `Menu.actionElementPPM(int)` ENTRY | Same as above |
| `AiDecisionEvent` | `AI_Manager.update_BuildInvest/update_RecruitArmy/update_RecruitGenerals/update_CoresReligion/update_MoveUnits/update_ReorganizeArmiesAtPeace(int)` ENTRY | `civId()`, `decision()`; cancelling skips that AI step |
| `PeaceTreatyEvent` | `PeaceTreaty.enforceDemands(boolean)` ENTRY | `treaty()` (`PeaceTreatyView`), `flag()`; cancelling prevents enforcing the treaty |
| `EventOutcomeEvent` | `EventOption.executeOutcome(int)` ENTRY | `civId()`, `optionName()`, `rawOption()`; cancelling skips that option outcome |
| `SurrenderEvent` | `DiplomacyManager.surrenderWar(String,int)` ENTRY | `warKey()`, `civId()`, `accepted()`; cancelling skips the original method and returns `false` (see §8.9) |

#### Gameplay Notification Events

| Event | Trigger | Fields |
|---|---|---|
| `WarDeclaredEvent` | `declareWar` returns true | `attackerCivId()`, `defenderCivId()` |
| `PeaceMadeEvent` | `whitePeace` returns true | `warKey()` |
| `DiplomacyActionEvent` | Diplomatic treaty/alliance/access/guarantee/vassal | `action()`, `civA()`, `civB()` |
| `BuildingQueuedEvent` / `BuildingCompletedEvent` | Building queued successfully / building completed | `provinceId()`, `building()`, `buildingId()` |
| `BuildingCanceledEvent` | `cancelBuildingConstruction` succeeds | `provinceId()`, `arg1()`, `building()`, `buildingId()` |
| `BuildingDestroyedEvent` | `destroyBuilding` returns | `provinceId()`, `building()`, `buildingId()` |
| `RecruitQueuedEvent` | `recruitArmy` succeeds | `civId()`, `provinceId()`, `unitId()`, `armyId()` |
| `ArmyMoveOrderedEvent` | `newMove` succeeds | `civId()`, `fromProvinceId()`, `toProvinceId()`, `armyKey()`, `arg4()`, `arg5()` |
| `ProvinceControllerChangedEvent` | `Province.setOccupiedByCivID(int)` ENTRY | `provinceId()`, `oldCivId()`, `newCivId()` |
| `TechnologyResearchedEvent` | `Civilization.setTechnologyResearched(int,boolean)` RETURN | `civId()`, `techId()`, `researched()` |
| `ResearchChangedEvent` | `Civilization.setActiveTechResearch(int)` RETURN | `civId()`, `techId()` |
| `LoanTakenEvent` | `Civilization.takeLoan()` succeeds | `civId()` |
| `LoanRepaidEvent` | `Civilization.repayLoan(int)` succeeds | `civId()`, `loanIndex()` |
| `BattleStartedEvent` / `BattleEndedEvent` | `Province.startBattle()` ENTRY / `updateArmy_BattleSummary(String)` RETURN | `provinceId()`; end event also has `armyKey()` |
| `SiegeStatusEvent` / `SiegeProgressEvent` | `ProvinceData4.setIsUnderSiege_Just(boolean)` ENTRY / `setSiegeProgress(float)` RETURN | `provinceId()`, `underSiege()` / `progress()` |
| `LawAdoptedEvent` | `LawsManager.adoptReform(int,int,int)` succeeds | `civId()`, `lawId()`, `optionId()` |
| `EventDecisionEvent` | `EventsManager.takeEventDecision(int,int,int,int)` ENTRY | `civId()`, `eventType()`, `eventId()`, `optionIndex()` |
| `EventTriggerEvent` | `Event.runTriggers(int)` RETURN | `eventId()`, `civId()`, `passed()`, `rawEvent()` |
| `AiUpdateEvent` | `AI_Manager.updateAll()` ENTRY | `rawAiManager()` (AI update batch begins) |
| `BattleCreatedEvent` | `BattleManager.addBattle(Battle)` ENTRY | `battle()` (`BattleView`: `key()/provinceId()/round()/battleWidth()`), `rawBattle()` |
| `BattleUpdateEvent` | `Battle.updateBattle()` ENTRY | Same as above; fires on every battle update tick |
| `GameHookEvent(hook, args)` | Broadcast for every core Hook | `hook()`, `args()` (copy), `arg/intArg/longArg/floatArg/doubleArg/booleanArg/stringArg` |
| Native settlement events (§8.9) | 30 native method entries wrapped via generic method hooks | `EconomySettlementEvent`, `FinanceSettlementEvent`, `ResearchSettlementEvent`, `ConstructionSettlementEvent`, `ArmyArrivalEvent`, `CasualtyEvent`, `CountryEliminatedEvent`, `SurrenderEvent`, `VictoryDefeatEvent` |

Core Hook name constants are also provided in `sheep.api.hook.Hooks`; `SheepApi.hooks().onAny` can observe all hooks and raw arguments (arguments are copies).

### 2.2 Civilization/Province/Army/Diplomacy/Economy Access

`Civilization`:

- Static: `find(id)`, `findByTag(tag)`, `findByName(name)`, `all()` (per-frame snapshot), `player()`
- Basic: `id()`, `name()`, `tag()`, `gold()`, `legacy()`, `manpower()`, `maxManpower()`, `monthlyIncome()`, `monthlyExpenses()`, `armyMaintenance()`, `regiments()`, `provinceCount()`, `provinces()`, `capitalProvinceId()`, `stabilityLost()`, `isAlive()`, `governmentId()`, `diplomacyPoints()`, `regimentsLimit()`, `researchPerMonth()`, `balance()`, `capital()`, `diplomacy()`, `economy()`, `atWarWith()`, `allies()`, `isAtWarWith(id)`, `isAlliedWith(id)`
- 0.9.0 technology/loans/war weariness: `researchedTechnologyCount()`, `hasTechnology(techId)`, `activeResearchId()`, `researchProgress(techId)`, `researchLevel()`, `warWeariness()`, `loansCost()`, `loanCount()`, `loans()`, `loan(index)` (`LoanInfo`)
- Modification: `addGold(float)`, `setGold(float)`, `addManpower(double)`, `setManpower(double)`, `addDiplomacyPoints(float)`, `unwrap()`

`Province`:

- Static: `find(id)`, `all()` (per-frame snapshot), `ownedBy(civId)`, `controlledBy(civId)`
- Instance: `id()`, `ownerCivId()`, `occupiedByCivId()`, `wastelandLevel()`, `isWasteland()`, `income()`, `maintenance()`, `population()`, `baseDevelopment()`, `baseGrowthRate()`, `isCapital()`, `buildingsCount()`, `constructionCount()`, `devastation()`, `loot()`, `taxEfficiency()`, `manpowerEfficiency()`, `isUnderSiege()`, `siegeProgress()`, `name()`, `terrainId()`, `resourceId()`, `levelOfPort()`, `isSea()`, `isOccupied()`, `controllerCivId()`, `neighbors()`, `armies()`, `unwrapProvince()`
- 0.9.0 full data layer: `data()`, `data2()` … `data10()`, `populationData()`, `rawData(index)` (1–10, 11 is population data, corresponding to `lProvincesData` … `lProvincesData10`, `lProvincesPopulation`)
- Modification: `setTaxEfficiency(float)`, `setDevastation(float)`, `setLoot(float)`

`Army`: `all()` (per-frame snapshot), `findByKey(key)`, `inProvince(id)`, `ofCiv(civId)`, `playerArmies()`, `key()`, `civId()`, `provinceId()`, `morale()`, `regiments()`, `inMovement()`, `inBattle()`, `inRetreat()`, `unwrap()`.

`Diplomacy`: `of(civId)`, `relationTo(id)`, `isAtWarWith(id)`, `isAlliedWith(id)`, `haveTruce/haveNonAggressionPact/haveMilitaryAccess/haveGuarantee/haveGuaranteeByCivID/haveDefensivePact/isRival(id)`, `atWarWith()`, `allies()`, `truces()`, `nonAggressionPacts()`, `militaryAccessPartners()`, `guarantees()`, `guaranteedBy()`, `defensivePacts()`, `rivals()`, `improvingRelations()`, `damagingRelations()`, `vassals()` (`VassalInfo`: `civId()/tributeLevel()/manpowerLevel()/canDeclareWar()/libertyDesire()`), `vassalCivIds()`, `overlordCivId()`, `isVassal()`; static `atWar(a,b)`, `allied(a,b)`, `relation(a,b)`.

`Economy`: `of(civId)`, `income()`, `expenses()`, `balance()`, `treasury()`, `armyMaintenance()`, `loansCost()`, `loansCount()`, `loans()`.

All world queries (`Civilization.all`, `Province.all`, `Army.all`) use per-frame snapshot caching and automatically invalidate on lifecycle events (GameReady/Scenario/NewGame/SaveLoad/Shutdown); repeated calls within the same frame do not repeat reflection/allocation.

### 2.3 Actions API (0.9.0: `ActionResult`)

All `SheepApi.actions()` methods return `sheep.api.action.ActionResult`: `ok()`/`isSuccess()`, `action()`, `reason()`, `error()`, `toString()`. Failure reasons (unknown id, not on main thread, game rejection, method missing, underlying exception) are all logged to the mod log; **call only on the main thread**, otherwise a failure is returned instead of corrupting game state.

Available actions:

- Time: `setGameSpeed(float)` (automatically clamped to `GAME_SPEED_MIN..MAX`), `pauseGame()`, `resumeGame()`, `advanceDays(int)`
- Economy/province: `addGold/setGold/addManpower`, `setTaxEfficiency/setDevastation/setLoot`, `addBuildingConstruction(provinceId, building, buildingId)`, `cancelBuildingConstruction(provinceId, arg1, building, buildingId)`, `completeBuilding`, `destroyBuilding`, `setProvinceOwner`, `setProvinceController`, `setWasteland`
- Diplomacy: `declareWar`, `makePeace`, `addAlliance/removeAlliance`, `addTruce/removeTruce`, `addNonAggressionPact/removeNonAggressionPact`, `addMilitaryAccess/removeMilitaryAccess`, `addGuarantee/removeGuarantee`, `addVassal/removeVassal`, `setRelation`, `setVassalTributeLevel`, `setVassalManpowerLevel`, `setVassalCanDeclareWar`
- Military: `recruitArmy(provinceId, unitId, armyId, toArmyKey)`, `moveArmy(civId, from, to, armyKey, arg4, arg5)` / `moveArmy(armyKey, toProvinceId)`, `disbandArmy(armyKey)`, `cancelAllRecruits(civId)`, `moveCapital`
- Government/technology/loans: `setGovernmentId`, `setStabilityLost`, `setActiveResearch(civId, techId)`, `takeLoan(civId)`, `repayLoan(civId, loanIndex)`, `setWarWeariness(civId, value)`

### 2.4 Raw Arbitrary Access and Generic Hooks

```java
Object gameThread = Raw.gameThread();
boolean playing = (Boolean) Raw.get(gameThread, "play");
Raw.set(gameThread, "play", Boolean.FALSE);

Object val = Raw.callStatic(Raw.CALENDAR, "getCurrentDate");
Object recruit = Raw.create("aoc.kingdoms.lukasz.map.army.ArmyRecruit", 1, 2, 3, "");

Hooks.Subscription sub = SheepApi.hooks().onAny((hook, args) -> { ... });
Hooks.Subscription cancel = SheepApi.hooks().onCancellable(Hooks.WAR_DECLARE_BEFORE, (hook, args) -> {
    return true; // cancel declaration of war
});
```

- `Raw` throws `IllegalStateException` with target/arguments on failure; use `getStaticSafe`, `callStaticSafe`, `callSafe` for fault tolerance.
- `Raw` and `GameReflect` automatically search superclass members and support primitive/wrapper parameter matching.
- `GameHookEvent` automatically broadcasts every core Hook; arrays received by `args()` and `Hooks` listeners are copies.

### 2.5 Typed Content Lookup

`SheepApi.content()` (`ContentLookup`):

- Raw tables: `buildings()`, `technologies()`, `events()`, `eventsScenario()`, `eventsGlobal()`, `eventsSiege()`, `eventsGlobalScenario()`, `eventsSiegeScenario()`, `civilizations()`, `provinces()`, `provinceData()`…`provinceData10()`, `provincePopulation()`, `laws()`, `unitTypes()`, `armiesRaw()`, `governmentsRaw()`, `religionsRaw()`, `scenariosRaw()`, generic `list(className, field)` / `map` / `object` / `field` / `call`.
- Typed wrappers and queries by id/tag:
  - `buildingTypes()` / `buildingById(int)` → `BuildingType` (`id()`, `name()`, `names()`, `groupId()`, `costGold()`, `maintenanceCost()`, `constructionTime()`, `requiredTechIds()`, `requiredGovernmentId()`, `requiredReligionId()`, `raw()`)
  - `technologyTypes()` / `technologyById(int)` → `TechnologyType` (`index()`, `gameId()`, `name()`, `researchCost()`, `requiredTech()`, `requiredTech2()`, `repeatable()`, `unlocksNukes()`)
  - `eventDefinitions()` / `eventById(String)` → `EventDefinition` (`id()`, `title()`, `description()`, `missionDescription()`, `popUp()`, `onceOnly()`, `showInMissions()`, `options()`)
  - `governments()` / `governmentById(int)` → `GovernmentType` (`id()`, `name()`, `extraTag()`, `groupId()`, `requiredTechnology()`, `tribal()`, `cityState()`)
  - `religions()` / `religionById(int)` → `ReligionType` (`id()`, `name()`, `icon()`, `groupId()`, `tribal()`)
  - `lawTypes()` / `lawById(int)` → `LawType` (`id()`, `title()`, `lawNames()`)
  - `unitTypeList()` / `unitTypeById(int)` → `UnitType`; `armyTypes()` / `armyType(group, index)` → `ArmyType` (`name()`, `imageId()`, `unitLevel()`, `attack()`, `defense()`, `movementSpeed()`, `cost()`, `maintenanceCost()`, `recruitmentTime()`, `requiredTechId()`)
  - `scenarios()` / `scenarioByTag(String)` → `ScenarioInfo` (`tag()`, `name()`, `author()`, `civs()`, `age()`, `year()`, `month()`, `day()`, `campaign()`)
- All wrapper classes extend `ContentObject`: `raw()`, `field(name)`, `intField`, `floatField`, `doubleField`, `booleanField`, `stringField`, `call`, `callSafe`, usable to read fields not directly exposed.

---

## 3. UI API (`sheep.api.ui`)

Built on the game's bundled libGDX Scene2D (1.10.0 on the Steam build, 1.13.0 on 2024 builds; the API compiles against the 1.10.0 baseline); logical viewport **1920×1080** (`FitViewport`).

### 3.1 HUD / Overlays / Modal Layers

- `UiLayer`: `HUD` → `WINDOW` → `MODAL` → `TOOLTIP` → `DEBUG`.
- `addOverlay(id, layer, UiOverlay)`, `removeOverlay(id)`, `hasOverlay(id)`, `overlayIds()`; when a `MODAL` layer overlay exists, native input is blocked.
- `UiKit` widgets: `label`, `mutedLabel`, `title`, `button`, `column`, `panel`, `textField`, `checkBox`, `progressBar`, `slider`, `selectBox`, `scrollPane`, `window`, `skin`, `theme`, `color`.
- Dialogs: `showModalDialog(title, message, okText, onOk)`, `showConfirmDialog(title, message, okText, cancelText, onOk, onCancel)`, `showInputDialog(title, message, initialText, hint, okText, Consumer<String> onSubmit)`, all returning an overlay id.
- `toast(message)` / `toast(message, frames)` auto-dismissing toast.
- `UiTheme` colors/padding/fonts: `background`, `panel`, `panelBorder`, `text`, `mutedText`, `accent`, `button`, `buttonHover`, `buttonPressed`, `danger`, `pad`, `fontPath`, `fontSize`, `useDefaultCjkFont(size)`, `useFont(path,size)` (take effect when set before the first UI frame).
- `FontManager`: `loadFont`, `loadFontHandle`, `loadDefaultCjkFont`, `loadClasspathFont` (cache hits no longer leak streams).

### 3.2 Full-Screen Replacement and Complete `ScreenIds`

- `Ui.screens()`: `replace(ScreenId, UiScreenFactory|UiScreen)`, `restore(id)`, `isReplaced(id)`.
- `ScreenIds` now maps **all 165 public int view fields of Steam `MenuManager`** and provides dynamic lookup via `ScreenIds.byNativeField("FIELD")`; new fields missing in old 2024 builds are safely ignored at runtime.
- While a replacement screen is active, Mixin suppresses native rendering/input; `UiScreen.captureAllInput()` controls whether all input is captured; native UI restores after replacement is cancelled.

### 3.3 Safe Native UI Bridge

- `NativeUi.currentScreen()`, `activeMenus()`, `topMenu()`, `allElements()`.
- **Safe mutation queue (0.9.0)**: `NativeUi.enqueue(Runnable)` delays modifications to native menus/elements to the next frame boundary (main thread), avoiding list modification during native rendering/iteration; `NativeUi.queuedMutations()` shows the pending count. Putting all `NativeMenu.add/remove/clear` and element text/layout modifications inside `enqueue` is recommended.
- `NativeMenu`: `unwrap()`, `isVisible()/setVisible()`, `size()`, `element(i)`, `elements()`, `set(i, raw)`, `add(raw)`, `remove(i)`, `clear()`.
- `NativeElement`: `unwrap()`, `type()`, `x/y/width/height`, `setPosition`, `setSize`, `isVisible/setVisible`, `isClickable/setClickable`, `text/setText`, `textToDraw()`, `setText2`, `isHovered`, `current/setCurrent`, `checkboxState/setCheckboxState`, `click()`, `rightClick()`, `value1/value2`, `setMin/setMax/updateSlider`, `updateHovered()`, `rawField/setRawField/hasNativeMethod`.
- Typed wrappers: `NativeElement.wrap(raw)` returns `NativeButton` (`isCheckboxButton()`, `setCheckbox(boolean)`), `NativeText` (`textToDraw()`), `NativeSlider` (`value1/value2`, `setMin/setMax/updateSlider`).
- Events: `NativeElementClickEvent` (cancellable), `NativeElementRightClickEvent` (cancellable), `NativeElementHoverEvent`.
- **Native menu button injection (0.9.0)**:
  - Persistent registration: `NativeUi.Registration reg = NativeUi.addButton(ScreenIds.MAIN_MENU, "mymod.menu", "My Button", x, y, width, height, () -> { ... });`; the button is implemented by an ASM-generated `Button` subclass at runtime and injected into the top native menu through `NativeUi.enqueue` when the target native screen opens; `reg.close()` / `NativeUi.removeButton(id)` unregisters and removes it from the current menu.
  - Manual injection: `NativeMenu menu = NativeUi.topMenu(); menu.addButton("My Button", x, y, width, height, () -> {...});` (called on the main thread, or inside `NativeUi.enqueue(...)`).
  - Coordinates/size use the game's native menu pixel space; the default font is `CFG.FONT_BOLD`, height is `CFG.BUTTON_HEIGHT` (passing 0 or negative width/height uses defaults). Callbacks run on the main thread.

### 3.4 Keybindings, Main Menu Buttons, and Mod Settings Pages (0.9.0)

```java
// Global keybindings (triggered on the main thread; use com.badlogic.gdx.Input.Keys constants)
Ui.keybindings().bind(Input.Keys.F8, () -> Ui.toast("F8 pressed"));
Keybindings.Binding binding = Ui.keybindings().bind("mymod.toggleHud", Input.Keys.F9, () -> { ... });
binding.close();

// Main menu toolbar button (only shown on the native main menu)
Ui.menuButtons().add("mymod.about", "My Mod", () -> Ui.toast("Hello from My Mod"));

// Mod settings page: automatically appears in the "Mod Settings" hub in the main menu toolbar
Ui.settings().register("com.example.mymod", "My Mod Settings", new SettingsPage() {
    @Override public Actor createActor(UiContext ctx) {
        Table panel = ctx.kit().panel();
        ModConfig cfg = SheepApi.config("com.example.mymod", "config.json");
        CheckBox box = ctx.kit().checkBox("Enable feature", cfg.getBoolean("enabled", true), v -> {
            cfg.set("enabled", v).save();
        });
        panel.add(box).left();
        return panel;
    }
});
Ui.settings().open(); // open the settings hub directly (main thread)
```

- `Keybindings`: `bind(keyCode, action)`, `bind(id, keyCode, action)`, `unbind(keyCode)`, `unbind(id)`, `clear()`, `boundKeys()`.
- `MenuButtons`: `add(id, label, onClick)`, `remove(id)`, `ids()`; returns a closeable subscription.
- `ModSettings`: `register(modId, title, SettingsPage)`, `unregister(modId)`, `modIds()`, `open()`; calls `SettingsPage.dispose()` when the page is closed/replaced.

### 3.5 In-Game Mod Manager (0.9.0)

- Press **F10**, click the **Mod Manager** button in the bottom-left `Sheep` toolbar on the main menu, or call `SheepApi.ui().openModManager()` to open the built-in manager panel.
- The panel shows loader/API/adapter versions, the `sheep-mod` path, currently installed mods (id, version, name, source package, loaded state), and the recent `latest.log` tail.
- Mods can be checked/unchecked directly (`sheep.api` is locked enabled); changes write to the `disabled` array in `sheep-mod/config.json` while preserving `order` and other keys, taking effect **on next launch**. `Ui.closeModManager()` / `Ui.isModManagerOpen()` provide programmatic control.
- The main menu `Sheep` toolbar always includes the built-in Mod Manager button along with registered `Ui.menuButtons()` and `Ui.settings()` entries.
- 0.9.0 enhancements: each mod has **Up/Dn** buttons to adjust load order (writes `config.json.order`); the log area has a filter box (text filter over `latest.log`); **Self-Test** runs the built-in self-test and writes `.sheep/reports/selftest-report.json`; **Reload Data** / **Reload Scripts** hot-reload overlays and scripts/rules (dev mode `SHEEP_DEV=1` also binds F11/F12).
- New `SheepApi` methods: `runSelfTest()`, `reloadData()`, `reloadScripts()`, `reloadRules()`, `isDevMode()`; `LoaderContext` adds `reloadData()` / `isDevMode()` (default implementations for compatibility with older loaders).

### 3.6 Script Mods and Declarative Rules (0.9.0)

- Declare `["scripts/main.js"]` in `custom.sheep.scripts` of `mod.json` (paths relative to the mod root), placing script files in the mod's `scripts/` directory; `sheep-api` loads them with JRE 8 Nashorn during initialization (before `LoaderReadyEvent`).
- Scripts bind the `Sheep` facade: `Sheep.on(eventName, fn)`, `onHook`, `onCancellableHook`, `scheduleFrames/Seconds`, `repeatFrames/Seconds`, `config`, `actions()`, `content()`, `ui()`, `playerCivilization()`, etc.; supports all typed event names, cancellable `e.cancel()`, and the settlement event names in §8.9.
- `scripts/` does not count as an overlay target; script load/listener exceptions are written to `[script:<modId>:<file>]` logs and disable that script without affecting normal mods.
- For full documentation, event name list, and examples, see the [Script Mod documentation](SCRIPTING.en.md); source examples live in `examples/example-script-mod/` (not included in release packages).
- 0.9.0: the JS engine is not started when there are no script mods (lazy loading); `custom.sheep.scriptSandbox: true` enables the Nashorn ClassFilter allow-list sandbox; `SheepApi.reloadScripts()` hot-reloads scripts (old listeners are released). Listeners that throw disable the script and remove it from loaded/active.
- **Declarative JSON rules (0.9.0)**: `custom.sheep.rules` in `mod.json` (e.g. `["rules/main.json"]`) is loaded by `RuleEngine`, supporting event names, field conditions (`eq/ne/gt/gte/lt/lte/contains/in/truthy`), `chance`, `cancel`, and actions like `addGold/setRelation/declareWar/toast/log`; see the [Declarative Rules documentation](RULES.en.md) for the format and `examples/example-rules-mod/` for source examples.

---

## 4. Config, Resources, Localization

- **Per-mod config**: `SheepApi.config(modId, "config.json")` or `ModConfig.load(ctx.configDir(), "config.json")`; `ModConfig` supports `getString/getInt/getLong/getDouble/getBoolean/set/save/trySave`. `save()` now throws `IllegalStateException` on I/O failure (`trySave()` returns false) instead of silently losing config.
- **Per-mod resources**: `ctx.readResource(path)` (`LoaderContext`) or `SheepApi.resources().readModBytes(modId, path)` / `readModUtf8` / `modResourceExists`; rejects absolute paths and `..`. Legacy classpath read interfaces remain, but use the per-mod interfaces for same-name resources across mods.
- **Localization**: `Localization.currentLocale()` automatically detects the game's current language (`SettingsManager.LANGUAGE_TAG` / the game `LanguageManager` bundle locale), overridable via `setLocale` or `-Dsheep.locale`; `register(locale,key,value)`, `registerAll(locale,map)`, `format(key,args...)`.
- **Text formatting**: `TextFormat.number(double)` always uses `Locale.ROOT` and a ThreadLocal `DecimalFormat`; `compact(double)` remains stable.

---

## 5. Example Mods and Documentation

- Release packages **do not include** example/test mods, and the installer does not install them; the examples below exist only in the source repository's `examples/` modules for developers/testers to build:
  - `examples/example-code-mod` (depends on `sheep.api`): uses per-mod `config.json`, logs lifecycle/economy/cancellable war declaration events, adds a custom HUD overlay; enables experimental custom main menu replacement when `SHEEP_EXAMPLE_CUSTOM_MENU=1` is set.
  - `examples/example-mixin-mod` (no `sheep.api` dependency): pure Mixin mod.
  - `examples/example-data-mod`: overlay JSON patch example.
- For common task code snippets see the [Cookbook](API_COOKBOOK.en.md).

---

## 6. Offline Verification

- `HookTransformerTest` performs ASM transformation on **22 target classes** across three supported builds (2024-10-21 / 2024-10-25 `aoh3.exe` and 2026-12-19 Steam `game.jar`) and verifies with `CheckClassAdapter`.
- `AdapterGeneratorTest` verifies all **22 target classes / 67 hooks** match across all three builds.
- `GameContractTest` reads class files from all three builds with ASM and verifies all hardcoded API classes/fields/method signatures exist (including all `ScreenIds` fields, content table classes, Diplomacy/Vassal, technology/loans, battle/siege/laws/event decisions, etc.).
- The above are offline static checks (**do not automatically launch the game**); real-device verification records are in the [acceptance checklist](TESTING.en.md), and detailed checklist items can still be used for regression.
- `sheep-installer.jar report` (or "Export report" in the GUI) generates a diagnostic zip containing environment/status/doctor/overlay/mod inventory/log tails/adapter summary; since 0.9.0 it also includes `workshop.txt`, recovery state (`recovery.json`/`recovery-needed`), backup state, and `reports/selftest-report.json`. `preflight` performs overlay dry-run, load-order conflict, and JSON overlay result syntax checks, and prints OverlayEngine diagnostics.
- 0.9.0 toolchain: `new-mod`, `install-mod`, `registry-install`, `import-workshop`, `keygen`, `sign-mod`, `verify-mod`, `portable`, `rollback`. See the [Usage guide](USAGE.en.md) and [Building guide](BUILDING.en.md).

---

## 7. Known Limitations

- `Actions` and some getters still call game methods via reflection; when game updates change signatures, adapters or the API must be updated, and `GameContractTest` discovers signature drift in advance.
- Base events cover lifecycle, time, economy, diplomacy, construction, recruitment, movement, province ownership/control, technology, loans, battle creation/update/start/end, siege status/progress, laws, event decisions/triggers/outcomes, AI updates and 6 AI decision steps, and before peace treaty enforcement; the 30 native settlement entries appended in 0.9.6 further cover economy/finance/research/construction settlement, army arrival, casualties, country elimination, surrender, and victory/defeat checks (see §8.9). Finer per-unit battle damage settlement, more AI sub-decisions, per-condition event evaluation, etc. can still be extended via Mixin/future hooks.
- Native UI settings pages are still custom Scene2D toolbars/settings hubs; native button injection supports `Button` subclasses (`NativeUi.addButton` / `NativeMenu.addButton`), while other native widgets (checkboxes/sliders/text fields) are still best handled with custom Scene2D overlays or Mixin extensions. Native element operations are still best performed through `NativeUi.enqueue` at main-thread frame boundaries.
- Hot reload covers data/language overlays, scripts, and declarative rules (`reloadData`/`reloadScripts`); Java class bytecode and Mixin do not support runtime hot replacement and require restarting the game.

---

## 8. Extension APIs (0.9.6)

### 8.1 Generic Method-Level Hooks (`sheep.api.hook`)

`SheepApi.methodHooks()` returns `MethodHooks`, locating game methods by descriptor so you no longer need to write a separate Mixin for each target:

```java
// Selectors accept owner#name(descriptor), as well as indexed/registered stable ids
HookRegistration reg = SheepApi.methodHooks().on(
        "aoc.kingdoms.lukasz.jakowski.Game_Calendar#nextDays(I)V",
        new MethodHook() {
            @Override public void before(MethodHookContext ctx) {
                int days = ((Number) ctx.arg(0)).intValue();
                ctx.setArg(0, days + 1);              // modify argument
                if (days < 0) ctx.skipOriginal();      // void method skips original implementation
            }
            @Override public void after(MethodHookContext ctx) {
                // ctx.returnValue() / ctx.setReturnValue(...)
            }
        });
reg.close();

// Stable id + graceful fallback (returns null instead of throwing)
MethodHooks.INSTANCE.registerAlias("calendar.nextDays",
        "aoc.kingdoms.lukasz.jakowski.Game_Calendar#nextDays(I)V");
HookRegistration r = MethodHooks.INSTANCE.onIfAvailable("calendar.nextDays",
        ctx -> { /* observe or modify arguments/return value */ });
```

- `MethodHooks.registerMethod(MethodInfo)` / `registerMethods` / `loadIndexJson(String)` / `loadIndexFile(Path)` load method indexes; `SheepApiRuntime` automatically reads `sheep-mod/.sheep/method-index.json` at startup.
- `MethodHookContext`: `phase()/isBefore()/isAfter()`, `method()`, `self()` (instance method receiver), `args()/arg(i)/setArg(i,v)` (auto-converted by descriptor type), `returnValue()/setReturnValue(v)`, `skipOriginal()`, `skipWith(v)`.
- Higher priority runs first; same priority follows registration order; listener exceptions are isolated and counted in `MethodHooks.errorCount()/lastError()/diagnostics()`; `onIfAvailable` returns null when the method is unknown or not hookable.
- `MethodInfo` / `HookOperation` provide `isHookable()`, `capabilities()`, `supports(BEFORE/AFTER/MODIFY_ARGS/MODIFY_RETURN/SKIP_ORIGINAL/SELF_REFERENCE/ERROR_CALLBACK)`; `query()` / `methods()` enumerate registered methods.
- **PC**: `GenericMethodHookTransformer` generates wrappers during the Agent phase for methods with registered hooks (supports primitive/wide/instance/private/static, argument modification, return value modification, skipping the original method); restart the game after changing the hook set. When `Save_1` throws, it triggers `GameHooks.SAVE_FAILED` (arguments: `Throwable, saveKey`), which maps to `SaveDataEvent.SAVE_FAILURE`.
- **Android**: ART cannot modify game classes at runtime, so generic hooks must write target methods into wrappers during patching. `sheep-mobile-patcher` supports `--hook owner#method(descriptor)` (repeatable), `--hook-file hooks.json`, and `--hook-all-hookable`; wrapper generation uses smali and calls `MobileHooks.isMethodHooked/beforeMethod/afterMethod`, while runtime dispatch continues through the same `MethodHooks` without modifying Loader Java code.
- The `Save_1` exception path is caught and rethrown in both PC bytecode and Android smali wrappers, so the original exception is never lost.

### 8.2 Native Object Access (`sheep.api.game`)

```java
GameObject civ = GameObjects.of(SheepApi.playerCivilization().unwrap());
float gold = ((Number) civ.get("fGold")).floatValue();
civ.trySet("fGold", 1234f);
Object name = civ.call("getCivName");
List<GameObject> big = GameObjects.query(GameObjects.civilizations(),
        o -> ((Number) o.getSafe("iRegions", 0)).intValue() > 3);
List<GameObject> provinces = GameObjects.provinces();
List<GameObject> armies = GameObjects.armies();
```

- `GameObject.of(raw)`: `raw()/unwrap()`, `get/getSafe/set/trySet`, `call/callSafe`, `fieldNames()/methodNames()`, `isValid()`.
- `GameObjects`: `of`, `wrapAll`, `listStatic`, `listField`, `mapValues`, `query` (static list/list filtering), `find`, `civilizations()`, `provinces()`, `armies()`, `refreshWorld()`.
- `GameTasks` (`sheep.api.core`): `isMainThread()`, `requireMainThread()`, `runOnMainThread(Runnable)`, `submit(Callable)`, `callOnMainThread(Callable)`, `runLaterSeconds`, `repeatSeconds`; `SheepApi.refreshWorld()` is equivalent to `WorldCache.invalidate()` and should be called after bulk modifications to world objects.
- For reflective access, prefer validating before writing via the typed API/Raw; Android uses the same classes as PC, but actually writable fields are limited by the game/ART.

### 8.3 Save Extensions (`sheep.api.save`)

```java
SaveData data = SheepApi.saveData(ctx.mod().id());
int pending = data.getInt("pending_event", 0);
data.set("pending_event", pending + 1).flush();

// Save/load lifecycle
SheepApi.events().on(SaveDataEvent.class, e -> {
    if (e.isSaveFailure()) log("save failed: " + e.errorMessage() + " slot=" + e.slotKey());
});
```

- Sidecar file path: `sheep-mod/.sheep/save-data/<slot>/<modId>.json`, isolated by save slot + mod; does not directly modify the game's native save binary; files remain after a mod is disabled and can be restored when re-enabled/loaded.
- `SaveData`: `snapshot()/keys()/containsKey/get/getString/getInt/getLong/getDouble/getBoolean/set/remove/clear/isDirty/flush/tryFlush/reload/deleteCurrentSlot/loadedSlot()`; atomic writes (temp file + rename).
- Lifecycle events: `SaveDataEvent.Stage.BEFORE_SAVE / SAVE_SUCCESS / SAVE_FAILURE / LOAD_COMPLETE`, with fields `stage()/modId()/slotKey()/error()/errorMessage()` and predicates such as `isSaveFailure()`.
- Native `Save_1` success/failure: success triggers `SAVE_AFTER` and flushes sidecars; sidecar write failure triggers `SAVE_FAILURE`; a native `Save_1` exception is caught by the wrapper and triggers `GameHooks.SAVE_FAILED` → `SaveDataEvent.SAVE_FAILURE`, then the original exception is rethrown.
- The current slot can be updated from save event arguments; tests/special scenarios may use `SaveDataStore.setCurrentSlot(key)` (normalized internally by file name rules).

### 8.4 UI Takeover: Input Interception (`sheep.api.ui`)

```java
UiInput.Registration reg = SheepApi.ui().input().register(100, new UiInput.InputInterceptor() {
    @Override public boolean keyDown(int keycode) {
        return keycode == Input.Keys.F8; // consumed, no longer passed to custom Stage/game
    }
    @Override public boolean touchDown(float screenX, float screenY, int pointer, int button) {
        return false;
    }
});
reg.close();
```

- `SheepApi.ui().input()` / `UiInput.INSTANCE`: `register(priority, interceptor)`, `clear()`, returning a closeable registration; higher priority runs first, same priority keeps registration order.
- Interceptor methods: `keyDown/keyUp/keyTyped/touchDown/touchUp/touchDragged/touchCancelled/mouseMoved/scrolled`; returning `true` consumes the event and stops further propagation; exceptions are isolated and logged as `[sheep-ui]`.
- Interceptors run before the custom UI Stage and native input; native menu reads/writes still go through `NativeUi`/`NativeMenu`/`NativeElement` (see §3.3; `NativeUi.enqueue` is recommended for frame-boundary modifications).

### 8.5 Map Camera, Coordinates, and Zoom (`MapView`)

```java
MapView map = SheepApi.mapView();
float sx = map.provinceCenterToScreenX(42, 1f);
float sy = map.provinceCenterToScreenY(42, 1f);
map.centerOnProvince(42);
map.setZoom(1.25f);
float[] bounds = map.visibleViewBounds(); // [minX, minY, maxX, maxY] or null
HookRegistration draw = map.onDrawAfter(() -> { /* draw custom content after map rendering */ });
```

- Reads: `screenToViewX/Y(screenX,screenY[,height])`, `mapToScreenX/Y`, `viewToScreenX/Y`, `provinceCenterToScreenX/Y`, `cameraAngle()`, `cameraHeight()`, `cameraNearMagnification()`, `cameraTilted()`, `cameraMatrix()` (`Matrix4.val` copy or null), `visibleViewBounds()`.
- Map position/zoom: `mapX()/mapY()`, `setMapPosition(x,y)`, `centerOnProvince(id)`, `setMapMovementDisabled(bool)`, `isMapMovementDisabled()`, `zoom()`, `setZoom(scale)`, `scrollZoom(steps)`, `isZoomEnabled()/setZoomEnabled(bool)`, `minZoom()/maxZoom()`.
- Draw hooks: `onDrawBefore(Runnable)` / `onDrawAfter(Runnable)` attach to `Map.drawMap(SpriteBatch)`, and `onDrawBorderBefore(Runnable)` attaches to `Map.drawMapBorder(SpriteBatch)`; they use generic `MethodHooks` and return null when missing.
- On old 2024 builds without `MapCamera`, coordinate/camera methods return `NaN` / `null` / safe defaults without throwing; new builds (Steam 2026-12-19) are fully supported. 3D rendering extensions can use `cameraMatrix()` and generic method hooks (e.g. `MapCamera`/`RendererGame` `draw*` methods) as integration points.

### 8.6 Scenario Editor Interface (`sheep.api.editor`)

```java
ScenarioEditor editor = SheepApi.editor();
if (editor.isEditingScenario()) {
    ScenarioInfo info = editor.scenario();       // Name/Author/Civs/Age/Year/... reads/writes via ContentObject
    GameObject details = editor.details();      // generic read/write handle to raw MapScenarios$Details
    String tag = editor.scenarioTag();
    boolean campaign = editor.isCampaign();
}
// Attach custom page + editor screen entry button
ScenarioEditor.PageRegistration page = editor.addPage("com.example.mod", "helper", "Helper Page", overlay);
ScenarioEditor.EntryRegistration entry = editor.addEntry("com.example.mod", "helper",
        ScreenIds.SCENARIO_SETTINGS, "Helper", 20, 20, 160, 36);
// Or editor.addEntryToEditorScreens(...) attaches to all editor_/scenario_ screens
// For full-screen replacement: editor.replaceScreen(screenId, factory) / editor.restoreScreen(screenId)

// Per-mod + per-scenario isolated editor sidecar data
EditorData data = SheepApi.editor().data("com.example.mod"); // current scenarioTag, default when absent
data.set("selectedProvince", 12).save();                     // .sheep/editor-data/<modId>/<scenarioTag>.json
data.copyTo("other_scenario");                               // copy to another scenario
data.exportTo(Paths.get("backup.json"));                     // export
data.importFrom(Paths.get("backup.json"));                   // import (call save() to persist)

page.close();  // closes the opened page and removes the entry too
```

- Current editing state: `isEditingScenario()`, `isEditorScreenActive()`, `isMapEditor()`, `isEditorScreen(ScreenId)`, `editorScreens()`, `scenarioTag()`, `isCampaign()`, `scenario()`, `details()`, `activeProvinceId()`, `hoveredProvinceId()`.
- `addPage(modId, pageId, title, UiOverlay)` opens a custom page as a MODAL overlay; `openPage/closePage/isPageOpen`; `addEntry(...)` attaches to a specified native screen and opens the page on click; `replaceScreen/restoreScreen` forward to `Ui.screens()`.
- `EditorData` has the same data access methods as `SaveData`, plus `save()/trySave()/reload()/load(tag)/copyTo(tag)/exportTo(Path)/importFrom(Path)/delete()`; path `<sheepHome>/.sheep/editor-data/<modId>/<scenarioTag>.json`, automatically rejecting path traversal.
- Editor reads depend on real game `MapScenarios.scenarioEditorDetails`, `sActiveScenarioTag`, `scenarioEditor_isCampaign`, and `Game` current province fields; without game classes or outside the editor, they safely return null/empty/`-1`.

### 8.7 UFMS Reserved Interface (`sheep.api.ufms`, Interface Reservation Only)

```java
Ufms ufms = SheepApi.ufms();
UfmsCommands.Registration cmd = ufms.commands().register("sheep.ping", "health check",
        ctx -> { ctx.reply("pong " + ctx.actor().name()); return null; });
UfmsCommands.CommandResult result = ufms.commands().dispatch("/sheep.ping");
UfmsParticipant me = ufms.identity().local();
int order = ufms.identity().orderOf("local");
UfmsResult pause = ufms.time().pause();
UfmsSnapshots.Snapshot snap = ufms.snapshots().capture("before_turn");
// restore returns unsupported by default; future protocols take over via Ufms.setProvider(...)
```

- Commands: `register(name[, aliases, description], handler)` returns a closeable registration; `has/unregister/names/description`; `intercept(interceptor)` registers a pre-interceptor (returning a non-null result consumes/cancels the command); `dispatch(line)` / `dispatch(actor, line)` parse `/` prefix and whitespace arguments, unknown commands return `handled=false`, handler exceptions return `failure`, and each `CommandContext` has `actor()/command()/args()/rawLine()/reply()`.
- Identity and order: `UfmsParticipant(id, name, civId, order, host, local)`; `UfmsIdentity.all()/local()/isHost()/byId/byCivId/byName/orderOf`. The default single-player fallback is `id="local"` + current player civilization; after installing a `UfmsProvider`, the session layer supplies the real player list and order.
- Time: `UfmsTime.pause()/resume()/setSpeed(float)/advanceDays(int)/advanceTurns(int)/isPaused()/speed()`; local fallback reuses `Actions.pauseGame/resumeGame/setGameSpeed/advanceDays`; `advanceTurns` requires `UfmsProvider.advanceTurns` (otherwise unsupported).
- Snapshots: `UfmsSnapshots.capture([label[, metadata]])` currently records only turn/date/scenario/player civilization/civilization/province/army counts and custom metadata, and keeps `last()`; `restore(snapshot)` calls the provider only when `UfmsProvider.supportsSnapshotRestore()` is true, otherwise returns unsupported. Full world state serialization/restoration is left to a future UFMS implementation.
- `UfmsProvider` is a replaceable extension point: `participants()`, `pause/resume/setSpeed/advanceDays/advanceTurns` (returning null falls back locally), `supportsSnapshotRestore()/restoreSnapshot`. `Ufms.INSTANCE` is accessible via `SheepApi.ufms()`, and `setProvider/clearProviderForTests/status()` are available for integration and diagnostics.

### 8.8 Version Index and Diff Tools (Android)

```bash
# Export full class/method/field and method capability index (schema 1)
java -jar sheep-mobile-patcher.jar index-apk game.apk -o index.json
# Compare two APK indexes (added/removed/changed methods and fields)
java -jar sheep-mobile-patcher.jar diff-index old.json new.json
# Attach generic method hooks when patching (locator uses owner#method(descriptor))
java -jar sheep-mobile-patcher.jar patch game.apk -o patched.apk \
  --hook 'aoc.kingdoms.lukasz.jakowski.Game_Calendar#nextDays(I)V' \
  --hook-file hooks.json
```

- Index JSON example: `{"schema":1,"kind":"android-apk","package":"...","versionName":"...","versionCode":...,"classes":[{"name":"owner/Internal","methods":[{"name":"foo","desc":"(I)V","key":"owner/Internal#foo(I)V","static":false,"hookable":true,"capabilities":["BEFORE",...]}],"fields":[...]}]}`.
- `--hook-file` accepts a string array, `{"hooks":["owner#method(desc)"]}`, or an index JSON; in index mode, only methods with `"hook": true` are selected by default, and `--hook-all-hookable` batch-generates wrappers for methods with `"hookable": true` in the index.
- Android generic wrappers are written by `GenericSmaliPatcher` during patching and dispatched at runtime through `MobileHooks` → `MethodHookBridge` to `MethodHooks`; `index-apk` also outputs PairIP/package info, Hook capabilities, and field lists, and `diff-index` quickly discovers method signature drift after game updates.

### 8.9 Native Settlement Hook Event Catalog (0.9.6 Append, Version Unchanged)

During `SheepApiRuntime` initialization, `SettlementHooks` registers 30 native method entries as generic `MethodHooks` and converts each call into a typed event + raw Hook event (`args[0]` is the event object). The catalog can be enumerated via `SheepApi.settlementCatalog()` / `SettlementCatalog.all()`, and each `Entry` provides `id()/category()/selector()/beforeHook()/afterHook()/eventType()/eventName()/description()/cancellable()`.

| Category | Event Class / Script Event Name | Catalog ID | Covered Native Entry |
|---|---|---|---|
| Economy | `EconomySettlementEvent` / `economysettlement` | `economy.global.total_income`, `economy.global.gold`, `economy.civ.total_income`, `economy.civ.province_income`, `economy.civ.income` | `GameThread.updateTotalIncomePerMonth/updateGold`, `Civilization.updateTotalIncomePerMonth/updateProvincesIncomeAndExpenses/updateIncome` |
| Finance | `FinanceSettlementEvent` / `financesettlement` | `finance.global.gold_second`, `finance.global.army_maintenance`, `finance.global.loans`, `finance.global.legacy`, `finance.civ.army_maintenance`, `finance.civ.loans`, `finance.civ.legacy`, `finance.civ.manpower`, `finance.civ.diplomacy` | `GameThread.updateGold_2/updateArmyMaintenance/updateLoans/updateLegacyPerMonth`, `Civilization.updateArmyMaintenance/updateLoans/updateLegacyPerMonth/updateManpowerPerMonth/updateDiplomacyPerMonth` |
| Research | `ResearchSettlementEvent` / `researchsettlement` | `research.global.update`, `research.global.monthly`, `research.civ.monthly`, `research.civ.progress` | `GameThread.updateResearch/updateResearchPerMonth`, `Civilization.updateResearchPerMonth/addResearchProgress(F)` |
| Construction | `ConstructionSettlementEvent` / `constructionsettlement` | `construction.global.buildings`, `construction.global.wonders`, `construction.province.building`, `construction.province.wonder` | `GameThread_Turns.updateBuildingsUnderConstruction(I)/updateProvinceWonderConstruction`, `Province.updateBuildingsUnderConstrucion(I)/updateWonderConstruction` |
| Army arrival | `ArmyArrivalEvent` / `armyarrival` | `army.arrival` | `Game.updateActiveArmy_MoveUnits(String,int,int)` |
| Casualties | `CasualtyEvent` / `casualty` | `casualty.battle`, `casualty.army_destroyed`, `casualty.war_tally` | `Battle.updateBattle_SummaryCasualties(Z)`, `Province.armyDestroyed(String)`, `War.addCasualties(int,int)` |
| Country elimination | `CountryEliminatedEvent` / `countryeliminated` | `country.eliminated`, `country.elimination_cleanup` | `Game.removeCivilization(I)`, `DiplomacyManager.updateAfterRemoveCiv(I)` |
| Surrender | `SurrenderEvent` / `surrender` | `surrender.war` | `DiplomacyManager.surrenderWar(String,int)` (`before` is cancellable; skipping returns `false`) |
| Victory/defeat | `VictoryDefeatEvent` / `victorydefeat` | `victory_defeat.check` | `GameThread.checkGameOver()` |

- Every event has `SettlementStage stage()`, `isBefore()`, `isAfter()`, and `methodId()`; raw Hook constants in `Hooks` are `SETTLEMENT_*_BEFORE/AFTER` (`settlement.economy.*`, `settlement.finance.*`, `settlement.research.*`, `settlement.construction.*`, `settlement.army.arrival.*`, `settlement.casualties.*`, `settlement.country.eliminated.*`, `settlement.surrender.*`, `settlement.victory_defeat.*`).
- Economy/finance event fields: `kind()`, `civId()` (`-1` for global `GameThread` stages), `gold()`, `totalIncome()`, `totalExpenses()`, `manpower()`.
- Research event fields: `kind()`, `civId()`, `techId()`, `progress()`, `researchPerMonth()`, `researchLevel()`, `delta()` (increment argument of `addResearchProgress`).
- Construction event fields: `kind()`, `civId()`, `provinceId()`, `building()`, `buildingId()`, `constructionTimeLeft()`, `constructionTime()`; for `construction.province.building`, before captures the original building identity, and after reads the decremented remaining time (returns 0 when removed on completion).
- Army arrival fields: `armyKey()`, `fromProvinceId()`, `toProvinceId()`, `civId()`.
- Casualty fields: `kind()` (`BATTLE_SUMMARY` / `ARMY_DESTROYED` / `WAR_TALLY`), `provinceId()`, `battleKey()`, `armyKey()`, `civId()`, `casualties()`, `regiments()`, `attackerCivs()/defenderCivs()`, `attackerCasualties()/defenderCasualties()`, `attackerDefeatedArmies()/defenderDefeatedArmies()`, `flag()`; for the army destroyed event, `civId/regiments` are captured from before and carried to after.
- Country elimination fields: `kind()` (`REMOVED` / `DIPLOMACY_CLEANUP`), `civId()`, `civName()`, `civTag()`, `provinceCount()`, `capitalProvinceId()` (read in before, reused in after).
- Surrender fields: `warKey()`, `civId()`, `accepted()` (native return value in after, always `false` in before); `SurrenderEvent` implements `Cancellable`; cancelling before skips the original method and returns `false`, and no after is fired.
- Victory/defeat fields: `outcome()` (`NONE` / `DEFEAT` / `VICTORY`), `playerCivId()`, `playerProvinceCount()`, `aliveCivCount()`, `spectatorMode()`, `defeat()`, `victory()`, `gameLostScreen()`; `defeat` corresponds to the player having 0 provinces, and `victory()` is the heuristic "the player still has provinces and only 1 civilization is alive"; native builds only have the `GAME_LOST` screen (no separate victory screen).
- **PC**: `SheepApiRuntime` registers these hooks at startup before game classes load, and `GenericMethodHookTransformer` automatically generates wrappers for entries that exist in Steam/old builds; when old builds lack an entry, the corresponding event does not fire and other events are unaffected.
- **Android**: `ApkPatcher` automatically adds the 30 catalog entries as **optional** generic wrappers during patching (missing methods are skipped and recorded in notes); at runtime they are likewise registered into `MethodHooks` by `SettlementHooks.register()`. APKs patched with an older 0.9.6 patcher must be repatched to get these native settlement events.
- Scripts/rules can subscribe using the lowercase event names in the table above; `RuleEngine` placeholders (e.g. `{event.civId}`, `{event.kind}`, `{event.warKey}`) resolve automatically through event getters, and `cancel: true` on `surrender` can block surrender.
