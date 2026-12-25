package sheep.api.game;

/** Typed view of ArmyManager$Data_UnitTypes. */
public final class UnitType extends ContentObject {
    private final int id;

    UnitType(int id, Object raw) {
        super(raw);
        this.id = id;
    }

    public int id() { return intField("ID", id); }

    public String file() { return stringField("File", ""); }

    public int line() { return intField("Line", -1); }
}
