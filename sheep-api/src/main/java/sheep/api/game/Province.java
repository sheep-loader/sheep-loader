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
    private final Object data5;
    private final Object data6;
    private final Object data7;
    private final Object data8;
    private final Object data9;
    private final Object data10;
    private final Object populationData;

    Province(int id, Object province, Object data, Object data2, Object data3, Object data4,
             Object data5, Object data6, Object data7, Object data8, Object data9, Object data10,
             Object populationData) {
        this.id = id;
        this.province = province;
        this.data = data;
        this.data2 = data2;
        this.data3 = data3;
        this.data4 = data4;
        this.data5 = data5;
        this.data6 = data6;
        this.data7 = data7;
        this.data8 = data8;
        this.data9 = data9;
        this.data10 = data10;
        this.populationData = populationData;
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
                listItem("lProvincesData4", provinceId), listItem("lProvincesData5", provinceId),
                listItem("lProvincesData6", provinceId), listItem("lProvincesData7", provinceId),
                listItem("lProvincesData8", provinceId), listItem("lProvincesData9", provinceId),
                listItem("lProvincesData10", provinceId), listItem("lProvincesPopulation", provinceId));
    }

    public static List<Province> all() {
        return WorldCache.provinces();
    }

    /** All provinces currently owned by {@code civId}. */
    public static List<Province> ownedBy(int civId) {
        List<Province> out = new ArrayList<Province>();
        for (Province p : all()) {
            if (p.ownerCivId() == civId) {
                out.add(p);
            }
        }
        return out;
    }

    /** All provinces currently controlled (occupied or owned) by {@code civId}. */
    public static List<Province> controlledBy(int civId) {
        List<Province> out = new ArrayList<Province>();
        for (Province p : all()) {
            if (p.controllerCivId() == civId) {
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

    /** Raw province data object by index (1-10), or population data for 0? Index 1..10; 11 = population. */
    public Object rawData(int index) {
        switch (index) {
            case 1: return data;
            case 2: return data2;
            case 3: return data3;
            case 4: return data4;
            case 5: return data5;
            case 6: return data6;
            case 7: return data7;
            case 8: return data8;
            case 9: return data9;
            case 10: return data10;
            case 11: return populationData;
            default: return null;
        }
    }

    public Object data() { return data; }
    public Object data2() { return data2; }
    public Object data3() { return data3; }
    public Object data4() { return data4; }
    public Object data5() { return data5; }
    public Object data6() { return data6; }
    public Object data7() { return data7; }
    public Object data8() { return data8; }
    public Object data9() { return data9; }
    public Object data10() { return data10; }
    public Object populationData() { return populationData; }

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
