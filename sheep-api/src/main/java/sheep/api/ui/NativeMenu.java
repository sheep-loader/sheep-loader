package sheep.api.ui;

import sheep.api.core.SheepApiRuntime;
import sheep.api.ui.impl.NativeMenuButtonRegistry;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Reflective wrapper around a native game Menu: list, inspect, reorder, remove,
 * replace and append native MenuElement objects. Main thread only.
 */
public final class NativeMenu {
    private final Object raw;

    NativeMenu(Object raw) {
        this.raw = raw;
    }

    public Object unwrap() {
        return raw;
    }

    public boolean isVisible() {
        Object v = call("getVisible");
        return !(v instanceof Boolean) || (Boolean) v;
    }

    public NativeMenu setVisible(boolean visible) {
        invoke("setVisible", new Class<?>[]{boolean.class}, visible);
        return this;
    }

    public int size() {
        Object v = call("getMenuElementsSize");
        return v instanceof Number ? ((Number) v).intValue() : 0;
    }

    public NativeElement element(int index) {
        if (index < 0 || index >= size()) {
            throw new IndexOutOfBoundsException("element " + index + " (size " + size() + ")");
        }
        Object e = call("getMenuElement", new Class<?>[]{int.class}, index);
        return e == null ? null : new NativeElement(e);
    }

    public List<NativeElement> elements() {
        int n = size();
        List<NativeElement> out = new ArrayList<NativeElement>(n);
        for (int i = 0; i < n; i++) {
            NativeElement e = element(i);
            if (e != null) {
                out.add(e);
            }
        }
        return out;
    }

    /** Replaces an element at index using the game's setMenuElement. */
    public NativeMenu set(int index, Object rawElement) {
        invoke("setMenuElement", new Class<?>[]{int.class, loadClass("aoc.kingdoms.lukasz.menu_element.MenuElement")}, index, rawElement);
        return this;
    }

    /**
     * Creates and appends a native game Button bound to {@code onClick}.
     * Coordinates/size use the game's native menu pixel space. Main thread only;
     * for modifying the native menu while it may be iterating, prefer
     * {@link NativeUi#addButton} or {@link NativeUi#enqueue}.
     */
    public NativeElement addButton(String text, int x, int y, int width, int height, Runnable onClick) {
        SheepApiRuntime rt = SheepApiRuntime.get();
        if (rt != null && !rt.context().isMainThread()) {
            throw new IllegalStateException("NativeMenu.addButton must be called on the main thread");
        }
        NativeMenuButtonRegistry.Handle handle = NativeMenuButtonRegistry.create(text, x, y, width, height, onClick);
        rawList().add(handle.raw);
        updateSizeField();
        return NativeElement.wrap(handle.raw);
    }

    /** Appends an element (must be a native MenuElement or compatible object). Main thread only. */
    public NativeMenu add(Object rawElement) {
        List<Object> list = rawList();
        list.add(rawElement);
        updateSizeField();
        return this;
    }

    /** Removes an element and returns it. Main thread only. */
    public NativeElement remove(int index) {
        List<Object> list = rawList();
        if (index < 0 || index >= list.size()) {
            throw new IndexOutOfBoundsException("element " + index + " (size " + list.size() + ")");
        }
        Object removed = list.remove(index);
        long cid = NativeMenuButtonRegistry.callbackIdOf(removed);
        if (cid >= 0) NativeMenuButtonRegistry.unregister(cid);
        updateSizeField();
        return new NativeElement(removed);
    }

    public NativeMenu clear() {
        for (Object raw : rawList()) {
            long cid = NativeMenuButtonRegistry.callbackIdOf(raw);
            if (cid >= 0) NativeMenuButtonRegistry.unregister(cid);
        }
        rawList().clear();
        updateSizeField();
        return this;
    }

    @SuppressWarnings("unchecked")
    private List<Object> rawList() {
        try {
            Field f = raw.getClass().getDeclaredField("menuElements");
            f.setAccessible(true);
            Object v = f.get(raw);
            if (v instanceof List) {
                return (List<Object>) v;
            }
            List<Object> created = new ArrayList<Object>();
            f.set(raw, created);
            return created;
        } catch (Throwable t) {
            throw new IllegalStateException("NativeMenu list access failed: " + t, t);
        }
    }

    private void updateSizeField() {
        try {
            Field f = raw.getClass().getDeclaredField("iMenuElementsSize");
            f.setAccessible(true);
            f.setInt(raw, rawList().size());
        } catch (Throwable ignored) {
        }
    }

    private static Class<?> loadClass(String name) {
        try {
            return Class.forName(name, false, ClassLoader.getSystemClassLoader());
        } catch (Throwable t) {
            return Object.class;
        }
    }

    private Object call(String name, Class<?>[] types, Object... args) {
        try {
            Method m = raw.getClass().getMethod(name, types);
            m.setAccessible(true);
            return m.invoke(raw, args);
        } catch (Throwable t) {
            return null;
        }
    }

    private Object call(String name) {
        return call(name, new Class<?>[0]);
    }

    private void invoke(String name, Class<?>[] types, Object... args) {
        call(name, types, args);
    }
}
