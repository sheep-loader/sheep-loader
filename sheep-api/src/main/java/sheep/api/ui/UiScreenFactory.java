package sheep.api.ui;

/** Creates a custom screen when its replacement is registered. */
public interface UiScreenFactory {
    UiScreen create(ScreenId id);
}
