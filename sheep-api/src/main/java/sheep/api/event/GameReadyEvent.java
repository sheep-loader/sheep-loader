package sheep.api.event;

/** Fired on the main thread after {@code AA_Game.create()} finished. */
public final class GameReadyEvent {
    public static final GameReadyEvent INSTANCE = new GameReadyEvent();

    private GameReadyEvent() {
    }
}
