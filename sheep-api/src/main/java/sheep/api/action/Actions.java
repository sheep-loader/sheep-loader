package sheep.api.action;

import sheep.api.SheepApi;
import sheep.api.core.GameReflect;
import sheep.api.core.SheepApiRuntime;
import sheep.api.game.Army;
import sheep.api.game.Civilization;
import sheep.api.game.Diplomacy;
import sheep.api.game.Province;
import sheep.loader.api.SheepLogger;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * Best-effort programmatic actions backed by the game's own methods. All calls
 * must run on the main thread. Every method returns an {@link ActionResult}
 * with a reason and optional underlying error instead of silently failing.
 * Invalid ids, missing methods and rejected actions all yield {@code ok=false}.
 */
public final class Actions {
    public static final Actions INSTANCE = new Actions();

    private static final String DIPLOMACY_MANAGER = "aoc.kingdoms.lukasz.map.diplomacy.DiplomacyManager";
    private static final String CALENDAR = "aoc.kingdoms.lukasz.jakowski.Game_Calendar";
    private static final String GAME = "aoc.kingdoms.lukasz.jakowski.Game";

    private Actions() {
    }

    // ---------------- time / flow ----------------

    public ActionResult setGameSpeed(float speed) {
        ActionResult g = guard("setGameSpeed");
        if (g != null) return g;
        if (Float.isNaN(speed) || Float.isInfinite(speed) || speed < 0f) {
            return fail("setGameSpeed", "speed must be a finite non-negative number");
        }
        Class<?> cal = GameReflect.cls(CALENDAR);
        if (cal == null) return fail("setGameSpeed", "Game_Calendar class not found");
        float min = GameReflect.floatField(cal, "GAME_SPEED_MIN", Float.NaN);
        float max = GameReflect.floatField(cal, "GAME_SPEED_MAX", Float.NaN);
        float applied = speed;
        if (!Float.isNaN(min) && !Float.isNaN(max) && max > 0f) {
            applied = Math.max(min, Math.min(max, speed));
        }
        if (!GameReflect.setStaticField(cal, "GAME_SPEED", Float.valueOf(applied))) {
            return fail("setGameSpeed", "unable to set Game_Calendar.GAME_SPEED");
        }
        return ActionResult.ok("setGameSpeed") ;
    }

    public ActionResult pauseGame() {
        return setGameThreadPlay("pauseGame", false);
    }

    public ActionResult resumeGame() {
        return setGameThreadPlay("resumeGame", true);
    }

    private ActionResult setGameThreadPlay(String action, boolean play) {
        ActionResult g = guard(action);
        if (g != null) return g;
        Object thread = GameReflect.staticField(GameReflect.cls(GAME), "gameThread");
        if (thread == null) return fail(action, "Game.gameThread is not available");
        if (!GameReflect.setInstanceField(thread, "play", Boolean.valueOf(play))) {
            return fail(action, "unable to write GameThread.play");
        }
        return ActionResult.ok(action);
    }

    // ---------------- economy / province ----------------

    public ActionResult addGold(int civId, float amount) {
        ActionResult g = guard("addGold");
        if (g != null) return g;
        Civilization c = Civilization.find(civId);
        if (c == null) return fail("addGold", "unknown civilization " + civId);
        Object r = GameReflect.call(c.unwrap(), "addGold", new Class<?>[]{float.class}, amount);
        if (!hasMethod(c.unwrap().getClass(), "addGold", new Class<?>[]{float.class})) {
            GameReflect.setInstanceField(c.unwrap(), "fGold", Float.valueOf(c.gold() + amount));
        }
        return ActionResult.ok("addGold");
    }

    public ActionResult setGold(int civId, float amount) {
        ActionResult g = guard("setGold");
        if (g != null) return g;
        Civilization c = Civilization.find(civId);
        if (c == null) return fail("setGold", "unknown civilization " + civId);
        return addGold(civId, amount - c.gold());
    }

    public ActionResult addManpower(int civId, double amount) {
        ActionResult g = guard("addManpower");
        if (g != null) return g;
        Civilization c = Civilization.find(civId);
        if (c == null) return fail("addManpower", "unknown civilization " + civId);
        c.addManpower(amount);
        return ActionResult.ok("addManpower");
    }

    public ActionResult setTaxEfficiency(int provinceId, float value) {
        ActionResult g = guard("setTaxEfficiency");
        if (g != null) return g;
        Province p = Province.find(provinceId);
        if (p == null) return fail("setTaxEfficiency", "unknown province " + provinceId);
        p.setTaxEfficiency(value);
        return ActionResult.ok("setTaxEfficiency");
    }

    public ActionResult setDevastation(int provinceId, float value) {
        ActionResult g = guard("setDevastation");
        if (g != null) return g;
        Province p = Province.find(provinceId);
        if (p == null) return fail("setDevastation", "unknown province " + provinceId);
        p.setDevastation(value);
        return ActionResult.ok("setDevastation");
    }

    public ActionResult setLoot(int provinceId, float value) {
        ActionResult g = guard("setLoot");
        if (g != null) return g;
        Province p = Province.find(provinceId);
        if (p == null) return fail("setLoot", "unknown province " + provinceId);
        p.setLoot(value);
        return ActionResult.ok("setLoot");
    }

    /** Calls Province.addBuildingConstruction(building, buildingId) on the owning province object. */
    public ActionResult addBuildingConstruction(int provinceId, int building, int buildingId) {
        ActionResult g = guard("addBuildingConstruction");
        if (g != null) return g;
        Province p = Province.find(provinceId);
        if (p == null) return fail("addBuildingConstruction", "unknown province " + provinceId);
        return invokeBool("addBuildingConstruction", p.unwrapProvince(), "addBuildingConstruction",
                new Class<?>[]{int.class, int.class}, building, buildingId);
    }

    // ---------------- diplomacy ----------------

    public ActionResult declareWar(int attackerCivId, int defenderCivId) {
        ActionResult g = guard("declareWar");
        if (g != null) return g;
        if (attackerCivId == defenderCivId) return fail("declareWar", "a civilization cannot declare war on itself");
        ActionResult v = requireCivs("declareWar", attackerCivId, defenderCivId);
        if (v != null) return v;
        return invokeVoidStatic("declareWar", DIPLOMACY_MANAGER, "declareWar",
                new Class<?>[]{int.class, int.class}, attackerCivId, defenderCivId);
    }

    public ActionResult makePeace(String warKey) {
        ActionResult g = guard("makePeace");
        if (g != null) return g;
        if (warKey == null || warKey.trim().isEmpty()) return fail("makePeace", "warKey is required");
        return invokeBoolStatic("makePeace", DIPLOMACY_MANAGER, "whitePeace",
                new Class<?>[]{String.class}, warKey);
    }

    public ActionResult addAlliance(int civA, int civB) {
        return diplomacyVoid("addAlliance", "addAlliance", civA, civB);
    }

    public ActionResult removeAlliance(int civA, int civB) {
        return diplomacyVoid("removeAlliance", "removeAlliance", civA, civB);
    }

    public ActionResult addTruce(int civA, int civB) {
        return diplomacyVoid("addTruce", "addTruce", civA, civB);
    }

    public ActionResult addNonAggressionPact(int civA, int civB) {
        return diplomacyVoid("addNonAggressionPact", "addNonAggressionPact", civA, civB);
    }

    public ActionResult addMilitaryAccess(int civA, int civB) {
        ActionResult g = guard("addMilitaryAccess");
        if (g != null) return g;
        ActionResult v = requireCivs("addMilitaryAccess", civA, civB);
        if (v != null) return v;
        return invokeBoolStatic("addMilitaryAccess", DIPLOMACY_MANAGER, "addMilitaryAccess",
                new Class<?>[]{int.class, int.class}, civA, civB);
    }

    public ActionResult addGuarantee(int civA, int civB) {
        return diplomacyVoid("addGuarantee", "addGuarantee", civA, civB);
    }

    public ActionResult addVassal(int lordCivId, int vassalCivId) {
        if (lordCivId == vassalCivId) return fail("addVassal", "a civilization cannot vassalize itself");
        return diplomacyVoid("addVassal", "addVassal", lordCivId, vassalCivId);
    }

    private ActionResult diplomacyVoid(String action, String method, int civA, int civB) {
        ActionResult g = guard(action);
        if (g != null) return g;
        ActionResult v = requireCivs(action, civA, civB);
        if (v != null) return v;
        return invokeVoidStatic(action, DIPLOMACY_MANAGER, method,
                new Class<?>[]{int.class, int.class}, civA, civB);
    }

    public ActionResult removeTruce(int civA, int civB) {
        return diplomacyVoid("removeTruce", "removeTruce", civA, civB);
    }

    public ActionResult removeNonAggressionPact(int civA, int civB) {
        return diplomacyVoid("removeNonAggressionPact", "removeNonAggressionPact", civA, civB);
    }

    public ActionResult removeMilitaryAccess(int civA, int civB) {
        return diplomacyVoid("removeMilitaryAccess", "removeMilitaryAccess", civA, civB);
    }

    public ActionResult removeGuarantee(int civA, int civB) {
        return diplomacyVoid("removeGuarantee", "removeGuarantee", civA, civB);
    }

    public ActionResult removeVassal(int civId) {
        ActionResult g = guard("removeVassal");
        if (g != null) return g;
        if (Civilization.find(civId) == null) return fail("removeVassal", "unknown civilization " + civId);
        return invokeVoidStatic("removeVassal", DIPLOMACY_MANAGER, "removeVassal",
                new Class<?>[]{int.class}, civId);
    }

    public ActionResult setRelation(int civA, int civB, float value) {
        ActionResult g = guard("setRelation");
        if (g != null) return g;
        ActionResult v = requireCivs("setRelation", civA, civB);
        if (v != null) return v;
        Diplomacy da = Diplomacy.of(civA);
        Diplomacy db = Diplomacy.of(civB);
        if (da == null || db == null) return fail("setRelation", "diplomacy data not available");
        return invokeVoid("setRelation", da.unwrap(), "setRelation",
                new Class<?>[]{int.class, int.class, float.class}, civA, civB, value);
    }

    public ActionResult setVassalTributeLevel(int lordCivId, int vassalCivId, int level) {
        return vassalSetting("setVassalTributeLevel", "setVassal_TributeLevel",
                lordCivId, vassalCivId, new Class<?>[]{int.class, int.class}, vassalCivId, level);
    }

    public ActionResult setVassalManpowerLevel(int lordCivId, int vassalCivId, int level) {
        return vassalSetting("setVassalManpowerLevel", "setVassal_ManpowerLevel",
                lordCivId, vassalCivId, new Class<?>[]{int.class, int.class}, vassalCivId, level);
    }

    public ActionResult setVassalCanDeclareWar(int lordCivId, int vassalCivId, boolean canDeclareWar) {
        return vassalSetting("setVassalCanDeclareWar", "setVassal_CanDeclareWar",
                lordCivId, vassalCivId, new Class<?>[]{int.class, boolean.class}, vassalCivId, canDeclareWar);
    }

    private ActionResult vassalSetting(String action, String method, int lordCivId, int vassalCivId,
                                       Class<?>[] types, Object... extraArgs) {
        ActionResult g = guard(action);
        if (g != null) return g;
        ActionResult v = requireCivs(action, lordCivId, vassalCivId);
        if (v != null) return v;
        Diplomacy d = Diplomacy.of(lordCivId);
        if (d == null) return fail(action, "diplomacy data not available for " + lordCivId);
        return invokeVoid(action, d.unwrap(), method, types, extraArgs);
    }

    // ---------------- military ----------------

    /**
     * Creates an ArmyRecruit via its (provinceId, unitId, armyId, toArmyKey)
     * constructor and calls Civilization.recruitArmy(ArmyRecruit).
     */
    public ActionResult recruitArmy(int provinceId, int unitId, int armyId, String toArmyKey) {
        ActionResult g = guard("recruitArmy");
        if (g != null) return g;
        Province p = Province.find(provinceId);
        if (p == null) return fail("recruitArmy", "unknown province " + provinceId);
        Civilization civ = Civilization.find(p.ownerCivId());
        if (civ == null) return fail("recruitArmy", "province owner civilization not found");
        Object recruit;
        try {
            Class<?> cls = GameReflect.cls("aoc.kingdoms.lukasz.map.army.ArmyRecruit");
            if (cls == null) return fail("recruitArmy", "ArmyRecruit class not found");
            Constructor<?> ctor = cls.getConstructor(int.class, int.class, int.class, String.class);
            ctor.setAccessible(true);
            recruit = ctor.newInstance(provinceId, unitId, armyId, toArmyKey == null ? "" : toArmyKey);
        } catch (Throwable t) {
            return fail("recruitArmy", "unable to construct ArmyRecruit: " + rootMessage(t), t);
        }
        return invokeBool("recruitArmy", civ.unwrap(), "recruitArmy",
                new Class<?>[]{recruit.getClass()}, recruit);
    }

    /**
     * Calls Civilization.newMove(fromProvinceId, toProvinceId, armyKey, arg4, bool arg5).
     */
    public ActionResult moveArmy(int civId, int fromProvinceId, int toProvinceId, String armyKey, int arg4, boolean arg5) {
        ActionResult g = guard("moveArmy");
        if (g != null) return g;
        Civilization civ = Civilization.find(civId);
        if (civ == null) return fail("moveArmy", "unknown civilization " + civId);
        if (Province.find(fromProvinceId) == null) return fail("moveArmy", "unknown province " + fromProvinceId);
        if (Province.find(toProvinceId) == null) return fail("moveArmy", "unknown province " + toProvinceId);
        if (armyKey == null || armyKey.isEmpty()) return fail("moveArmy", "armyKey is required");
        return invokeBool("moveArmy", civ.unwrap(), "newMove",
                new Class<?>[]{int.class, int.class, String.class, int.class, boolean.class},
                fromProvinceId, toProvinceId, armyKey, arg4, arg5);
    }

    public ActionResult moveArmy(String armyKey, int toProvinceId) {
        Army army = Army.findByKey(armyKey);
        if (army == null) return fail("moveArmy", "army not found: " + armyKey);
        return moveArmy(army.civId(), army.provinceId(), toProvinceId, armyKey, 0, false);
    }

    public ActionResult disbandArmy(String armyKey) {
        ActionResult g = guard("disbandArmy");
        if (g != null) return g;
        Army a = Army.findByKey(armyKey);
        if (a == null) return fail("disbandArmy", "army not found: " + armyKey);
        Province p = Province.find(a.provinceId());
        if (p == null) return fail("disbandArmy", "army province not found: " + a.provinceId());
        return invokeVoid("disbandArmy", p.unwrapProvince(), "removeArmy",
                new Class<?>[]{String.class}, armyKey);
    }

    public ActionResult cancelAllRecruits(int civId) {
        ActionResult g = guard("cancelAllRecruits");
        if (g != null) return g;
        Civilization c = Civilization.find(civId);
        if (c == null) return fail("cancelAllRecruits", "unknown civilization " + civId);
        return invokeVoid("cancelAllRecruits", c.unwrap(), "cancelRecruitArmy_All", new Class<?>[0]);
    }

    // ---------------- province / ownership / government ----------------

    public ActionResult setProvinceOwner(int provinceId, int civId) {
        ActionResult g = guard("setProvinceOwner");
        if (g != null) return g;
        Province p = Province.find(provinceId);
        if (p == null) return fail("setProvinceOwner", "unknown province " + provinceId);
        if (Civilization.find(civId) == null) return fail("setProvinceOwner", "unknown civilization " + civId);
        Object raw = p.unwrapProvince();
        Method m = GameReflect.findMethod(raw.getClass(), "setCivID_RemoveOldAddNewToCiv", new Class<?>[]{int.class});
        if (m == null) {
            m = GameReflect.findMethod(raw.getClass(), "setCivID", new Class<?>[]{int.class});
        }
        if (m == null) return fail("setProvinceOwner", "no ownership-change method on Province");
        return invokeResolved("setProvinceOwner", m, raw, civId);
    }

    public ActionResult setProvinceController(int provinceId, int civId) {
        ActionResult g = guard("setProvinceController");
        if (g != null) return g;
        Province p = Province.find(provinceId);
        if (p == null) return fail("setProvinceController", "unknown province " + provinceId);
        if (Civilization.find(civId) == null) return fail("setProvinceController", "unknown civilization " + civId);
        return invokeVoid("setProvinceController", p.unwrapProvince(), "setOccupiedByCivID",
                new Class<?>[]{int.class}, civId);
    }

    public ActionResult setWasteland(int provinceId, int level) {
        ActionResult g = guard("setWasteland");
        if (g != null) return g;
        Province p = Province.find(provinceId);
        if (p == null) return fail("setWasteland", "unknown province " + provinceId);
        return invokeVoid("setWasteland", p.unwrapProvince(), "setWasteland",
                new Class<?>[]{int.class}, level);
    }

    public ActionResult cancelBuildingConstruction(int provinceId, int arg1, int building, int buildingId) {
        ActionResult g = guard("cancelBuildingConstruction");
        if (g != null) return g;
        Province p = Province.find(provinceId);
        if (p == null) return fail("cancelBuildingConstruction", "unknown province " + provinceId);
        return invokeBool("cancelBuildingConstruction", p.unwrapProvince(), "cancelBuildingConstruction",
                new Class<?>[]{int.class, int.class, int.class}, arg1, building, buildingId);
    }

    public ActionResult completeBuilding(int provinceId, int building, int buildingId) {
        ActionResult g = guard("completeBuilding");
        if (g != null) return g;
        Province p = Province.find(provinceId);
        if (p == null) return fail("completeBuilding", "unknown province " + provinceId);
        Object constructed;
        try {
            constructed = sheep.api.raw.Raw.create("aoc.kingdoms.lukasz.map.province.ProvinceConstructedBuilding",
                    Integer.valueOf(building), Integer.valueOf(buildingId));
        } catch (Throwable t) {
            return fail("completeBuilding", "unable to construct building: " + rootMessage(t), t);
        }
        return invokeVoid("completeBuilding", p.unwrapProvince(), "addNewBuilding",
                new Class<?>[]{constructed.getClass()}, constructed);
    }

    public ActionResult destroyBuilding(int provinceId, int building, int buildingId) {
        ActionResult g = guard("destroyBuilding");
        if (g != null) return g;
        Province p = Province.find(provinceId);
        if (p == null) return fail("destroyBuilding", "unknown province " + provinceId);
        return invokeVoid("destroyBuilding", p.unwrapProvince(), "destroyBuilding",
                new Class<?>[]{int.class, int.class}, building, buildingId);
    }

    public ActionResult moveCapital(int civId, int provinceId) {
        ActionResult g = guard("moveCapital");
        if (g != null) return g;
        Civilization c = Civilization.find(civId);
        if (c == null) return fail("moveCapital", "unknown civilization " + civId);
        if (Province.find(provinceId) == null) return fail("moveCapital", "unknown province " + provinceId);
        return invokeBool("moveCapital", c.unwrap(), "moveCapital", new Class<?>[]{int.class}, provinceId);
    }

    public ActionResult setGovernmentId(int civId, int governmentId) {
        ActionResult g = guard("setGovernmentId");
        if (g != null) return g;
        Civilization c = Civilization.find(civId);
        if (c == null) return fail("setGovernmentId", "unknown civilization " + civId);
        if (!GameReflect.setInstanceField(c.unwrap(), "iIdeologyID", Integer.valueOf(governmentId))) {
            return fail("setGovernmentId", "unable to write iIdeologyID");
        }
        return ActionResult.ok("setGovernmentId");
    }

    public ActionResult setStabilityLost(int civId, float value) {
        ActionResult g = guard("setStabilityLost");
        if (g != null) return g;
        Civilization c = Civilization.find(civId);
        if (c == null) return fail("setStabilityLost", "unknown civilization " + civId);
        if (!GameReflect.setInstanceField(c.unwrap(), "civStability_LostFrom100", Float.valueOf(value))) {
            return fail("setStabilityLost", "unable to write civStability_LostFrom100");
        }
        return ActionResult.ok("setStabilityLost");
    }

    // ---------------- technology / loans / war weariness ----------------

    public ActionResult setActiveResearch(int civId, int techId) {
        ActionResult g = guard("setActiveResearch");
        if (g != null) return g;
        Civilization c = Civilization.find(civId);
        if (c == null) return fail("setActiveResearch", "unknown civilization " + civId);
        return invokeVoid("setActiveResearch", c.unwrap(), "setActiveTechResearch",
                new Class<?>[]{int.class}, techId);
    }

    public ActionResult takeLoan(int civId) {
        ActionResult g = guard("takeLoan");
        if (g != null) return g;
        Civilization c = Civilization.find(civId);
        if (c == null) return fail("takeLoan", "unknown civilization " + civId);
        return invokeBool("takeLoan", c.unwrap(), "takeLoan", new Class<?>[0]);
    }

    public ActionResult repayLoan(int civId, int loanIndex) {
        ActionResult g = guard("repayLoan");
        if (g != null) return g;
        Civilization c = Civilization.find(civId);
        if (c == null) return fail("repayLoan", "unknown civilization " + civId);
        if (loanIndex < 0 || loanIndex >= c.loanCount()) {
            return fail("repayLoan", "loan index out of range: " + loanIndex);
        }
        return invokeBool("repayLoan", c.unwrap(), "repayLoan", new Class<?>[]{int.class}, loanIndex);
    }

    public ActionResult setWarWeariness(int civId, float value) {
        ActionResult g = guard("setWarWeariness");
        if (g != null) return g;
        Civilization c = Civilization.find(civId);
        if (c == null) return fail("setWarWeariness", "unknown civilization " + civId);
        return invokeVoid("setWarWeariness", c.unwrap(), "setWarWeariness",
                new Class<?>[]{float.class}, value);
    }

    public ActionResult advanceDays(int days) {
        ActionResult g = guard("advanceDays");
        if (g != null) return g;
        if (days <= 0) return fail("advanceDays", "days must be > 0");
        return invokeVoidStatic("advanceDays", CALENDAR, "nextDays", new Class<?>[]{int.class}, days);
    }

    // ---------------- helpers ----------------

    private static ActionResult guard(String action) {
        SheepApiRuntime rt = SheepApiRuntime.get();
        if (rt != null && !rt.context().isMainThread()) {
            return fail(action, "must be called on the game main thread");
        }
        return null;
    }

    private static ActionResult requireCivs(String action, int civA, int civB) {
        if (civA == civB) return fail(action, "both civilization ids are identical");
        if (Civilization.find(civA) == null) return fail(action, "unknown civilization " + civA);
        if (Civilization.find(civB) == null) return fail(action, "unknown civilization " + civB);
        return null;
    }

    private static boolean hasMethod(Class<?> cls, String name, Class<?>[] types) {
        return GameReflect.findMethod(cls, name, types) != null;
    }

    private static ActionResult invokeVoidStatic(String action, String clsName, String method,
                                                 Class<?>[] types, Object... args) {
        Class<?> cls = GameReflect.cls(clsName);
        if (cls == null) return fail(action, "class not found: " + clsName);
        Method m = GameReflect.findMethod(cls, method, types);
        if (m == null) return fail(action, "game method not found: " + clsName + "." + method);
        return invokeResolved(action, m, null, args);
    }

    private static ActionResult invokeBoolStatic(String action, String clsName, String method,
                                                 Class<?>[] types, Object... args) {
        Class<?> cls = GameReflect.cls(clsName);
        if (cls == null) return fail(action, "class not found: " + clsName);
        Method m = GameReflect.findMethod(cls, method, types);
        if (m == null) return fail(action, "game method not found: " + clsName + "." + method);
        return invokeResolvedBool(action, m, null, args);
    }

    private static ActionResult invokeVoid(String action, Object target, String method,
                                           Class<?>[] types, Object... args) {
        if (target == null) return fail(action, "target is null");
        Method m = GameReflect.findMethod(target.getClass(), method, types);
        if (m == null) return fail(action, "game method not found: " + target.getClass().getSimpleName() + "." + method);
        return invokeResolved(action, m, target, args);
    }

    private static ActionResult invokeBool(String action, Object target, String method,
                                           Class<?>[] types, Object... args) {
        if (target == null) return fail(action, "target is null");
        Method m = GameReflect.findMethod(target.getClass(), method, types);
        if (m == null) return fail(action, "game method not found: " + target.getClass().getSimpleName() + "." + method);
        return invokeResolvedBool(action, m, target, args);
    }

    private static ActionResult invokeResolved(String action, Method m, Object target, Object... args) {
        try {
            m.setAccessible(true);
            Object receiver = java.lang.reflect.Modifier.isStatic(m.getModifiers()) ? null : target;
            m.invoke(receiver, args);
            return ActionResult.ok(action);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            return fail(action, "game method threw " + cause.getClass().getSimpleName() + ": " + cause.getMessage(), cause);
        } catch (Throwable t) {
            return fail(action, "invocation failed: " + t, t);
        }
    }

    private static ActionResult invokeResolvedBool(String action, Method m, Object target, Object... args) {
        try {
            m.setAccessible(true);
            Object receiver = java.lang.reflect.Modifier.isStatic(m.getModifiers()) ? null : target;
            Object result = m.invoke(receiver, args);
            if (result instanceof Boolean && (Boolean) result) {
                return ActionResult.ok(action);
            }
            if (result instanceof Boolean) {
                return fail(action, "game rejected action");
            }
            return fail(action, "game method did not return boolean");
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            return fail(action, "game method threw " + cause.getClass().getSimpleName() + ": " + cause.getMessage(), cause);
        } catch (Throwable t) {
            return fail(action, "invocation failed: " + t, t);
        }
    }

    private static ActionResult fail(String action, String reason) {
        return fail(action, reason, null);
    }

    private static ActionResult fail(String action, String reason, Throwable error) {
        SheepApiRuntime rt = SheepApiRuntime.get();
        if (rt != null) {
            SheepLogger log = rt.context().logger();
            if (log != null) {
                log.warn("Action " + action + " failed: " + reason);
            }
        }
        return ActionResult.failure(action, reason, error);
    }

    private static String rootMessage(Throwable t) {
        Throwable cur = t;
        while (cur.getCause() != null && cur.getCause() != cur) {
            cur = cur.getCause();
        }
        return cur.getMessage() == null ? cur.getClass().getSimpleName() : cur.getMessage();
    }
}
