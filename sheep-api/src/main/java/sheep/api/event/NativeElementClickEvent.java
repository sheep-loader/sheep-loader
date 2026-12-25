package sheep.api.event;

import sheep.api.ui.NativeElement;

/** Fired when a native Menu element's actionElement() is invoked. Fires before the native action runs. */
public final class NativeElementClickEvent {
    private final Object rawMenu;
    private final Object rawElement;
    private final int index;
    private final String text;
    private final String type;

    public NativeElementClickEvent(Object rawMenu, Object rawElement, int index, String text, String type) {
        this.rawMenu = rawMenu; this.rawElement = rawElement; this.index = index;
        this.text = text == null ? "" : text; this.type = type == null ? "" : type;
    }
    public Object rawMenu() { return rawMenu; }
    public Object rawElement() { return rawElement; }
    public NativeElement element() { return rawElement == null ? null : NativeElement.wrap(rawElement); }
    public int index() { return index; }
    public String text() { return text; }
    public String type() { return type; }
}
