package sheep.api.event;

import java.util.function.Consumer;

/**
 * Typed synchronous event bus. Listeners run on the thread that fires the event.
 * Exceptions thrown by listeners are isolated and do not break other listeners.
 */
public interface EventBus {
    <T> Subscription on(Class<T> eventType, Consumer<T> listener);

    /** Optional priority: higher values run first (default 0). */
    <T> Subscription on(Class<T> eventType, int priority, Consumer<T> listener);

    /** Fires a custom event to subscribers of its exact runtime class. */
    void post(Object event);
}
