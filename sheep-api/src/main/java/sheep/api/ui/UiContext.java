package sheep.api.ui;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;

/** Context passed to custom UI overlays. All calls are main-thread only. */
public final class UiContext {
    private final Stage stage;
    private final UiTheme theme;
    private final UiKit kit;
    private final UiImplAccess access;

    public UiContext(Stage stage, UiTheme theme, UiKit kit, UiImplAccess access) {
        this.stage = stage;
        this.theme = theme;
        this.kit = kit;
        this.access = access;
    }

    /** Logical UI width (viewport is 1920x1080, scaled to the window). */
    public float width() {
        return stage.getViewport().getWorldWidth();
    }

    public float height() {
        return stage.getViewport().getWorldHeight();
    }

    public Stage stage() {
        return stage;
    }

    /** Group for one layer; actors added here are drawn in layer order. */
    public Group layer(UiLayer layer) {
        return access.layerGroup(layer);
    }

    public UiTheme theme() {
        return theme;
    }

    public UiKit kit() {
        return kit;
    }

    /** Top-left coordinates helper for common HUD placement in the 1920x1080 logical space. */
    public void placeTopLeft(com.badlogic.gdx.scenes.scene2d.Actor actor, float x, float y) {
        actor.setPosition(x, height() - y - actor.getHeight());
    }

    /** Bottom-left placement helper. */
    public void placeBottomLeft(com.badlogic.gdx.scenes.scene2d.Actor actor, float x, float y) {
        actor.setPosition(x, y);
    }

    public interface UiImplAccess {
        Group layerGroup(UiLayer layer);
    }
}
