package sheep.api.event;

/** Fired after Event.runTriggers(int) evaluates the event's conditions. */
public final class EventTriggerEvent {
    private final String eventId;
    private final int civId;
    private final boolean passed;
    private final Object rawEvent;

    public EventTriggerEvent(String eventId, int civId, boolean passed, Object rawEvent) {
        this.eventId = eventId == null ? "" : eventId;
        this.civId = civId;
        this.passed = passed;
        this.rawEvent = rawEvent;
    }

    public String eventId() { return eventId; }
    public int civId() { return civId; }
    public boolean passed() { return passed; }
    public Object rawEvent() { return rawEvent; }
}
