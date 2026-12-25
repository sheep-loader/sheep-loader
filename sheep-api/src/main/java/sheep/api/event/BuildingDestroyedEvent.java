package sheep.api.event;

/** Fired after Province.destroyBuilding returns. */
public final class BuildingDestroyedEvent {
    private final int provinceId;
    private final int building;
    private final int buildingId;

    public BuildingDestroyedEvent(int provinceId, int building, int buildingId) {
        this.provinceId = provinceId;
        this.building = building;
        this.buildingId = buildingId;
    }

    public int provinceId() { return provinceId; }
    public int building() { return building; }
    public int buildingId() { return buildingId; }
}
