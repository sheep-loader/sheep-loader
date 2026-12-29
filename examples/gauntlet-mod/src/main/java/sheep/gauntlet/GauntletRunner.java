package sheep.gauntlet;

import sheep.loader.api.SheepLogger;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Runs bounded, exception-isolated gauntlet cases, logs the fixed
 * {@code [GAUNTLET][PASS|WARN|FAIL]} prefix and writes report.json.
 */
public final class GauntletRunner {
    public static final String PASS = "PASS";
    public static final String WARN = "WARN";
    public static final String FAIL = "FAIL";

    public interface CaseBody {
        Outcome run() throws Throwable;
    }

    public static final class Outcome {
        public final String status;
        public final String supported;
        public final String expected;
        public final String actual;
        public final String detail;

        private Outcome(String status, String supported, String expected, String actual, String detail) {
            this.status = status;
            this.supported = supported == null ? "yes" : supported;
            this.expected = expected == null ? "" : expected;
            this.actual = actual == null ? "" : actual;
            this.detail = detail == null ? "" : detail;
        }

        public static Outcome pass(String supported, String expected, String actual, String detail) {
            return new Outcome(PASS, supported, expected, actual, detail);
        }

        public static Outcome pass(String supported, String expected, String actual) {
            return pass(supported, expected, actual, "");
        }

        public static Outcome warn(String supported, String expected, String actual, String detail) {
            return new Outcome(WARN, supported, expected, actual, detail);
        }

        public static Outcome warn(String supported, String expected, String actual) {
            return warn(supported, expected, actual, "");
        }

        public static Outcome fail(String supported, String expected, String actual, String detail) {
            return new Outcome(FAIL, supported, expected, actual, detail);
        }

        public static Outcome fail(String supported, String expected, String actual) {
            return fail(supported, expected, actual, "");
        }
    }

    private final SheepLogger log;
    private final Path reportPath;
    private final GauntletSettings settings;
    private final Map<String, String> contextInfo;
    private final String modId;
    private final String modVersion;
    private final String generatedAt = Instant.now().toString();
    private final List<GauntletCase> cases = new ArrayList<GauntletCase>();
    private final List<String> skippedStress = new ArrayList<String>();
    private int disabledCount;
    private int filteredCount;
    private boolean reportWriteFailureLogged;
    private boolean deferredSummaryLogged;

    public GauntletRunner(SheepLogger log, Path reportPath, GauntletSettings settings,
                          String modId, String modVersion, Map<String, String> contextInfo) {
        this.log = log;
        this.reportPath = reportPath;
        this.settings = settings;
        this.modId = modId;
        this.modVersion = modVersion;
        Map<String, String> info = new LinkedHashMap<String, String>();
        if (contextInfo != null) {
            info.putAll(contextInfo);
        }
        info.put("config", settings == null ? "" : settings.sourceSummary);
        this.contextInfo = Collections.unmodifiableMap(info);
    }

    public GauntletSettings settings() {
        return settings;
    }

    public Path reportPath() {
        return reportPath;
    }

    public String modId() {
        return modId;
    }

    public String modVersion() {
        return modVersion;
    }

    public String generatedAt() {
        return generatedAt;
    }

    public Map<String, String> contextInfo() {
        return contextInfo;
    }

    public synchronized List<GauntletCase> cases() {
        return Collections.unmodifiableList(new ArrayList<GauntletCase>(cases));
    }

    public synchronized List<String> skippedStress() {
        return Collections.unmodifiableList(new ArrayList<String>(skippedStress));
    }

    public synchronized int disabledCount() {
        return disabledCount;
    }

    public synchronized int filteredCount() {
        return filteredCount;
    }

    public synchronized void runCase(String id, String area, String name, String expected,
                                     String supported, boolean stressOnly, CaseBody body) {
        if (settings != null) {
            if (settings.isDisabled(id)) {
                disabledCount++;
                GauntletCase c = new GauntletCase(id, area, name, WARN, supported, expected,
                        "disabled by filter", "disabled via config/env", "", "", stressOnly, 0L);
                cases.add(c);
                logLine(c);
                return;
            }
            if (settings.isFilteredOut(id)) {
                filteredCount++;
                return;
            }
            if (stressOnly && !settings.stress) {
                skippedStress.add(id);
                return;
            }
        } else if (stressOnly) {
            skippedStress.add(id);
            return;
        }
        long start = System.nanoTime();
        GauntletCase c;
        try {
            Outcome o = body.run();
            long ms = (System.nanoTime() - start) / 1_000_000L;
            if (o == null) {
                o = Outcome.fail(supported, expected, "case returned null outcome", "");
            }
            c = new GauntletCase(id, area, name, o.status, o.supported,
                    expected == null ? o.expected : expected,
                    o.actual, o.detail, "", "", stressOnly, ms);
        } catch (Throwable t) {
            long ms = (System.nanoTime() - start) / 1_000_000L;
            c = new GauntletCase(id, area, name, FAIL, supported, expected,
                    "threw " + t.getClass().getSimpleName(),
                    "exception caught by gauntlet: " + GauntletSupport.truncate(t.getMessage(), 300),
                    GauntletSupport.exceptionSummary(t), GauntletSupport.stackSummary(t), stressOnly, ms);
        }
        cases.add(c);
        logLine(c);
    }

    private void logLine(GauntletCase c) {
        String line = "[GAUNTLET][" + c.status + "] " + c.id
                + " name=\"" + GauntletSupport.oneLine(c.name) + "\""
                + " expected=\"" + GauntletSupport.oneLine(c.expected) + "\""
                + " actual=\"" + GauntletSupport.oneLine(c.actual) + "\""
                + (c.detail == null || c.detail.isEmpty() ? "" : " detail=\"" + GauntletSupport.oneLine(c.detail) + "\"")
                + " supported=" + c.supported;
        safeLog(line);
    }

    private void safeLog(String message) {
        if (log == null) {
            System.out.println(message);
            return;
        }
        try {
            log.info(message);
        } catch (Throwable ignored) {
        }
    }

    private void safeWarn(String message) {
        if (log == null) {
            System.out.println(message);
            return;
        }
        try {
            log.warn(message);
        } catch (Throwable ignored) {
        }
    }

    public synchronized void finish() {
        boolean wrote = GauntletReport.write(reportPath, this);
        if (!wrote) {
            safeWarn("[GAUNTLET][WARN] harness.report_write name=\"report write\" expected=\"report.json written\""
                    + " actual=\"write failed\" path=\"" + GauntletSupport.oneLine(String.valueOf(reportPath)) + "\"");
        }
        safeLog(summaryLine("initial"));
    }

    /** Writes current cases without logging a summary (used after deferred UI probes). */
    public synchronized boolean flushReport() {
        return GauntletReport.write(reportPath, this);
    }

    /** Called after deferred main-thread/UI probes append more cases and rewrite report.json. */
    public synchronized void finishDeferred() {
        if (deferredSummaryLogged) {
            return;
        }
        deferredSummaryLogged = true;
        boolean wrote = GauntletReport.write(reportPath, this);
        if (!wrote) {
            safeWarn("[GAUNTLET][WARN] harness.report_write reason=\"deferred rewrite failed\" path=\""
                    + GauntletSupport.oneLine(String.valueOf(reportPath)) + "\"");
        }
        safeLog(summaryLine("deferred"));
    }

    public synchronized String summaryLine(String phase) {
        int pass = 0;
        int warn = 0;
        int fail = 0;
        int na = 0;
        for (GauntletCase c : cases) {
            if (c.isPass()) {
                pass++;
            } else if (c.isWarn()) {
                warn++;
            } else if (c.isFail()) {
                fail++;
            }
            if ("na".equalsIgnoreCase(c.supported) || "no".equalsIgnoreCase(c.supported)) {
                na++;
            }
        }
        return "[GAUNTLET] SUMMARY phase=" + phase
                + " pass=" + pass + " warn=" + warn + " fail=" + fail + " total=" + cases.size()
                + " na=" + na + " disabled=" + disabledCount + " filtered=" + filteredCount
                + " skippedStress=" + skippedStress.size()
                + " stress=" + (settings != null && settings.stress)
                + " seed=" + (settings == null ? 0 : settings.seed)
                + " platform=" + valueOf("platform", "unknown")
                + " adapter=" + valueOf("adapterId", "unknown")
                + " report=" + (reportPath == null ? "(none)" : reportPath.toString());
    }

    private String valueOf(String key, String fallback) {
        String v = contextInfo.get(key);
        return v == null || v.isEmpty() ? fallback : GauntletSupport.oneLine(v);
    }
}
