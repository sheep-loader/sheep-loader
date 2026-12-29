package sheep.gauntlet;

import sheep.api.core.ModConfig;
import sheep.loader.api.LoaderContext;
import sheep.loader.api.ModInitializer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sheep Gauntlet test mod. Safe by default: every probe is wrapped, output and
 * loops are bounded, stress mode is opt-in, and no game file/save/network is
 * touched. The report is written to {@code <configDir>/report.json}.
 */
public final class GauntletMod implements ModInitializer {
    public static final String MOD_ID = "sheep.gauntlet";
    public static final String MOD_VERSION = "0.1.0";

    @Override
    public void onLoad(final LoaderContext ctx) {
        GauntletRunner runner = null;
        try {
            if (ctx == null) {
                return;
            }
            ModConfig cfg = loadOrCreateConfig(ctx);
            GauntletSettings settings = GauntletSettings.load(cfg);
            String platform = GauntletSupport.isAndroid(ctx.loader()) ? "android" : "pc";
            Map<String, String> info = new LinkedHashMap<String, String>();
            info.put("platform", platform);
            info.put("loaderVersion", safe(ctx.loader() == null ? null : ctx.loader().loaderVersion()));
            info.put("adapterId", safe(ctx.loader() == null ? null : ctx.loader().adapterId()));
            info.put("gameVersion", safe(ctx.loader() == null ? null : ctx.loader().gameVersion()));
            info.put("modSource", ctx.mod() == null || ctx.mod().source() == null ? "(null)"
                    : (ctx.mod().archive() ? "archive" : "directory"));
            info.put("javaVersion", System.getProperty("java.version", "?"));
            Path report = ctx.configDir() == null ? null : ctx.configDir().resolve("report.json");
            runner = new GauntletRunner(ctx.logger(), report, settings, MOD_ID, MOD_VERSION, info);

            if (!settings.enabled) {
                runner.runCase("harness.enabled", "harness", "Gauntlet enabled flag",
                        "enabled=true unless disabled by config; stress stays opt-in", "yes", false,
                        new GauntletRunner.CaseBody() {
                            @Override public GauntletRunner.Outcome run() {
                                return GauntletRunner.Outcome.warn("yes", "enabled=true",
                                        "disabled by config.json enabled=false", "no probes were executed");
                            }
                        });
                runner.finish();
                return;
            }

            final Path work = ctx.configDir() == null ? null
                    : ctx.configDir().resolve("_gauntlet_work");
            if (work != null) {
                GauntletSupport.deleteTree(work);
                try {
                    Files.createDirectories(work);
                } catch (Throwable ignored) {
                }
            }
            try {
                GauntletCoreProbe.run(runner, work == null ? defaultTempDir(ctx) : work, settings);
            } catch (Throwable t) {
                runner.runCase("core.harness", "core", "Core probe harness",
                        "core probes never abort mod load", "yes", false,
                        new GauntletRunner.CaseBody() {
                            @Override public GauntletRunner.Outcome run() {
                                return GauntletRunner.Outcome.fail("yes", "harness contained",
                                        "threw " + t, GauntletSupport.stackSummary(t));
                            }
                        });
            } finally {
                if (work != null) {
                    GauntletSupport.deleteTree(work);
                }
            }
            try {
                GauntletRuntimeProbe.run(ctx, runner, settings, platform);
            } catch (Throwable t) {
                runner.runCase("runtime.harness", "core", "Runtime probe harness",
                        "runtime probes never abort mod load", "yes", false,
                        new GauntletRunner.CaseBody() {
                            @Override public GauntletRunner.Outcome run() {
                                return GauntletRunner.Outcome.fail("yes", "harness contained",
                                        "threw " + t, GauntletSupport.stackSummary(t));
                            }
                        });
            }
            runner.finish();
            // Deferred UI/reload probes stay hidden/non-modal and append to the same report later.
            GauntletUiProbe.register(ctx, runner, settings);
        } catch (Throwable t) {
            try {
                if (runner != null) {
                    final Throwable fatal = t;
                    runner.runCase("harness.fatal", "harness", "Gauntlet fatal containment",
                            "all fatal errors are contained and reported", "yes", false,
                            new GauntletRunner.CaseBody() {
                                @Override public GauntletRunner.Outcome run() {
                                    return GauntletRunner.Outcome.fail("yes", "no fatal escape",
                                            "threw " + fatal, GauntletSupport.stackSummary(fatal));
                                }
                            });
                    runner.finish();
                } else if (ctx != null && ctx.logger() != null) {
                    ctx.logger().error("[GAUNTLET][FAIL] harness.fatal name=\"onLoad\" expected=\"no exception\""
                            + " actual=\"threw " + t.getClass().getSimpleName() + "\"", t);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private static ModConfig loadOrCreateConfig(LoaderContext ctx) {
        ModConfig cfg = null;
        try {
            if (ctx.configDir() != null) {
                cfg = ModConfig.load(ctx.configDir(), "config.json");
                Path file = ctx.configDir().resolve("config.json");
                if (!Files.isRegularFile(file)) {
                    cfg.set("enabled", Boolean.TRUE)
                            .set("stress", Boolean.FALSE)
                            .set("stressLoops", 200)
                            .set("stressConcurrency", 2)
                            .set("stressTimeoutMs", 500)
                            .set("seed", GauntletSettings.DEFAULT_SEED)
                            .set("disabled", new ArrayList<String>())
                            .set("only", new ArrayList<String>());
                    if (!cfg.trySave()) {
                        ctx.logger().warn("[GAUNTLET][WARN] config.default_write name=\"default config\""
                                + " expected=\"written\" actual=\"trySave=false\"");
                    }
                }
            }
        } catch (Throwable t) {
            try {
                ctx.logger().warn("[GAUNTLET][WARN] config.load name=\"config load\""
                        + " expected=\"defaults\" actual=\"threw " + t.getClass().getSimpleName() + "\"");
            } catch (Throwable ignored) {
            }
        }
        return cfg;
    }

    private static Path defaultTempDir(LoaderContext ctx) {
        try {
            return Files.createTempDirectory("sheep-gauntlet-");
        } catch (Throwable t) {
            return java.nio.file.Paths.get(System.getProperty("java.io.tmpdir", "."), "sheep-gauntlet-temp");
        }
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
