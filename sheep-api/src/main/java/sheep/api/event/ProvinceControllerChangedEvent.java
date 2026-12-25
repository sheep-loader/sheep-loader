package sheep.api.event;

/** Fired before Province.setOccupiedByCivID changes the controller. */
public final class ProvinceControllerChangedEvent {
    private final int provinceId;
    private final int oldCivId;
    private final int newCivId;

    public ProvinceControllerChangedEvent(int provinceId, int oldCivId, int newCivId) {
        this.provinceId = provinceId;
        this.oldCivId = oldCivId;
        this.newCivId = newCivId;
    }

    public int provinceId() { return provinceId; }
    public int oldCivId() { return oldCivId; }
    public int newCivId() { return newCivId; }
}
