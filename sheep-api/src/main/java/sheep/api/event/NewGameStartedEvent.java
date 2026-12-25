package sheep.api.event;

/** Fired after a new game initialized (NewGame.initNewGame RETURN), not for loaded saves. */
public final class NewGameStartedEvent {
    private final String scenarioTag;
    private final int playerCivId;

    public NewGameStartedEvent(String scenarioTag, int playerCivId) {
        this.scenarioTag = scenarioTag == null ? "" : scenarioTag;
        this.playerCivId = playerCivId;
    }

    public String scenarioTag() {
        return scenarioTag;
    }

    public int playerCivId() {
        return playerCivId;
    }
}
