package sheep.gauntlet;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sheep.api.SheepApi;
import sheep.api.core.SheepApiRuntime;
import sheep.api.rules.RuleEngine;
import sheep.api.script.ScriptRuntime;
import sheep.api.ui.impl.UiRuntime;
import sheep.loader.api.GameHooks;
import sheep.loader.api.LoaderContext;
import sheep.loader.api.ModInfo;
import sheep.loader.json.Json;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GauntletRuntimeHeadlessTest {
    @TempDir
    Path tmp;

    private Path source;

    @BeforeEach
    void reset() {
        GameHooks.clear();
        RuleEngine.disposeAll();
        ScriptRuntime.disposeAll();
        SheepApiRuntime.resetForTests();
        // Clean the static UI registry from prior tests in this JVM.
        try {
            SheepApi.ui().removeOverlay("sheep.gauntlet.ui.probe");
            SheepApi.ui().removeOverlay("sheep.gauntlet.ui.churn");
            SheepApi.ui().removeOverlay("sheep.ui.modmanager");
        } catch (Throwable ignored) {
        }
        source = Paths.get("src/main/resources").toAbsolutePath().normalize();
    }

    @AfterEach
    void cleanup() {
        try {
            SheepApi.ui().removeOverlay("sheep.gauntlet.ui.probe");
            SheepApi.ui().removeOverlay("sheep.gauntlet.ui.churn");
        } catch (Throwable ignored) {
        }
        SheepApiRuntime.resetForTests();
        RuleEngine.disposeAll();
        ScriptRuntime.disposeAll();
        GameHooks.clear();
    }

    @Test
    void onLoadRunsAllSafeRuntimeProbesAndWritesReport() throws Exception {
        assertTrue(Files.isDirectory(source.resolve("game/sheep_gauntlet")),
                "run tests from module directory; source=" + source);
        TestSupport.CaptureLogger apiLog = new TestSupport.CaptureLogger(false);
        TestSupport.CaptureLogger modLog = new TestSupport.CaptureLogger(true);
        ModInfo apiMod = new ModInfo("sheep.api", "Sheep API", "0.9.3", tmp.resolve("sheep-api-source"), false);
        ModInfo gauntlet = TestSupport.gauntletMod(source);
        LoaderContext apiCtx = TestSupport.context(apiMod, Arrays.asList(apiMod, gauntlet),
                tmp.resolve("sheep-mod/.sheep/config/sheep.api"), tmp, apiLog);
        SheepApiRuntime.init(apiCtx);
        Path modConfig = tmp.resolve("sheep-mod/.sheep/config/sheep.gauntlet");
        LoaderContext modCtx = TestSupport.context(gauntlet, Arrays.asList(apiMod, gauntlet),
                modConfig, tmp, modLog);
        new GauntletMod().onLoad(modCtx);

        Path report = modConfig.resolve("report.json");
        assertTrue(Files.isRegularFile(report), "report.json missing at " + report);
        String json = new String(Files.readAllBytes(report), StandardCharsets.UTF_8);
        Map<String, Object> root = Json.parseObject(json);
        assertEquals("sheep-gauntlet", root.get("tool"));
        Map<String, Object> summary = Json.asObject(root.get("summary"));
        assertNotNull(summary);
        assertTrue(((Number) summary.get("total")).intValue() > 20, summary.toString());

        Map<String, GauntletCase> cases = byId(modLog, report);
        String[] mustPass = {
                "resource.read.normal_types", "resource.read.traversal", "resource.read.missing",
                "resource.has.mirror", "config.isolation", "config.save_failure",
                "config.reload_roundtrip", "event.priority_order", "event.sync_thread",
                "event.main_thread_dispatch", "event.exception_isolation", "event.listener_removal",
                "event.cancellable_bridge", "hooks.args_copy", "action.invalid_ids",
                "action.off_main_thread", "world.pre_init_queries", "content.bounds",
                "rules.manifest_loaded", "rules.matches_synthetic", "script.loaded_or_skipped",
                "ui.overlay.registry_duplicate_reopen", "ui.overlay.invalid_args",
                "ui.overlay.modmanager_coexist", "ui.screen.replace_restore", "stress.gate"
        };
        for (String id : mustPass) {
            GauntletCase c = cases.get(id);
            assertNotNull(c, "missing case " + id);
            assertTrue(c.isPass(), id + " -> " + c.status + " actual=" + c.actual + " detail=" + c.detail);
        }
        // These are explicitly documented bug probes; they must be recorded (expected FAIL in 0.9.3).
        assertNotNull(cases.get("resource.read.leading_slash"));
        assertNotNull(cases.get("config.filename_traversal"));
        assertNotNull(cases.get("config.corrupt_json"));
        assertTrue(cases.get("resource.read.leading_slash").isFail(),
                "expected leading slash bug probe FAIL, got " + cases.get("resource.read.leading_slash").status);
        assertTrue(cases.get("config.filename_traversal").isFail(),
                "expected config filename traversal bug probe FAIL, got "
                        + cases.get("config.filename_traversal").status);
        assertTrue(cases.get("config.corrupt_json").isWarn());
        assertFalse(cases.containsKey("harness.fatal"));
        assertFalse(cases.containsKey("runtime.harness"));
        // Default script and rule smoke resources were loaded from mod.json manifest.
        assertTrue(RuleEngine.loadedRules().contains("sheep.gauntlet:rules/gauntlet.json"));
        assertTrue(ScriptRuntime.loadedScripts().contains("sheep.gauntlet:scripts/gauntlet.js")
                        || ScriptRuntime.loadFailureCount() > 0,
                ScriptRuntime.diagnosticsSummary());
        assertTrue(modLog.lines.stream().anyMatch(l -> l.startsWith("[GAUNTLET] SUMMARY")));
        // Probe overlay is registered for deferred UI probes, hidden/non-modal.
        assertTrue(SheepApi.ui().hasOverlay(GauntletUiProbe.PROBE_OVERLAY_ID));
        assertFalse(SheepApi.ui().hasOverlay("sheep.ui.modmanager"));
    }

    @Test
    void desktopInitOrderingBugLeavesLaterModsRulesAndScriptsUnloadedUntilReload() throws Exception {
        TestSupport.CaptureLogger apiLog = new TestSupport.CaptureLogger(false);
        TestSupport.CaptureLogger modLog = new TestSupport.CaptureLogger(true);
        ModInfo apiMod = new ModInfo("sheep.api", "Sheep API", "0.9.3", tmp.resolve("api-src"), false);
        ModInfo gauntlet = TestSupport.gauntletMod(source);
        // Real SheepRuntime.initMods() adds each mod to activeMods immediately before invoking its
        // initializer. When sheep.api initializes first, loadedMods() only contains sheep.api, so
        // RuleEngine/ScriptRuntime see no other mods. Simulate that exact progression here.
        java.util.List<ModInfo> liveLoaded = new java.util.ArrayList<ModInfo>();
        liveLoaded.add(apiMod);
        LoaderContext apiCtx = TestSupport.context(apiMod, liveLoaded, tmp.resolve("real-order/sheep.api"), tmp, apiLog);
        SheepApiRuntime.init(apiCtx);
        assertTrue(RuleEngine.loadedRules().isEmpty(), "no rules loaded when only sheep.api is active");
        assertTrue(ScriptRuntime.loadedScripts().isEmpty(), "no scripts loaded when only sheep.api is active");

        // Loader loop reaches the gauntlet mod after sheep.api onLoad already finished.
        liveLoaded.add(gauntlet);
        Path modConfig = tmp.resolve("sheep-mod/.sheep/config/sheep.gauntlet");
        LoaderContext modCtx = TestSupport.context(gauntlet, liveLoaded, modConfig, tmp, modLog);
        new GauntletMod().onLoad(modCtx);
        Path report = modConfig.resolve("report.json");
        assertTrue(Files.isRegularFile(report));
        Map<String, GauntletCase> cases = byId(modLog, report);
        assertNotNull(cases.get("rules.manifest_loaded"));
        assertTrue(cases.get("rules.manifest_loaded").isFail(),
                "rules.manifest_loaded should expose the desktop ordering bug: "
                        + cases.get("rules.manifest_loaded").actual);
        assertTrue(cases.get("script.loaded_or_skipped").isWarn(),
                "script.loaded_or_skipped should WARN when script was not loaded at startup: "
                        + cases.get("script.loaded_or_skipped").actual);
        assertTrue(modLog.lines.stream().anyMatch(l -> l.contains("[GAUNTLET][FAIL] rules.manifest_loaded")));

        // Reload after all mods are active proves the manifest/resources are valid and the bug is ordering.
        SheepApi.reloadRules();
        SheepApi.reloadScripts();
        assertTrue(RuleEngine.loadedRules().contains("sheep.gauntlet:rules/gauntlet.json"),
                RuleEngine.loadedRules().toString());
        assertTrue(ScriptRuntime.loadedScripts().contains("sheep.gauntlet:scripts/gauntlet.js"),
                ScriptRuntime.diagnosticsSummary());
        try {
            SheepApi.ui().removeOverlay("sheep.gauntlet.ui.probe");
        } catch (Throwable ignored) {
        }
    }

    private static Map<String, GauntletCase> byId(TestSupport.CaptureLogger log, Path report) throws Exception {
        Map<String, Object> root = Json.parseObject(new String(Files.readAllBytes(report), StandardCharsets.UTF_8));
        Map<String, GauntletCase> map = new LinkedHashMap<String, GauntletCase>();
        for (Object item : Json.asArray(root.get("cases"))) {
            Map<String, Object> c = Json.asObject(item);
            String id = Json.asString(c.get("id"), "");
            map.put(id, new GauntletCase(id, Json.asString(c.get("area"), ""),
                    Json.asString(c.get("name"), ""), Json.asString(c.get("status"), ""),
                    Json.asString(c.get("supported"), ""), Json.asString(c.get("expected"), ""),
                    Json.asString(c.get("actual"), ""), Json.asString(c.get("detail"), ""),
                    Json.asString(c.get("exception"), ""), Json.asString(c.get("stack"), ""),
                    false, 0L));
        }
        return map;
    }
}
