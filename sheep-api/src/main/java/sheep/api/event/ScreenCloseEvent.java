package sheep.api.event;

import sheep.api.ui.ScreenId;

/** Fired when a custom replacement screen stops being active or is removed. */
public final class ScreenCloseEvent {
    private final ScreenId screen;

    public ScreenCloseEvent(ScreenId screen) {
        this.screen = screen;
    }

    public ScreenId screen() {
        return screen;
    }
}
