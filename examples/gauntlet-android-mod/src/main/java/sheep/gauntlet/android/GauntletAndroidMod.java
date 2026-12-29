package sheep.gauntlet.android;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import sheep.api.SheepApi;
import sheep.api.action.ActionResult;
import sheep.api.core.ModConfig;
import sheep.api.event.Dispatch;
import sheep.api.event.Subscription;
import sheep.api.event.WarDeclareEvent;
import sheep.api.rules.RuleEngine;
import sheep.api.script.ScriptRuntime;
import sheep.api.ui.ScreenId;
import sheep.api.ui.Ui;
import sheep.api.ui.UiContext;
import sheep.api.ui.UiLayer;
import sheep.api.ui.UiOverlay;
import sheep.api.ui.UiScreen;
import sheep.loader.api.LoaderContext;
import sheep.loader.api.ModInitializer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Android-only DEX probe module. Converted with sheep-loader-android's
 * {@code sheep-mobile-patcher.jar pack-mod} before putting it on a device.
 * Covers shared API/data/rules/UI plus Android-specific behavior: scripts are
 * skipped without crashing; Mixin/ASM is PC-only (negative fixture docs).
 */
public final class GauntletAndroidMod implements ModInitializer {
    private static final String PROBE_ID = "sheep.gauntlet.android.ui.probe";

    private static final class CaseResult {
        final String id;
        final String area;
        final String status;
        final String supported;
        final String expected;
        final String actual;
        final String detail;
        final String exception;
        final String stack;

        CaseResult(String id, String area, String status, String supported, String expected,
                   String actual, String detail, String exception, String stack) {
            this.id = id;
            this.area = area;
            this.status = status;
            this.supported = supported;
            this.expected = expected;
            this.actual = actual;
            this.detail = detail;
            this.exception = exception;
            this.stack = stack;
        }
    }

    private interface Body {
        String[] run() throws Throwable;
    }

    private final List<CaseResult> cases = new ArrayList<CaseResult>();
    private LoaderContext context;
    private Path reportFile;

    @Override
    public void onLoad(final LoaderContext ctx) {
        this.context = ctx;
        try {
            if (ctx == null) {
                return;
            }
            this.reportFile = ctx.configDir() == null ? null : ctx.configDir().resolve("report.json");
            final String adapter = ctx.loader() == null ? "" : valueOf(ctx.loader().adapterId());
            final boolean platformAndroid = adapter.toLowerCase(java.util.Locale.ROOT).startsWith("aoh3-android");

            runCase("android.platform.detected", "android", "Android platform detected",
                    "yes", "adapter aoh3-android-*", new Body() {
                        @Override public String[] run() {
                            String adapterId = context.loader() == null ? "" : valueOf(context.loader().adapterId());
                            String gameVersion = context.loader() == null ? "" : valueOf(context.loader().gameVersion());
                            boolean ok = adapterId.toLowerCase(java.util.Locale.ROOT).startsWith("aoh3-android");
                            return new String[]{ok ? "PASS" : "WARN", ok ? "yes" : "na",
                                    "adapter=" + adapterId + " gameVersion=" + gameVersion,
                                    ok ? "" : "module is Android-only (game: aoh3-android-*)"};
                        }
                    });

            runCase("android.resource_config", "android", "Android readResource/config",
                    "yes", "probe.txt readable; config dir isolated; save/load round-trip and cleanup", new Body() {
                        @Override public String[] run() throws Exception {
                            String text = new String(context.readResource("probe.txt"), StandardCharsets.UTF_8);
                            Path configDir = context.configDir();
                            Path viaApi = SheepApi.configDir(context.mod().id());
                            Path other = SheepApi.configDir(context.mod().id() + ".other");
                            boolean dirsOk = configDir != null && viaApi != null && other != null
                                    && configDir.toAbsolutePath().normalize().equals(viaApi.toAbsolutePath().normalize())
                                    && !viaApi.toAbsolutePath().normalize().equals(other.toAbsolutePath().normalize());
                            Path file = configDir.resolve("android-probe-config.json");
                            try {
                                ModConfig cfg = ModConfig.load(configDir, "android-probe-config.json");
                                cfg.set("probe", "ok").set("n", 7).save();
                                ModConfig back = ModConfig.load(file);
                                boolean roundtrip = "ok".equals(back.getString("probe", "")) && back.getInt("n", 0) == 7;
                                boolean ok = "android-probe-ok".equals(text.trim()) && dirsOk && roundtrip;
                                return new String[]{ok ? "PASS" : "FAIL", "yes",
                                        "resource=" + text.trim() + " dirsOk=" + dirsOk + " roundtrip=" + roundtrip, ""};
                            } finally {
                                Files.deleteIfExists(file);
                            }
                        }
                    });

            runCase("android.resource.leading_slash", "android", "Android leading slash resource path",
                    "yes", "API.md says absolute paths are rejected; accepting a leading slash is a bug probe", new Body() {
                        @Override public String[] run() throws Exception {
                            try {
                                byte[] bytes = context.readResource("/probe.txt");
                                if (bytes != null) {
                                    return new String[]{"FAIL", "yes",
                                            "leading slash accepted and returned " + bytes.length + " bytes",
                                            "MobileLoaderContext.readResource strips leading '/' before validation"};
                                }
                                return new String[]{"PASS", "yes", "returned null", ""};
                            } catch (IllegalArgumentException expected) {
                                return new String[]{"PASS", "yes", "rejected IllegalArgumentException", ""};
                            }
                        }
                    });

            runCase("android.rules", "android", "Rules on Android",
                    "yes", "android_gauntlet.json loaded by shared RuleEngine", new Body() {
                        @Override public String[] run() {
                            List<String> loaded = RuleEngine.loadedRules();
                            boolean ok = loaded.contains("sheep.gauntlet.android:rules/android_gauntlet.json");
                            return new String[]{ok ? "PASS" : "FAIL", "yes", "loaded=" + loaded, ""};
                        }
                    });

            runCase("android.scripts.skipped_gracefully", "android", "Scripts skipped on Android",
                    "no", "no Nashorn on Android: scripts skipped/logged without crashing mod", new Body() {
                        @Override public String[] run() {
                            boolean platform = adapter.toLowerCase(java.util.Locale.ROOT).startsWith("aoh3-android");
                            List<String> scripts = ScriptRuntime.loadedScripts();
                            boolean skipped = scripts.isEmpty();
                            if (!platform) {
                                return new String[]{"WARN", "na", "not running on Android adapter", "scripts=" + scripts};
                            }
                            if (skipped) {
                                return new String[]{"PASS", "no",
                                        "script skipped; mod still executing",
                                        "diagnostics=" + ScriptRuntime.diagnosticsSummary()};
                            }
                            return new String[]{"WARN", "partial",
                                    "script engine unexpectedly loaded script on Android: " + scripts,
                                    "mod survived either way"};
                        }
                    });

            runCase("android.events_actions_ui", "android", "Shared events/actions/UI registry on Android",
                    "yes", "event priority/cancel, invalid action failure, UI overlay/screen registry safe", new Body() {
                        @Override public String[] run() {
                            final List<String> order = new ArrayList<String>();
                            Subscription low = SheepApi.events().on(String.class, -1, s -> order.add("low"));
                            Subscription high = SheepApi.events().on(String.class, 5, s -> order.add("high"));
                            try {
                                SheepApi.events().post("android");
                            } finally {
                                high.close();
                                low.close();
                            }
                            WarDeclareEvent war = new WarDeclareEvent(1, 2);
                            Subscription cancelSub = SheepApi.events().on(WarDeclareEvent.class, e -> e.cancel());
                            SheepApi.events().post(war);
                            cancelSub.close();
                            ActionResult badAction = SheepApi.actions().addGold(-1, 1f);
                            Ui ui = SheepApi.ui();
                            String id = "sheep.gauntlet.android.registry.probe";
                            ui.addOverlay(id, UiLayer.HUD, new UiOverlay() {
                                @Override public Actor createActor(UiContext c) { return null; }
                            });
                            boolean added = ui.hasOverlay(id);
                            ui.removeOverlay(id);
                            boolean removed = !ui.hasOverlay(id);
                            ScreenId screenId = ScreenId.of("sheep.gauntlet.android.screen");
                            UiScreen screen = new UiScreen() {
                                @Override public ScreenId id() { return screenId; }
                                @Override public Actor createActor(UiContext c) { return null; }
                            };
                            ui.screens().replace(screenId, screen);
                            boolean replaced = ui.screens().isReplaced(screenId);
                            ui.screens().restore(screenId);
                            boolean restored = !ui.screens().isReplaced(screenId);
                            boolean ok = order.equals(java.util.Arrays.asList("high", "low"))
                                    && war.isCancelled() && badAction != null && !badAction.ok()
                                    && added && removed && replaced && restored;
                            return new String[]{ok ? "PASS" : "FAIL", "yes",
                                    "order=" + order + " warCancelled=" + war.isCancelled()
                                            + " badAction=" + badAction + " overlay=" + added + "/" + removed
                                            + " screen=" + replaced + "/" + restored, ""};
                        }
                    });

            runCase("android.reload_data", "android", "reloadData on Android",
                    "yes", "ctx.reloadData() returns true and overlay virtual file stays readable", new Body() {
                        @Override public String[] run() {
                            boolean reloaded = context.reloadData();
                            String before;
                            String after;
                            try {
                                before = SheepApi.resources().readGameUtf8("game/sheep_gauntlet_android/overlay.txt");
                                after = SheepApi.resources().readGameUtf8("game/sheep_gauntlet_android/overlay.txt");
                            } catch (Throwable t) {
                                return new String[]{"WARN", "partial", "overlay read unavailable: " + t,
                                        "reloadData=" + reloaded};
                            }
                            boolean ok = reloaded && before.equals(after)
                                    && "android-overlay-ok".equals(before.trim());
                            return new String[]{ok ? "PASS" : "WARN", ok ? "yes" : "partial",
                                    "reloaded=" + reloaded + " equal=" + before.equals(after)
                                            + " value=" + before.trim(), ""};
                        }
                    });

            writeReport(null);
            log("[GAUNTLET] SUMMARY phase=android pass=" + count("PASS") + " warn=" + count("WARN")
                    + " fail=" + count("FAIL") + " total=" + cases.size()
                    + " report=" + (reportFile == null ? "(none)" : reportFile.toString()));

            // Hidden non-modal UI probe; actual widget creation is verified on first UI frame.
            try {
                SheepApi.ui().addOverlay(PROBE_ID, UiLayer.DEBUG, new UiOverlay() {
                    @Override
                    public Actor createActor(final UiContext ui) {
                        try {
                            String fontPath = ui.theme().fontPath;
                            Label empty = ui.kit().label("");
                            Label cjk = ui.kit().label("\u5b89\u5353\u96f7\u533a\u6d4b\u8bd5 UI");
                            cjk.setWrap(true);
                            cjk.setSize(320f, 80f);
                            boolean ok = fontPath != null && !fontPath.trim().isEmpty()
                                    && empty != null && cjk != null;
                            runCase("android.ui.widgets", "android", "Android UI widgets",
                                    "yes", "default CJK font configured; empty/Chinese labels construct safely", new Body() {
                                        @Override public String[] run() {
                                            return new String[]{ok ? "PASS" : "WARN", "yes",
                                                    "font=" + fontPath + " labels=ok", ""};
                                        }
                                    });
                            writeReport("ui-deferred");
                        } catch (Throwable t) {
                            runCase("android.ui.widgets", "android", "Android UI widgets",
                                    "yes", "widgets construct safely", new Body() {
                                        @Override public String[] run() {
                                            return new String[]{"FAIL", "yes", "threw " + t, stack(t)};
                                        }
                                    });
                            writeReport("ui-deferred-error");
                        }
                        Table hidden = new Table();
                        hidden.setVisible(false);
                        hidden.setTouchable(Touchable.disabled);
                        hidden.setSize(0f, 0f);
                        return hidden;
                    }
                });
            } catch (Throwable ignored) {
            }
        } catch (Throwable t) {
            try {
                log("[GAUNTLET][FAIL] android.harness name=\"fatal containment\" expected=\"no uncaught error\""
                        + " actual=\"threw " + t.getClass().getSimpleName() + "\" detail=\""
                        + oneLine(stack(t)) + "\"");
            } catch (Throwable ignored) {
            }
        }
    }

    private void runCase(String id, String area, String name, String supported, String expected, Body body) {
        long start = System.nanoTime();
        String status;
        String actual;
        String detail;
        String exception = "";
        String stack = "";
        try {
            String[] result = body.run();
            status = result != null && result.length > 0 ? result[0] : "FAIL";
            supported = result != null && result.length > 1 ? result[1] : supported;
            actual = result != null && result.length > 2 ? result[2] : "";
            detail = result != null && result.length > 3 ? result[3] : "";
        } catch (Throwable t) {
            status = "FAIL";
            actual = "threw " + t.getClass().getSimpleName();
            detail = String.valueOf(t.getMessage());
            exception = t.getClass().getName();
            stack = stack(t);
        }
        long ms = (System.nanoTime() - start) / 1_000_000L;
        CaseResult c = new CaseResult(id, area, status, supported, expected, actual, detail,
                exception, stack);
        cases.add(c);
        log("[GAUNTLET][" + status + "] " + id + " name=\"" + oneLine(name)
                + "\" expected=\"" + oneLine(expected) + "\" actual=\"" + oneLine(actual)
                + "\"" + (detail.isEmpty() ? "" : " detail=\"" + oneLine(detail) + "\"")
                + " supported=" + supported + " durationMs=" + ms);
    }

    private int count(String status) {
        int n = 0;
        for (CaseResult c : cases) {
            if (status.equals(c.status)) {
                n++;
            }
        }
        return n;
    }

    private synchronized void writeReport(String phase) {
        Path file = reportFile;
        if (file == null) {
            return;
        }
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  \"tool\": \"sheep-gauntlet-android\",\n");
            sb.append("  \"mod\": \"sheep.gauntlet.android\",\n");
            sb.append("  \"version\": \"0.1.0\",\n");
            sb.append("  \"generatedAt\": \"").append(Instant.now()).append("\",\n");
            sb.append("  \"phase\": \"").append(escape(phase == null ? "initial" : phase)).append("\",\n");
            sb.append("  \"platform\": \"android\",\n");
            sb.append("  \"adapter\": \"").append(escape(context == null || context.loader() == null
                    ? "" : valueOf(context.loader().adapterId()))).append("\",\n");
            sb.append("  \"summary\": {\"pass\": ").append(count("PASS"))
                    .append(", \"warn\": ").append(count("WARN"))
                    .append(", \"fail\": ").append(count("FAIL"))
                    .append(", \"total\": ").append(cases.size()).append("},\n");
            sb.append("  \"cases\": [\n");
            for (int i = 0; i < cases.size(); i++) {
                CaseResult c = cases.get(i);
                sb.append("    {\"id\": \"").append(escape(c.id))
                        .append("\", \"area\": \"").append(escape(c.area))
                        .append("\", \"status\": \"").append(escape(c.status))
                        .append("\", \"supported\": \"").append(escape(c.supported))
                        .append("\", \"expected\": \"").append(escape(truncate(c.expected, 1200)))
                        .append("\", \"actual\": \"").append(escape(truncate(c.actual, 1200)))
                        .append("\", \"detail\": \"").append(escape(truncate(c.detail, 2000)))
                        .append("\", \"exception\": \"").append(escape(c.exception))
                        .append("\", \"stack\": \"").append(escape(truncate(c.stack, 1600)))
                        .append("\"}");
                if (i + 1 < cases.size()) {
                    sb.append(',');
                }
                sb.append('\n');
            }
            sb.append("  ]\n}\n");
            Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8));
        } catch (Throwable ignored) {
        }
    }

    private void log(String message) {
        try {
            if (context != null && context.logger() != null) {
                context.logger().info(message);
                return;
            }
        } catch (Throwable ignored) {
        }
        System.out.println(message);
    }

    private static String valueOf(String value) {
        return value == null ? "" : value;
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max - 3) + "...";
    }

    private static String oneLine(String value) {
        if (value == null) {
            return "";
        }
        String s = value.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ');
        return truncate(s, 420);
    }

    private static String stack(Throwable t) {
        if (t == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(t.toString());
        StackTraceElement[] frames = t.getStackTrace();
        for (int i = 0; i < Math.min(8, frames.length); i++) {
            sb.append(" | ").append(frames[i]);
        }
        return truncate(sb.toString(), 1600);
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }
}
