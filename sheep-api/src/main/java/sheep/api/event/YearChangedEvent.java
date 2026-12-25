package sheep.api.event;

/** Fired after the game's yearly update hook completes. */
public final class YearChangedEvent {
    private final int turn;

    public YearChangedEvent(int turn) {
        this.turn = turn;
    }

    public int turn() {
        return turn;
    }
}
