package aoc.kingdoms.lukasz.menu_element.button;

/** Test-only stub mimicking the game Button constructor/actionElement for ASM subclass tests. */
public class Button {
    private final String text;
    public final int fontId, textPos, x, y, width, height;
    public final boolean clickable;

    public Button(String text, int fontId, int textPos, int x, int y, int width, int height, boolean clickable) {
        this.text = text;
        this.fontId = fontId;
        this.textPos = textPos;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.clickable = clickable;
    }

    public String getText() {
        return text;
    }

    public void actionElement() {
    }
}
