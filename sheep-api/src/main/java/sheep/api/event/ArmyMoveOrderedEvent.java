package sheep.api.event;

/** Fired after Civilization.newMove(int,int,String,int,boolean) returns true. */
public final class ArmyMoveOrderedEvent {
    private final int civId;
    private final int fromProvinceId;
    private final int toProvinceId;
    private final String armyKey;
    private final int arg4;
    private final int arg5;
    public ArmyMoveOrderedEvent(int civId, int fromProvinceId, int toProvinceId, String armyKey, int arg4, int arg5) {
        this.civId = civId; this.fromProvinceId = fromProvinceId; this.toProvinceId = toProvinceId;
        this.armyKey = armyKey == null ? "" : armyKey; this.arg4 = arg4; this.arg5 = arg5;
    }
    public int civId() { return civId; }
    public int fromProvinceId() { return fromProvinceId; }
    public int toProvinceId() { return toProvinceId; }
    public String armyKey() { return armyKey; }
    public int arg4() { return arg4; }
    public int arg5() { return arg5; }
}
