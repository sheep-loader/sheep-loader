package sheep.api.core;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sheep.api.ui.impl.UiRuntime;
import sheep.loader.api.ModInfo;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class EasterEgg8218Test {
    @TempDir
    Path tmp;

    @AfterEach
    void cleanup() {
        UiRuntime.ui().removeOverlay(UiRuntime.EASTER_EGG_8218_OVERLAY_ID);
    }

    @Test
    void matchesOnlyWhenNameIs8218AndRainfallFlagIsSet() {
        assertTrue(SheepApiRuntime.matches8218RainfallEasterEgg(
                new ModInfo("easter.mod", "8218", "1.0.0", tmp, false, true)));
        assertTrue(SheepApiRuntime.matches8218RainfallEasterEgg(
                new ModInfo("easter.mod", " 8218 ", "1.0.0", tmp, false, true)));
        assertFalse(SheepApiRuntime.matches8218RainfallEasterEgg(
                new ModInfo("easter.mod", "8218", "1.0.0", tmp, false, false)));
        assertFalse(SheepApiRuntime.matches8218RainfallEasterEgg(
                new ModInfo("easter.mod", "8219", "1.0.0", tmp, false, true)));
        assertFalse(SheepApiRuntime.matches8218RainfallEasterEgg(
                new ModInfo("easter.mod", "8218", "1.0.0", tmp, false)));
        assertFalse(SheepApiRuntime.matches8218RainfallEasterEgg(null));
    }

    @Test
    void easterEggWindowOverlayCanBeOpenedAndClosed() {
        UiRuntime.show8218Window();
        assertTrue(UiRuntime.ui().hasOverlay(UiRuntime.EASTER_EGG_8218_OVERLAY_ID));
        UiRuntime.ui().removeOverlay(UiRuntime.EASTER_EGG_8218_OVERLAY_ID);
        assertFalse(UiRuntime.ui().hasOverlay(UiRuntime.EASTER_EGG_8218_OVERLAY_ID));
    }
}
