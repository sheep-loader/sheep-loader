package sheep.api.event;

/** Fired after Province.addBuildingConstruction(int, int) returns true. */
public final class BuildingQueuedEvent {
    private final int provinceId;
    private final int building;
    private final int buildingId;
    public BuildingQueuedEvent(int provinceId, int building, int buildingId) {
        this.provinceId = provinceId; this.building = building; this.buildingId = buildingId;
    }
    public int provinceId() { return provinceId; }
    public int building() { return building; }
    public int buildingId() { return buildingId; }
}
