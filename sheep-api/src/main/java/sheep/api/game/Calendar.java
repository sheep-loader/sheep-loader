package sheep.api.game;

import sheep.api.core.GameReflect;

import java.lang.reflect.Field;

/** Read-only access to the game's calendar fields. Main thread only. */
public final class Calendar {
    public static final Calendar INSTANCE = new Calendar();
    private static final String CALENDAR_CLASS = "aoc.kingdoms.lukasz.jakowski.Game_Calendar";

    private Calendar() {
    }

    public static Class<?> calendarClass() {
        return GameReflect.cls(CALENDAR_CLASS);
    }

    public int turn() {
        return GameReflect.intField(calendarClass(), "TURN_ID", -1);
    }

    public int day() {
        return GameReflect.intField(calendarClass(), "currentDay", -1);
    }

    public int month() {
        return GameReflect.intField(calendarClass(), "currentMonth", -1);
    }

    public int year() {
        return GameReflect.intField(calendarClass(), "currentYear", -1);
    }

    public int hour() {
        return GameReflect.intField(calendarClass(), "HOUR", 0);
    }

    public float gameSpeed() {
        Class<?> c = calendarClass();
        Field f = GameReflect.field(c, "GAME_SPEED");
        if (f == null) {
            return 0F;
        }
        try {
            f.setAccessible(true);
            return f.getFloat(null);
        } catch (Throwable t) {
            return 0F;
        }
    }

    /** Advances the calendar by {@code days} days using the game's own Game_Calendar.nextDays(int). */
    public void nextDays(int days) {
        GameReflect.callStatic(calendarClass(), "nextDays", new Class<?>[]{int.class}, days);
    }

    @Override
    public String toString() {
        return year() + "-" + month() + "-" + day() + " (turn " + turn() + ")";
    }
}
