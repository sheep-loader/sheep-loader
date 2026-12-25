package sheep.api.game;

import sheep.api.raw.Raw;

import java.util.List;
import java.util.Map;

/** Generic access to static game content/definition tables (buildings, technologies, events, etc.). */
public final class ContentLookup {
    public static final ContentLookup INSTANCE = new ContentLookup();

    private ContentLookup() {
    }

    /** Reads any static list field, e.g. {@code list("aoc.kingdoms.lukasz.map.BuildingsManager", "buildings")}. */
    public List<?> list(String className, String field) {
        Object v = Raw.getStaticSafe(className, field, null);
        return v instanceof List ? (List<?>) v : null;
    }

    public Map<?, ?> map(String className, String field) {
        Object v = Raw.getStaticSafe(className, field, null);
        return v instanceof Map ? (Map<?, ?>) v : null;
    }

    public Object object(String className, String field) {
        return Raw.getStaticSafe(className, field, null);
    }

    public Object field(Object target, String field) {
        return Raw.get(target, field);
    }

    public Object call(Object target, String method, Object... args) {
        return Raw.call(target, method, args);
    }

    public List<?> buildings() {
        return list("aoc.kingdoms.lukasz.map.BuildingsManager", "buildings");
    }

    public List<?> technologies() {
        return list("aoc.kingdoms.lukasz.map.technology.TechnologyTree", "lTechnology");
    }

    public List<?> events() {
        return list("aoc.kingdoms.lukasz.events.EventsManager", "events");
    }

    public List<?> eventsScenario() {
        return list("aoc.kingdoms.lukasz.events.EventsManager", "eventsScenario");
    }

    public List<?> eventsGlobal() {
        return list("aoc.kingdoms.lukasz.events.EventsManager", "eventsGlobal");
    }

    public List<?> civilizations() {
        return list("aoc.kingdoms.lukasz.jakowski.Game", "lCivs");
    }

    public List<?> provinces() {
        return list("aoc.kingdoms.lukasz.jakowski.Game", "lProvinces");
    }

    public List<?> provinceData() {
        return list("aoc.kingdoms.lukasz.jakowski.Game", "lProvincesData");
    }

    public List<?> provinceData2() {
        return list("aoc.kingdoms.lukasz.jakowski.Game", "lProvincesData2");
    }

    public List<?> provinceData3() {
        return list("aoc.kingdoms.lukasz.jakowski.Game", "lProvincesData3");
    }

    public List<?> provinceData4() {
        return list("aoc.kingdoms.lukasz.jakowski.Game", "lProvincesData4");
    }
}
