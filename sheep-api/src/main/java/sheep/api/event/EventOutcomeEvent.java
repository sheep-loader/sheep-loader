package sheep.api.event;

/** Fired before EventOption.executeOutcome(int); cancel to skip the outcome execution. */
public final class EventOutcomeEvent implements Cancellable {
    private final int civId;
    private final String optionName;
    private final Object rawOption;
    private boolean cancelled;

    public EventOutcomeEvent(int civId, String optionName, Object rawOption) {
        this.civId = civId;
        this.optionName = optionName == null ? "" : optionName;
        this.rawOption = rawOption;
    }

    public int civId() { return civId; }
    public String optionName() { return optionName; }
    public Object rawOption() { return rawOption; }

    @Override public boolean isCancelled() { return cancelled; }
    @Override public void cancel() { this.cancelled = true; }
}
