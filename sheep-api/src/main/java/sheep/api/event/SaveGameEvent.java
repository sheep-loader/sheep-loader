package sheep.api.event;

/** Fired around SaveGameManager.Save_1(); {@link #isBefore()} is true before writing and false after. */
public final class SaveGameEvent {
    private final boolean before;
    public SaveGameEvent(boolean before) { this.before = before; }
    public boolean isBefore() { return before; }
    public boolean isAfter() { return !before; }
}
