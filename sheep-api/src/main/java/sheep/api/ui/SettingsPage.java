package sheep.api.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;

/** One mod settings page shown from the built-in Mod Settings hub. */
public interface SettingsPage {
    /** Creates the page content once when opened (main thread, GL context ready). */
    Actor createActor(UiContext context);

    default void update(UiContext context, float delta) {
    }

    default void dispose() {
    }
}
