package sheep.api.event;

/** Fired when a diplomatic pact/alliance/access/vassal action completes. */
public final class DiplomacyActionEvent {
    private final String action;
    private final int civA;
    private final int civB;
    public DiplomacyActionEvent(String action, int civA, int civB) {
        this.action = action; this.civA = civA; this.civB = civB;
    }
    public String action() { return action; }
    public int civA() { return civA; }
    public int civB() { return civB; }
}
