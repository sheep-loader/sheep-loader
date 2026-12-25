package sheep.api.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;

/**
 * A custom UI layer component. {@link #createActor(UiContext)} is called once
 * on the main thread after the GL context is ready.
 */
public interface UiOverlay {
    Actor createActor(UiContext context);

    default void update(UiContext context, float delta) {
    }

    default void dispose() {
    }
}
