package sheep.api.event;

import sheep.api.game.PeaceTreatyView;

/** Fired before PeaceTreaty.enforceDemands(boolean); cancel to prevent enforcement. */
public final class PeaceTreatyEvent implements Cancellable {
    private final Object rawTreaty;
    private final boolean flag;
    private boolean cancelled;

    public PeaceTreatyEvent(Object rawTreaty, boolean flag) {
        this.rawTreaty = rawTreaty;
        this.flag = flag;
    }

    public PeaceTreatyView treaty() { return rawTreaty == null ? null : new PeaceTreatyView(rawTreaty); }
    public Object rawTreaty() { return rawTreaty; }
    /** The boolean argument passed to enforceDemands (game-specific flag). */
    public boolean flag() { return flag; }

    @Override public boolean isCancelled() { return cancelled; }
    @Override public void cancel() { this.cancelled = true; }
}
