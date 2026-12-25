package sheep.api.event;

/** Fired when a battle starts in a province (Province.startBattle). */
public final class BattleStartedEvent {
    private final int provinceId;
    public BattleStartedEvent(int provinceId) { this.provinceId = provinceId; }
    public int provinceId() { return provinceId; }
}
