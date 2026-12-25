package sheep.api.event;

/** Fired before Province.addBuildingConstruction; cancel to prevent queueing. */
public final class BuildingQueueEvent implements Cancellable {
    private final int provinceId;
    private final int building;
    private final int buildingId;
    private boolean cancelled;

    public BuildingQueueEvent(int provinceId, int building, int buildingId) {
        this.provinceId = provinceId;
        this.building = building;
        this.buildingId = buildingId;
    }

    public int provinceId() {
        return provinceId;
    }

    public int building() {
        return building;
    }

    public int buildingId() {
        return buildingId;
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
