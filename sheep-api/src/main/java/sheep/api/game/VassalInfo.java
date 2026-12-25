package sheep.api.game;

import sheep.api.core.GameReflect;

/** Read-only view of one vassal relation stored on a lord's Diplomacy object. */
public final class VassalInfo {
    private final Object raw;

    VassalInfo(Object raw) {
        this.raw = raw;
    }

    public Object unwrap() {
        return raw;
    }

    /** Vassal civilization id. */
    public int civId() {
        return GameReflect.intField(raw, "c", -1);
    }

    public int tributeLevel() {
        return GameReflect.intField(raw, "tL", 0);
    }

    public int manpowerLevel() {
        return GameReflect.intField(raw, "mL", 0);
    }

    public boolean canDeclareWar() {
        return GameReflect.booleanField(raw, "cW", true);
    }

    public float libertyDesire() {
        return GameReflect.floatField(raw, "lD", 0F);
    }
}
