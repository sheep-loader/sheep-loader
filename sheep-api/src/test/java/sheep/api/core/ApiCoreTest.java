package sheep.api.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sheep.api.event.EventBus;
import sheep.api.event.Subscription;
import sheep.api.ui.ScreenId;
import sheep.api.ui.ScreenIds;
import sheep.loader.api.SheepLogger;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
