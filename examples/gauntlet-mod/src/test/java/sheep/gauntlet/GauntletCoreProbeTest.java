package sheep.gauntlet;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sheep.api.core.ModConfig;
import sheep.loader.json.Json;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GauntletCoreProbeTest {
    @TempDir
    Path tmp;

    private static GauntletSettings settings(Path tmp, String json) throws Exception {
        Path cfgFile = tmp.resolve("settings.json");
        GauntletSupport.writeText(cfgFile, json);
        ModConfig cfg = ModConfig.load(cfgFile);
        return GauntletSettings.load(cfg);
    }

    private static Map<String, GauntletCase> byId(GauntletRunner runner) {
        Map<String, GauntletCase> map = new LinkedHashMap<String, GauntletCase>();
        for (GauntletCase c : runner.cases()) {
            map.put(c.id, c);
        }
        return map;
    }

    @Test
    void coreProbeRunsSafelyWritesReportAndExercisesBoundaries() throws Exception {
        TestSupport.CaptureLogger logger = new TestSupport.CaptureLogger(true);
        GauntletSettings settings = settings(tmp, "{stress:false,seed:20261230}");
        Path report = tmp.resolve("report.json");
        GauntletRunner runner = new GauntletRunner(logger, report, settings, "sheep.gauntlet", "0.1.0",
                GauntletReport.info("platform", "pc", "adapterId", "test-adapter"));
        GauntletCoreProbe.run(runner, tmp.resolve("sandbox"), settings);
        runner.finish();
        assertTrue(Files.isRegularFile(report), "report.json should exist");
        Map<String, GauntletCase> map = byId(runner);
        String[] mustPass = {
                "manifest.semver.caret", "manifest.semver.tilde", "manifest.semver.prerelease",
                "manifest.semver.and_bounds", "manifest.resolve.order", "manifest.resolve.duplicate_id",
                "manifest.resolve.missing_cycle_conflict", "manifest.manifest.unknown_missing_fields",
                "manifest.package.dir_jar_rules", "manifest.resource_names_empty",
                "overlay.full_file.winner", "overlay.patch.ops_set_merge_remove_append",
                "overlay.patch.missing_path_atomic", "overlay.patch.type_mismatch",
                "overlay.patch.null_root", "overlay.patch.array_bounds",
                "overlay.patch.encodings_utf8_bom_crlf", "overlay.same_target.multi_override",
                "overlay.reload.consistency", "overlay.lang.merge_missing_duplicate_escape",
                "overlay.lang.crlf_bom", "overlay.path.safety", "negative.json.malformed",
                "negative.unicode_control", "negative.long_path", "negative.repeated_load",
                "negative.random_seeded"
        };
        for (String id : mustPass) {
            GauntletCase c = map.get(id);
            assertNotNull(c, "missing case " + id);
            assertTrue(c.isPass(), id + " -> " + c.status + " actual=" + c.actual + " detail=" + c.detail);
        }
        // Documented bug / limitation probes must still be recorded (FAIL/WARN are both acceptable records here).
        assertNotNull(map.get("manifest.semver.invalid_range"));
        assertTrue(map.get("manifest.semver.invalid_range").isFail()
                        || map.get("manifest.semver.invalid_range").isPass(),
                "invalid range probe status=" + map.get("manifest.semver.invalid_range").status);
        assertTrue(map.get("overlay.patch.gbk").isWarn());
        assertTrue(map.get("overlay.patch.duplicate_keys").isWarn());
        assertTrue(map.get("overlay.patch.unknown_op").isWarn());
        assertTrue(map.get("manifest.manifest.duplicate_json_keys").isWarn());
        // Report is strict parseable JSON.
        String json = new String(Files.readAllBytes(report), java.nio.charset.StandardCharsets.UTF_8);
        Map<String, Object> root = Json.parseObject(json);
        assertEquals("sheep-gauntlet", root.get("tool"));
        assertNotNull(root.get("summary"));
        assertNotNull(root.get("cases"));
        assertEquals(0, runner.disabledCount());
        assertTrue(runner.skippedStress().contains("stress.overlay_reload"));
        assertTrue(logger.lines.stream().anyMatch(l -> l.startsWith("[GAUNTLET] SUMMARY")));
    }

    @Test
    void stressModeIsBoundedAndRunsOnlyWhenOptedIn() throws Exception {
        TestSupport.CaptureLogger logger = new TestSupport.CaptureLogger(true);
        GauntletSettings safe = settings(tmp, "{stress:false}");
        GauntletRunner safeRunner = new GauntletRunner(logger, tmp.resolve("safe.json"), safe,
                "sheep.gauntlet", "0.1.0", GauntletReport.info("platform", "pc"));
        GauntletCoreProbe.run(safeRunner, tmp.resolve("safe-sandbox"), safe);
        assertTrue(safeRunner.skippedStress().contains("stress.overlay_reload"));
        assertFalse(byId(safeRunner).containsKey("stress.overlay_reload"));

        GauntletSettings stress = settings(tmp, "{stress:true,stressLoops:12,stressConcurrency:2,stressTimeoutMs:200,seed:7}");
        GauntletRunner stressRunner = new GauntletRunner(logger, tmp.resolve("stress.json"), stress,
                "sheep.gauntlet", "0.1.0", GauntletReport.info("platform", "pc"));
        GauntletCoreProbe.run(stressRunner, tmp.resolve("stress-sandbox"), stress);
        Map<String, GauntletCase> map = byId(stressRunner);
        assertTrue(map.containsKey("stress.overlay_reload"));
        assertTrue(map.get("stress.overlay_reload").isPass(), map.get("stress.overlay_reload").detail);
        assertTrue(map.containsKey("stress.fuzz_json_seeded"));
        assertTrue(map.get("stress.fuzz_json_seeded").isPass(), map.get("stress.fuzz_json_seeded").detail);
        assertTrue(map.containsKey("stress.random_seeded"));
        assertTrue(map.get("stress.random_seeded").isPass());
        assertTrue(stressRunner.skippedStress().isEmpty());
    }

    @Test
    void disableAndOnlyFiltersWork() throws Exception {
        TestSupport.CaptureLogger logger = new TestSupport.CaptureLogger(false);
        GauntletSettings settings = settings(tmp,
                "{stress:false,disabled:['manifest.semver.*'],only:['negative.*','manifest.semver.caret']}");
        GauntletRunner runner = new GauntletRunner(logger, tmp.resolve("report.json"), settings,
                "sheep.gauntlet", "0.1.0", GauntletReport.info("platform", "pc"));
        GauntletCoreProbe.run(runner, tmp.resolve("sandbox"), settings);
        Map<String, GauntletCase> map = byId(runner);
        assertTrue(map.get("manifest.semver.caret").isWarn(), "disabled case should be WARN");
        assertTrue(map.containsKey("negative.json.malformed"));
        assertFalse(map.containsKey("overlay.full_file.winner"), "only filter should drop unselected cases");
    }
}
