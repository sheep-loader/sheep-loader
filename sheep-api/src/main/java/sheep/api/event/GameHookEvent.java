package sheep.api.event;

/** Generic event fired for every loader core hook (also useful for future hooks without a typed event). */
public final class GameHookEvent {
    private final String hook;
    private final Object[] args;

    public GameHookEvent(String hook, Object[] args) {
        this.hook = hook;
        this.args = args == null ? new Object[0] : args.clone();
    }

    public String hook() {
        return hook;
    }

    public Object[] args() {
        return args.clone();
    }

    public int argCount() {
        return args.length;
    }

    public Object arg(int index) {
        return index >= 0 && index < args.length ? args[index] : null;
    }

    public int intArg(int index, int fallback) {
        Object v = arg(index);
        return v instanceof Number ? ((Number) v).intValue() : fallback;
    }

    public long longArg(int index, long fallback) {
        Object v = arg(index);
        return v instanceof Number ? ((Number) v).longValue() : fallback;
    }

    public float floatArg(int index, float fallback) {
        Object v = arg(index);
        return v instanceof Number ? ((Number) v).floatValue() : fallback;
    }

    public double doubleArg(int index, double fallback) {
        Object v = arg(index);
        return v instanceof Number ? ((Number) v).doubleValue() : fallback;
    }

    public boolean booleanArg(int index, boolean fallback) {
        Object v = arg(index);
        return v instanceof Boolean ? (Boolean) v : fallback;
    }

    public String stringArg(int index, String fallback) {
        Object v = arg(index);
        return v == null ? fallback : String.valueOf(v);
    }
}
