package sheep.api.game;

import sheep.api.core.GameReflect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Read/write handle for a game civilization. Main thread only. */
public final class Civilization {
    private static final String GAME = "aoc.kingdoms.lukasz.jakowski.Game";
    private final Object raw;

    private Civilization(Object raw) {
        this.raw = raw;
    }

    public Object unwrap() {
        return raw;
    }

    public static Civilization find(int civId) {
        List<?> civs = GameReflect.staticList(GameReflect.cls(GAME), "lCivs");
        if (civs == null || civId < 0 || civId >= civs.size()) {
            return null;
        }
        Object raw = civs.get(civId);
        return raw == null ? null : new Civilization(raw);
    }

    public static List<Civilization> all() {
        List<?> civs = GameReflect.staticList(GameReflect.cls(GAME), "lCivs");
        if (civs == null) {
            return Collections.emptyList();
        }
        List<Civilization> out = new ArrayList<Civilization>();
        for (Object raw : civs) {
            if (raw != null) {
                out.add(new Civilization(raw));
            }
        }
        return out;
    }

    public static Civilization player() {
        Object player = GameReflect.staticField(GameReflect.cls(GAME), "player");
        if (player == null) {
            return null;
        }
        int id = GameReflect.intField(player, "iCivID", -1);
        return find(id);
    }

    public int id() {
        return GameReflect.intField(raw, "iCivID", -1);
    }

    public String name() {
        Object v = GameReflect.call(raw, "getCivName", new Class<?>[0]);
        if (v instanceof String) {
            return (String) v;
        }
        Object f = GameReflect.instanceField(raw, "sCivName");
        return f == null ? "" : String.valueOf(f);
    }

    public String tag() {
        Object v = GameReflect.call(raw, "getCivTag", new Class<?>[0]);
        if (v instanceof String) {
            return (String) v;
        }
        Object f = GameReflect.instanceField(raw, "realTag");
        return f == null ? "" : String.valueOf(f);
    }

    public float gold() {
        return GameReflect.floatField(raw, "fGold", 0F);
    }

    public float legacy() {
        return GameReflect.floatField(raw, "fLegacy", 0F);
    }

    public double manpower() {
        return GameReflect.doubleField(raw, "fManpower", 0D);
    }

    public double maxManpower() {
        return GameReflect.doubleField(raw, "fManpowerMax", 0D);
    }

    public float monthlyIncome() {
        return GameReflect.floatField(raw, "fTotalIncomePerMonth", 0F);
    }

    public float monthlyExpenses() {
        return GameReflect.floatField(raw, "fTotalExpensesPerMonth", 0F);
    }

    public float armyMaintenance() {
        return GameReflect.floatField(raw, "fArmyMaintenance", 0F);
    }

    public int regiments() {
        return GameReflect.intField(raw, "iRegiments", 0);
    }

    public int provinceCount() {
        Object v = GameReflect.call(raw, "getNumOfProvinces", new Class<?>[0]);
        return v instanceof Number ? ((Number) v).intValue() : provinces().size();
    }

    public List<Integer> provinces() {
        Object v = GameReflect.call(raw, "getProvinces", new Class<?>[0]);
        if (!(v instanceof List)) {
            return Collections.emptyList();
        }
        List<Integer> out = new ArrayList<Integer>();
        for (Object item : (List<?>) v) {
            if (item instanceof Number) {
                out.add(((Number) item).intValue());
            }
        }
        return out;
    }

    public int capitalProvinceId() {
        Object v = GameReflect.call(raw, "getCapitalProvinceID", new Class<?>[0]);
        return v instanceof Number ? ((Number) v).intValue() : -1;
    }

    public float stabilityLost() {
        return GameReflect.floatField(raw, "civStability_LostFrom100", 0F);
    }

    public boolean isAlive() {
        return provinceCount() > 0;
    }

    public int governmentId() {
        Object v = GameReflect.call(raw, "getIdeologyID", new Class<?>[0]);
        if (v instanceof Number) {
            return ((Number) v).intValue();
        }
        return GameReflect.intField(raw, "iIdeologyID", -1);
    }

    public float diplomacyPoints() {
        return GameReflect.floatField(raw, "fDiplomacy", 0F);
    }

    public int regimentsLimit() {
        return GameReflect.intField(raw, "iRegimentsLimit", 0);
    }

    public float researchPerMonth() {
        return GameReflect.floatField(raw, "fResearchPerMonth", 0F);
    }

    public float balance() {
        return monthlyIncome() - monthlyExpenses();
    }

    public Province capital() {
        if (capitalProvinceId() < 0) {
            return null;
        }
        Object v = GameReflect.call(raw, "getCapitalProvinceID", new Class<?>[0]);
        return v instanceof Number ? Province.find(((Number) v).intValue()) : null;
    }

    public Diplomacy diplomacy() {
        Diplomacy d = Diplomacy.of(id());
        return d;
    }

    public boolean isAtWarWith(int otherCivId) {
        return Diplomacy.atWar(id(), otherCivId);
    }

    public boolean isAlliedWith(int otherCivId) {
        return Diplomacy.allied(id(), otherCivId);
    }

    public List<Integer> atWarWith() {
        Diplomacy d = diplomacy();
        return d == null ? Collections.<Integer>emptyList() : d.atWarWith();
    }

    public List<Integer> allies() {
        Diplomacy d = diplomacy();
        return d == null ? Collections.<Integer>emptyList() : d.allies();
    }

    public Economy economy() {
        return Economy.of(id());
    }

    // ------------------------------------------------------------------
    // Mutations (main thread only; exposed as explicit action methods)
    // ------------------------------------------------------------------

    public void addGold(float amount) {
        Object r = GameReflect.call(raw, "addGold", new Class<?>[]{float.class}, amount);
        if (r == null && !hasMethod("addGold")) {
            GameReflect.setInstanceField(raw, "fGold", gold() + amount);
        }
    }

    public void setGold(float value) {
        addGold(value - gold());
    }

    public void addManpower(double amount) {
        setManpower(manpower() + amount);
    }

    public void addDiplomacyPoints(float amount) {
        GameReflect.setInstanceField(raw, "fDiplomacy", diplomacyPoints() + amount);
    }

    public void setManpower(double value) {
        GameReflect.call(raw, "setManpower", new Class<?>[]{double.class}, value);
        if (!hasMethod("setManpower")) {
            GameReflect.setInstanceField(raw, "fManpower", value);
        }
    }

    private boolean hasMethod(String name) {
        try {
            for (java.lang.reflect.Method m : raw.getClass().getMethods()) {
                if (m.getName().equals(name)) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }
}
