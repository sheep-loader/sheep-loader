package sheep.api.ui;

/** Draw order and input priority of custom UI layers. */
public enum UiLayer {
    /** HUD elements drawn above the native game UI. */
    HUD,
    /** Non-modal custom windows. */
    WINDOW,
    /** Modal layer: while any visible overlay exists here, input is captured. */
    MODAL,
    /** Tooltips drawn above modal windows (input normally passed through). */
    TOOLTIP,
    /** Debug overlays. */
    DEBUG
}
