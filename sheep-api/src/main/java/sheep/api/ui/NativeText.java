package sheep.api.ui;

/** Typed wrapper for native text elements. */
public final class NativeText extends NativeElement {
    NativeText(Object raw) {
        super(raw);
    }

    public String textToDraw() {
        Object t = callPublic("getTextToDraw");
        return t == null ? "" : String.valueOf(t);
    }
}
