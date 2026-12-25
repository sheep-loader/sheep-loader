package sheep.api.ui;

import java.util.Set;

/**
 * Registry of mod settings pages. Registered pages appear in the built-in Mod
 * Settings hub, reachable from the main-menu toolbar (and via {@link #open()}).
 */
public interface ModSettings {
    /** Registers or replaces a settings page for a mod. The page is disposed when closed or unregistered. */
    Subscription register(String modId, String title, SettingsPage page);

    void unregister(String modId);

    Set<String> modIds();

    /** Opens the settings hub now (main thread, after UI initialization). */
    void open();

    interface Subscription extends AutoCloseable {
        @Override
        void close();
    }
}
