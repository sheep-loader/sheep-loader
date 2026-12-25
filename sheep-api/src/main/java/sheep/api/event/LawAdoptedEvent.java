package sheep.api.event;

/** Fired after LawsManager.adoptReform succeeds. */
public final class LawAdoptedEvent {
    private final int civId;
    private final int lawId;
    private final int optionId;
    public LawAdoptedEvent(int civId, int lawId, int optionId) {
        this.civId = civId;
        this.lawId = lawId;
        this.optionId = optionId;
    }
    public int civId() { return civId; }
    public int lawId() { return lawId; }
    public int optionId() { return optionId; }
}
