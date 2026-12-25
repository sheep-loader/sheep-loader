package sheep.loader;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import sheep.loader.api.GameHooks;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameHooksTest {
    @AfterEach
    void cleanup() {
        GameHooks.clear();
    }

    @Test
    void dispatchesArgsAndIsolatesListenerErrors() {
        final List<String> order = new ArrayList<String>();
        GameHooks.Subscription bad = GameHooks.on(GameHooks.WAR_DECLARED, new GameHooks.Listener() {
            @Override
            public void onHook(String hook, Object[] args) {
                throw new IllegalStateException("boom");
            }
        });
        GameHooks.Subscription good = GameHooks.on(GameHooks.WAR_DECLARED, new GameHooks.Listener() {
            @Override
            public void onHook(String hook, Object[] args) {
                order.add(hook + ":" + Arrays.toString(args));
            }
        });
        GameHooks.fire(GameHooks.WAR_DECLARED, 1, 2);
        assertEquals(Arrays.asList("war.declared:[1, 2]"), order);
        assertEquals(2, GameHooks.listenerCount(GameHooks.WAR_DECLARED));
        bad.close();
        good.close();
        GameHooks.fire(GameHooks.WAR_DECLARED, 3, 4);
        assertEquals(1, order.size());
        assertEquals(0, GameHooks.listenerCount(GameHooks.WAR_DECLARED));
    }
}
