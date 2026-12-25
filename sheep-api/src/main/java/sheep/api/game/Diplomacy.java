package sheep.api.game;

import sheep.api.core.GameReflect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Read-only diplomacy queries for one civilization. Main thread only. */
public final class Diplomacy {
    private static final String GAME = "aoc.kingdoms.lukasz.jakowski.Game";
    private static final String MANAGER = "aoc.kingdoms.lukasz.map.diplomacy.DiplomacyManager";
    private final int civId;
    private final Object raw;

    private Diplomacy(int civId, Object raw) {
        this.civId = civId;
        this.raw = raw;
    }

    public static Diplomacy of(int civId) {
        Civilization civ = Civilization.find(civId);
        if (civ == null) {
            return null;
        }
        Object d = GameReflect.instanceField(civ.unwrap(), "diplomacy");
        if (d == null) {
            d = GameReflect.call(civ.unwrap(), "getDiplomacy", new Class<?>[0]);
        }
        return d == null ? null : new Diplomacy(civId, d);
    }

    public int civId() {
        return civId;
    }

    public Object unwrap() {
        return raw;
    }

    /** Relation value of this civilization towards {@code otherCivId}. */
    public float relationTo(int otherCivId) {
        Object v = GameReflect.call(raw, "getRelation", new Class<?>[]{int.class}, otherCivId);
        return v instanceof Number ? ((Number) v).floatValue() : 0F;
    }

    public boolean isAtWarWith(int otherCivId) {
        return atWar(civId, otherCivId);
    }

    public boolean isAlliedWith(int otherCivId) {
        return allied(civId, otherCivId);
    }

    public boolean haveTruce(int otherCivId) {
        return boolCall("haveTruce", otherCivId);
    }

    public boolean haveNonAggressionPact(int otherCivId) {
        return boolCall("haveNonAggressionPact", otherCivId);
    }

    public boolean haveMilitaryAccess(int otherCivId) {
        return boolCall("haveMilitaryAccess", otherCivId);
    }

    public boolean haveGuarantee(int otherCivId) {
        return boolCall("haveGuarantee", otherCivId);
    }

    /** Enemy civilization ids currently at war with this civilization. */
    public List<Integer> atWarWith() {
        return intListField("atWar");
    }

    /** Civilization ids that have an alliance with this civilization. */
    public List<Integer> allies() {
        return intMapKeys("alliance");
    }

    public List<Integer> truces() {
        return intMapKeys("truce");
    }

    public List<Integer> nonAggressionPacts() {
        return intMapKeys("nonAggressionPact");
    }

    public List<Integer> militaryAccessPartners() {
        return intMapKeys("militaryAccess");
    }

    public List<Integer> guarantees() {
        return intMapKeys("guarantee");
    }

    private boolean boolCall(String name, int arg) {
        Object v = GameReflect.call(raw, name, new Class<?>[]{int.class}, arg);
        return v instanceof Boolean && (Boolean) v;
    }

    private List<Integer> intListField(String field) {
        Object v = GameReflect.instanceField(raw, field);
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

    private List<Integer> intMapKeys(String field) {
        Object v = GameReflect.instanceField(raw, field);
        if (!(v instanceof Map)) {
            return Collections.emptyList();
        }
        List<Integer> out = new ArrayList<Integer>();
        for (Object key : ((Map<?, ?>) v).keySet()) {
            if (key instanceof Number) {
                out.add(((Number) key).intValue());
            }
        }
        return out;
    }

    // ------------------------------------------------------------------
    // Static pair queries (via DiplomacyManager)
    // ------------------------------------------------------------------

    public static boolean atWar(int civA, int civB) {
        Object v = GameReflect.callStatic(GameReflect.cls(MANAGER), "isAtWar",
                new Class<?>[]{int.class, int.class}, civA, civB);
        return v instanceof Boolean && (Boolean) v;
    }

    public static boolean allied(int civA, int civB) {
        Object v = GameReflect.callStatic(GameReflect.cls(MANAGER), "isAlly",
                new Class<?>[]{int.class, int.class}, civA, civB);
        return v instanceof Boolean && (Boolean) v;
    }

    public static float relation(int civA, int civB) {
        Object a = GameReflect.staticField(GameReflect.cls(GAME), "lCivs");
        Diplomacy d = of(civA);
        return d == null ? 0F : d.relationTo(civB);
    }
}
