package sheep.api.event;

/** Fired after Province.cancelBuildingConstruction succeeds. */
public final class BuildingCanceledEvent {
    private final int provinceId;
    private final int arg1;
    private final int building;
    private final int buildingId;

    public BuildingCanceledEvent(int provinceId, int arg1, int building, int buildingId) {
        this.provinceId = provinceId;
        this.arg1 = arg1;
        this.building = building;
        this.buildingId = buildingId;
    }

    public int provinceId() { return provinceId; }
    public int arg1() { return arg1; }
    public int building() { return building; }
    public int buildingId() { return buildingId; }
}
