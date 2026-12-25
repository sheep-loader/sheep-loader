package sheep.api.event;

/** Fired after the game's monthly update hook completes. */
public final class MonthChangedEvent {
    private final int turn;

    public MonthChangedEvent(int turn) {
        this.turn = turn;
    }

    public int turn() {
        return turn;
    }
}
