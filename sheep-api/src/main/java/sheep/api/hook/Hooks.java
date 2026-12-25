package sheep.api.hook;

import sheep.loader.api.GameHooks;

/**
 * Subscription API for loader core hooks (same bus used internally by the
 * typed events). Mods can listen to known hook names or use {@link #onAny}
 * to observe every hook with its raw argument array.
 */
public final class Hooks {
    public static final Hooks INSTANCE = new Hooks();

    public interface HookListener {
        void onHook(String hook, Object[] args);
    }

    public interface Subscription extends AutoCloseable {
        @Override
        void close();
    }

    private Hooks() {
    }

    /** Subscribes to one named hook. Names are available as constants below. */
    public Subscription on(String hook, final HookListener listener) {
        if (listener == null) throw new NullPointerException("listener");
        final GameHooks.Subscription sub = GameHooks.on(hook, new GameHooks.Listener() {
            @Override
            public void onHook(String h, Object[] args) {
                listener.onHook(h, args);
            }
        });
        return new Subscription() {
            @Override
            public void close() {
                sub.close();
            }
        };
    }

    /** Subscribes to every hook. */
    public Subscription onAny(final HookListener listener) {
        if (listener == null) throw new NullPointerException("listener");
        final GameHooks.Subscription sub = GameHooks.onAny(new GameHooks.Listener() {
            @Override
            public void onHook(String h, Object[] args) {
                listener.onHook(h, args);
            }
        });
        return new Subscription() {
            @Override
            public void close() {
                sub.close();
            }
        };
    }

    // Hook names mirrored from sheep.loader.api.GameHooks.
    public static final String TURN_BEFORE = GameHooks.TURN_BEFORE;
    public static final String TURN_AFTER = GameHooks.TURN_AFTER;
    public static final String DATE_CHANGED = GameHooks.DATE_CHANGED;
    public static final String MONTH_CHANGED = GameHooks.MONTH_CHANGED;
    public static final String YEAR_CHANGED = GameHooks.YEAR_CHANGED;
    public static final String SAVE_BEFORE = GameHooks.SAVE_BEFORE;
    public static final String SAVE_AFTER = GameHooks.SAVE_AFTER;
    public static final String LOAD_BEFORE = GameHooks.LOAD_BEFORE;
    public static final String LOAD_AFTER = GameHooks.LOAD_AFTER;
    public static final String MENU_VIEW_CHANGED = GameHooks.MENU_VIEW_CHANGED;
    public static final String MENU_ELEMENT_CLICK = GameHooks.MENU_ELEMENT_CLICK;
    public static final String WAR_DECLARED = GameHooks.WAR_DECLARED;
    public static final String PEACE_MADE = GameHooks.PEACE_MADE;
    public static final String DIPLOMACY_ACTION = GameHooks.DIPLOMACY_ACTION;
    public static final String BUILDING_QUEUED = GameHooks.BUILDING_QUEUED;
    public static final String BUILDING_COMPLETED = GameHooks.BUILDING_COMPLETED;
    public static final String RECRUIT_QUEUED = GameHooks.RECRUIT_QUEUED;
    public static final String ARMY_MOVE_ORDERED = GameHooks.ARMY_MOVE_ORDERED;
    public static final String SCENARIO_LOADED = GameHooks.SCENARIO_LOADED;
    public static final String NEW_GAME_STARTED = GameHooks.NEW_GAME_STARTED;
    public static final String SAVE_LOADED = GameHooks.SAVE_LOADED;
}
