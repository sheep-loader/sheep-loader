package sheep.api.ui;

import java.util.Set;

/** Registers custom buttons shown in a small toolbar overlay on the native main menu. */
public interface MenuButtons {
    /** Adds or replaces a button; the callback runs on the main thread. */
    Subscription add(String id, String label, Runnable onClick);

    void remove(String id);

    Set<String> ids();

    interface Subscription extends AutoCloseable {
        @Override
        void close();
    }
}
