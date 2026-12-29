package sheep.gauntlet;

/** One immutable gauntlet case result. */
public final class GauntletCase {
    public final String id;
    public final String area;
    public final String name;
    public final String status;
    public final String supported;
    public final String expected;
    public final String actual;
    public final String detail;
    public final String exception;
    public final String stack;
    public final boolean stressOnly;
    public final long durationMs;

    public GauntletCase(String id, String area, String name, String status, String supported,
                        String expected, String actual, String detail, String exception, String stack,
                        boolean stressOnly, long durationMs) {
        this.id = id;
        this.area = area;
        this.name = name;
        this.status = status;
        this.supported = supported;
        this.expected = expected;
        this.actual = actual;
        this.detail = detail;
        this.exception = exception;
        this.stack = stack;
        this.stressOnly = stressOnly;
        this.durationMs = durationMs;
    }

    public boolean isFail() {
        return GauntletRunner.FAIL.equals(status);
    }

    public boolean isWarn() {
        return GauntletRunner.WARN.equals(status);
    }

    public boolean isPass() {
        return GauntletRunner.PASS.equals(status);
    }
}
