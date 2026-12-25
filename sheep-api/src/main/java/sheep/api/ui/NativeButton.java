package sheep.api.ui;

/** Typed wrapper for native button-like elements (Button and subclasses). */
public final class NativeButton extends NativeElement {
    NativeButton(Object raw) {
        super(raw);
    }

    /** True when this button is configured as a checkbox button. */
    public boolean isCheckboxButton() {
        Object v = rawField("checkbox");
        return v instanceof Boolean && (Boolean) v;
    }

    public NativeButton setCheckbox(boolean checkbox) {
        invokePublic("setCheckbox", new Class<?>[]{boolean.class}, checkbox);
        return this;
    }
}
