package sheep.api.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;

/**
 * A custom full screen. Replacing a native screen with one of these suppresses
 * the native MenuManager drawing/actions for that view while it is active.
 */
public interface UiScreen {
    ScreenId id();

    /** Called once on the main thread after the GL context is ready. */
    Actor createActor(UiContext context);

    default void update(UiContext context, float delta) {
    }

    /** Called when the screen stops being the active replacement (or on shutdown). */
    default void onHide() {
    }

    default void dispose() {
    }

    /**
     * True (default): while active, all input is captured by the custom screen
     * and never reaches the native game UI/map. False: only input consumed by
     * custom actors is captured; unhandled input reaches the map/game input,
     * while native menu actions remain suppressed.
     */
    default boolean captureAllInput() {
        return true;
    }
}
