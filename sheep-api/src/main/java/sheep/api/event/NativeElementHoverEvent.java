package sheep.api.event;

import sheep.api.ui.NativeElement;

/** Fired when the hovered native menu element changes. */
public final class NativeElementHoverEvent {
    private final Object rawMenuManager;
    private final Object rawElement;
    private final String text;
    private final String type;

    public NativeElementHoverEvent(Object rawMenuManager, Object rawElement, String text, String type) {
        this.rawMenuManager = rawMenuManager;
        this.rawElement = rawElement;
        this.text = text == null ? "" : text;
        this.type = type == null ? "" : type;
    }

    public Object rawMenuManager() {
        return rawMenuManager;
    }

    public Object rawElement() {
        return rawElement;
    }

    public NativeElement element() {
        return rawElement == null ? null : NativeElement.wrap(rawElement);
    }

    public boolean isNone() {
        return rawElement == null;
    }

    public String text() {
        return text;
    }

    public String type() {
        return type;
    }
}
