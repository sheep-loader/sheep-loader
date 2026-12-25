package sheep.api.ui;

import java.lang.reflect.Method;

/** Reflective wrapper around one native MenuElement. Main thread only. */
public class NativeElement {
    private final Object raw;

    NativeElement(Object raw) {
        this.raw = raw;
    }

    /** Wraps a raw game MenuElement, returning a typed wrapper when the type is known. */
    public static NativeElement wrap(Object raw) {
        if (raw == null) {
            return null;
        }
        String t = "";
        try {
            Object v = raw.getClass().getMethod("getTypeOfElement").invoke(raw);
            if (v != null) t = String.valueOf(v);
        } catch (Throwable ignored) {
        }
        String upper = t.toUpperCase(java.util.Locale.ROOT);
        if (upper.contains("SLIDER")) {
            return new NativeSlider(raw);
        }
        if (upper.contains("TEXT")) {
            return new NativeText(raw);
        }
        if (upper.contains("BUTTON")) {
            return new NativeButton(raw);
        }
        return new NativeElement(raw);
    }

    /** Returns true if the underlying element exposes the named public method. */
    public boolean hasNativeMethod(String name) {
        for (java.lang.reflect.Method m : raw.getClass().getMethods()) {
            if (m.getName().equals(name)) return true;
        }
        return false;
    }

    /** Reads a raw field from the underlying native MenuElement (reflection escape hatch). */
    public Object rawField(String name) {
        return sheep.api.core.GameReflect.instanceField(raw, name);
    }

    /** Writes a raw field on the underlying native MenuElement. */
    public boolean setRawField(String name, Object value) {
        return sheep.api.core.GameReflect.setInstanceField(raw, name, value);
    }

    public Object unwrap() {
        return raw;
    }

    public String type() {
        Object t = call("getTypeOfElement");
        return t == null ? "unknown" : String.valueOf(t);
    }

    public int x() {
        return intCall("getPosX", 0);
    }

    public int y() {
        return intCall("getPosY", 0);
    }

    public int width() {
        return intCall("getWidth", 0);
    }

    public int height() {
        return intCall("getHeight", 0);
    }

    public NativeElement setPosition(int x, int y) {
        invoke("setPosX", new Class<?>[]{int.class}, x);
        invoke("setPosY", new Class<?>[]{int.class}, y);
        return this;
    }

    public NativeElement setSize(int width, int height) {
        invoke("setWidth", new Class<?>[]{int.class}, width);
        invoke("setHeight", new Class<?>[]{int.class}, height);
        return this;
    }

    public boolean isVisible() {
        return boolCall("getVisible", true);
    }

    public NativeElement setVisible(boolean visible) {
        invoke("setVisible", new Class<?>[]{boolean.class}, visible);
        return this;
    }

    public boolean isClickable() {
        return boolCall("getClickable", false);
    }

    public NativeElement setClickable(boolean clickable) {
        invoke("setClickable", new Class<?>[]{boolean.class}, clickable);
        return this;
    }

    public String text() {
        Object t = call("getText");
        return t == null ? "" : String.valueOf(t);
    }

    /** Text actually drawn by the native element (may differ from getText). */
    public String textToDraw() {
        Object t = call("getTextToDraw");
        return t == null ? "" : String.valueOf(t);
    }

    public NativeElement setText2(String text) {
        invoke("setText2", new Class<?>[]{String.class}, text);
        return this;
    }

    public int value1() {
        return intCall("getValue1", 0);
    }

    public int value2() {
        return intCall("getValue2", 0);
    }

    public NativeElement setMin(int min) {
        invoke("setMin", new Class<?>[]{int.class}, min);
        return this;
    }

    public NativeElement setMax(int max) {
        invoke("setMax", new Class<?>[]{int.class}, max);
        return this;
    }

    public NativeElement updateSlider(int value) {
        invoke("updateSlider", new Class<?>[]{int.class}, value);
        return this;
    }

    public NativeElement updateHovered() {
        invoke("updateHovered", new Class<?>[0]);
        return this;
    }

    public NativeElement setText(String text) {
        invoke("setText", new Class<?>[]{String.class}, text);
        return this;
    }

    public boolean isHovered() {
        return boolCall("getIsHovered", false);
    }

    public int current() {
        return intCall("getCurrent", 0);
    }

    public NativeElement setCurrent(int value) {
        invoke("setCurrent", new Class<?>[]{int.class}, value);
        return this;
    }

    public boolean checkboxState() {
        return boolCall("getCheckboxState", false);
    }

    public NativeElement setCheckboxState(boolean state) {
        invoke("setCheckboxState", new Class<?>[]{boolean.class}, state);
        return this;
    }

    /** Triggers the element's native click action. */
    public void click() {
        call("actionElement");
    }

    public void rightClick() {
        call("actionElementPPM");
    }

    protected Object callPublic(String name) {
        try {
            Method m = raw.getClass().getMethod(name);
            m.setAccessible(true);
            return m.invoke(raw);
        } catch (Throwable t) {
            return null;
        }
    }

    protected int intPublic(String name, int fallback) {
        Object v = callPublic(name);
        return v instanceof Number ? ((Number) v).intValue() : fallback;
    }

    protected void invokePublic(String name, Class<?>[] types, Object... args) {
        try {
            Method m = raw.getClass().getMethod(name, types);
            m.setAccessible(true);
            m.invoke(raw, args);
        } catch (Throwable ignored) {
        }
    }

    private int intCall(String name, int fallback) {
        Object v = call(name);
        return v instanceof Number ? ((Number) v).intValue() : fallback;
    }

    private boolean boolCall(String name, boolean fallback) {
        Object v = call(name);
        return v instanceof Boolean ? (Boolean) v : fallback;
    }

    private Object call(String name) {
        try {
            Method m = raw.getClass().getMethod(name);
            m.setAccessible(true);
            return m.invoke(raw);
        } catch (Throwable t) {
            return null;
        }
    }

    private void invoke(String name, Class<?>[] types, Object... args) {
        try {
            Method m = raw.getClass().getMethod(name, types);
            m.setAccessible(true);
            m.invoke(raw, args);
        } catch (Throwable ignored) {
        }
    }
}
