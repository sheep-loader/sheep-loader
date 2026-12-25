package sheep.api.event;

/** Fired when the game starts disposing its resources. */
public final class GameShutdownEvent {
    public static final GameShutdownEvent INSTANCE = new GameShutdownEvent();

    private GameShutdownEvent() {
    }
}
