package sheep.api.game;

import sheep.api.core.GameReflect;
import sheep.api.raw.Raw;

/** Generic wrapper around a raw game content/definition object with typed reflection helpers. */
public class ContentObject {
    protected final Object raw;

    public ContentObject(Object raw) {
        this.raw = raw;
    }

    public Object raw() {
        return raw;
    }

    public Object unwrap() {
        return raw;
    }

    public Object field(String name) {
        return GameReflect.instanceField(raw, name);
    }

    public int intField(String name, int fallback) {
        return GameReflect.intField(raw, name, fallback);
    }

    public float floatField(String name, float fallback) {
        return GameReflect.floatField(raw, name, fallback);
    }

    public double doubleField(String name, double fallback) {
        return GameReflect.doubleField(raw, name, fallback);
    }

    public boolean booleanField(String name, boolean fallback) {
        return GameReflect.booleanField(raw, name, fallback);
    }

    public String stringField(String name, String fallback) {
        Object v = GameReflect.instanceField(raw, name);
        return v == null ? fallback : String.valueOf(v);
    }

    public Object call(String method, Object... args) {
        return Raw.call(raw, method, args);
    }

    public Object callSafe(String method, Object fallback, Object... args) {
        return Raw.callSafe(raw, method, fallback, args);
    }
}
