package sheep.installer;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Insets;
import java.util.Locale;

/**
 * GTK4 / libadwaita inspired theme for the Swing installer/manager.
 *
 * <p>The project keeps its Java 8 and single-jar distribution: FlatLaf supplies
 * the modern look and feel, while this class applies an Adwaita-like palette
 * and spacing. Use {@code SHEEP_THEME=light|dark} or {@code -Dsheep.theme=...}
 * to choose the initial appearance.</p>
 */
final class GtkTheme {
    private static final Color ACCENT = new Color(0x35, 0x84, 0xE4);
    private static final Color ACCENT_HOVER_LIGHT = new Color(0x1C, 0x71, 0xD8);
    private static final Color ACCENT_PRESSED_LIGHT = new Color(0x1A, 0x5F, 0xB4);
    private static final Color ACCENT_HOVER_DARK = new Color(0x62, 0xA0, 0xEA);
    private static final Color ACCENT_PRESSED_DARK = new Color(0x1C, 0x71, 0xD8);
    private static boolean dark;

    private GtkTheme() {
    }

    static void installInitial() {
        apply(resolveDarkPreference());
    }

    static boolean parseThemePreference(String value) {
        Boolean parsed = parseThemePreferenceOrNull(value);
        return parsed != null && parsed.booleanValue();
    }

    private static Boolean parseThemePreferenceOrNull(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim().toLowerCase(Locale.ROOT);
        if (v.isEmpty()) {
            return null;
        }
        if ("dark".equals(v) || "dark-mode".equals(v) || "1".equals(v) || "true".equals(v)) {
            return Boolean.TRUE;
        }
        if ("light".equals(v) || "light-mode".equals(v) || "0".equals(v) || "false".equals(v)) {
            return Boolean.FALSE;
        }
        return null;
    }

    static boolean resolveDarkPreference() {
        Boolean fromProperty = parseThemePreferenceOrNull(System.getProperty("sheep.theme"));
        if (fromProperty != null) {
            return fromProperty.booleanValue();
        }
        Boolean fromEnv = parseThemePreferenceOrNull(System.getenv("SHEEP_THEME"));
        if (fromEnv != null) {
            return fromEnv.booleanValue();
        }
        String gtkTheme = System.getenv("GTK_THEME");
        return gtkTheme != null && gtkTheme.toLowerCase(Locale.ROOT).contains("dark");
    }

    static boolean isDark() {
        return dark;
    }

    static void apply(boolean useDark) {
        dark = useDark;
        try {
            if (useDark) {
                FlatDarkLaf.setup();
            } else {
                FlatLightLaf.setup();
            }
        } catch (Throwable ignored) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Throwable ignoredAgain) {
                // Keep the current look and feel.
            }
        }

        Color background = bg();
        Color card = card();
        Color cardAlt = cardAlt();
        Color border = border();
        Color text = text();
        Color muted = muted();
        Color accent = accent();
        Color accentHover = accentHover();
        Color accentPressed = accentPressed();
        Color selection = selection();
        Color button = buttonBg();
        Color buttonHover = buttonHover();
        Color buttonPressed = buttonPressed();
        Color scrollThumb = dark ? new Color(0x5A, 0x5A, 0x5A) : new Color(0xC0, 0xBF, 0xBC);
        Color scrollHover = dark ? new Color(0x72, 0x72, 0x72) : new Color(0xAE, 0xAD, 0xAA);

        put("Component.accentColor", accent);
        put("Component.focusColor", accent);
        put("Component.focusedBorderColor", accent);
        put("Component.borderColor", border);
        put("Component.disabledBorderColor", dark ? new Color(0x4C, 0x4C, 0x4C) : new Color(0xE2, 0xE1, 0xDF));
        put("Component.focusWidth", 1);
        put("Component.innerFocusWidth", 0);
        put("Component.borderWidth", 1);
        put("Component.arc", 10);
        put("Component.minimumWidth", 64);

        put("Panel.background", background);
        put("Viewport.background", card);
        put("ScrollPane.background", card);
        put("ScrollPane.borderColor", border);
        put("ScrollPane.arc", 10);
        put("ScrollBar.width", 12);
        put("ScrollBar.track", background);
        put("ScrollBar.thumb", scrollThumb);
        put("ScrollBar.hoverThumbColor", scrollHover);
        put("ScrollBar.pressedThumbColor", dark ? new Color(0x86, 0x86, 0x86) : new Color(0x99, 0x98, 0x95));
        put("ScrollBar.thumbArc", 999);
        put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        put("ScrollBar.trackArc", 999);
        put("ScrollBar.showButtons", false);

        put("Label.foreground", text);
        put("Label.disabledForeground", muted);
        put("ToolTip.background", card);
        put("ToolTip.foreground", text);
        put("ToolTip.borderColor", border);
        put("Separator.foreground", border);

        put("TextField.background", card);
        put("TextField.foreground", text);
        put("TextField.placeholderForeground", muted);
        put("TextField.borderColor", border);
        put("TextField.focusedBorderColor", accent);
        put("TextField.margin", new Insets(5, 8, 5, 8));
        put("TextField.arc", 10);
        put("TextComponent.arc", 10);
        put("TextComponent.selectAllOnFocusPolicy", "once");
        put("TextArea.background", card);
        put("TextArea.foreground", text);
        put("TextArea.margin", new Insets(10, 12, 10, 12));
        put("TextArea.selectionBackground", selection);
        put("TextArea.selectionForeground", text);
        put("TextArea.caretForeground", text);

        put("Button.arc", 10);
        put("Button.background", button);
        put("Button.foreground", text);
        put("Button.hoverBackground", buttonHover);
        put("Button.pressedBackground", buttonPressed);
        put("Button.selectedBackground", selection);
        put("Button.borderColor", border);
        put("Button.hoverBorderColor", dark ? new Color(0x5A, 0x5A, 0x5A) : new Color(0xC9, 0xC8, 0xC6));
        put("Button.margin", new Insets(6, 14, 6, 14));
        put("Button.minimumWidth", 76);
        put("Button.default.background", accent);
        put("Button.default.foreground", Color.WHITE);
        put("Button.default.hoverBackground", accentHover);
        put("Button.default.pressedBackground", accentPressed);
        put("Button.default.focusedBackground", accentHover);
        put("Button.default.borderColor", accent);
        put("Button.default.hoverBorderColor", accentHover);
        put("Button.default.focusedBorderColor", accentHover);
        put("Button.default.focusColor", accent);

        put("Table.background", card);
        put("Table.alternateRowColor", cardAlt);
        put("Table.foreground", text);
        put("Table.gridColor", border);
        put("Table.selectionBackground", selection);
        put("Table.selectionForeground", text);
        put("Table.selectionInactiveBackground", selection);
        put("Table.selectionInactiveForeground", text);
        put("Table.rowHeight", 30);
        put("Table.showHorizontalLines", Boolean.TRUE);
        put("Table.showVerticalLines", Boolean.FALSE);
        put("Table.intercellSpacing", new java.awt.Dimension(0, 1));
        put("TableHeader.background", card);
        put("TableHeader.foreground", muted);
        put("TableHeader.separatorColor", border);
        put("TableHeader.bottomSeparatorColor", border);
        put("TableHeader.hoverBackground", buttonHover);
        put("TableHeader.pressedBackground", buttonPressed);

        put("TabbedPane.background", card);
        put("TabbedPane.foreground", text);
        put("TabbedPane.selectedBackground", card);
        put("TabbedPane.selectedForeground", text);
        put("TabbedPane.underlineColor", accent);
        put("TabbedPane.inactiveUnderlineColor", dark ? new Color(0x5A, 0x5A, 0x5A) : new Color(0xC8, 0xC7, 0xC4));
        put("TabbedPane.hoverColor", buttonHover);
        put("TabbedPane.focusColor", selection);
        put("TabbedPane.contentAreaColor", border);
        put("TabbedPane.tabHeight", 38);
        put("TabbedPane.tabSelectionHeight", 3);
        put("TabbedPane.tabInsets", new Insets(7, 14, 7, 14));
        put("TabbedPane.tabAreaInsets", new Insets(0, 8, 0, 8));
        put("TabbedPane.showTabSeparators", Boolean.FALSE);
        put("TabbedPane.hasFullBorder", Boolean.FALSE);

        put("MenuBar.background", background);
        put("MenuBar.foreground", text);
        put("MenuBar.borderColor", border);
        put("MenuBar.hoverBackground", buttonHover);
        put("Menu.background", card);
        put("Menu.foreground", text);
        put("MenuItem.background", card);
        put("MenuItem.foreground", text);
        put("MenuItem.selectionBackground", selection);
        put("MenuItem.selectionForeground", text);
        put("MenuItem.checkBackground", selection);
        put("PopupMenu.background", card);
        put("PopupMenu.foreground", text);
        put("PopupMenu.borderColor", border);

        put("OptionPane.background", card);
        put("OptionPane.messageForeground", text);
        put("OptionPane.messageAreaBorder", new Insets(0, 0, 0, 0));
        put("OptionPane.buttonAreaBorder", new Insets(12, 0, 0, 0));
        put("OptionPane.showIcon", Boolean.FALSE);

        put("List.background", card);
        put("List.foreground", text);
        put("List.selectionBackground", selection);
        put("List.selectionForeground", text);
    }

    private static void put(String key, Object value) {
        UIManager.put(key, value);
    }

    static Color accent() {
        return ACCENT;
    }

    static Color accentHover() {
        return dark ? ACCENT_HOVER_DARK : ACCENT_HOVER_LIGHT;
    }

    static Color accentPressed() {
        return dark ? ACCENT_PRESSED_DARK : ACCENT_PRESSED_LIGHT;
    }

    static Color bg() {
        return dark ? new Color(0x24, 0x24, 0x24) : new Color(0xF6, 0xF5, 0xF4);
    }

    static Color card() {
        return dark ? new Color(0x30, 0x30, 0x30) : Color.WHITE;
    }

    static Color cardAlt() {
        return dark ? new Color(0x2B, 0x2B, 0x2B) : new Color(0xFA, 0xFA, 0xFA);
    }

    static Color border() {
        return dark ? new Color(0x45, 0x45, 0x45) : new Color(0xDE, 0xDD, 0xDA);
    }

    static Color text() {
        return dark ? new Color(0xF6, 0xF5, 0xF4) : new Color(0x2E, 0x34, 0x36);
    }

    static Color muted() {
        return dark ? new Color(0x9A, 0x99, 0x96) : new Color(0x77, 0x76, 0x7B);
    }

    static Color selection() {
        return dark ? new Color(0x2B, 0x4D, 0x75) : new Color(0xD7, 0xE6, 0xFB);
    }

    static Color buttonBg() {
        return dark ? new Color(0x3A, 0x3A, 0x3A) : new Color(0xEB, 0xEB, 0xEB);
    }

    static Color buttonHover() {
        return dark ? new Color(0x45, 0x45, 0x45) : new Color(0xE1, 0xE1, 0xE1);
    }

    static Color buttonPressed() {
        return dark ? new Color(0x50, 0x50, 0x50) : new Color(0xD5, 0xD5, 0xD5);
    }

    static Color danger() {
        return dark ? new Color(0xF6, 0x61, 0x51) : new Color(0xC0, 0x1C, 0x28);
    }

    static String hex(Color color) {
        return String.format("#%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
    }
}
