package sheep.api.event;

import sheep.api.ui.ScreenId;

/** Fired when MenuManager leaves a native view. {@code screen()} may be null for unmapped views. */
public final class MenuCloseEvent {
    private final ScreenId screen;
    private final int viewId;
    public MenuCloseEvent(ScreenId screen, int viewId) { this.screen = screen; this.viewId = viewId; }
    public ScreenId screen() { return screen; }
    public int viewId() { return viewId; }
}
