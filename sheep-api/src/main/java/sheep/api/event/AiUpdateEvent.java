package sheep.api.event;

/** Fired at AI_Manager.updateAll() entry (start of the AI update pass). */
public final class AiUpdateEvent {
    private final Object rawAiManager;
    public AiUpdateEvent(Object rawAiManager) { this.rawAiManager = rawAiManager; }
    public Object rawAiManager() { return rawAiManager; }
}
