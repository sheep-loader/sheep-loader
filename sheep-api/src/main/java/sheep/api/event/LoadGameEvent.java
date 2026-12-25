package sheep.api.event;

/** Fired around Menu_LoadSavedGame.loadAction(); {@link #isBefore()} is true before loading and false after. */
public final class LoadGameEvent {
    private final boolean before;
    public LoadGameEvent(boolean before) { this.before = before; }
    public boolean isBefore() { return before; }
    public boolean isAfter() { return !before; }
}
