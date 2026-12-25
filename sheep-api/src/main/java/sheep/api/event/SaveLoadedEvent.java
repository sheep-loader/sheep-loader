package sheep.api.event;

/** Fired after a saved game finished loading and in-game state was initialized. */
public final class SaveLoadedEvent {
    private final String scenarioTag;
    private final int playerCivId;
    private final String saveKey;

    public SaveLoadedEvent(String scenarioTag, int playerCivId, String saveKey) {
        this.scenarioTag = scenarioTag == null ? "" : scenarioTag;
        this.playerCivId = playerCivId;
        this.saveKey = saveKey == null ? "" : saveKey;
    }

    public String scenarioTag() {
        return scenarioTag;
    }

    public int playerCivId() {
        return playerCivId;
    }

    public String saveKey() {
        return saveKey;
    }
}
