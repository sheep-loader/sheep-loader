package sheep.api.ui;

/** Replacement registry for native and custom screens. */
public interface ScreenRegistry {
    /** Replaces a screen. The factory is called on the main thread when the screen is first shown. */
    void replace(ScreenId id, UiScreenFactory factory);

    void replace(ScreenId id, UiScreen screen);

    /** Removes a replacement; the native screen becomes visible again. */
    void restore(ScreenId id);

    boolean isReplaced(ScreenId id);
}
