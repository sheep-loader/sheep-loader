package sheep.api.event;

/** Fired after the game advances its calendar date. */
public final class DateChangedEvent {
    private final int turn;
    private final int day;
    private final int month;
    private final int year;

    public DateChangedEvent(int turn, int day, int month, int year) {
        this.turn = turn;
        this.day = day;
        this.month = month;
        this.year = year;
    }

    public int turn() {
        return turn;
    }

    public int day() {
        return day;
    }

    public int month() {
        return month;
    }

    public int year() {
        return year;
    }

    @Override
    public String toString() {
        return "DateChangedEvent{turn=" + turn + ", day=" + day + ", month=" + month + ", year=" + year + '}';
    }
}
