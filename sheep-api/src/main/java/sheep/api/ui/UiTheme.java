package sheep.api.ui;

import com.badlogic.gdx.graphics.Color;

/** Simple mutable color theme for custom UI. Fonts and richer styles are added in later API phases. */
public final class UiTheme {
    public Color background = new Color(0.08f, 0.10f, 0.14f, 0.92f);
    public Color panel = new Color(0.13f, 0.16f, 0.22f, 0.96f);
    public Color panelBorder = new Color(0.32f, 0.38f, 0.50f, 1f);
    public Color text = new Color(0.94f, 0.95f, 0.98f, 1f);
    public Color mutedText = new Color(0.65f, 0.70f, 0.78f, 1f);
    public Color accent = new Color(0.85f, 0.68f, 0.28f, 1f);
    public Color button = new Color(0.20f, 0.25f, 0.34f, 1f);
    public Color buttonHover = new Color(0.28f, 0.35f, 0.47f, 1f);
    public Color buttonPressed = new Color(0.15f, 0.19f, 0.27f, 1f);
    public Color danger = new Color(0.72f, 0.24f, 0.24f, 1f);
    public float pad = 10f;

    /**
     * Optional TTF/OTF font path (game-relative or overlay-provided). When set
     * before the first UI frame, FontManager loads it through the game's
     * FreeType runtime; title font uses a larger size. Null keeps the built-in
     * Latin BitmapFont.
     */
    public String fontPath;
    public int fontSize = 24;

    /** Use one of the game's bundled CJK fonts for custom UI text. */
    public UiTheme useDefaultCjkFont(int size) {
        this.fontPath = FontManager.defaultCjkFontPath();
        this.fontSize = size;
        return this;
    }

    public UiTheme useFont(String path, int size) {
        this.fontPath = path;
        this.fontSize = size;
        return this;
    }
}
