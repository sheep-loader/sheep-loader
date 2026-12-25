package sheep.api.ui.impl;

import sheep.api.SheepApi;
import sheep.api.core.SheepApiRuntime;
import sheep.api.event.GameReadyEvent;
import sheep.api.event.MenuOpenEvent;
import sheep.api.ui.NativeElement;
import sheep.api.ui.NativeMenu;
import sheep.api.ui.NativeUi;
import sheep.api.ui.ScreenId;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Persistent native menu button registration: adds generated native buttons to
 * the active native menu whenever a matching screen opens. All mutations are
 * deferred via NativeUi.enqueue (safe frame boundary, main thread).
 */
public final class NativeMenuInjector {
    private static final Map<String, Entry> ENTRIES = new LinkedHashMap<String, Entry>();
    private static boolean initialized;

    private NativeMenuInjector() {
    }

    private static final class Entry {
        final String id;
        final ScreenId screen;
        final String label;
        final int x, y, width, height;
        final Runnable onClick;
        final List<Long> createdIds = new ArrayList<Long>();

        Entry(String id, ScreenId screen, String label, int x, int y, int width, int height, Runnable onClick) {
            this.id = id; this.screen = screen; this.label = label;
            this.x = x; this.y = y; this.width = width; this.height = height; this.onClick = onClick;
        }
    }

    public static synchronized void init() {
        if (initialized) return;
        initialized = true;
        if (SheepApiRuntime.get() == null) return;
        SheepApi.events().on(MenuOpenEvent.class, e -> {
            if (e.screen() != null) scheduleInject(e.screen());
        });
        SheepApi.events().on(GameReadyEvent.class, e -> {
            ScreenId cur = NativeBridge.currentScreenId();
            if (cur != null) scheduleInject(cur);
        });
    }

    public static synchronized NativeUi.Registration add(final ScreenId screen, final String id, final String label,
                                                        final int x, final int y, final int width, final int height,
                                                        final Runnable onClick) {
        if (screen == null) throw new NullPointerException("screen");
        if (id == null || id.trim().isEmpty()) throw new IllegalArgumentException("button id is required");
        if (onClick == null) throw new NullPointerException("onClick");
        init();
        removeInternal(id);
        final Entry entry = new Entry(id, screen, label == null ? id : label, x, y, width, height, onClick);
        ENTRIES.put(id, entry);
        if (screen.equals(NativeBridge.currentScreenId())) scheduleInject(screen);
        return new NativeUi.Registration() {
            @Override public String id() { return id; }
            @Override public void close() { remove(id); }
        };
    }

    public static synchronized void remove(String id) {
        removeInternal(id);
    }

    private static void removeInternal(String id) {
        final Entry entry = ENTRIES.remove(id);
        if (entry == null) return;
        final List<Long> ids = new ArrayList<Long>(entry.createdIds);
        for (Long callbackId : ids) {
            NativeMenuButtonRegistry.unregister(callbackId.longValue());
        }
        NativeBridge.enqueue(new Runnable() {
            @Override
            public void run() {
                List<NativeMenu> menus = NativeUi.activeMenus();
                for (NativeMenu menu : menus) {
                    for (int i = menu.size() - 1; i >= 0; i--) {
                        try {
                            NativeElement el = menu.element(i);
                            if (el == null) continue;
                            long cid = NativeMenuButtonRegistry.callbackIdOf(el.unwrap());
                            if (cid >= 0 && ids.contains(Long.valueOf(cid))) {
                                menu.remove(i);
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                }
            }
        });
    }

    private static void scheduleInject(final ScreenId screen) {
        NativeBridge.enqueue(new Runnable() {
            @Override
            public void run() {
                injectNow(screen);
            }
        });
    }

    private static synchronized void injectNow(ScreenId screen) {
        if (screen == null) return;
        List<Entry> matching = new ArrayList<Entry>();
        for (Entry e : ENTRIES.values()) {
            if (screen.equals(e.screen)) matching.add(e);
        }
        if (matching.isEmpty()) return;
        NativeMenu menu = NativeUi.topMenu();
        if (menu == null) return;
        List<Long> existing = new ArrayList<Long>();
        for (NativeElement el : menu.elements()) {
            long cid = NativeMenuButtonRegistry.callbackIdOf(el.unwrap());
            if (cid >= 0) existing.add(Long.valueOf(cid));
        }
        for (Entry e : matching) {
            boolean already = false;
            for (Long cid : e.createdIds) {
                if (existing.contains(cid)) {
                    already = true;
                    break;
                }
            }
            if (already) continue;
            // Drop handles from previous menu instances before creating new ones.
            for (Long oldId : e.createdIds) {
                NativeMenuButtonRegistry.unregister(oldId.longValue());
            }
            e.createdIds.clear();
            try {
                NativeMenuButtonRegistry.Handle handle = NativeMenuButtonRegistry.create(
                        e.label, e.x, e.y, e.width, e.height, e.onClick);
                menu.add(handle.raw);
                e.createdIds.add(Long.valueOf(handle.callbackId));
            } catch (Throwable t) {
                if (com.badlogic.gdx.Gdx.app != null) {
                    com.badlogic.gdx.Gdx.app.error("[sheep-ui]", "Failed to inject native button " + e.id, t);
                }
            }
        }
    }
}
