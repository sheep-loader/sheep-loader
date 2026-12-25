package sheep.api.game;

import sheep.api.core.GameReflect;
import sheep.api.raw.Raw;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Access to static game content/definition tables (buildings, technologies,
 * events, governments, religions, laws, units, scenarios) plus generic access
 * to arbitrary static List/Map fields. Typed wrappers expose common metadata
 * and {@code raw()} for full access.
 */
public final class ContentLookup {
    public static final ContentLookup INSTANCE = new ContentLookup();
    private static final String GAME = "aoc.kingdoms.lukasz.jakowski.Game";

    private ContentLookup() {
    }

    // ------------------------------------------------------------------
    // Generic table access
    // ------------------------------------------------------------------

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

    // ------------------------------------------------------------------
    // Raw lists (kept for compatibility and advanced use)
    // ------------------------------------------------------------------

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

    public List<?> eventsSiege() {
        return list("aoc.kingdoms.lukasz.events.EventsManager", "eventsSiege");
    }

    public List<?> eventsGlobalScenario() {
        return list("aoc.kingdoms.lukasz.events.EventsManager", "eventsGlobalScenario");
    }

    public List<?> eventsSiegeScenario() {
        return list("aoc.kingdoms.lukasz.events.EventsManager", "eventsSiegeScenario");
    }

    public List<?> civilizations() {
        return list(GAME, "lCivs");
    }

    public List<?> provinces() {
        return list(GAME, "lProvinces");
    }

    public List<?> provinceData() {
        return list(GAME, "lProvincesData");
    }

    public List<?> provinceData2() {
        return list(GAME, "lProvincesData2");
    }

    public List<?> provinceData3() {
        return list(GAME, "lProvincesData3");
    }

    public List<?> provinceData4() {
        return list(GAME, "lProvincesData4");
    }

    public List<?> provinceData5() {
        return list(GAME, "lProvincesData5");
    }

    public List<?> provinceData6() {
        return list(GAME, "lProvincesData6");
    }

    public List<?> provinceData7() {
        return list(GAME, "lProvincesData7");
    }

    public List<?> provinceData8() {
        return list(GAME, "lProvincesData8");
    }

    public List<?> provinceData9() {
        return list(GAME, "lProvincesData9");
    }

    public List<?> provinceData10() {
        return list(GAME, "lProvincesData10");
    }

    public List<?> provincePopulation() {
        return list(GAME, "lProvincesPopulation");
    }

    public List<?> laws() {
        return list("aoc.kingdoms.lukasz.map.LawsManager", "laws");
    }

    public List<?> unitTypes() {
        return list("aoc.kingdoms.lukasz.map.army.ArmyManager", "lUnitsTypes");
    }

    public List<?> armiesRaw() {
        return list("aoc.kingdoms.lukasz.map.army.ArmyManager", "lArmy");
    }

    public List<?> governmentsRaw() {
        Object mgr = GameReflect.staticField(GameReflect.cls(GAME), "ideologiesManager");
        Object v = GameReflect.instanceField(mgr, "lIdeologies");
        return v instanceof List ? (List<?>) v : null;
    }

    public List<?> religionsRaw() {
        Object mgr = GameReflect.staticField(GameReflect.cls(GAME), "religionManager");
        Object v = GameReflect.instanceField(mgr, "lReligions");
        return v instanceof List ? (List<?>) v : null;
    }

    public List<?> scenariosRaw() {
        Object ms = GameReflect.staticField(GameReflect.cls(GAME), "mapScenarios");
        Object v = GameReflect.instanceField(ms, "details");
        return v instanceof List ? (List<?>) v : null;
    }

    // ------------------------------------------------------------------
    // Typed content views
    // ------------------------------------------------------------------

    public List<BuildingType> buildingTypes() {
        List<?> raw = buildings();
        if (raw == null) return Collections.emptyList();
        List<BuildingType> out = new ArrayList<BuildingType>(raw.size());
        for (int i = 0; i < raw.size(); i++) {
            if (raw.get(i) != null) out.add(new BuildingType(i, raw.get(i)));
        }
        return Collections.unmodifiableList(out);
    }

    public BuildingType buildingById(int id) {
        List<?> raw = buildings();
        if (raw == null || id < 0 || id >= raw.size() || raw.get(id) == null) return null;
        return new BuildingType(id, raw.get(id));
    }

    public List<TechnologyType> technologyTypes() {
        List<?> raw = technologies();
        if (raw == null) return Collections.emptyList();
        List<TechnologyType> out = new ArrayList<TechnologyType>(raw.size());
        for (int i = 0; i < raw.size(); i++) {
            if (raw.get(i) != null) out.add(new TechnologyType(i, raw.get(i)));
        }
        return Collections.unmodifiableList(out);
    }

    public TechnologyType technologyById(int id) {
        List<TechnologyType> all = technologyTypes();
        for (TechnologyType t : all) {
            if (t.gameId() == id) return t;
        }
        for (TechnologyType t : all) {
            if (t.index() == id) return t;
        }
        return null;
    }

    public List<EventDefinition> eventDefinitions() {
        List<?> raw = events();
        if (raw == null) return Collections.emptyList();
        List<EventDefinition> out = new ArrayList<EventDefinition>(raw.size());
        for (Object item : raw) {
            if (item != null) out.add(new EventDefinition(item));
        }
        return Collections.unmodifiableList(out);
    }

    public EventDefinition eventById(String id) {
        if (id == null) return null;
        for (EventDefinition e : eventDefinitions()) {
            if (id.equals(e.id())) return e;
        }
        return null;
    }

    public List<GovernmentType> governments() {
        List<?> raw = governmentsRaw();
        if (raw == null) return Collections.emptyList();
        List<GovernmentType> out = new ArrayList<GovernmentType>(raw.size());
        for (int i = 0; i < raw.size(); i++) {
            if (raw.get(i) != null) out.add(new GovernmentType(i, raw.get(i)));
        }
        return Collections.unmodifiableList(out);
    }

    public GovernmentType governmentById(int id) {
        List<?> raw = governmentsRaw();
        if (raw == null || id < 0 || id >= raw.size() || raw.get(id) == null) return null;
        return new GovernmentType(id, raw.get(id));
    }

    public List<ReligionType> religions() {
        List<?> raw = religionsRaw();
        if (raw == null) return Collections.emptyList();
        List<ReligionType> out = new ArrayList<ReligionType>(raw.size());
        for (int i = 0; i < raw.size(); i++) {
            if (raw.get(i) != null) out.add(new ReligionType(i, raw.get(i)));
        }
        return Collections.unmodifiableList(out);
    }

    public ReligionType religionById(int id) {
        List<?> raw = religionsRaw();
        if (raw == null || id < 0 || id >= raw.size() || raw.get(id) == null) return null;
        return new ReligionType(id, raw.get(id));
    }

    public List<LawType> lawTypes() {
        List<?> raw = laws();
        if (raw == null) return Collections.emptyList();
        List<LawType> out = new ArrayList<LawType>(raw.size());
        for (int i = 0; i < raw.size(); i++) {
            if (raw.get(i) != null) out.add(new LawType(i, raw.get(i)));
        }
        return Collections.unmodifiableList(out);
    }

    public LawType lawById(int id) {
        List<?> raw = laws();
        if (raw == null || id < 0 || id >= raw.size() || raw.get(id) == null) return null;
        return new LawType(id, raw.get(id));
    }

    public List<UnitType> unitTypeList() {
        List<?> raw = unitTypes();
        if (raw == null) return Collections.emptyList();
        List<UnitType> out = new ArrayList<UnitType>(raw.size());
        for (int i = 0; i < raw.size(); i++) {
            if (raw.get(i) != null) out.add(new UnitType(i, raw.get(i)));
        }
        return Collections.unmodifiableList(out);
    }

    public UnitType unitTypeById(int id) {
        for (UnitType u : unitTypeList()) {
            if (u.id() == id) return u;
        }
        for (UnitType u : unitTypeList()) {
            if (u.raw() != null) {
                Object rawId = u.field("ID");
                if (rawId instanceof Number && ((Number) rawId).intValue() == id) return u;
            }
        }
        return null;
    }

    public List<ArmyType> armyTypes() {
        List<?> groups = armiesRaw();
        if (groups == null) return Collections.emptyList();
        List<ArmyType> out = new ArrayList<ArmyType>();
        for (int g = 0; g < groups.size(); g++) {
            Object group = groups.get(g);
            if (!(group instanceof List)) continue;
            List<?> units = (List<?>) group;
            for (int i = 0; i < units.size(); i++) {
                if (units.get(i) != null) out.add(new ArmyType(g, i, units.get(i)));
            }
        }
        return Collections.unmodifiableList(out);
    }

    public ArmyType armyType(int groupIndex, int index) {
        List<?> groups = armiesRaw();
        if (groups == null || groupIndex < 0 || groupIndex >= groups.size()) return null;
        Object group = groups.get(groupIndex);
        if (!(group instanceof List)) return null;
        List<?> units = (List<?>) group;
        if (index < 0 || index >= units.size() || units.get(index) == null) return null;
        return new ArmyType(groupIndex, index, units.get(index));
    }

    public List<ScenarioInfo> scenarios() {
        Object ms = GameReflect.staticField(GameReflect.cls(GAME), "mapScenarios");
        if (ms == null) return Collections.emptyList();
        Object tagsObj = GameReflect.instanceField(ms, "lScenarios_TagsList");
        Object detailsObj = GameReflect.instanceField(ms, "details");
        List<?> tags = tagsObj instanceof List ? (List<?>) tagsObj : null;
        List<?> details = detailsObj instanceof List ? (List<?>) detailsObj : null;
        if (details == null) return Collections.emptyList();
        List<ScenarioInfo> out = new ArrayList<ScenarioInfo>(details.size());
        for (int i = 0; i < details.size(); i++) {
            if (details.get(i) == null) continue;
            String tag = tags != null && i < tags.size() && tags.get(i) != null ? String.valueOf(tags.get(i)) : "";
            out.add(new ScenarioInfo(tag, details.get(i)));
        }
        return Collections.unmodifiableList(out);
    }

    public ScenarioInfo scenarioByTag(String tag) {
        if (tag == null) return null;
        for (ScenarioInfo s : scenarios()) {
            if (tag.equalsIgnoreCase(s.tag())) return s;
        }
        return null;
    }
}
