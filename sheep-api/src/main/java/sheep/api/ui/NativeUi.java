package sheep.api.ui;

import sheep.api.ui.impl.NativeBridge;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Access to native game UI menus and elements. All methods are main-thread only. */
public final class NativeUi {
    private NativeUi() {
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
