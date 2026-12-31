package sheep.installer;

import org.junit.jupiter.api.Test;

import java.awt.Color;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GtkThemeTest {
    @Test
    void parsesThemePreferences() {
        assertTrue(GtkTheme.parseThemePreference("dark"));
        assertTrue(GtkTheme.parseThemePreference(" DARK "));
        assertTrue(GtkTheme.parseThemePreference("1"));
        assertFalse(GtkTheme.parseThemePreference("light"));
        assertFalse(GtkTheme.parseThemePreference("0"));
        assertFalse(GtkTheme.parseThemePreference("unknown"));
        assertFalse(GtkTheme.parseThemePreference(null));
    }

    @Test
    void switchesLightAndDarkPalette() {
        try {
            GtkTheme.apply(false);
            assertFalse(GtkTheme.isDark());
            Color lightBg = GtkTheme.bg();
            Color lightCard = GtkTheme.card();
            assertEquals(new Color(0x35, 0x84, 0xE4), GtkTheme.accent());

            GtkTheme.apply(true);
            assertTrue(GtkTheme.isDark());
            assertNotEquals(lightBg, GtkTheme.bg());
            assertNotEquals(lightCard, GtkTheme.card());
        } finally {
            GtkTheme.apply(false);
        }
    }
}
