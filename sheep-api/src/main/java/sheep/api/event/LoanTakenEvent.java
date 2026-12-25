package sheep.api.event;

/** Fired after Civilization.takeLoan succeeds. */
public final class LoanTakenEvent {
    private final int civId;

    public LoanTakenEvent(int civId) { this.civId = civId; }
    public int civId() { return civId; }
}
