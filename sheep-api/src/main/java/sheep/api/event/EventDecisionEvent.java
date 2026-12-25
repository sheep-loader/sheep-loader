package sheep.api.event;

/** Fired before EventsManager.takeEventDecision applies an event option outcome. */
public final class EventDecisionEvent {
    private final int civId;
    private final int eventType;
    private final int eventId;
    private final int optionIndex;
    public EventDecisionEvent(int civId, int eventType, int eventId, int optionIndex) {
        this.civId = civId;
        this.eventType = eventType;
        this.eventId = eventId;
        this.optionIndex = optionIndex;
    }
    public int civId() { return civId; }
    public int eventType() { return eventType; }
    public int eventId() { return eventId; }
    public int optionIndex() { return optionIndex; }
}
