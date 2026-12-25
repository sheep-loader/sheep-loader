package sheep.api.event;

/** Fired before Civilization.recruitArmy; cancel to prevent recruitment. */
public final class RecruitEvent implements Cancellable {
    private final int civId;
    private final int provinceId;
    private final int unitId;
    private final int armyId;
    private boolean cancelled;

    public RecruitEvent(int civId, int provinceId, int unitId, int armyId) {
        this.civId = civId;
        this.provinceId = provinceId;
        this.unitId = unitId;
        this.armyId = armyId;
    }

    public int civId() {
        return civId;
    }

    public int provinceId() {
        return provinceId;
    }

    public int unitId() {
        return unitId;
    }

    public int armyId() {
        return armyId;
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
