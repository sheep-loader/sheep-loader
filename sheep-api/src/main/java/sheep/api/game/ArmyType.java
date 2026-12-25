package sheep.api.game;

/** Typed view of ArmyManager$Data_Army (a recruitable army/unit definition). */
public final class ArmyType extends ContentObject {
    private final int groupIndex;
    private final int index;

    ArmyType(int groupIndex, int index, Object raw) {
        super(raw);
        this.groupIndex = groupIndex;
        this.index = index;
    }

    public int groupIndex() { return groupIndex; }

    public int index() { return index; }

    public String name() { return stringField("Name", ""); }

    public int imageId() { return intField("ImageID", -1); }

    public int unitLevel() { return intField("UnitLevel", -1); }

    public int attack() {
        Object v = callSafe("getAttack", null, new Object[0]);
        return v instanceof Number ? ((Number) v).intValue() : 0;
    }

    public int defense() {
        Object v = callSafe("getDefense", null, new Object[0]);
        return v instanceof Number ? ((Number) v).intValue() : 0;
    }

    public float movementSpeed() { return floatField("MovementSpeed", 0F); }

    public int cost() { return intField("Cost", 0); }

    public float maintenanceCost() { return floatField("MaintenanceCost", 0F); }

    public int recruitmentTime() { return intField("RecruitmentTime", 0); }

    public int requiredTechId() { return intField("RequiredTechID", -1); }
}
