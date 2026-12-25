package sheep.api.action;

/** Outcome of a programmatic gameplay action. */
public final class ActionResult {
    private final String action;
    private final boolean ok;
    private final String reason;
    private final Throwable error;

    private ActionResult(String action, boolean ok, String reason, Throwable error) {
        this.action = action == null ? "" : action;
        this.ok = ok;
        this.reason = reason == null ? "" : reason;
        this.error = error;
    }

    public static ActionResult ok(String action) {
        return new ActionResult(action, true, "", null);
    }

    public static ActionResult failure(String action, String reason) {
        return new ActionResult(action, false, reason, null);
    }

    public static ActionResult failure(String action, String reason, Throwable error) {
        return new ActionResult(action, false, reason, error);
    }

    public String action() {
        return action;
    }

    public boolean ok() {
        return ok;
    }

    public String reason() {
        return reason;
    }

    public Throwable error() {
        return error;
    }

    /** Alias for {@link #ok()}. */
    public boolean isSuccess() {
        return ok;
    }

    @Override
    public String toString() {
        return ok ? action + ": ok" : action + ": failed (" + reason + ")";
    }
}
