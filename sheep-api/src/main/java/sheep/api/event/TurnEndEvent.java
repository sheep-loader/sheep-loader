package sheep.api.event;

/** Fired on the game thread just before the calendar advances to the next turn. */
public final class TurnEndEvent {
    private final int days;
    private final int turn;
    private final int day;
    private final int month;
    private final int year;

    public TurnEndEvent(int days, int turn, int day, int month, int year) {
        this.days = days; this.turn = turn; this.day = day; this.month = month; this.year = year;
    }
    public int days() { return days; }
    public int turn() { return turn; }
    public int day() { return day; }
    public int month() { return month; }
    public int year() { return year; }
}
