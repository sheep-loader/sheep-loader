package sheep.api.event;

/** Fired after a province's siege progress value is updated. */
public final class SiegeProgressEvent {
    private final int provinceId;
    private final float progress;
    public SiegeProgressEvent(int provinceId, float progress) {
        this.provinceId = provinceId;
        this.progress = progress;
    }
    public int provinceId() { return provinceId; }
    public float progress() { return progress; }
}
