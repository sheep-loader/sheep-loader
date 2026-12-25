package sheep.api.event;

/** Fired before Province.setCivID_RemoveOldAddNewToCiv; cancel to prevent ownership change. */
public final class ProvinceOwnerChangeEvent implements Cancellable {
    private final int provinceId;
    private final int oldCivId;
    private final int newCivId;
    private boolean cancelled;

    public ProvinceOwnerChangeEvent(int provinceId, int oldCivId, int newCivId) {
        this.provinceId = provinceId;
        this.oldCivId = oldCivId;
        this.newCivId = newCivId;
    }

    public int provinceId() {
        return provinceId;
    }

    public int oldCivId() {
        return oldCivId;
    }

    public int newCivId() {
        return newCivId;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void cancel() {
        this.cancelled = true;
    }
}
