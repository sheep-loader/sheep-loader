package sheep.api.event;

import sheep.api.ui.NativeElement;

/** Fired before a native menu element right-click action; cancel to suppress it. */
public final class NativeElementRightClickEvent implements Cancellable {
    private final Object rawMenu;
    private final Object rawElement;
    private final int index;
    private final String text;
    private final String type;
    private boolean cancelled;

    public NativeElementRightClickEvent(Object rawMenu, Object rawElement, int index, String text, String type) {
        this.rawMenu = rawMenu;
        this.rawElement = rawElement;
        this.index = index;
        this.text = text == null ? "" : text;
        this.type = type == null ? "" : type;
    }

    public Object rawMenu() {
        return rawMenu;
    }

    public Object rawElement() {
        return rawElement;
    }

    public NativeElement element() {
        return rawElement == null ? null : NativeElement.wrap(rawElement);
    }

    public int index() {
        return index;
    }

    public String text() {
        return text;
    }

    public String type() {
        return type;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void cancel() {
        this.cancelled = true;
    }
}
