package sheep.api.event;

/** Fired when a battle summary is processed for a province/army. */
public final class BattleEndedEvent {
    private final int provinceId;
    private final String armyKey;
    public BattleEndedEvent(int provinceId, String armyKey) {
        this.provinceId = provinceId;
        this.armyKey = armyKey == null ? "" : armyKey;
    }
    public int provinceId() { return provinceId; }
    public String armyKey() { return armyKey; }
}
