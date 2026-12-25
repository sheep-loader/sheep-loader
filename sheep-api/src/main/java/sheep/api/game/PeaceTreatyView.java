package sheep.api.game;

import sheep.api.core.GameReflect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Read-only view over a raw PeaceTreaty object. */
public final class PeaceTreatyView {
    private final Object raw;

    public PeaceTreatyView(Object raw) {
        this.raw = raw;
    }

    public Object raw() {
        return raw;
    }

    public Object unwrap() {
        return raw;
    }

    public String warKey() {
        Object v = GameReflect.instanceField(raw, "warKey");
        return v == null ? "" : String.valueOf(v);
    }

    public int civA() {
        return GameReflect.intField(raw, "iCivID", -1);
    }

    public int civB() {
        return GameReflect.intField(raw, "iCivID2", -1);
    }

    public float score() {
        return GameReflect.floatField(raw, "fScore", 0F);
    }

    public float scoreTotal() {
        return GameReflect.floatField(raw, "fScoreTotal", 0F);
    }

    public float aggressiveExpansion() {
        return GameReflect.floatField(raw, "fAggressiveExpansion", 0F);
    }

    public List<Integer> demandedProvinces() {
        Object v = GameReflect.instanceField(raw, "lProvinces");
        if (!(v instanceof List)) return Collections.emptyList();
        List<Integer> out = new ArrayList<Integer>();
        for (Object item : (List<?>) v) {
            if (item instanceof Number) out.add(((Number) item).intValue());
        }
        return out;
    }

    public int demandGoldAmount() {
        return GameReflect.intField(raw, "demandGold", 0);
    }

    public boolean warReparations() {
        return GameReflect.booleanField(raw, "demandWarReparations", false);
    }

    public boolean vassalization() {
        return GameReflect.booleanField(raw, "demandVassalization", false);
    }

    public boolean governmentChange() {
        return GameReflect.booleanField(raw, "demandGovernmentChange", false);
    }

    public boolean religionConversion() {
        return GameReflect.booleanField(raw, "demandReligionConversion", false);
    }

    public boolean militaryAccess() {
        return GameReflect.booleanField(raw, "demandMilitaryAccess", false);
    }

    public boolean humiliate() {
        return GameReflect.booleanField(raw, "demandHumiliate", false);
    }

    public boolean returnProvinces() {
        return GameReflect.booleanField(raw, "demandReturnProvinces", false);
    }
}
