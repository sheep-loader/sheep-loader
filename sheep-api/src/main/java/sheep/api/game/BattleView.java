package sheep.api.game;

import sheep.api.core.GameReflect;

/** Read-only view over a raw Battle object. */
public final class BattleView {
    private final Object raw;

    public BattleView(Object raw) {
        this.raw = raw;
    }

    public Object raw() {
        return raw;
    }

    public Object unwrap() {
        return raw;
    }

    public String key() {
        Object v = GameReflect.instanceField(raw, "key");
        return v == null ? "" : String.valueOf(v);
    }

    public int provinceId() {
        return GameReflect.intField(raw, "provinceID", -1);
    }

    public int round() {
        return GameReflect.intField(raw, "roundID", 0);
    }

    public int battleWidth() {
        return GameReflect.intField(raw, "battleWidth", 0);
    }

    public int maxBattleWidth() {
        return GameReflect.intField(raw, "iMaxBattleWidth", 0);
    }

    public Object attackingArmy() {
        return GameReflect.instanceField(raw, "attackingArmy");
    }

    public Object defendingArmy() {
        return GameReflect.instanceField(raw, "defendingArmy");
    }
}
