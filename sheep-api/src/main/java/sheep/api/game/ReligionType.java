package sheep.api.game;

/** Typed view of ReligionManager$Religion. */
public final class ReligionType extends ContentObject {
    private final int id;

    ReligionType(int id, Object raw) {
        super(raw);
        this.id = id;
    }

    public int id() { return id; }

    public String name() { return stringField("Name", ""); }

    public String icon() { return stringField("Icon", ""); }

    public int groupId() { return intField("ReligionGroupID", -1); }

    public boolean tribal() { return booleanField("Tribal", false); }
}
