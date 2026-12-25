package sheep.api.game;

import sheep.api.core.GameReflect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Read/write handle for a game civilization. Main thread only. */
public final class Civilization {
    private static final String GAME = "aoc.kingdoms.lukasz.jakowski.Game";
    private final Object raw;

    Civilization(Object raw) {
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
        return WorldCache.civilizations();
    }

    /** Finds the first living (or existing) civilization with the given tag (case-insensitive). */
    public static Civilization findByTag(String tag) {
        if (tag == null) {
            return null;
        }
        for (Civilization c : all()) {
            if (c.isAlive() && tag.equalsIgnoreCase(c.tag())) {
                return c;
            }
        }
        for (Civilization c : all()) {
            if (tag.equalsIgnoreCase(c.tag())) {
                return c;
            }
        }
        return null;
    }

    /** Finds the first civilization with the given display name (case-insensitive). */
    public static Civilization findByName(String name) {
        if (name == null) {
            return null;
        }
        for (Civilization c : all()) {
            if (name.equalsIgnoreCase(c.name())) {
                return c;
            }
        }
        return null;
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
    // Technology / loans / war weariness (0.8.5)
    // ------------------------------------------------------------------

    public int researchedTechnologyCount() {
        Object v = GameReflect.call(raw, "getResearchedTechnologies", new Class<?>[0]);
        if (v instanceof Number) return ((Number) v).intValue();
        Object list = GameReflect.instanceField(raw, "lTechResearched");
        if (list instanceof List) {
            int n = 0;
            for (Object item : (List<?>) list) {
                if (Boolean.TRUE.equals(item)) n++;
            }
            return n;
        }
        return 0;
    }

    public boolean hasTechnology(int techId) {
        Object v = GameReflect.call(raw, "getTechResearched", new Class<?>[]{int.class}, techId);
        if (v instanceof Boolean) return (Boolean) v;
        Object list = GameReflect.instanceField(raw, "lTechResearched");
        return list instanceof List && techId >= 0 && techId < ((List<?>) list).size()
                && Boolean.TRUE.equals(((List<?>) list).get(techId));
    }

    public int activeResearchId() {
        Object v = GameReflect.call(raw, "getActiveTechResearch", new Class<?>[0]);
        if (v instanceof Number) return ((Number) v).intValue();
        return GameReflect.intField(raw, "iAlternativeTechResearch", -1);
    }

    public float researchProgress(int techId) {
        Object v = GameReflect.call(raw, "getResearchProgress", new Class<?>[]{int.class}, techId);
        return v instanceof Number ? ((Number) v).floatValue() : 0F;
    }

    public int researchLevel() {
        Object v = GameReflect.call(raw, "getResearchLevel", new Class<?>[0]);
        return v instanceof Number ? ((Number) v).intValue() : 0;
    }

    public float warWeariness() {
        Object v = GameReflect.call(raw, "getWarWeariness", new Class<?>[0]);
        return v instanceof Number ? ((Number) v).floatValue() : 0F;
    }

    public float loansCost() {
        return GameReflect.floatField(raw, "fLoansCost", 0F);
    }

    public int loanCount() {
        Object list = GameReflect.instanceField(raw, "loans");
        if (list instanceof List) {
            return ((List<?>) list).size();
        }
        return GameReflect.intField(raw, "iLoansSize", 0);
    }

    public List<LoanInfo> loans() {
        Object list = GameReflect.instanceField(raw, "loans");
        if (!(list instanceof List)) {
            return Collections.emptyList();
        }
        List<LoanInfo> out = new ArrayList<LoanInfo>();
        for (Object item : (List<?>) list) {
            if (item != null) {
                out.add(new LoanInfo(item));
            }
        }
        return out;
    }

    public LoanInfo loan(int index) {
        List<LoanInfo> all = loans();
        return index >= 0 && index < all.size() ? all.get(index) : null;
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
