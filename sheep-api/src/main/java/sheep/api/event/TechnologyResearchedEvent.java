package sheep.api.event;

/** Fired after Civilization.setTechnologyResearched changes a technology state. */
public final class TechnologyResearchedEvent {
    private final int civId;
    private final int techId;
    private final boolean researched;

    public TechnologyResearchedEvent(int civId, int techId, boolean researched) {
        this.civId = civId;
        this.techId = techId;
        this.researched = researched;
    }

    public int civId() { return civId; }
    public int techId() { return techId; }
    public boolean researched() { return researched; }
}
