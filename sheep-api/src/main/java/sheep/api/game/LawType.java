package sheep.api.game;

/** Typed view of LawsManager$Law. */
public final class LawType extends ContentObject {
    private final int id;

    LawType(int id, Object raw) {
        super(raw);
        this.id = id;
    }

    public int id() { return id; }

    public String title() { return stringField("Title", ""); }

    public String[] lawNames() {
        Object v = field("Law");
        return v instanceof String[] ? ((String[]) v).clone() : new String[0];
    }
}
