package sheep.api.event;

/** Fired after DiplomacyManager.declareWar(...) returns true. */
public final class WarDeclaredEvent {
    private final int attackerCivId;
    private final int defenderCivId;
    public WarDeclaredEvent(int attackerCivId, int defenderCivId) {
        this.attackerCivId = attackerCivId; this.defenderCivId = defenderCivId;
    }
    public int attackerCivId() { return attackerCivId; }
    public int defenderCivId() { return defenderCivId; }
}
