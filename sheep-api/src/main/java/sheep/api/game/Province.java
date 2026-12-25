package sheep.api.game;

import sheep.api.core.GameReflect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Read/write handle for a game province. Main thread only. */
public final class Province {
    private static final String GAME = "aoc.kingdoms.lukasz.jakowski.Game";
    private final int id;
    private final Object province;
    private final Object data;
    private final Object data2;
    private final Object data3;
    private final Object data4;

    private Province(int id, Object province, Object data, Object data2, Object data3, Object data4) {
        this.id = id;
        this.province = province;
        this.data = data;
        this.data2 = data2;
        this.data3 = data3;
        this.data4 = data4;
    }

    private static Object listItem(String field, int id) {
        List<?> list = GameReflect.staticList(GameReflect.cls(GAME), field);
        if (list == null || id < 0 || id >= list.size()) {
            return null;
        }
        return list.get(id);
    }

    public static Province find(int provinceId) {
        Object p = listItem("lProvinces", provinceId);
        if (p == null) {
            return null;
        }
        return new Province(provinceId, p, listItem("lProvincesData", provinceId),
                listItem("lProvincesData2", provinceId), listItem("lProvincesData3", provinceId),
                listItem("lProvincesData4", provinceId));
    }

    public static List<Province> all() {
        List<?> list = GameReflect.staticList(GameReflect.cls(GAME), "lProvinces");
        if (list == null) {
            return Collections.emptyList();
        }
        List<Province> out = new ArrayList<Province>();
        for (int i = 0; i < list.size(); i++) {
            Province p = find(i);
            if (p != null) {
                out.add(p);
            }
        }
        return out;
    }

    public int id() {
        return GameReflect.intField(province, "iProvinceID", id);
    }

    public Object unwrapProvince() {
        return province;
    }

    public int ownerCivId() {
        Object v = GameReflect.call(data, "getCivID", new Class<?>[0]);
        return v instanceof Number ? ((Number) v).intValue() : GameReflect.intField(data, "c", -1);
    }

    public int occupiedByCivId() {
        Object v = GameReflect.call(data, "getOccupiedByCivID", new Class<?>[0]);
        return v instanceof Number ? ((Number) v).intValue() : -1;
    }

    public int wastelandLevel() {
        Object v = GameReflect.call(data, "getWastelandLevel", new Class<?>[0]);
        return v instanceof Number ? ((Number) v).intValue() : 0;
    }

    public boolean isWasteland() {
        return wastelandLevel() > 0;
    }

    public float income() {
        return GameReflect.floatField(province, "fProvinceIncome", 0F);
    }

    public float maintenance() {
        return GameReflect.floatField(province, "fProvinceMaintenance", 0F);
    }

    public int population() {
        return GameReflect.intField(province, "provincePopulationTotal", 0);
    }

    public float baseDevelopment() {
        return GameReflect.floatField(province, "BaseDevelopment", 0F);
    }

    public float baseGrowthRate() {
        return GameReflect.floatField(province, "fBaseGrowthRate", 0F);
    }

    public boolean isCapital() {
        return GameReflect.booleanField(province, "isCapital", false);
    }

    public int buildingsCount() {
        return GameReflect.intField(province, "iBuildingsSize", 0);
    }

    public int constructionCount() {
        return GameReflect.intField(province, "iBuildingsConstructionSize", 0);
    }

    public float devastation() {
        Object v = GameReflect.call(data2, "getDevastation", new Class<?>[0]);
        return v instanceof Number ? ((Number) v).floatValue() : GameReflect.floatField(data2, "d", 0F);
    }

    public float loot() {
        Object v = GameReflect.call(data2, "getLoot", new Class<?>[0]);
        return v instanceof Number ? ((Number) v).floatValue() : GameReflect.floatField(data2, "l", 0F);
    }

    public float taxEfficiency() {
        Object v = GameReflect.call(data3, "getTaxEfficiency", new Class<?>[0]);
        return v instanceof Number ? ((Number) v).floatValue() : 0F;
    }

    public float manpowerEfficiency() {
        Object v = GameReflect.call(data3, "getManpower", new Class<?>[0]);
        return v instanceof Number ? ((Number) v).floatValue() : 0F;
    }

    public String name() {
        Object v = GameReflect.instanceField(province, "sProvinceName");
        return v == null ? "" : String.valueOf(v);
    }

    public int terrainId() {
        Object v = GameReflect.call(province, "getTerrainID", new Class<?>[0]);
        if (v instanceof Number) {
            return ((Number) v).intValue();
        }
        return GameReflect.intField(province, "iTerrainTypeID", -1);
    }

    public int resourceId() {
        Object v = GameReflect.call(province, "getResourceID", new Class<?>[0]);
        if (v instanceof Number) {
            return ((Number) v).intValue();
        }
        return GameReflect.intField(province, "iResourceID", -1);
    }

    public int levelOfPort() {
        Object v = GameReflect.call(province, "getLevelOfPort", new Class<?>[0]);
        return v instanceof Number ? ((Number) v).intValue() : -1;
    }

    public boolean isSea() {
        return GameReflect.booleanField(province, "seaProvince", false);
    }

    public boolean isOccupied() {
        Object v = GameReflect.call(province, "isOccupied", new Class<?>[0]);
        return v instanceof Boolean && (Boolean) v;
    }

    /** Effective controller: occupying civ if occupied, otherwise owner. */
    public int controllerCivId() {
        int occ = occupiedByCivId();
        return occ >= 0 ? occ : ownerCivId();
    }

    public List<Integer> neighbors() {
        Object v = GameReflect.instanceField(province, "lNeighboringProvinces");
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

    public List<Army> armies() {
        return Army.inProvince(id);
    }

    public boolean isUnderSiege() {
        Object v = GameReflect.call(data4, "isUnderSiege", new Class<?>[0]);
        return v instanceof Boolean && (Boolean) v;
    }

    public float siegeProgress() {
        Object v = GameReflect.call(data4, "getSiegeProgress", new Class<?>[0]);
        return v instanceof Number ? ((Number) v).floatValue() : 0F;
    }

    // ------------------------------------------------------------------
    // Mutations (main thread only)
    // ------------------------------------------------------------------

    public void setTaxEfficiency(float value) {
        GameReflect.call(data3, "setTaxEfficiency", new Class<?>[]{float.class}, value);
    }

    public void setDevastation(float value) {
        if (GameReflect.call(data2, "setDevastation", new Class<?>[]{float.class}, value) == null) {
            GameReflect.setInstanceField(data2, "d", value);
        }
    }

    public void setLoot(float value) {
        if (GameReflect.call(data2, "setLoot", new Class<?>[]{float.class}, value) == null) {
            GameReflect.setInstanceField(data2, "l", value);
        }
    }
}
