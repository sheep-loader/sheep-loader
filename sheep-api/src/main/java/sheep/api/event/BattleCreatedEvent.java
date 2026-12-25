package sheep.api.event;

import sheep.api.game.BattleView;

/** Fired when BattleManager.addBattle registers a new battle. */
public final class BattleCreatedEvent {
    private final Object rawBattle;
    public BattleCreatedEvent(Object rawBattle) { this.rawBattle = rawBattle; }
    public BattleView battle() { return rawBattle == null ? null : new BattleView(rawBattle); }
    public Object rawBattle() { return rawBattle; }
}
