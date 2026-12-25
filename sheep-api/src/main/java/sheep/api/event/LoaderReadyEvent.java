package sheep.api.event;

/** Fired after Sheep API finished its initializer, before the game window starts. */
public final class LoaderReadyEvent {
    public static final LoaderReadyEvent INSTANCE = new LoaderReadyEvent();

    private LoaderReadyEvent() {
    }
}
