package sheep.api.event;

/** Fired after Civilization.setActiveTechResearch changes the active research. */
public final class ResearchChangedEvent {
    private final int civId;
    private final int techId;

    public ResearchChangedEvent(int civId, int techId) {
        this.civId = civId;
        this.techId = techId;
    }

    public int civId() { return civId; }
    public int techId() { return techId; }
}
