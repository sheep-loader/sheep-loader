package sheep.api.game;

import sheep.api.core.GameReflect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Read-only handle for a game ArmyDivision. Main thread only. */
public final class Army {
    private static final String GAME = "aoc.kingdoms.lukasz.jakowski.Game";
    private final Object raw;

    private Army(Object raw) {
        this.raw = raw;
    }

    public Object unwrap() {
        return raw;
    }

    public static Army wrap(Object raw) {
        return raw == null ? null : new Army(raw);
    }

    public static List<Army> all() {
        List<Army> out = new ArrayList<Army>();
        List<?> provinces = GameReflect.staticList(GameReflect.cls(GAME), "lProvinces");
        if (provinces == null) {
            return out;
        }
        for (int i = 0; i < provinces.size(); i++) {
            Object province = provinces.get(i);
            if (province == null) {
                continue;
            }
            Object sizeObj = GameReflect.call(province, "getArmySize", new Class<?>[0]);
            int size = sizeObj instanceof Number ? ((Number) sizeObj).intValue() : 0;
            for (int j = 0; j < size; j++) {
                Object raw = GameReflect.call(province, "getArmy", new Class<?>[]{int.class}, j);
                if (raw != null) {
                    out.add(new Army(raw));
                }
            }
        }
        return out;
    }

    public static List<Army> inProvince(int provinceId) {
        List<Army> out = new ArrayList<Army>();
        Province province = Province.find(provinceId);
        if (province == null) {
            return out;
        }
        Object sizeObj = GameReflect.call(province.unwrapProvince(), "getArmySize", new Class<?>[0]);
        int size = sizeObj instanceof Number ? ((Number) sizeObj).intValue() : 0;
        for (int i = 0; i < size; i++) {
            Object raw = GameReflect.call(province.unwrapProvince(), "getArmy", new Class<?>[]{int.class}, i);
            if (raw != null) {
                out.add(new Army(raw));
            }
        }
        return out;
    }

    public static List<Army> ofCiv(int civId) {
        List<Army> out = new ArrayList<Army>();
        for (Army a : all()) {
            if (a.civId() == civId) {
                out.add(a);
            }
        }
        return out;
    }

    public static List<Army> playerArmies() {
        Civilization player = Civilization.player();
        return player == null ? Collections.<Army>emptyList() : ofCiv(player.id());
    }

    public String key() {
        Object v = GameReflect.instanceField(raw, "key");
        return v == null ? "" : String.valueOf(v);
    }

    public int civId() {
        Object v = GameReflect.instanceField(raw, "civID");
        return v instanceof Number ? ((Number) v).intValue() : -1;
    }

    public int provinceId() {
        Object v = GameReflect.instanceField(raw, "provinceID");
        return v instanceof Number ? ((Number) v).intValue() : -1;
    }

    public float morale() {
        return GameReflect.floatField(raw, "fMorale", 0F);
    }

    public int regiments() {
        return GameReflect.intField(raw, "iArmyRegimentSize", 0);
    }

    public boolean inMovement() {
        return GameReflect.booleanField(raw, "inMovement", false);
    }

    public boolean inBattle() {
        return GameReflect.booleanField(raw, "inBattle", false);
    }

    public boolean inRetreat() {
        return GameReflect.booleanField(raw, "inRetreat", false);
    }
}
