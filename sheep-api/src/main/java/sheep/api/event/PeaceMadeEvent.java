package sheep.api.event;

/** Fired after DiplomacyManager.whitePeace(warKey) returns true. */
public final class PeaceMadeEvent {
    private final String warKey;
    public PeaceMadeEvent(String warKey) { this.warKey = warKey == null ? "" : warKey; }
    public String warKey() { return warKey; }
}
