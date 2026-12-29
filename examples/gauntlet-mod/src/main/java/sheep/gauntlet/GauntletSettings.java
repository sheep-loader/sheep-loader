package sheep.gauntlet;

import sheep.api.core.ModConfig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Configuration and env gating for the gauntlet. Defaults are safe: stress mode
 * is off, loops/concurrency/timeout/output are hard-capped, and all random
 * probes use a fixed default seed.
 */
public final class GauntletSettings {
    public static final long DEFAULT_SEED = 20261230L;
    public static final int DEFAULT_LOOPS = 200;
    public static final int DEFAULT_CONCURRENCY = 2;
    public static final int DEFAULT_TIMEOUT_MS = 500;

    public final boolean enabled;
    public final boolean stress;
    public final int loops;
    public final int concurrency;
    public final long timeoutMs;
    public final long seed;
    public final List<String> disabled;
    public final List<String> only;
    public final String sourceSummary;

    private GauntletSettings(boolean enabled, boolean stress, int loops, int concurrency, long timeoutMs,
                             long seed, List<String> disabled, List<String> only, String sourceSummary) {
        this.enabled = enabled;
        this.stress = stress;
        this.loops = loops;
        this.concurrency = concurrency;
        this.timeoutMs = timeoutMs;
        this.seed = seed;
        this.disabled = Collections.unmodifiableList(disabled);
        this.only = Collections.unmodifiableList(only);
        this.sourceSummary = sourceSummary;
    }

    public static GauntletSettings load(ModConfig cfg) {
        boolean enabled = cfg == null || cfg.getBoolean("enabled", true);
        boolean stress = cfg != null && cfg.getBoolean("stress", false);
        stress = stress || truthy(env("SHEEP_GAUNTLET_STRESS")) || truthy(System.getProperty("sheep.gauntlet.stress"));
        int loops = clampInt(cfg == null ? DEFAULT_LOOPS : cfg.getInt("stressLoops", DEFAULT_LOOPS),
                envInt("SHEEP_GAUNTLET_LOOPS"), 1, 2000, DEFAULT_LOOPS);
        int concurrency = clampInt(cfg == null ? DEFAULT_CONCURRENCY : cfg.getInt("stressConcurrency", DEFAULT_CONCURRENCY),
                envInt("SHEEP_GAUNTLET_CONCURRENCY"), 1, 4, DEFAULT_CONCURRENCY);
        int timeout = clampInt(cfg == null ? DEFAULT_TIMEOUT_MS : cfg.getInt("stressTimeoutMs", DEFAULT_TIMEOUT_MS),
                envInt("SHEEP_GAUNTLET_TIMEOUT_MS"), 50, 2000, DEFAULT_TIMEOUT_MS);
        long seed = DEFAULT_SEED;
        if (cfg != null) {
            seed = cfg.getLong("seed", DEFAULT_SEED);
        }
        String envSeed = env("SHEEP_GAUNTLET_SEED");
        if (envSeed != null && !envSeed.trim().isEmpty()) {
            try {
                seed = Long.parseLong(envSeed.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        List<String> disabled = new ArrayList<String>();
        if (cfg != null) {
            collectFilter(cfg.data().get("disabled"), disabled);
            collectFilter(cfg.data().get("disabledCases"), disabled);
        }
        collectFilter(System.getenv("SHEEP_GAUNTLET_DISABLE"), disabled);
        collectFilter(System.getProperty("sheep.gauntlet.disable"), disabled);
        List<String> only = new ArrayList<String>();
        if (cfg != null) {
            collectFilter(cfg.data().get("only"), only);
            collectFilter(cfg.data().get("onlyCases"), only);
        }
        collectFilter(System.getenv("SHEEP_GAUNTLET_ONLY"), only);
        collectFilter(System.getProperty("sheep.gauntlet.only"), only);
        String summary = "enabled=" + enabled + ",stress=" + stress + ",loops=" + loops
                + ",concurrency=" + concurrency + ",timeoutMs=" + timeout + ",seed=" + seed
                + ",disabled=" + disabled.size() + ",only=" + only.size();
        return new GauntletSettings(enabled, stress, loops, concurrency, timeout, seed, disabled, only, summary);
    }

    public boolean isDisabled(String caseId) {
        return matches(disabled, caseId);
    }

    public boolean isFilteredOut(String caseId) {
        return !only.isEmpty() && !matches(only, caseId);
    }

    private static boolean matches(List<String> patterns, String caseId) {
        if (patterns == null || caseId == null) {
            return false;
        }
        for (String pattern : patterns) {
            if (pattern == null || pattern.isEmpty()) {
                continue;
            }
            if (pattern.endsWith("*")) {
                if (caseId.startsWith(pattern.substring(0, pattern.length() - 1))) {
                    return true;
                }
            } else if (pattern.equals(caseId)) {
                return true;
            }
        }
        return false;
    }

    private static void collectFilter(Object raw, List<String> out) {
        if (raw == null) {
            return;
        }
        if (raw instanceof List) {
            for (Object item : (List<?>) raw) {
                if (item instanceof String) {
                    addFilter((String) item, out);
                }
            }
        } else if (raw instanceof String) {
            addFilter((String) raw, out);
        }
    }

    private static void addFilter(String raw, List<String> out) {
        if (raw == null) {
            return;
        }
        for (String part : raw.split("[,;\\s]+")) {
            String value = part.trim();
            if (!value.isEmpty() && value.length() <= 120 && !out.contains(value)) {
                out.add(value);
            }
        }
    }

    private static int clampInt(int primary, Integer override, int min, int max, int fallback) {
        int value = override != null ? override : primary;
        if (value < min || value > max) {
            if (value < min) {
                value = min;
            } else {
                value = max;
            }
        }
        return value > 0 ? value : fallback;
    }

    private static Integer envInt(String name) {
        String raw = env(name);
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            long v = Long.parseLong(raw.trim());
            if (v < Integer.MIN_VALUE) {
                return Integer.MIN_VALUE;
            }
            if (v > Integer.MAX_VALUE) {
                return Integer.MAX_VALUE;
            }
            return Integer.valueOf((int) v);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean truthy(String value) {
        if (value == null) {
            return false;
        }
        String v = value.trim();
        return "1".equals(v) || "true".equalsIgnoreCase(v) || "yes".equalsIgnoreCase(v) || "on".equalsIgnoreCase(v);
    }

    private static String env(String name) {
        try {
            return System.getenv(name);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
