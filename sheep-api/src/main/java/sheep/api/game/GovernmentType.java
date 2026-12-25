package sheep.api.game;

/** Typed view of IdeologiesManager$Ideology. */
public final class GovernmentType extends ContentObject {
    private final int id;

    GovernmentType(int id, Object raw) {
        super(raw);
        this.id = id;
    }

    public int id() { return id; }

    public String name() { return stringField("Name", ""); }

    public String extraTag() { return stringField("Extra_Tag", ""); }

    public int groupId() { return intField("GOV_GROUP_ID", -1); }

    public int requiredTechnology() { return intField("REQUIRED_TECHNOLOGY", -1); }

    public boolean tribal() { return booleanField("TRIBAL", false); }

    public boolean cityState() { return booleanField("CITY_STATE", false); }
}
