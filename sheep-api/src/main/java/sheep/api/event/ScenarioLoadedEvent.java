package sheep.api.event;

/** Fired after MapScenarios.loadScenario_64() (the last scenario loading step) completes. */
public final class ScenarioLoadedEvent {
    private final String scenarioTag;

    public ScenarioLoadedEvent(String scenarioTag) {
        this.scenarioTag = scenarioTag == null ? "" : scenarioTag;
    }

    public String scenarioTag() {
        return scenarioTag;
    }
}
