package sheep.api.ui;

import sheep.api.ui.impl.NativeBridge;
import sheep.api.ui.impl.NativeMenuInjector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Access to native game UI menus and elements. All methods are main-thread only. */
public final class NativeUi {
    private NativeUi() {
    }

    /** Removable handle returned by {@link #addButton}. */
    public interface Registration extends AutoCloseable {
        String id();

        @Override
        void close();
    }

    /**
     * Registers a native game button (generated Button subclass) that is added
     * to the active native menu whenever {@code screen} opens. Coordinates and
     * size are in the game's native menu pixel space. The button is injected at
     * a safe frame boundary via {@link #enqueue}; the callback runs on the main
     * thread. Use {@link NativeMenu#addButton} for one-off manual injection.
     */
    public static Registration addButton(ScreenId screen, String id, String label,
                                         int x, int y, int width, int height, Runnable onClick) {
        return NativeMenuInjector.add(screen, id, label, x, y, width, height, onClick);
    }

    public static void removeButton(String id) {
        NativeMenuInjector.remove(id);
    }

    public static ScreenId currentScreen() {
        return NativeBridge.currentScreenId();
    }

    /**
     * Queues a native UI mutation (add/remove/replace elements, change text or
     * visibility) to run at the next safe frame boundary on the main thread.
     * Prefer this over mutating NativeMenu/NativeElement inside native draw or
     * action iteration.
     */
    public static void enqueue(Runnable mutation) {
        NativeBridge.enqueue(mutation);
    }

    /** Number of queued native UI mutations waiting for the next frame boundary. */
    public static int queuedMutations() {
        return NativeBridge.queuedMutationCount();
    }

    public static List<NativeMenu> activeMenus() {
        List<Object> raw = NativeBridge.activeMenus();
        if (raw == null || raw.isEmpty()) {
            return Collections.emptyList();
        }
        List<NativeMenu> out = new ArrayList<NativeMenu>(raw.size());
        for (Object m : raw) {
            if (m != null) {
                out.add(new NativeMenu(m));
            }
        }
        return out;
    }

    /** Last active menu, usually the top-most one. */
    public static NativeMenu topMenu() {
        List<NativeMenu> menus = activeMenus();
        return menus.isEmpty() ? null : menus.get(menus.size() - 1);
    }

    public static List<NativeElement> allElements() {
        List<NativeElement> out = new ArrayList<NativeElement>();
        for (NativeMenu m : activeMenus()) {
            out.addAll(m.elements());
        }
        return out;
    }
}
