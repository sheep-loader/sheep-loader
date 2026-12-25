package sheep.api.ui.impl;

import sheep.api.ui.ScreenId;
import sheep.api.ui.ScreenIds;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reflection bridge for reading native MenuManager view state without compile-time game classes. */
public final class NativeBridge {
    private static final String GAME_CLASS = "aoc.kingdoms.lukasz.jakowski.Game";
    private static final String MENU_MANAGER_CLASS = "aoc.kingdoms.lukasz.menu.MenuManager";

    private static final java.util.concurrent.ConcurrentLinkedQueue<Runnable> QUEUED_MUTATIONS =
            new java.util.concurrent.ConcurrentLinkedQueue<Runnable>();
    private static boolean mapsReady;
    private static Field gameMenuManagerField;
    private static Method getViewIdMethod;
    private static Method getActiveMenuMethod;
    private static final List<ScreenField> SCREEN_FIELDS = new ArrayList<ScreenField>();
    private static final Map<Integer, ScreenId> BY_VIEW = new HashMap<Integer, ScreenId>();

    private NativeBridge() {
    }

    private static final class ScreenField {
        final ScreenId id;
        final Field field;

        ScreenField(ScreenId id, Field field) {
            this.id = id;
            this.field = field;
        }
    }

    private static synchronized boolean ensureMaps() {
        if (mapsReady) {
            return gameMenuManagerField != null && getViewIdMethod != null;
        }
        mapsReady = true;
        try {
            Class<?> game = Class.forName(GAME_CLASS, false, ClassLoader.getSystemClassLoader());
            gameMenuManagerField = game.getDeclaredField("menuManager");
            gameMenuManagerField.setAccessible(true);
            Class<?> mm = Class.forName(MENU_MANAGER_CLASS, false, ClassLoader.getSystemClassLoader());
            getViewIdMethod = mm.getMethod("getViewID");
            try {
                getActiveMenuMethod = mm.getMethod("getActiveMenu");
            } catch (Throwable ignored) {
            }
            for (ScreenId id : ScreenIds.all()) {
                if (id.nativeField() == null) {
                    continue;
                }
                try {
                    Field f = mm.getField(id.nativeField());
                    SCREEN_FIELDS.add(new ScreenField(id, f));
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        return gameMenuManagerField != null && getViewIdMethod != null;
    }

    /**
     * Native MenuManager view constants are allocated lazily when a view is
     * first requested (fields start at -1). Therefore we resolve a view id by
     * scanning current field values and cache only positive matches.
     */
    private static synchronized ScreenId resolve(Object menuManager, int viewId) {
        if (viewId < 0 || menuManager == null) {
            return null;
        }
        ScreenId cached = BY_VIEW.get(viewId);
        if (cached != null) {
            return cached;
        }
        for (ScreenField sf : SCREEN_FIELDS) {
            try {
                int v = sf.field.getInt(menuManager);
                if (v == viewId && v >= 0) {
                    BY_VIEW.put(viewId, sf.id);
                    return sf.id;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    /** Queues a native UI mutation to run at the next safe frame boundary on the main thread. */
    public static void enqueue(Runnable task) {
        if (task != null) {
            QUEUED_MUTATIONS.add(task);
        }
    }

    public static int queuedMutationCount() {
        return QUEUED_MUTATIONS.size();
    }

    /** Drains queued native UI mutations; called once per frame before custom UI updates. */
    public static void flushQueued() {
        Runnable task;
        int limit = 0;
        while ((task = QUEUED_MUTATIONS.poll()) != null) {
            try {
                task.run();
            } catch (Throwable ignored) {
            }
            if (++limit >= 1000) {
                break;
            }
        }
    }

    public static Object menuManager() {
        if (!ensureMaps()) {
            return null;
        }
        try {
            return gameMenuManagerField.get(null);
        } catch (Throwable t) {
            return null;
        }
    }

    public static int currentViewId() {
        Object mm = menuManager();
        if (mm == null) {
            return -1;
        }
        try {
            return ((Number) getViewIdMethod.invoke(mm)).intValue();
        } catch (Throwable t) {
            return -1;
        }
    }

    public static ScreenId currentScreenId() {
        if (!ensureMaps()) {
            return null;
        }
        Object mm = menuManager();
        if (mm == null) {
            return null;
        }
        int view = currentViewId();
        return resolve(mm, view);
    }

    public static ScreenId fromViewId(int viewId) {
        Object mm = menuManager();
        return resolve(mm, viewId);
    }

    /** Active native menus, or null if unavailable. */
    @SuppressWarnings("unchecked")
    public static List<Object> activeMenus() {
        Object mm = menuManager();
        if (mm == null || getActiveMenuMethod == null) {
            return null;
        }
        try {
            Object result = getActiveMenuMethod.invoke(mm);
            return result instanceof List ? (List<Object>) result : null;
        } catch (Throwable t) {
            return null;
        }
    }

    public static synchronized Set<ScreenId> mappedScreens() {
        Object mm = menuManager();
        Set<ScreenId> out = new HashSet<ScreenId>();
        if (mm == null) {
            return out;
        }
        for (ScreenField sf : SCREEN_FIELDS) {
            try {
                if (sf.field.getInt(mm) >= 0) {
                    out.add(sf.id);
                }
            } catch (Throwable ignored) {
            }
        }
        return out;
    }
}
