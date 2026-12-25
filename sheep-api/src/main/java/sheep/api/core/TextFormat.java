package sheep.api.core;

import java.text.DecimalFormat;

/** Small formatting helpers for mod UI/logs. */
public final class TextFormat {
    private TextFormat() {
    }

    public static String number(double value) {
        return new DecimalFormat("#,###.##").format(value);
    }

    public static String compact(double value) {
        double abs = Math.abs(value);
        if (abs >= 1_000_000_000d) return trim(value / 1_000_000_000d) + "B";
        if (abs >= 1_000_000d) return trim(value / 1_000_000d) + "M";
        if (abs >= 1_000d) return trim(value / 1_000d) + "K";
        return trim(value);
    }

    private static String trim(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-9) return String.valueOf((long) Math.rint(v));
        return String.format(java.util.Locale.ROOT, "%.2f", v);
    }
}
