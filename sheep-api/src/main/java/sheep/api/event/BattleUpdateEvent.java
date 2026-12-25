package sheep.api.event;

import sheep.api.game.BattleView;

/** Fired at Battle.updateBattle() entry for each battle update tick. */
public final class BattleUpdateEvent {
    private final Object rawBattle;
    public BattleUpdateEvent(Object rawBattle) { this.rawBattle = rawBattle; }
    public BattleView battle() { return rawBattle == null ? null : new BattleView(rawBattle); }
    public Object rawBattle() { return rawBattle; }
}
