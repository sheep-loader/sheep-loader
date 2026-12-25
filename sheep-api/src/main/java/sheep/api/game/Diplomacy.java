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

    public boolean haveGuaranteeByCivID(int otherCivId) {
        return boolCall("haveGuaranteeByCivID", otherCivId);
    }

    public boolean haveDefensivePact(int otherCivId) {
        return boolCall("haveDefensivePact", otherCivId);
    }

    public boolean isRival(int otherCivId) {
        return boolCall("isRival", otherCivId);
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

    /** Civilization ids that guarantee this civilization. */
    public List<Integer> guaranteedBy() {
        return intMapKeys("guaranteeByCivID");
    }

    public List<Integer> defensivePacts() {
        return intMapKeys("defensivePact");
    }

    public List<Integer> rivals() {
        return intMapKeys("rivals");
    }

    public List<Integer> improvingRelations() {
        return relationActionCivIds("improvingRelations");
    }

    public List<Integer> damagingRelations() {
        return relationActionCivIds("damagingRelations");
    }

    private List<Integer> relationActionCivIds(String field) {
        Object v = GameReflect.instanceField(raw, field);
        if (!(v instanceof List)) {
            return Collections.emptyList();
        }
        List<Integer> out = new ArrayList<Integer>();
        for (Object item : (List<?>) v) {
            if (item == null) continue;
            Object id = GameReflect.instanceField(item, "iCivID");
            if (id instanceof Number) out.add(((Number) id).intValue());
        }
        return out;
    }

    /** Vassals of this civilization, with tribute/manpower/liberty metadata. */
    public List<VassalInfo> vassals() {
        Object v = GameReflect.instanceField(raw, "lVassals");
        if (!(v instanceof List)) {
            return Collections.emptyList();
        }
        List<VassalInfo> out = new ArrayList<VassalInfo>();
        for (Object item : (List<?>) v) {
            if (item != null) out.add(new VassalInfo(item));
        }
        return out;
    }

    /** Vassal civilization ids only. */
    public List<Integer> vassalCivIds() {
        List<Integer> out = new ArrayList<Integer>();
        for (VassalInfo v : vassals()) {
            out.add(v.civId());
        }
        return out;
    }

    /** Returns the lord/overlord civilization id if this civilization is a vassal, otherwise -1. */
    public int overlordCivId() {
        for (Civilization c : Civilization.all()) {
            if (c.id() == civId) continue;
            Diplomacy d = Diplomacy.of(c.id());
            if (d == null) continue;
            for (VassalInfo v : d.vassals()) {
                if (v.civId() == civId) return c.id();
            }
        }
        return -1;
    }

    public boolean isVassal() {
        return overlordCivId() >= 0;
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
