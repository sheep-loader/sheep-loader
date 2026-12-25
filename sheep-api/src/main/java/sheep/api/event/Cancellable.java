package sheep.api.event;

/** Event that can veto the game action it describes when fired before the action. */
public interface Cancellable {
    boolean isCancelled();

    void cancel();
}
