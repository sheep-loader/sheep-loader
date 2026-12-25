package sheep.api.event;

/** Fired after Civilization.recruitArmy(ArmyRecruit) returns true. */
public final class RecruitQueuedEvent {
    private final int civId;
    private final int provinceId;
    private final int unitId;
    private final int armyId;
    public RecruitQueuedEvent(int civId, int provinceId, int unitId, int armyId) {
        this.civId = civId; this.provinceId = provinceId; this.unitId = unitId; this.armyId = armyId;
    }
    public int civId() { return civId; }
    public int provinceId() { return provinceId; }
    public int unitId() { return unitId; }
    public int armyId() { return armyId; }
}
