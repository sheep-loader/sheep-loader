package sheep.api.event;

import sheep.api.ui.ScreenId;

/** Fired when a custom replacement screen becomes active. */
public final class ScreenOpenEvent {
    private final ScreenId screen;

    public ScreenOpenEvent(ScreenId screen) {
        this.screen = screen;
    }

    public ScreenId screen() {
        return screen;
    }
}
