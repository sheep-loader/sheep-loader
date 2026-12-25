package sheep.api.event;

/** Fired before DiplomacyManager.declareWar; cancel to prevent the declaration. */
public final class WarDeclareEvent implements Cancellable {
    private final int attackerCivId;
    private final int defenderCivId;
    private boolean cancelled;

    public WarDeclareEvent(int attackerCivId, int defenderCivId) {
        this.attackerCivId = attackerCivId;
        this.defenderCivId = defenderCivId;
    }

    public int attackerCivId() {
        return attackerCivId;
    }

    public int defenderCivId() {
        return defenderCivId;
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
