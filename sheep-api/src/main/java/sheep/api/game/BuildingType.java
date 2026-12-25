package sheep.api.game;

/** Typed view of BuildingsManager$Buildings. Array fields are indexed per building level. */
public final class BuildingType extends ContentObject {
    private final int id;

    BuildingType(int id, Object raw) {
        super(raw);
        this.id = id;
    }

    public int id() { return id; }

    /** First non-null entry of the Name array, or empty string. */
    public String name() {
        Object v = field("Name");
        if (v instanceof String[]) {
            for (String s : (String[]) v) {
                if (s != null && !s.isEmpty()) return s;
            }
        }
        return "";
    }

    public String[] names() {
        Object v = field("Name");
        return v instanceof String[] ? ((String[]) v).clone() : new String[0];
    }

    public int groupId() { return intField("GroupID", -1); }

    public float[] costGold() {
        Object v = field("CostGold");
        return v instanceof float[] ? ((float[]) v).clone() : new float[0];
    }

    public float[] maintenanceCost() {
        Object v = field("MaintenanceCost");
        return v instanceof float[] ? ((float[]) v).clone() : new float[0];
    }

    public int[] constructionTime() {
        Object v = field("ConstructionTime");
        return v instanceof int[] ? ((int[]) v).clone() : new int[0];
    }

    public int[] requiredTechIds() {
        Object v = field("RequiredTechID");
        return v instanceof int[] ? ((int[]) v).clone() : new int[0];
    }

    public int requiredGovernmentId() { return intField("RequiredGovernmentID", -1); }

    public int requiredReligionId() { return intField("RequiredReligionID", -1); }
}
