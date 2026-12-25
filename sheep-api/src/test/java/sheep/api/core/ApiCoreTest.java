package sheep.api.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sheep.api.event.Dispatch;
import sheep.api.event.EventBus;
import sheep.api.event.Subscription;
import sheep.api.ui.ScreenId;
import sheep.api.ui.ScreenIds;
import sheep.loader.api.LoaderContext;
import sheep.loader.api.LoaderInfo;
import sheep.loader.api.ModInfo;
import sheep.loader.api.SheepLogger;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class ApiCoreTest {
    @TempDir
    Path tmp;

    private static final class TestLogger implements SheepLogger {
        final List<String> errors = new ArrayList<String>();

        @Override
        public void info(String message) {
        }

        @Override
        public void warn(String message) {
        }

        @Override
        public void error(String message) {
            errors.add(message);
        }

        @Override
        public void error(String message, Throwable cause) {
            errors.add(message);
        }
    }

    @Test
    void eventBusRunsByPriorityIsolatesErrorsAndSupportsUnsubscribe() {
        TestLogger log = new TestLogger();
        EventBus bus = new EventBusImpl(log);
        final List<String> order = new ArrayList<String>();
        Subscription low = bus.on(String.class, (String s) -> order.add("low:" + s));
        bus.on(String.class, 10, (String s) -> order.add("high:" + s));
        Subscription bad = bus.on(String.class, 20, (String s) -> {
            throw new IllegalStateException("boom");
        });
        Subscription mid = bus.on(String.class, 5, (String s) -> order.add("mid:" + s));
        bus.post("x");
        assertEquals(java.util.Arrays.asList("high:x", "mid:x", "low:x"), order);
        assertFalse(log.errors.isEmpty());
        low.close();
        mid.close();
        bus.post("y");
        assertEquals(java.util.Arrays.asList("high:x", "mid:x", "low:x", "high:y"), order);
    }

    @Test
    void modConfigLoadsWithDefaultsAndSavesTypedValues() {
        Path file = tmp.resolve("config.json");
        file.toFile().getParentFile().mkdirs();
        ModConfig cfg = ModConfig.load(file);
        assertEquals(5, cfg.getInt("missing", 5));
        assertEquals("fallback", cfg.getString("missing", "fallback"));
        cfg.set("count", 7).set("name", "sheep").set("enabled", true).set("ratio", 0.5).save();
        ModConfig reloaded = ModConfig.load(file);
        assertEquals(7, reloaded.getInt("count", 0));
        assertEquals("sheep", reloaded.getString("name", ""));
        assertTrue(reloaded.getBoolean("enabled", false));
        assertEquals(0.5, reloaded.getDouble("ratio", 0.0), 0.0001);
    }

    private static final class FakeContext implements LoaderContext {
        final TestLogger logger = new TestLogger();
        final List<Runnable> mainQueue = new ArrayList<Runnable>();
        boolean mainThread = true;

        @Override public ModInfo mod() { return null; }
        @Override public SheepLogger logger() { return logger; }
        @Override public Path configDir() { return null; }
        @Override public boolean isMainThread() { return mainThread; }
        @Override public LoaderInfo loader() { return null; }
        @Override public void runOnMainThread(Runnable task) {
            if (mainThread) task.run(); else mainQueue.add(task);
        }
        @Override public boolean isModLoaded(String id) { return false; }
        @Override public ModInfo modInfo(String id) { return null; }
        @Override public List<ModInfo> loadedMods() { return java.util.Collections.emptyList(); }
    }

    @Test
    void eventBusDispatchesToMainThreadWhenRequested() {
        FakeContext ctx = new FakeContext();
        ctx.mainThread = false;
        EventBus bus = new EventBusImpl(ctx.logger, ctx);
        final List<String> calls = new ArrayList<String>();
        Subscription sub = bus.on(String.class, Dispatch.MAIN_THREAD, s -> calls.add("main:" + s));
        bus.on(String.class, Dispatch.SYNC, s -> calls.add("sync:" + s));
        bus.post("a");
        assertEquals(java.util.Arrays.asList("sync:a"), calls);
        assertEquals(1, ctx.mainQueue.size());
        ctx.mainQueue.remove(0).run();
        assertEquals(java.util.Arrays.asList("sync:a", "main:a"), calls);
        sub.close();
        bus.post("b");
        assertEquals(3, calls.size());
        assertEquals("sync:b", calls.get(2));
    }

    @Test
    void schedulerSupportsFramesSecondsAndSubmit() throws Exception {
        FakeContext ctx = new FakeContext();
        Scheduler scheduler = new Scheduler(ctx);
        final List<String> log = new ArrayList<String>();
        scheduler.runLater(2, () -> log.add("frame2"));
        scheduler.repeat(1, 2, () -> log.add("repeat"));
        scheduler.runLaterSeconds(0.5, () -> log.add("sec"));
        scheduler.tick(0.25);
        assertEquals(java.util.Arrays.asList("repeat"), log);
        scheduler.tick(0.25);
        assertEquals(java.util.Arrays.asList("repeat", "frame2", "sec"), log);
        scheduler.tick(0.0);
        assertEquals(java.util.Arrays.asList("repeat", "frame2", "sec", "repeat"), log);

        ctx.mainThread = true;
        Future<String> immediate = scheduler.submit(() -> "now");
        assertEquals("now", immediate.get(1, TimeUnit.SECONDS));
        ctx.mainThread = false;
        Future<String> queued = scheduler.submit(() -> "later");
        assertFalse(queued.isDone());
        ctx.mainThread = true;
        ctx.mainQueue.remove(0).run();
        assertEquals("later", queued.get(1, TimeUnit.SECONDS));
        scheduler.clear();
        scheduler.tick(0.0);
        int before = log.size();
        scheduler.tick(10.0);
        assertEquals(before, log.size());
    }

    @Test
    void screenIdsAreStableAndUnique() {
        Set<String> names = new HashSet<String>();
        for (ScreenId id : ScreenIds.all()) {
            assertTrue(names.add(id.id()), "duplicate screen id " + id.id());
            assertNotNull(id.nativeField());
        }
        assertEquals(ScreenIds.MAIN_MENU, ScreenId.of("main_menu"));
        assertNotEquals(ScreenIds.MAIN_MENU, ScreenIds.IN_GAME);
        assertFalse(ScreenId.of("custom.screen").isNative());
    }
}
