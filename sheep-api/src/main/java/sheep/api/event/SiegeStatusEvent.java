package sheep.api.event;

/** Fired when a province's siege state flag changes. */
public final class SiegeStatusEvent {
    private final int provinceId;
    private final boolean underSiege;
    public SiegeStatusEvent(int provinceId, boolean underSiege) {
        this.provinceId = provinceId;
        this.underSiege = underSiege;
    }
    public int provinceId() { return provinceId; }
    public boolean underSiege() { return underSiege; }
}
