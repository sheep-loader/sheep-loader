package sheep.api.event;

import java.util.function.Consumer;

/**
 * Typed synchronous event bus. Listeners run on the thread that fires the event
 * unless {@link Dispatch#MAIN_THREAD} is requested.
 * Exceptions thrown by listeners are isolated and do not break other listeners.
 */
public interface EventBus {
    <T> Subscription on(Class<T> eventType, Consumer<T> listener);

    /** Optional priority: higher values run first (default 0). */
    <T> Subscription on(Class<T> eventType, int priority, Consumer<T> listener);

    /** Subscribe with an explicit dispatch thread. */
    <T> Subscription on(Class<T> eventType, Dispatch dispatch, Consumer<T> listener);

    /** Subscribe with priority and explicit dispatch thread. */
    <T> Subscription on(Class<T> eventType, int priority, Dispatch dispatch, Consumer<T> listener);

    /** Fires a custom event to subscribers of its exact runtime class. */
    void post(Object event);
}
