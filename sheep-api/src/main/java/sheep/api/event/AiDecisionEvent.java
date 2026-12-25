package sheep.api.event;

/** Fired before one AI decision step for a civilization; cancel to skip that AI step. */
public final class AiDecisionEvent implements Cancellable {
    private final int civId;
    private final String decision;
    private final Object rawAiManager;
    private boolean cancelled;

    public AiDecisionEvent(int civId, String decision, Object rawAiManager) {
        this.civId = civId;
        this.decision = decision == null ? "" : decision;
        this.rawAiManager = rawAiManager;
    }

    public int civId() { return civId; }
    public String decision() { return decision; }
    public Object rawAiManager() { return rawAiManager; }

    @Override public boolean isCancelled() { return cancelled; }
    @Override public void cancel() { this.cancelled = true; }
}
