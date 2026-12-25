package sheep.api.game;

import sheep.api.core.GameReflect;
import sheep.api.core.SheepApiRuntime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Per-frame snapshot cache for world handles (civilizations, provinces, armies).
 * It is refreshed when the frame changes or after a lifecycle invalidation, so
 * repeated queries inside one frame do not repeat reflection or allocation.
 */
public final class WorldCache {
    private static final String GAME = "aoc.kingdoms.lukasz.jakowski.Game";
    private static volatile long cachedFrame = Long.MIN_VALUE;
    private static volatile boolean valid;
    private static List<Civilization> civilizations;
    private static List<Province> provinces;
    private static List<Army> armies;

    private WorldCache() {
    }

    public static synchronized void invalidate() {
        valid = false;
        cachedFrame = Long.MIN_VALUE;
        civilizations = null;
        provinces = null;
        armies = null;
    }

    private static void ensureFresh() {
        long frame = SheepApiRuntime.currentFrame();
        if (valid && cachedFrame == frame) {
            return;
        }
        synchronized (WorldCache.class) {
            if (!valid || cachedFrame != frame) {
                civilizations = null;
                provinces = null;
                armies = null;
                cachedFrame = frame;
                valid = true;
            }
        }
    }

    static List<Civilization> civilizations() {
        ensureFresh();
        List<Civilization> current = civilizations;
        if (current != null) {
            return current;
        }
        synchronized (WorldCache.class) {
            if (civilizations == null) {
                List<?> raw = GameReflect.staticList(GameReflect.cls(GAME), "lCivs");
                if (raw == null) {
                    civilizations = Collections.emptyList();
                } else {
                    List<Civilization> out = new ArrayList<Civilization>(raw.size());
                    for (Object item : raw) {
                        if (item != null) {
                            out.add(new Civilization(item));
                        }
                    }
                    civilizations = Collections.unmodifiableList(out);
                }
            }
            return civilizations;
        }
    }

    static List<Province> provinces() {
        ensureFresh();
        List<Province> current = provinces;
        if (current != null) {
            return current;
        }
        synchronized (WorldCache.class) {
            if (provinces == null) {
                List<?> raw = GameReflect.staticList(GameReflect.cls(GAME), "lProvinces");
                if (raw == null) {
                    provinces = Collections.emptyList();
                } else {
                    List<Province> out = new ArrayList<Province>(raw.size());
                    for (int i = 0; i < raw.size(); i++) {
                        Province p = Province.find(i);
                        if (p != null) {
                            out.add(p);
                        }
                    }
                    provinces = Collections.unmodifiableList(out);
                }
            }
            return provinces;
        }
    }

    static List<Army> armies() {
        ensureFresh();
        List<Army> current = armies;
        if (current != null) {
            return current;
        }
        synchronized (WorldCache.class) {
            if (armies == null) {
                List<Army> out = new ArrayList<Army>();
                List<Province> allProvinces = provinces();
                for (Province province : allProvinces) {
                    Object raw = province.unwrapProvince();
                    Object sizeObj = GameReflect.call(raw, "getArmySize", new Class<?>[0]);
                    int size = sizeObj instanceof Number ? ((Number) sizeObj).intValue() : 0;
                    for (int j = 0; j < size; j++) {
                        Object armyRaw = GameReflect.call(raw, "getArmy", new Class<?>[]{int.class}, j);
                        if (armyRaw != null) {
                            out.add(new Army(armyRaw));
                        }
                    }
                }
                armies = Collections.unmodifiableList(out);
            }
            return armies;
        }
    }
}
