package sheep.api.ui;

import java.util.Set;

/** Global key bindings handled on the main thread before the game receives unhandled keys. */
public interface Keybindings {
    /** Binds a key code (use {@code com.badlogic.gdx.Input.Keys} constants). Returns a removable handle. */
    Binding bind(int keyCode, Runnable action);

    /** Binds a named key binding, replacing any existing binding with the same id. */
    Binding bind(String id, int keyCode, Runnable action);

    void unbind(int keyCode);

    void unbind(String id);

    void clear();

    Set<Integer> boundKeys();

    interface Binding extends AutoCloseable {
        int keyCode();

        String id();

        @Override
        void close();
    }
}
