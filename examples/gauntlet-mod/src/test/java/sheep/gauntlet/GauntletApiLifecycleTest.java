package sheep.gauntlet;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sheep.api.SheepApi;
import sheep.api.action.ActionResult;
import sheep.api.core.ModConfig;
import sheep.api.core.SheepApiRuntime;
import sheep.api.event.Dispatch;
import sheep.api.event.Subscription;
import sheep.api.rules.RuleEngine;
import sheep.api.script.ScriptRuntime;
import sheep.loader.api.GameHooks;
import sheep.loader.api.LoaderContext;
import sheep.loader.api.LoaderInfo;
import sheep.loader.api.ModInfo;
import sheep.loader.api.SheepLogger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class GauntletApiLifecycleTest {
    @TempDir
    Path tmp;

    private static final class BoomEvent {
    }

    private static final class QueueContext implements LoaderContext {
        final ModInfo mod;
        final SheepLogger logger;
        final Path configDir;
        final LoaderInfo info;
        final Thread mainThread;
        final List<Runnable> queue = Collections.synchronizedList(new ArrayList<Runnable>());

        QueueContext(ModInfo mod, SheepLogger logger, Path root) {
            this.mod = mod;
            this.logger = logger;
            this.configDir = root.resolve(".sheep/config/sheep.api");
            final Path gameRoot = root.resolve("game");
            final Path sheepHome = root.resolve("sheep-mod");
            try {
                Files.createDirectories(configDir);
                Files.createDirectories(gameRoot);
                Files.createDirectories(sheepHome);
            } catch (Exception ignored) {
            }
            this.info = new LoaderInfo() {
                @Override public String loaderVersion() { return "0.9.5-test"; }
                @Override public String adapterId() { return "aoh3-win32-test"; }
                @Override public String gameVersion() { return "aoh3-win32-test"; }
                @Override public Path gameRoot() { return gameRoot; }
                @Override public Path sheepHome() { return sheepHome; }
            };
            this.mainThread = Thread.currentThread();
        }

        @Override public ModInfo mod() { return mod; }
        @Override public SheepLogger logger() { return logger; }
        @Override public Path configDir() { return configDir; }
        @Override public boolean isMainThread() { return Thread.currentThread() == mainThread; }
        @Override public LoaderInfo loader() { return info; }
        @Override public void runOnMainThread(Runnable task) {
            if (Thread.currentThread() == mainThread) {
                task.run();
            } else {
                queue.add(task);
            }
        }
        @Override public boolean isModLoaded(String id) { return false; }
        @Override public ModInfo modInfo(String id) { return null; }
        @Override public List<ModInfo> loadedMods() { return Collections.emptyList(); }

        void drain() {
            while (!queue.isEmpty()) {
                Runnable r = queue.remove(0);
                r.run();
            }
        }
    }

    @BeforeEach
    void reset() {
        GameHooks.clear();
        RuleEngine.disposeAll();
        ScriptRuntime.disposeAll();
        SheepApiRuntime.resetForTests();
    }

    @AfterEach
    void cleanup() {
        SheepApiRuntime.resetForTests();
        RuleEngine.disposeAll();
        ScriptRuntime.disposeAll();
        GameHooks.clear();
    }

    @Test
    void repeatedInitMainThreadDispatchExceptionRemovalAndShutdown() throws Exception {
        TestSupport.CaptureLogger apiLog = new TestSupport.CaptureLogger(false);
        TestSupport.CaptureLogger runnerLog = new TestSupport.CaptureLogger(true);
        ModInfo apiMod = new ModInfo("sheep.api", "Sheep API", "0.9.5", tmp.resolve("api-src"), false);
        QueueContext ctx1 = new QueueContext(apiMod, apiLog, tmp.resolve("one"));
        QueueContext ctx2 = new QueueContext(apiMod, apiLog, tmp.resolve("two"));
        ModConfig cfg = ModConfig.load(tmp.resolve("gauntlet-test-settings.json"));
        GauntletSettings settings = GauntletSettings.load(cfg);
        GauntletRunner runner = new GauntletRunner(runnerLog, tmp.resolve("lifecycle-report.json"), settings,
                "sheep.gauntlet", "0.1.0", GauntletReport.info("platform", "pc"));

        SheepApiRuntime.init(ctx1);
        final Object firstBus = SheepApi.events();
        SheepApiRuntime.init(ctx2);
        final Object secondBus = SheepApi.events();
        runner.runCase("runtime.repeated_init", "runtime", "Repeated runtime initialization",
                "second SheepApiRuntime.init is a no-op (same event bus/context)", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        boolean same = firstBus == secondBus && "sheep.api".equals(SheepApi.modId());
                        return GauntletRunner.Outcome.pass(same ? "yes" : "no",
                                "same bus after repeated init", "same=" + same, "");
                    }
                });
        assertTrue(caseById(runner, "runtime.repeated_init").isPass());

        final AtomicReference<Thread> invoked = new AtomicReference<Thread>();
        final AtomicInteger calls = new AtomicInteger();
        Subscription sub = SheepApi.events().on(String.class, Dispatch.MAIN_THREAD, s -> {
            invoked.set(Thread.currentThread());
            calls.incrementAndGet();
        });
        Thread worker = new Thread(new Runnable() {
            @Override public void run() {
                SheepApi.events().post("from-worker");
            }
        }, "gauntlet-dispatch-worker");
        worker.start();
        worker.join(1000L);
        final boolean queuedNotCalled = invoked.get() == null && ctx1.queue.size() == 1;
        ctx1.drain();
        final Thread mainThread = Thread.currentThread();
        final boolean calledOnMain = invoked.get() == mainThread && calls.get() == 1;
        sub.close();
        runner.runCase("event.main_thread_dispatch", "event", "Dispatch.MAIN_THREAD queue drain",
                "off-thread post queues listener to main queue and runs on main thread after drain",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        boolean ok = queuedNotCalled && calledOnMain;
                        return GauntletRunner.Outcome.pass(ok ? "yes" : "no",
                                "queued then invoked on main", "queued=" + queuedNotCalled
                                        + " calledOnMain=" + calledOnMain + " calls=" + calls.get(), "");
                    }
                });
        assertTrue(caseById(runner, "event.main_thread_dispatch").isPass());

        final AtomicInteger badCalls = new AtomicInteger();
        Subscription bad = SheepApi.events().on(BoomEvent.class, e -> {
            badCalls.incrementAndGet();
            throw new IllegalStateException("gauntlet boom");
        });
        for (int i = 0; i < 6; i++) {
            SheepApi.events().post(new BoomEvent());
        }
        bad.close();
        runner.runCase("event.exception_isolation", "event", "Listener error isolation/removal",
                "listener throwing repeatedly is removed after 5 errors and later posts stop calling it",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        return GauntletRunner.Outcome.pass(badCalls.get() == 5 ? "yes" : "no",
                                "called exactly 5 times then removed", "calls=" + badCalls.get(), "");
                    }
                });
        assertTrue(caseById(runner, "event.exception_isolation").isPass());

        final AtomicBoolean scheduledRan = new AtomicBoolean(false);
        SheepApi.scheduler().runLaterSeconds(0d, new Runnable() {
            @Override public void run() {
                scheduledRan.set(true);
            }
        });
        SheepApiRuntime.onShutdown();
        SheepApiRuntime.onFrame();
        final AtomicInteger afterShutdownEvents = new AtomicInteger();
        Subscription after = SheepApi.events().on(String.class, s -> afterShutdownEvents.incrementAndGet());
        SheepApi.events().post("after-shutdown");
        after.close();
        ActionResult action = SheepApi.actions().addGold(-1, 1f);
        runner.runCase("runtime.after_shutdown", "runtime", "Calls after shutdown",
                "onShutdown clears scheduler and fires shutdown event; later event/action calls do not crash",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        boolean ok = !scheduledRan.get() && afterShutdownEvents.get() == 1
                                && action != null && !action.ok();
                        return GauntletRunner.Outcome.pass(ok ? "yes" : "no",
                                "scheduler cleared, events/actions still safe",
                                "scheduledRan=" + scheduledRan.get() + " events=" + afterShutdownEvents.get()
                                        + " action=" + action, "");
                    }
                });
        assertTrue(caseById(runner, "runtime.after_shutdown").isPass());
        runner.finish();
        assertTrue(Files.isRegularFile(tmp.resolve("lifecycle-report.json")));
    }

    private static GauntletCase caseById(GauntletRunner runner, String id) {
        for (GauntletCase c : runner.cases()) {
            if (c.id.equals(id)) {
                return c;
            }
        }
        fail("missing case " + id);
        return null;
    }
}
