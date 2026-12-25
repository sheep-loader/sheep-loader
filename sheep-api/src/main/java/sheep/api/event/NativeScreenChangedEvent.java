package sheep.api.event;

import sheep.api.ui.ScreenId;

/** Fired when the native MenuManager view id changes. {@code screen()} may be null for unmapped views. */
public final class NativeScreenChangedEvent {
    private final int viewId;
    private final ScreenId screen;

    public NativeScreenChangedEvent(int viewId, ScreenId screen) {
        this.viewId = viewId;
        this.screen = screen;
    }

    public int viewId() {
        return viewId;
    }

    public ScreenId screen() {
        return screen;
    }
}
