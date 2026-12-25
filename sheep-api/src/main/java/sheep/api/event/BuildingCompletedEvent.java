package sheep.api.event;

/** Fired at the start of Province.addNewBuilding(ProvinceConstructedBuilding). */
public final class BuildingCompletedEvent {
    private final int provinceId;
    private final int building;
    private final int buildingId;
    public BuildingCompletedEvent(int provinceId, int building, int buildingId) {
        this.provinceId = provinceId; this.building = building; this.buildingId = buildingId;
    }
    public int provinceId() { return provinceId; }
    public int building() { return building; }
    public int buildingId() { return buildingId; }
}
