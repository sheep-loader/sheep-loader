package sheep.api.ui.impl;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class NativeMenuButtonRegistryTest {
    @Test
    void generatedNativeButtonInvokesCallback() throws Exception {
        final AtomicInteger calls = new AtomicInteger();
        NativeMenuButtonRegistry.Handle h = NativeMenuButtonRegistry.create("Test Button", 12, 34, 180, 44,
                new Runnable() {
                    @Override public void run() { calls.incrementAndGet(); }
                });
        assertNotNull(h.raw);
        assertTrue(h.raw.getClass().getName().startsWith("sheep.api.ui.impl.GeneratedNativeButton"));
        assertEquals("Test Button", h.raw.getClass().getMethod("getText").invoke(h.raw));
        assertEquals(h.callbackId, NativeMenuButtonRegistry.callbackIdOf(h.raw));
        h.raw.getClass().getMethod("actionElement").invoke(h.raw);
        assertEquals(1, calls.get());
        NativeMenuButtonRegistry.unregister(h.callbackId);
        h.raw.getClass().getMethod("actionElement").invoke(h.raw);
        assertEquals(1, calls.get());
    }
}
