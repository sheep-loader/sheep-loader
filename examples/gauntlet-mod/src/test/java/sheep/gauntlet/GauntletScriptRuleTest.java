package sheep.gauntlet;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sheep.api.SheepApi;
import sheep.api.core.ModConfig;
import sheep.api.core.SheepApiRuntime;
import sheep.api.event.FrameEvent;
import sheep.api.event.WarDeclareEvent;
import sheep.api.rules.RuleEngine;
import sheep.api.script.ScriptRuntime;
import sheep.loader.api.GameHooks;
import sheep.loader.api.LoaderContext;
import sheep.loader.api.ModInfo;
import sheep.loader.api.SheepLogger;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class GauntletScriptRuleTest {
    @TempDir
    Path tmp;

    @BeforeEach
    void reset() {
        resetRuntime();
    }

    @AfterEach
    void cleanup() {
        resetRuntime();
    }

    private static void resetRuntime() {
        GameHooks.clear();
        RuleEngine.disposeAll();
        ScriptRuntime.disposeAll();
        SheepApiRuntime.resetForTests();
    }

    private static final class Loaded {
        final TestSupport.CaptureLogger log;
        final TestSupport.CaptureLogger runnerLog;
        final GauntletRunner runner;
        final LoaderContext apiContext;
        final ModInfo mod;

        Loaded(TestSupport.CaptureLogger log, TestSupport.CaptureLogger runnerLog,
               GauntletRunner runner, LoaderContext apiContext, ModInfo mod) {
            this.log = log;
            this.runnerLog = runnerLog;
            this.runner = runner;
            this.apiContext = apiContext;
            this.mod = mod;
        }
    }

    private Loaded load(String modId, String manifestJson, Map<String, String> files, String reportName) throws Exception {
        Path modDir = tmp.resolve("mod-" + modId + "-" + System.nanoTime());
        GauntletSupport.writeText(modDir.resolve("mod.json"), manifestJson);
        for (Map.Entry<String, String> e : files.entrySet()) {
            GauntletSupport.writeText(modDir.resolve(e.getKey()), e.getValue());
        }
        ModInfo mod = new ModInfo(modId, modId, "1.0.0", modDir, false);
        ModInfo api = new ModInfo("sheep.api", "Sheep API", "0.9.5", tmp.resolve("api-source"), false);
        TestSupport.CaptureLogger apiLog = new TestSupport.CaptureLogger(false);
        TestSupport.CaptureLogger runnerLog = new TestSupport.CaptureLogger(true);
        LoaderContext apiCtx = TestSupport.context(api, Arrays.asList(api, mod),
                tmp.resolve("sheep-mod/.sheep/config/sheep.api"), tmp, apiLog);
        SheepApiRuntime.init(apiCtx);
        ModConfig cfg = ModConfig.load(tmp.resolve("settings.json"));
        GauntletSettings settings = GauntletSettings.load(cfg);
        GauntletRunner runner = new GauntletRunner(runnerLog, tmp.resolve(reportName),
                settings, "sheep.gauntlet", "0.1.0", GauntletReport.info("platform", "pc"));
        return new Loaded(apiLog, runnerLog, runner, apiCtx, mod);
    }

    private static GauntletCase c(GauntletRunner runner, String id) {
        for (GauntletCase c : runner.cases()) {
            if (c.id.equals(id)) {
                return c;
            }
        }
        return null;
    }

    private static long count(List<String> lines, String needle) {
        long n = 0;
        for (String line : lines) {
            if (line != null && line.contains(needle)) {
                n++;
            }
        }
        return n;
    }

    @Test
    void scriptEmptyMissingSyntaxAndGoodScriptLoad() throws Exception {
        Map<String, String> files = new LinkedHashMap<String, String>();
        files.put("scripts/empty.js", "");
        files.put("scripts/syntax.js", "function (");
        files.put("scripts/good.js", "Sheep.log('good-script-loaded');");
        files.put("scripts/hook.js", "Sheep.on('frame', function (e) { Sheep.log('hook-frame'); });");
        final Loaded loaded = load("test.script", "{schemaVersion:3,id:'test.script',version:'1.0.0',"
                + "custom:{sheep:{scripts:['scripts/empty.js','scripts/missing.js','scripts/syntax.js','scripts/good.js','scripts/hook.js']}}}",
                files, "script1.json");
        loaded.runner.runCase("script.empty_missing_syntax", "scripts", "Empty/missing/syntax scripts",
                "empty+good load; missing/syntax record errors; good script unaffected", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        List<String> scripts = ScriptRuntime.loadedScripts();
                        boolean ok = scripts.contains("test.script:scripts/empty.js")
                                && scripts.contains("test.script:scripts/good.js")
                                && scripts.contains("test.script:scripts/hook.js")
                                && !scripts.contains("test.script:scripts/missing.js")
                                && !scripts.contains("test.script:scripts/syntax.js")
                                && ScriptRuntime.loadFailureCount() >= 2
                                && count(loaded.log.lines, "good-script-loaded") == 1
                                && count(loaded.log.lines, "not found") >= 1
                                && count(loaded.log.lines, "failed to load") >= 1;
                        return outcome(ok,
                                "good scripts loaded, missing/syntax isolated",
                                "loaded=" + scripts + " failures=" + ScriptRuntime.loadFailureCount()
                                        + " lastError=" + ScriptRuntime.lastLoadError());
                    }
                });
        GauntletCase result = c(loaded.runner, "script.empty_missing_syntax");
        assertNotNull(result);
        assertTrue(result.isPass(), result.actual + " " + result.detail);
    }

    @Test
    void scriptRuntimeListenerExceptionContractProbe() throws Exception {
        Map<String, String> files = new LinkedHashMap<String, String>();
        files.put("scripts/main.js", "Sheep.on('frame', function (e) { throw new Error('boom-listener'); });");
        final Loaded loaded = load("test.scripterr", "{schemaVersion:3,id:'test.scripterr',version:'1.0.0',custom:{sheep:{scripts:['scripts/main.js']}}}",
                files, "script2.json");
        loaded.runner.runCase("script.runtime_exception_isolation", "scripts", "Script runtime exception isolation",
                "throwing listener is caught, error counted, other listeners still run", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        AtomicBoolean other = new AtomicBoolean(false);
                        sheep.api.event.Subscription sub = SheepApi.events().on(FrameEvent.class, e -> other.set(true));
                        try {
                            SheepApi.events().post(new FrameEvent(1));
                        } finally {
                            sub.close();
                        }
                        String diag = ScriptRuntime.diagnosticsSummary();
                        boolean ok = other.get() && diag.contains("runtimeErrors=1")
                                && count(loaded.log.lines, "[script:test.scripterr:scripts/main.js]") >= 1;
                        return outcome(ok,
                                "other listener runs; error counted/logged", diag, "");
                    }
                });
        GauntletCase iso = c(loaded.runner, "script.runtime_exception_isolation");
        assertNotNull(iso);
        assertTrue(iso.isPass(), iso.actual + " " + iso.detail);

        loaded.runner.runCase("script.listener_error_disable_contract", "scripts", "Listener error disables script contract",
                "SCRIPTING.md/API.md say listener exception disables that script; current code may keep it active",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        String diag = ScriptRuntime.diagnosticsSummary();
                        boolean stillActive = ScriptRuntime.loadedScripts().contains("test.scripterr:scripts/main.js")
                                && !diag.contains("active=0");
                        if (stillActive) {
                            return GauntletRunner.Outcome.fail("yes",
                                    "script disabled after listener exception per docs",
                                    "script still active after listener error",
                                    "ScriptFacade catches listener Throwable and increments errorCount but never disposes; "
                                            + "diagnostics=" + diag);
                        }
                        return GauntletRunner.Outcome.pass("yes", "script disabled", "disabled", diag);
                    }
                });
        GauntletCase contract = c(loaded.runner, "script.listener_error_disable_contract");
        assertNotNull(contract);
        assertTrue(contract.isPass(), "listener error contract should pass after fix: " + contract.actual);
    }

    @Test
    void scriptListenerRemovalQuotaAndSchedulerCancel() throws Exception {
        Map<String, String> files = new LinkedHashMap<String, String>();
        files.put("scripts/main.js",
                "var sub = Sheep.on('frame', function (e) { if (Number(e.frame()) === 1) { Sheep.log('once'); sub.close(); } else { Sheep.log('unexpected'); } });\n"
                        + "var h = Sheep.scheduleFrames(2, function () { Sheep.log('cancelled-task-fired'); });\n"
                        + "h.cancel();\n"
                        + "Sheep.scheduleFrames(1, function () { Sheep.log('live-task-fired'); });\n");
        final Loaded loaded = load("test.scriptrm", "{schemaVersion:3,id:'test.scriptrm',version:'1.0.0',custom:{sheep:{scripts:['scripts/main.js']}}}",
                files, "script3.json");
        SheepApi.events().post(new FrameEvent(1));
        SheepApi.events().post(new FrameEvent(2));
        SheepApiRuntime.onFrame();
        SheepApiRuntime.onFrame();
        loaded.runner.runCase("script.listener_removal", "scripts", "Script listener removal",
                "closed Subscription stops callbacks; scheduler cancel drops task; live task fires once",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        boolean ok = count(loaded.log.lines, "once") == 1
                                && count(loaded.log.lines, "unexpected") == 0
                                && count(loaded.log.lines, "cancelled-task-fired") == 0
                                && count(loaded.log.lines, "live-task-fired") == 1;
                        return outcome(ok,
                                "once=1 unexpected=0 cancelled=0 live=1",
                                "lines=" + loaded.log.lines);
                    }
                });
        loaded.runner.runCase("script.scheduler_cancel", "scripts", "Script scheduler cancellation",
                "cancelled scheduled task never executes", "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        boolean ok = count(loaded.log.lines, "cancelled-task-fired") == 0
                                && count(loaded.log.lines, "live-task-fired") == 1;
                        return outcome(ok,
                                "cancelled=0 live=1", "lines=" + loaded.log.lines);
                    }
                });
        loaded.runner.runCase("script.log_quota", "scripts", "Script facade log/listener/schedule quotas",
                "small quotas suppress excess logs with one warning and reject excess listeners/tasks",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Class<?> cls = Class.forName("sheep.api.script.ScriptFacade");
                        Constructor<?> ctor = cls.getDeclaredConstructor(String.class, String.class,
                                SheepLogger.class, int.class, int.class, int.class);
                        ctor.setAccessible(true);
                        Object facade = ctor.newInstance("test.quota", "q.js", loaded.runnerLog, 1, 1, 2);
                        Method logMethod = cls.getMethod("log", String.class);
                        logMethod.invoke(facade, "one");
                        logMethod.invoke(facade, "two");
                        logMethod.invoke(facade, "three");
                        Method onMethod = cls.getMethod("on", String.class, Consumer.class);
                        Object sub = onMethod.invoke(facade, "frame", (Consumer<Object>) e -> { });
                        boolean listenerQuota = false;
                        try {
                            onMethod.invoke(facade, "frame", (Consumer<Object>) e -> { });
                        } catch (InvocationTargetException e) {
                            listenerQuota = e.getCause() instanceof IllegalStateException;
                        }
                        assertEquals(1, cls.getMethod("listenerCount").invoke(facade));
                        ((sheep.api.event.Subscription) sub).close();
                        assertEquals(0, cls.getMethod("listenerCount").invoke(facade));

                        Method schedMethod = cls.getMethod("scheduleFrames", int.class, Runnable.class);
                        Object handle = schedMethod.invoke(facade, 2, (Runnable) () -> { });
                        boolean scheduleQuota = false;
                        try {
                            schedMethod.invoke(facade, 2, (Runnable) () -> { });
                        } catch (InvocationTargetException e) {
                            scheduleQuota = e.getCause() instanceof IllegalStateException;
                        }
                        assertEquals(1, cls.getMethod("scheduleCount").invoke(facade));
                        ((sheep.api.core.Scheduler.Cancellable) handle).cancel();

                        boolean logsOk = count(loaded.runnerLog.lines, "[script:test.quota:q.js] one") == 1
                                && count(loaded.runnerLog.lines, "[script:test.quota:q.js] two") == 1
                                && count(loaded.runnerLog.lines, "[script:test.quota:q.js] three") == 0
                                && count(loaded.runnerLog.lines, "log quota exceeded") == 1;
                        Method dispose = cls.getDeclaredMethod("dispose");
                        dispose.setAccessible(true);
                        dispose.invoke(facade);
                        boolean ok = logsOk && listenerQuota && scheduleQuota;
                        return outcome(ok,
                                "log quota + listener quota + schedule quota enforced",
                                "logsOk=" + logsOk + " listenerQuota=" + listenerQuota
                                        + " scheduleQuota=" + scheduleQuota);
                    }
                });
        for (String id : new String[]{"script.listener_removal", "script.scheduler_cancel", "script.log_quota"}) {
            GauntletCase result = c(loaded.runner, id);
            assertNotNull(result, id);
            assertTrue(result.isPass(), id + " -> " + result.actual + " " + result.detail);
        }
    }

    @Test
    void scriptSandboxAndHotReloadIdempotent() throws Exception {
        Map<String, String> sandboxFiles = new LinkedHashMap<String, String>();
        sandboxFiles.put("scripts/main.js",
                "try { Java.type('java.io.File'); Sheep.log('BYPASS'); } catch (e) { Sheep.log('blocked'); }\n"
                        + "Sheep.log('math:' + Java.type('java.lang.Math').max(2, 5));\n");
        final Loaded sandbox = load("test.sandbox", "{schemaVersion:3,id:'test.sandbox',version:'1.0.0',custom:{sheep:{scriptSandbox:true,"
                + "scripts:['scripts/main.js']}}}", sandboxFiles, "script4.json");
        sandbox.runner.runCase("script.sandbox_boundary", "scripts", "Script sandbox class filter",
                "Java.type blocks java.io.File; allow-listed Math and Sheep facade remain usable",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        boolean ok = count(sandbox.log.lines, "blocked") == 1
                                && count(sandbox.log.lines, "math:5") == 1
                                && count(sandbox.log.lines, "BYPASS") == 0;
                        return outcome(ok,
                                "blocked/math:5/no BYPASS", "lines=" + sandbox.log.lines);
                    }
                });
        GauntletCase sandboxCase = c(sandbox.runner, "script.sandbox_boundary");
        assertNotNull(sandboxCase);
        assertTrue(sandboxCase.isPass(), sandboxCase.actual + " " + sandboxCase.detail);

        resetRuntime();
        Map<String, String> reloadFiles = new LinkedHashMap<String, String>();
        reloadFiles.put("scripts/main.js",
                "Sheep.log('reload-loaded');\n"
                        + "Sheep.on('frame', function (e) { Sheep.log('frame-' + e.frame()); });\n");
        final Loaded reload = load("test.reload", "{schemaVersion:3,id:'test.reload',version:'1.0.0',custom:{sheep:{scripts:['scripts/main.js']}}}",
                reloadFiles, "script5.json");
        SheepApi.events().post(new FrameEvent(1));
        boolean reloaded = SheepApi.reloadScripts();
        SheepApi.events().post(new FrameEvent(2));
        reload.runner.runCase("script.hot_reload_idempotent", "scripts", "Script hot reload idempotency",
                "reloadScripts releases old listeners; each event fires once; loaded list stays singular",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        boolean ok = reloaded
                                && count(reload.log.lines, "frame-1") == 1
                                && count(reload.log.lines, "frame-2") == 1
                                && count(reload.log.lines, "reload-loaded") == 2
                                && ScriptRuntime.loadedScripts().size() == 1;
                        return outcome(ok,
                                "frame-1=1 frame-2=1 loaded=2 scriptCount=1",
                                "reloaded=" + reloaded + " frame1=" + count(reload.log.lines, "frame-1")
                                        + " frame2=" + count(reload.log.lines, "frame-2")
                                        + " loadedLogs=" + count(reload.log.lines, "reload-loaded")
                                        + " scripts=" + ScriptRuntime.loadedScripts());
                    }
                });
        GauntletCase reloadCase = c(reload.runner, "script.hot_reload_idempotent");
        assertNotNull(reloadCase);
        assertTrue(reloadCase.isPass(), reloadCase.actual + " " + reloadCase.detail);
    }

    @Test
    void ruleMultiActionPlaceholdersCancelAndHotReload() throws Exception {
        Map<String, String> files = new LinkedHashMap<String, String>();
        files.put("rules/main.json", "{\n"
                + "  rules: [\n"
                + "    {id:'cancel-war', on:'warDeclare', when:{attackerCivId:3}, cancel:true, do:[\n"
                + "      {action:'log', message:'cancel {event.attackerCivId}->{event.defenderCivId}'},\n"
                + "      {action:'log', message:'$event.defenderCivId'},\n"
                + "      {action:'log', message:'$player'},\n"
                + "      {action:'log', message:'missing={event.doesNotExist}'}\n"
                + "    ]},\n"
                + "    {id:'other', on:'warDeclare', when:{attackerCivId:9}, do:[{action:'log', message:'other-fired'}]},\n"
                + "    {id:'frame-rule', on:'frame', do:[{action:'log', message:'fired {event.frame}'}]}\n"
                + "  ]\n"
                + "}\n");
        final Loaded loaded = load("test.rules", "{schemaVersion:3,id:'test.rules',version:'1.0.0',custom:{sheep:{rules:['rules/main.json']}}}",
                files, "rules1.json");
        WarDeclareEvent war = new WarDeclareEvent(3, 4);
        SheepApi.events().post(war);
        WarDeclareEvent otherWar = new WarDeclareEvent(9, 10);
        SheepApi.events().post(otherWar);
        loaded.runner.runCase("rules.multi_action_placeholder_cancel", "rules", "Rules multi-action/placeholders/cancel",
                "cancel stops event; multiple log actions run; {event.x}, $event.x, $player and missing placeholder expand safely",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        boolean ok = war.isCancelled() && !otherWar.isCancelled()
                                && count(loaded.log.lines, "cancel 3->4") == 1
                                && count(loaded.log.lines, "missing=") == 1
                                && count(loaded.log.lines, "other-fired") == 1;
                        return outcome(ok,
                                "war cancelled, other logs, placeholders expanded",
                                "warCancelled=" + war.isCancelled() + " otherCancelled=" + otherWar.isCancelled()
                                        + " logs=" + loaded.log.lines);
                    }
                });
        GauntletCase multi = c(loaded.runner, "rules.multi_action_placeholder_cancel");
        assertNotNull(multi);
        assertTrue(multi.isPass(), multi.actual + " " + multi.detail);

        SheepApi.events().post(new FrameEvent(1));
        SheepApi.reloadRules();
        SheepApi.events().post(new FrameEvent(2));
        loaded.runner.runCase("rules.hot_reload_idempotent", "rules", "Rule hot reload idempotency",
                "reloadRules disposes old listeners and fires each frame exactly once", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        boolean ok = count(loaded.log.lines, "fired 1") == 1
                                && count(loaded.log.lines, "fired 2") == 1
                                && RuleEngine.loadedRules().size() == 1;
                        return outcome(ok,
                                "fired 1=1, fired 2=1, loadedRules=1",
                                "fired1=" + count(loaded.log.lines, "fired 1")
                                        + " fired2=" + count(loaded.log.lines, "fired 2")
                                        + " loaded=" + RuleEngine.loadedRules());
                    }
                });
        GauntletCase reloadCase = c(loaded.runner, "rules.hot_reload_idempotent");
        assertNotNull(reloadCase);
        assertTrue(reloadCase.isPass(), reloadCase.actual + " " + reloadCase.detail);
    }

    @Test
    void ruleNegativeFixturesAndPriorityNa() throws Exception {
        Map<String, String> files = new LinkedHashMap<String, String>();
        files.put("rules/bad-missing-on.json", "{rules:[{id:'no-on', do:[]}]}");
        files.put("rules/bad-unknown-event.json", "{rules:[{id:'unknown', on:'notAnEvent', do:[]}]}");
        files.put("rules/bad-syntax.json", "{rules:[");
        files.put("rules/empty.json", "");
        files.put("rules/good.json", "{rules:[{id:'good', on:'loaderReady', priority:100,"
                + " do:[{action:'bogus'},{action:'log', message:'good-rule-fired'}]}]}");
        files.put("rules/type.json", "{rules:[{id:'type', on:'gameReady', when:'not-an-object',"
                + " do:{not:'an-array'}, priority:5}]}");
        final Loaded loaded = load("test.rulesbad",
                "{schemaVersion:3,id:'test.rulesbad',version:'1.0.0',"
                        + "custom:{sheep:{rules:['rules/bad-missing-on.json','rules/bad-unknown-event.json',"
                        + "'rules/bad-syntax.json','rules/empty.json','rules/missing.json',"
                        + "'rules/good.json','rules/type.json']}}}",
                files, "rules2.json");
        loaded.runner.runCase("rules.missing_fields_type", "rules", "Rules missing field/unknown event errors",
                "missing on, unknown event, malformed/empty/missing rule files log errors while good file still loads",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        boolean ok = RuleEngine.loadedRules().contains("test.rulesbad:rules/good.json")
                                && !RuleEngine.loadedRules().contains("test.rulesbad:rules/bad-syntax.json")
                                && !RuleEngine.loadedRules().contains("test.rulesbad:rules/empty.json")
                                && !RuleEngine.loadedRules().contains("test.rulesbad:rules/missing.json")
                                && count(loaded.log.lines, "missing 'on' event name") == 1
                                && count(loaded.log.lines, "unknown event") == 1
                                && count(loaded.log.lines, "invalid rule file") >= 2
                                && count(loaded.log.lines, "not found in mod") >= 1
                                && count(loaded.log.lines, "good-rule-fired") == 1;
                        return outcome(ok,
                                "bad files isolated, good rule loaded",
                                "loaded=" + RuleEngine.loadedRules()
                                        + " errors/logs=" + loaded.log.lines);
                    }
                });
        GauntletCase missing = c(loaded.runner, "rules.missing_fields_type");
        assertNotNull(missing);
        assertTrue(missing.isPass(), missing.actual + " " + missing.detail);

        loaded.runner.runCase("rules.unknown_action", "rules", "Rules unknown action skip",
                "unknown rule action logs warning and later actions in the same rule still run",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        boolean ok = count(loaded.log.lines, "unknown rule action: bogus") == 1
                                && count(loaded.log.lines, "good-rule-fired") == 1;
                        return outcome(ok,
                                "warning logged and later log action ran",
                                "logs=" + loaded.log.lines);
                    }
                });
        GauntletCase unknown = c(loaded.runner, "rules.unknown_action");
        assertNotNull(unknown);
        assertTrue(unknown.isPass(), unknown.actual + " " + unknown.detail);

        loaded.runner.runCase("rules.priority", "rules", "Rules priority field (N/A)",
                "RULES.md defines no priority field; extra priority is ignored/undocumented",
                "na", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        SheepApi.events().post(sheep.api.event.GameReadyEvent.INSTANCE);
                        boolean loadedOk = RuleEngine.loadedRules().contains("test.rulesbad:rules/type.json");
                        return GauntletRunner.Outcome.warn("na",
                                "no documented rule priority field; extra field ignored",
                                "priority extra field accepted/ignored; type.json loaded=" + loadedOk,
                                "RuleEngine uses declaration order only; when/do wrong types are silently treated as empty");
                    }
                });
        GauntletCase priority = c(loaded.runner, "rules.priority");
        assertNotNull(priority);
        assertTrue(priority.isWarn());
    }
    private static GauntletRunner.Outcome outcome(boolean ok, String expected, String actual) {
        if (ok) {
            return GauntletRunner.Outcome.pass("yes", expected, actual, "");
        }
        return GauntletRunner.Outcome.fail("yes", expected, actual, "");
    }

    private static GauntletRunner.Outcome outcome(boolean ok, String expected, String actual, String detail) {
        if (ok) {
            return GauntletRunner.Outcome.pass("yes", expected, actual, detail);
        }
        return GauntletRunner.Outcome.fail("yes", expected, actual, detail);
    }

}
