package sheep.api.event;

/** Generic event fired for every loader core hook (also useful for future hooks without a typed event). */
public final class GameHookEvent {
    private final String hook;
    private final Object[] args;

    public GameHookEvent(String hook, Object[] args) {
        this.hook = hook;
        this.args = args == null ? new Object[0] : args;
    }

    public String hook() {
        return hook;
    }

    public Object[] args() {
        return args.clone();
    }

    public Object arg(int index) {
        return index >= 0 && index < args.length ? args[index] : null;
    }

    public int intArg(int index, int fallback) {
        Object v = arg(index);
        return v instanceof Number ? ((Number) v).intValue() : fallback;
    }

    public String stringArg(int index, String fallback) {
        Object v = arg(index);
        return v == null ? fallback : String.valueOf(v);
    }
}
