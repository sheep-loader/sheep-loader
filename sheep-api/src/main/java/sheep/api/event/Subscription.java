package sheep.api.event;

/** Handle returned by the event bus. Closing it removes the listener. */
public interface Subscription extends AutoCloseable {
    @Override
    void close();
}
