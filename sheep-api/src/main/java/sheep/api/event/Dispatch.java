package sheep.api.event;

/** Thread on which an event listener is invoked. */
public enum Dispatch {
    /** Run synchronously on the thread that fired the event (default). */
    SYNC,
    /** Run on the game main/render thread; events fired off-thread are queued. */
    MAIN_THREAD
}
