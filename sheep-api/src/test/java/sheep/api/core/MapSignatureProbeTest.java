package sheep.api.core;

import org.junit.jupiter.api.Test;
import sheep.api.game.MapView;
import sheep.api.ui.UiInput;

import static org.junit.jupiter.api.Assertions.*;

class MapSignatureProbeTest {
    @Test
    void mapViewFailsSafelyWhenGameClassesAreAbsent() {
        assertSame(MapView.INSTANCE, MapView.INSTANCE);
        assertTrue(Float.isNaN(MapView.screenToViewX(1f, 2f)));
        assertTrue(Float.isNaN(MapView.provinceCenterToScreenY(7, 1f)));
        assertEquals(0, MapView.mapX());
        assertEquals(0, MapView.mapY());
        assertEquals(0f, MapView.minZoom());
        assertEquals(0f, MapView.maxZoom());
        assertNull(MapView.cameraMatrix());
        assertNull(MapView.visibleViewBounds());
        MapView.setMapPosition(1, 2);
        MapView.setZoom(1f);
        assertNotNull(UiInput.INSTANCE);
    }
}
