package sheep.api.core;

import sheep.api.event.Dispatch;
import sheep.api.event.EventBus;
import sheep.api.event.Subscription;
import sheep.loader.api.LoaderContext;
import sheep.loader.api.SheepLogger;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

public final class EventBusImpl implements EventBus {
    private static final int MAX_ERRORS_PER_LISTENER = 5;

    private final SheepLogger log;
    private final LoaderContext context;
    private final Map<Class<?>, CopyOnWriteArrayList<Listener>> listeners = new ConcurrentHashMap<Class<?>, CopyOnWriteArrayList<Listener>>();

    public EventBusImpl(SheepLogger log) {
        this(log, null);
    }

    public EventBusImpl(SheepLogger log, LoaderContext context) {
        this.log = log;
        this.context = context;
    }

    @Override
    public <T> Subscription on(Class<T> eventType, Consumer<T> listener) {
        return on(eventType, 0, Dispatch.SYNC, listener);
    }

    @Override
    public <T> Subscription on(Class<T> eventType, int priority, Consumer<T> listener) {
        return on(eventType, priority, Dispatch.SYNC, listener);
    }

    @Override
    public <T> Subscription on(Class<T> eventType, Dispatch dispatch, Consumer<T> listener) {
        return on(eventType, 0, dispatch, listener);
    }

    @Override
    public <T> Subscription on(Class<T> eventType, int priority, Dispatch dispatch, Consumer<T> listener) {
        if (eventType == null) {
            throw new NullPointerException("eventType");
        }
        if (listener == null) {
            throw new NullPointerException("listener");
        }
        if (dispatch == null) {
            dispatch = Dispatch.SYNC;
        }
        CopyOnWriteArrayList<Listener> list = listeners.get(eventType);
        if (list == null) {
            CopyOnWriteArrayList<Listener> created = new CopyOnWriteArrayList<Listener>();
            CopyOnWriteArrayList<Listener> existing = listeners.putIfAbsent(eventType, created);
            list = existing != null ? existing : created;
        }
        Listener l = new Listener(priority, dispatch, listener, list);
        // Keep list ordered by descending priority; stable for equal priorities.
        int index = 0;
        while (index < list.size() && list.get(index).priority >= priority) {
            index++;
        }
        list.add(index, l);
        return l;
    }

    @Override
    public void post(Object event) {
        fire(event);
    }

    /** True when at least one active listener is registered for the exact event class. */
    public boolean hasListeners(Class<?> eventType) {
        if (eventType == null) return false;
        CopyOnWriteArrayList<Listener> list = listeners.get(eventType);
        if (list == null || list.isEmpty()) return false;
        for (Listener l : list) if (l.active) return true;
        return false;
    }

    void fire(final Object event) {
        if (event == null) {
            return;
        }
        CopyOnWriteArrayList<Listener> list = listeners.get(event.getClass());
        if (list == null || list.isEmpty()) {
            return;
        }
        for (final Listener listener : list) {
            if (!listener.active) {
                continue;
            }
            if (listener.dispatch == Dispatch.MAIN_THREAD && context != null && !context.isMainThread()) {
                context.runOnMainThread(new Runnable() {
                    @Override
                    public void run() {
                        if (listener.active) {
                            invoke(listener, event);
                        }
                    }
                });
            } else {
                invoke(listener, event);
            }
        }
    }

    private void invoke(Listener listener, Object event) {
        try {
            @SuppressWarnings("unchecked")
            Consumer<Object> c = (Consumer<Object>) listener.consumer;
            c.accept(event);
            listener.errors.set(0);
        } catch (Throwable t) {
            int n = listener.errors.incrementAndGet();
            log.error("Event listener failed for " + event.getClass().getSimpleName() + ": " + t, t);
            if (n >= MAX_ERRORS_PER_LISTENER) {
                listener.active = false;
                listener.owner.remove(listener);
                log.error("Listener removed after " + n + " errors (event " + event.getClass().getSimpleName() + ")");
            }
        }
    }

    private static final class Listener implements Subscription {
        final int priority;
        final Dispatch dispatch;
        final Consumer<?> consumer;
        final CopyOnWriteArrayList<Listener> owner;
        final AtomicInteger errors = new AtomicInteger();
        volatile boolean active = true;

        Listener(int priority, Dispatch dispatch, Consumer<?> consumer, CopyOnWriteArrayList<Listener> owner) {
            this.priority = priority;
            this.dispatch = dispatch;
            this.consumer = consumer;
            this.owner = owner;
        }

        @Override
        public void close() {
            active = false;
            owner.remove(this);
        }
    }
}
