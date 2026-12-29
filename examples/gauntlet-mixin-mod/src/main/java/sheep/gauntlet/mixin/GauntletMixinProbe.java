package sheep.gauntlet.mixin;

import sheep.loader.SheepRuntime;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Passive probe helper for the PC-only Mixin module. Only counts and logs
 * injection points; it never cancels game actions or changes return values.
 */
public final class GauntletMixinProbe {
    public static final String POINT_CREATE_HEAD = "lifecycle.create.head";
    public static final String POINT_CREATE_RETURN = "lifecycle.create.return";
    public static final String POINT_RENDER_RETURN = "lifecycle.render.return";
    public static final String POINT_DISPOSE_HEAD = "lifecycle.dispose.head";
    public static final String POINT_DISPOSE_TAIL = "lifecycle.dispose.tail";
    public static final String POINT_DATE_RETURN = "calendar.updateDateNextTurn.return";
    public static final String POINT_NEXT_DAYS_HEAD = "calendar.nextDays.head";
    public static final String POINT_DRAW1_HEAD = "menu.draw1.head";
    public static final String POINT_DRAW4_HEAD = "menu.draw4.head";
    public static final String POINT_ACTION_DOWN_HEAD = "menu.actionDown.head";

    private static final String[] EXPECTED = {
            POINT_CREATE_HEAD, POINT_CREATE_RETURN, POINT_RENDER_RETURN,
            POINT_DISPOSE_HEAD, POINT_DISPOSE_TAIL, POINT_DATE_RETURN,
            POINT_NEXT_DAYS_HEAD, POINT_DRAW1_HEAD, POINT_DRAW4_HEAD, POINT_ACTION_DOWN_HEAD
    };

    private static final Map<String, Integer> HITS = new LinkedHashMap<String, Integer>();
    private static final Map<String, String> DETAILS = new LinkedHashMap<String, String>();
    private static final java.util.Set<String> LOGGED_ONCE = new java.util.HashSet<String>();
    private static volatile Path reportPath;
    private static final AtomicInteger TOTAL_HITS = new AtomicInteger();

    private GauntletMixinProbe() {
    }

    public static synchronized void init(Path configDir) {
        if (configDir != null) {
            reportPath = configDir.resolve("report.json");
        }
        for (String point : EXPECTED) {
            if (!HITS.containsKey(point)) {
                HITS.put(point, Integer.valueOf(0));
            }
        }
        log("[GAUNTLET][PASS] mixin.manifest.loaded module=sheep.gauntlet.mixin platform=pc "
                + "game=aoh3-win32-*");
    }

    public static Path reportPath() {
        return reportPath;
    }

    public static String[] expectedPoints() {
        return EXPECTED.clone();
    }

    public static synchronized int hits(String point) {
        Integer n = HITS.get(point);
        return n == null ? 0 : n.intValue();
    }

    /** Count every hit; logs each call (used for rare lifecycle/input points). */
    public static void hit(String point, String detail) {
        try {
            int count = increment(point, detail);
            log("[GAUNTLET][PASS] mixin." + point + " hits=" + count
                    + (detail == null || detail.isEmpty() ? "" : " detail=\"" + detail + "\""));
        } catch (Throwable ignored) {
        }
    }

    /** Count every hit but only log the first occurrence (used for render/every-frame injections). */
    public static void hitOnce(String point, String detail) {
        try {
            int count = increment(point, detail);
            synchronized (LOGGED_ONCE) {
                if (!LOGGED_ONCE.add(point)) {
                    return;
                }
            }
            log("[GAUNTLET][PASS] mixin." + point + " firstHit=1 detail=\""
                    + (detail == null ? "" : detail) + "\"");
            if (count > 1) {
                log("[GAUNTLET][WARN] mixin." + point + " expected=\"single first-hit log\" actual=\"counted="
                        + count + "\"");
            }
        } catch (Throwable ignored) {
        }
    }

    private static synchronized int increment(String point, String detail) {
        Integer old = HITS.get(point);
        int next = old == null ? 1 : old.intValue() + 1;
        HITS.put(point, Integer.valueOf(next));
        if (detail != null && !detail.isEmpty()) {
            DETAILS.put(point, detail);
        }
        TOTAL_HITS.incrementAndGet();
        return next;
    }

    /** Called from dispose() TAIL: logs unobserved optional points as WARN and writes report.json. */
    public static synchronized void onDisposeTail() {
        try {
            int observed = 0;
            int unobserved = 0;
            for (String point : EXPECTED) {
                int n = hits(point);
                if (n > 0) {
                    observed++;
                } else if (!POINT_DISPOSE_TAIL.equals(point)) {
                    unobserved++;
                    log("[GAUNTLET][WARN] mixin." + point + " hits=0 expected=\"injection observed in session\""
                            + " actual=\"not observed (optional require=0; may be unused in this session)\"");
                }
            }
            writeReport(observed, unobserved);
            log("[GAUNTLET] SUMMARY phase=mixin pass=" + observed + " warn=" + unobserved + " fail=0 total="
                    + EXPECTED.length + " totalHits=" + TOTAL_HITS.get() + " report="
                    + (reportPath == null ? "(none)" : reportPath));
        } catch (Throwable ignored) {
        }
    }

    private static void log(String message) {
        try {
            SheepRuntime rt = SheepRuntime.get();
            if (rt != null && rt.log() != null) {
                rt.log().info(message);
                return;
            }
        } catch (Throwable ignored) {
        }
        System.out.println(message);
    }

    private static String escape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }

    private static void writeReport(int observed, int unobserved) {
        Path file = reportPath;
        if (file == null) {
            return;
        }
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  \"tool\": \"sheep-gauntlet-mixin\",\n");
            sb.append("  \"mod\": \"sheep.gauntlet.mixin\",\n");
            sb.append("  \"version\": \"0.1.0\",\n");
            sb.append("  \"platform\": \"pc\",\n");
            sb.append("  \"summary\": {\"pass\": ").append(observed)
                    .append(", \"warn\": ").append(unobserved)
                    .append(", \"fail\": 0, \"total\": ").append(EXPECTED.length)
                    .append(", \"totalHits\": ").append(TOTAL_HITS.get()).append("},\n");
            sb.append("  \"points\": {\n");
            int idx = 0;
            for (String point : EXPECTED) {
                if (idx++ > 0) {
                    sb.append(",\n");
                }
                sb.append("    \"").append(escape(point)).append("\": {\"hits\": ")
                        .append(hits(point)).append(", \"detail\": \"")
                        .append(escape(DETAILS.containsKey(point) ? DETAILS.get(point) : "")).append("\"}");
            }
            sb.append("\n  }\n}\n");
            Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8));
        } catch (Throwable ignored) {
        }
    }
}
