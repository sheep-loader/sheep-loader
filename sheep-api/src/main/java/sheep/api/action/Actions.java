package sheep.api.action;

import sheep.api.core.GameReflect;
import sheep.api.game.Army;
import sheep.api.game.Civilization;
import sheep.api.game.Diplomacy;
import sheep.api.game.Province;
import sheep.api.raw.Raw;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Best-effort programmatic actions backed by the game's own methods. All calls
 * must run on the main thread. Return values mirror the game method's result
 * where available; invalid ids or missing methods return false instead of
 * throwing into game code.
 */
public final class Actions {
    public static final Actions INSTANCE = new Actions();

    private static final String DIPLOMACY_MANAGER = "aoc.kingdoms.lukasz.map.diplomacy.DiplomacyManager";
    private static final String CALENDAR = "aoc.kingdoms.lukasz.jakowski.Game_Calendar";
    private static final String GAME = "aoc.kingdoms.lukasz.jakowski.Game";

    private Actions() {
    }

    // ---------------- time / flow ----------------

    public boolean setGameSpeed(float speed) {
        GameReflect.setStaticField(GameReflect.cls(CALENDAR), "GAME_SPEED", Float.valueOf(speed));
        return true;
    }

    public boolean pauseGame() {
        Object thread = GameReflect.staticField(GameReflect.cls(GAME), "gameThread");
        return thread != null && GameReflect.setInstanceField(thread, "play", Boolean.FALSE);
    }

    public boolean resumeGame() {
        Object thread = GameReflect.staticField(GameReflect.cls(GAME), "gameThread");
        return thread != null && GameReflect.setInstanceField(thread, "play", Boolean.TRUE);
    }

    // ---------------- economy / province ----------------

    public boolean addGold(int civId, float amount) {
        Civilization c = Civilization.find(civId);
        if (c == null) return false;
        c.addGold(amount);
        return true;
    }

    public boolean setGold(int civId, float amount) {
        Civilization c = Civilization.find(civId);
        if (c == null) return false;
        c.setGold(amount);
        return true;
    }

    public boolean addManpower(int civId, double amount) {
        Civilization c = Civilization.find(civId);
        if (c == null) return false;
        c.addManpower(amount);
        return true;
    }

    public boolean setTaxEfficiency(int provinceId, float value) {
        Province p = Province.find(provinceId);
        if (p == null) return false;
        p.setTaxEfficiency(value);
        return true;
    }

    public boolean setDevastation(int provinceId, float value) {
        Province p = Province.find(provinceId);
        if (p == null) return false;
        p.setDevastation(value);
        return true;
    }

    public boolean setLoot(int provinceId, float value) {
        Province p = Province.find(provinceId);
        if (p == null) return false;
        p.setLoot(value);
        return true;
    }

    /** Calls Province.addBuildingConstruction(building, buildingId) on the owning province object. */
    public boolean addBuildingConstruction(int provinceId, int building, int buildingId) {
        Province p = Province.find(provinceId);
        if (p == null) return false;
        Object raw = p.unwrapProvince();
        Object result = GameReflect.call(raw, "addBuildingConstruction",
                new Class<?>[]{int.class, int.class}, building, buildingId);
        return result instanceof Boolean && (Boolean) result;
    }

    // ---------------- diplomacy ----------------

    public boolean declareWar(int attackerCivId, int defenderCivId) {
        return callVoid(DIPLOMACY_MANAGER, "declareWar", new Class<?>[]{int.class, int.class}, attackerCivId, defenderCivId);
    }

    public boolean makePeace(String warKey) {
        return boolStatic(DIPLOMACY_MANAGER, "whitePeace", new Class<?>[]{String.class}, warKey);
    }

    public boolean addAlliance(int civA, int civB) {
        return callVoid(DIPLOMACY_MANAGER, "addAlliance", new Class<?>[]{int.class, int.class}, civA, civB);
    }

    public boolean removeAlliance(int civA, int civB) {
        return callVoid(DIPLOMACY_MANAGER, "removeAlliance", new Class<?>[]{int.class, int.class}, civA, civB);
    }

    public boolean addTruce(int civA, int civB) {
        return callVoid(DIPLOMACY_MANAGER, "addTruce", new Class<?>[]{int.class, int.class}, civA, civB);
    }

    public boolean addNonAggressionPact(int civA, int civB) {
        return callVoid(DIPLOMACY_MANAGER, "addNonAggressionPact", new Class<?>[]{int.class, int.class}, civA, civB);
    }

    public boolean addMilitaryAccess(int civA, int civB) {
        return boolStatic(DIPLOMACY_MANAGER, "addMilitaryAccess", new Class<?>[]{int.class, int.class}, civA, civB);
    }

    public boolean addGuarantee(int civA, int civB) {
        return callVoid(DIPLOMACY_MANAGER, "addGuarantee", new Class<?>[]{int.class, int.class}, civA, civB);
    }

    public boolean addVassal(int lordCivId, int vassalCivId) {
        return callVoid(DIPLOMACY_MANAGER, "addVassal", new Class<?>[]{int.class, int.class}, lordCivId, vassalCivId);
    }

    // ---------------- military ----------------

    /**
     * Creates an ArmyRecruit via its (provinceId, unitId, armyId, toArmyKey)
     * constructor and calls Civilization.recruitArmy(ArmyRecruit).
     */
    public boolean recruitArmy(int provinceId, int unitId, int armyId, String toArmyKey) {
        Province p = Province.find(provinceId);
        if (p == null) return false;
        Civilization civ = Civilization.find(p.ownerCivId());
        if (civ == null) return false;
        Object recruit = null;
        try {
            Class<?> cls = GameReflect.cls("aoc.kingdoms.lukasz.map.army.ArmyRecruit");
            if (cls == null) return false;
            Constructor<?> ctor = cls.getConstructor(int.class, int.class, int.class, String.class);
            ctor.setAccessible(true);
            recruit = ctor.newInstance(provinceId, unitId, armyId, toArmyKey == null ? "" : toArmyKey);
        } catch (Throwable t) {
            return false;
        }
        Object result = GameReflect.call(civ.unwrap(), "recruitArmy",
                new Class<?>[]{recruit.getClass()}, recruit);
        return result instanceof Boolean && (Boolean) result;
    }

    /**
     * Calls Civilization.newMove(fromProvinceId, toProvinceId, armyKey, arg4, arg5).
     * arg4 is the game's army-move mode/parameter and arg5 the boolean flag from
     * the original 5-argument signature; pass 0/false when unsure.
     */
    public boolean moveArmy(int civId, int fromProvinceId, int toProvinceId, String armyKey, int arg4, boolean arg5) {
        Civilization civ = Civilization.find(civId);
        if (civ == null || armyKey == null) return false;
        Object result = GameReflect.call(civ.unwrap(), "newMove",
                new Class<?>[]{int.class, int.class, String.class, int.class, boolean.class},
                fromProvinceId, toProvinceId, armyKey, arg4, arg5);
        return result instanceof Boolean && (Boolean) result;
    }

    public boolean moveArmy(String armyKey, int toProvinceId) {
        for (Army a : Army.all()) {
            if (a.key().equals(armyKey)) {
                return moveArmy(a.civId(), a.provinceId(), toProvinceId, armyKey, 0, false);
            }
        }
        return false;
    }

    // ---------------- province / diplomacy / military (reflection escape wrappers) ----------------

    /** Changes province ownership via the game's own ownership-change method when present. */
    public boolean setProvinceOwner(int provinceId, int civId) {
        Province p = Province.find(provinceId);
        if (p == null) return false;
        try {
            Object raw = p.unwrapProvince();
            if (GameReflect.resolveMethod(raw.getClass(), "setCivID_RemoveOldAddNewToCiv", new Object[]{Integer.valueOf(civId)}) != null) {
                Raw.call(raw, "setCivID_RemoveOldAddNewToCiv", Integer.valueOf(civId));
                return true;
            }
            if (GameReflect.resolveMethod(raw.getClass(), "setCivID", new Object[]{Integer.valueOf(civId)}) != null) {
                Raw.call(raw, "setCivID", Integer.valueOf(civId));
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public boolean setProvinceController(int provinceId, int civId) {
        Province p = Province.find(provinceId);
        if (p == null) return false;
        try {
            Raw.call(p.unwrapProvince(), "setOccupiedByCivID", Integer.valueOf(civId));
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public boolean setWasteland(int provinceId, int level) {
        Province p = Province.find(provinceId);
        if (p == null) return false;
        try {
            Raw.call(p.unwrapProvince(), "setWasteland", Integer.valueOf(level));
            return true;
        } catch (Throwable ignored) {
            try {
                List<?> data = Raw.listStatic(Raw.GAME, "lProvincesData");
                if (data != null && provinceId >= 0 && provinceId < data.size()) {
                    Raw.call(data.get(provinceId), "setWastelandLevel", Integer.valueOf(level));
                    return true;
                }
            } catch (Throwable ignored2) {
            }
            return false;
        }
    }

    public boolean cancelBuildingConstruction(int provinceId, int arg1, int building, int buildingId) {
        Province p = Province.find(provinceId);
        if (p == null) return false;
        Object r = GameReflect.call(p.unwrapProvince(), "cancelBuildingConstruction",
                new Class<?>[]{int.class, int.class, int.class}, arg1, building, buildingId);
        return r instanceof Boolean && (Boolean) r;
    }

    public boolean completeBuilding(int provinceId, int building, int buildingId) {
        Province p = Province.find(provinceId);
        if (p == null) return false;
        try {
            Object constructed = Raw.create("aoc.kingdoms.lukasz.map.province.ProvinceConstructedBuilding",
                    Integer.valueOf(building), Integer.valueOf(buildingId));
            Raw.call(p.unwrapProvince(), "addNewBuilding", constructed);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public boolean destroyBuilding(int provinceId, int building, int buildingId) {
        Province p = Province.find(provinceId);
        if (p == null) return false;
        try {
            Raw.call(p.unwrapProvince(), "destroyBuilding", Integer.valueOf(building), Integer.valueOf(buildingId));
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public boolean setRelation(int civA, int civB, float value) {
        try {
            Civilization a = Civilization.find(civA);
            Civilization b = Civilization.find(civB);
            if (a == null || b == null) return false;
            Object da = GameReflect.instanceField(a.unwrap(), "diplomacy");
            Object db = GameReflect.instanceField(b.unwrap(), "diplomacy");
            if (da == null || db == null) return false;
            Raw.call(da, "setRelation", Integer.valueOf(civA), Integer.valueOf(civB), Float.valueOf(value));
            Raw.call(db, "setRelation", Integer.valueOf(civB), Integer.valueOf(civA), Float.valueOf(value));
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public boolean removeTruce(int civA, int civB) {
        return callVoid(DIPLOMACY_MANAGER, "removeTruce", new Class<?>[]{int.class, int.class}, civA, civB);
    }

    public boolean removeNonAggressionPact(int civA, int civB) {
        return callVoid(DIPLOMACY_MANAGER, "removeNonAggressionPact", new Class<?>[]{int.class, int.class}, civA, civB);
    }

    public boolean removeMilitaryAccess(int civA, int civB) {
        return callVoid(DIPLOMACY_MANAGER, "removeMilitaryAccess", new Class<?>[]{int.class, int.class}, civA, civB);
    }

    public boolean removeGuarantee(int civA, int civB) {
        return callVoid(DIPLOMACY_MANAGER, "removeGuarantee", new Class<?>[]{int.class, int.class}, civA, civB);
    }

    public boolean removeVassal(int civId) {
        return callVoid(DIPLOMACY_MANAGER, "removeVassal", new Class<?>[]{int.class}, civId);
    }

    public boolean moveCapital(int civId, int provinceId) {
        Civilization c = Civilization.find(civId);
        if (c == null) return false;
        Object v = GameReflect.call(c.unwrap(), "moveCapital", new Class<?>[]{int.class}, provinceId);
        return v instanceof Boolean && (Boolean) v;
    }

    public boolean disbandArmy(String armyKey) {
        if (armyKey == null) return false;
        for (Army a : Army.all()) {
            if (armyKey.equals(a.key())) {
                try {
                    Province p = Province.find(a.provinceId());
                    if (p == null) return false;
                    Raw.call(p.unwrapProvince(), "removeArmy", armyKey);
                    return true;
                } catch (Throwable t) {
                    return false;
                }
            }
        }
        return false;
    }

    public boolean cancelAllRecruits(int civId) {
        Civilization c = Civilization.find(civId);
        if (c == null) return false;
        Object r = GameReflect.call(c.unwrap(), "cancelRecruitArmy_All", new Class<?>[0]);
        // void method returns null on success and also on missing method; verify method exists
        return GameReflect.resolveMethod(c.unwrap().getClass(), "cancelRecruitArmy_All", new Object[0]) != null;
    }

    public boolean advanceDays(int days) {
        try {
            Raw.callStatic(Raw.CALENDAR, "nextDays", Integer.valueOf(days));
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public boolean setGovernmentId(int civId, int governmentId) {
        Civilization c = Civilization.find(civId);
        if (c == null) return false;
        return GameReflect.setInstanceField(c.unwrap(), "iIdeologyID", Integer.valueOf(governmentId));
    }

    public boolean setStabilityLost(int civId, float value) {
        Civilization c = Civilization.find(civId);
        if (c == null) return false;
        return GameReflect.setInstanceField(c.unwrap(), "civStability_LostFrom100", Float.valueOf(value));
    }

    // ---------------- helpers ----------------

    private static boolean callVoid(String clsName, String method, Class<?>[] types, Object... args) {
        Object target = GameReflect.cls(clsName);
        if (target == null) return false;
        try {
            Method m = ((Class<?>) target).getDeclaredMethod(method, types);
            m.setAccessible(true);
            m.invoke(null, args);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean boolStatic(String clsName, String method, Class<?>[] types, Object... args) {
        Object v = GameReflect.callStatic(GameReflect.cls(clsName), method, types, args);
        return v instanceof Boolean && (Boolean) v;
    }
}
