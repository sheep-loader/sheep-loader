package sheep.api.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Stable screen ids mapped to native MenuManager view constants. */
public final class ScreenIds {
    private static final List<ScreenId> ALL = new ArrayList<ScreenId>();
    private static final Map<String, ScreenId> BY_FIELD = new LinkedHashMap<String, ScreenId>();

    public static final ScreenId AGE_OF_CHAOS = nativeId("age_of_chaos", "AGE_OF_CHAOS");
    public static final ScreenId ANIMATION_TIME = nativeId("animation_time", "ANIMATION_TIME");
    public static final ScreenId CLOUDS_MENU = nativeId("clouds_menu", "CLOUDS_MENU");
    public static final ScreenId CREATE_CIV = nativeId("create_civ", "CREATE_CIV");
    public static final ScreenId CREATE_CIV_FLAG = nativeId("create_civ_flag", "CREATE_CIV_FLAG");
    public static final ScreenId CREATE_CIV_GROUP = nativeId("create_civ_group", "CREATE_CIV_GROUP");
    public static final ScreenId CREATE_CIV_RELIGION = nativeId("create_civ_religion", "CREATE_CIV_RELIGION");
    public static final ScreenId EDITOR = nativeId("editor", "EDITOR");
    public static final ScreenId EDITOR_GAMECIVS = nativeId("editor_gamecivs", "EDITOR_GAMECIVS");
    public static final ScreenId EDITOR_GAMECIVS_EDIT = nativeId("editor_gamecivs_edit", "EDITOR_GAMECIVS_EDIT");
    public static final ScreenId EDITOR_GAMECIVS_EDIT_GROUP = nativeId("editor_gamecivs_edit_group", "EDITOR_GAMECIVS_EDIT_GROUP");
    public static final ScreenId EDITOR_GAMECIVS_EDIT_RELIGION = nativeId("editor_gamecivs_edit_religion", "EDITOR_GAMECIVS_EDIT_RELIGION");
    public static final ScreenId EDITOR_MAPS = nativeId("editor_maps", "EDITOR_MAPS");
    public static final ScreenId EDITOR_MAPS_EDIT = nativeId("editor_maps_edit", "EDITOR_MAPS_EDIT");
    public static final ScreenId EDITOR_MAPS_EDIT_ARMY_POSITION = nativeId("editor_maps_edit_army_position", "EDITOR_MAPS_EDIT_ARMY_POSITION");
    public static final ScreenId EDITOR_MAPS_EDIT_CIV_SELECT = nativeId("editor_maps_edit_civ_select", "EDITOR_MAPS_EDIT_CIV_SELECT");
    public static final ScreenId EDITOR_MAPS_EDIT_CONTINENTS = nativeId("editor_maps_edit_continents", "EDITOR_MAPS_EDIT_CONTINENTS");
    public static final ScreenId EDITOR_MAPS_EDIT_ECONOMY = nativeId("editor_maps_edit_economy", "EDITOR_MAPS_EDIT_ECONOMY");
    public static final ScreenId EDITOR_MAPS_EDIT_FORMABLE_CIV = nativeId("editor_maps_edit_formable_civ", "EDITOR_MAPS_EDIT_FORMABLE_CIV");
    public static final ScreenId EDITOR_MAPS_EDIT_FORMABLE_CIVS = nativeId("editor_maps_edit_formable_civs", "EDITOR_MAPS_EDIT_FORMABLE_CIVS");
    public static final ScreenId EDITOR_MAPS_EDIT_GEO_REGION = nativeId("editor_maps_edit_geo_region", "EDITOR_MAPS_EDIT_GEO_REGION");
    public static final ScreenId EDITOR_MAPS_EDIT_GROWTH_RATE = nativeId("editor_maps_edit_growth_rate", "EDITOR_MAPS_EDIT_GROWTH_RATE");
    public static final ScreenId EDITOR_MAPS_EDIT_LINES = nativeId("editor_maps_edit_lines", "EDITOR_MAPS_EDIT_LINES");
    public static final ScreenId EDITOR_MAPS_EDIT_OPTIMIZATION_REGIONS = nativeId("editor_maps_edit_optimization_regions", "EDITOR_MAPS_EDIT_OPTIMIZATION_REGIONS");
    public static final ScreenId EDITOR_MAPS_EDIT_PORT_POSITION = nativeId("editor_maps_edit_port_position", "EDITOR_MAPS_EDIT_PORT_POSITION");
    public static final ScreenId EDITOR_MAPS_EDIT_PROVINCE_CONNECTIONS = nativeId("editor_maps_edit_province_connections", "EDITOR_MAPS_EDIT_PROVINCE_CONNECTIONS");
    public static final ScreenId EDITOR_MAPS_EDIT_PROVINCE_NAMES = nativeId("editor_maps_edit_province_names", "EDITOR_MAPS_EDIT_PROVINCE_NAMES");
    public static final ScreenId EDITOR_MAPS_EDIT_RESOURCE = nativeId("editor_maps_edit_resource", "EDITOR_MAPS_EDIT_RESOURCE");
    public static final ScreenId EDITOR_MAPS_EDIT_SEA_PROVINCES = nativeId("editor_maps_edit_sea_provinces", "EDITOR_MAPS_EDIT_SEA_PROVINCES");
    public static final ScreenId EDITOR_MAPS_EDIT_SUGGESTED_CIVILIZATIONS = nativeId("editor_maps_edit_suggested_civilizations", "EDITOR_MAPS_EDIT_SUGGESTED_CIVILIZATIONS");
    public static final ScreenId EDITOR_MAPS_EDIT_TEMPLATES = nativeId("editor_maps_edit_templates", "EDITOR_MAPS_EDIT_TEMPLATES");
    public static final ScreenId EDITOR_MAPS_EDIT_TERRAIN = nativeId("editor_maps_edit_terrain", "EDITOR_MAPS_EDIT_TERRAIN");
    public static final ScreenId EDITOR_MAPS_EDIT_WAVES = nativeId("editor_maps_edit_waves", "EDITOR_MAPS_EDIT_WAVES");
    public static final ScreenId EDITOR_SCENARIOS_LIST = nativeId("editor_scenarios_list", "EDITOR_SCENARIOS_LIST");
    public static final ScreenId EDITOR_SELECT_PROVINCES = nativeId("editor_select_provinces", "EDITOR_SELECT_PROVINCES");
    public static final ScreenId GAME_LOST = nativeId("game_lost", "GAME_LOST");
    public static final ScreenId IN_GAME = nativeId("in_game", "IN_GAME");
    public static final ScreenId IN_GAME_ADVISOR_RECRUIT = nativeId("in_game_advisor_recruit", "IN_GAME_ADVISOR_RECRUIT");
    public static final ScreenId IN_GAME_ARMIES = nativeId("in_game_armies", "IN_GAME_ARMIES");
    public static final ScreenId IN_GAME_BATTLE = nativeId("in_game_battle", "IN_GAME_BATTLE");
    public static final ScreenId IN_GAME_BATTLE_ARMY = nativeId("in_game_battle_army", "IN_GAME_BATTLE_ARMY");
    public static final ScreenId IN_GAME_BATTLE_ARMY_DEFENDERS = nativeId("in_game_battle_army_defenders", "IN_GAME_BATTLE_ARMY_DEFENDERS");
    public static final ScreenId IN_GAME_BATTLE_FULL = nativeId("in_game_battle_full", "IN_GAME_BATTLE_FULL");
    public static final ScreenId IN_GAME_BATTLE_FULL_EMPTY = nativeId("in_game_battle_full_empty", "IN_GAME_BATTLE_FULL_EMPTY");
    public static final ScreenId IN_GAME_BUDGET = nativeId("in_game_budget", "IN_GAME_BUDGET");
    public static final ScreenId IN_GAME_BUILDINGS = nativeId("in_game_buildings", "IN_GAME_BUILDINGS");
    public static final ScreenId IN_GAME_BUILDINGS_GROUP_0 = nativeId("in_game_buildings_group_0", "IN_GAME_BUILDINGS_GROUP_0");
    public static final ScreenId IN_GAME_BUILDINGS_GROUP_1 = nativeId("in_game_buildings_group_1", "IN_GAME_BUILDINGS_GROUP_1");
    public static final ScreenId IN_GAME_BUILDINGS_GROUP_2 = nativeId("in_game_buildings_group_2", "IN_GAME_BUILDINGS_GROUP_2");
    public static final ScreenId IN_GAME_BUILDINGS_GROUP_3 = nativeId("in_game_buildings_group_3", "IN_GAME_BUILDINGS_GROUP_3");
    public static final ScreenId IN_GAME_CHOOSE_TECHNOLOGY = nativeId("in_game_choose_technology", "IN_GAME_CHOOSE_TECHNOLOGY");
    public static final ScreenId IN_GAME_CIV = nativeId("in_game_civ", "IN_GAME_CIV");
    public static final ScreenId IN_GAME_CIV_BONUSES = nativeId("in_game_civ_bonuses", "IN_GAME_CIV_BONUSES");
    public static final ScreenId IN_GAME_CONSOLE = nativeId("in_game_console", "IN_GAME_CONSOLE");
    public static final ScreenId IN_GAME_COURT = nativeId("in_game_court", "IN_GAME_COURT");
    public static final ScreenId IN_GAME_COURT_OPTIONS = nativeId("in_game_court_options", "IN_GAME_COURT_OPTIONS");
    public static final ScreenId IN_GAME_COURT_OPTIONS2 = nativeId("in_game_court_options2", "IN_GAME_COURT_OPTIONS2");
    public static final ScreenId IN_GAME_CURRENT_SITUATION = nativeId("in_game_current_situation", "IN_GAME_CURRENT_SITUATION");
    public static final ScreenId IN_GAME_DISBAND_UNITS = nativeId("in_game_disband_units", "IN_GAME_DISBAND_UNITS");
    public static final ScreenId IN_GAME_ESCAPE = nativeId("in_game_escape", "IN_GAME_ESCAPE");
    public static final ScreenId IN_GAME_ESCAPE_EMPTY = nativeId("in_game_escape_empty", "IN_GAME_ESCAPE_EMPTY");
    public static final ScreenId IN_GAME_EVENT = nativeId("in_game_event", "IN_GAME_EVENT");
    public static final ScreenId IN_GAME_GENERAL_RECRUIT = nativeId("in_game_general_recruit", "IN_GAME_GENERAL_RECRUIT");
    public static final ScreenId IN_GAME_GENERALS = nativeId("in_game_generals", "IN_GAME_GENERALS");
    public static final ScreenId IN_GAME_GOODS = nativeId("in_game_goods", "IN_GAME_GOODS");
    public static final ScreenId IN_GAME_GOODS_CIV = nativeId("in_game_goods_civ", "IN_GAME_GOODS_CIV");
    public static final ScreenId IN_GAME_GOODS_EMPTY = nativeId("in_game_goods_empty", "IN_GAME_GOODS_EMPTY");
    public static final ScreenId IN_GAME_HIDE_UI = nativeId("in_game_hide_ui", "IN_GAME_HIDE_UI");
    public static final ScreenId IN_GAME_INFO = nativeId("in_game_info", "IN_GAME_INFO");
    public static final ScreenId IN_GAME_LEGACIES = nativeId("in_game_legacies", "IN_GAME_LEGACIES");
    public static final ScreenId IN_GAME_LEGACIES_EMPTY = nativeId("in_game_legacies_empty", "IN_GAME_LEGACIES_EMPTY");
    public static final ScreenId IN_GAME_LEGACIES_INFO = nativeId("in_game_legacies_info", "IN_GAME_LEGACIES_INFO");
    public static final ScreenId IN_GAME_MAPMODES = nativeId("in_game_mapmodes", "IN_GAME_MAPMODES");
    public static final ScreenId IN_GAME_MESSAGES = nativeId("in_game_messages", "IN_GAME_MESSAGES");
    public static final ScreenId IN_GAME_NOTIFICATION = nativeId("in_game_notification", "IN_GAME_NOTIFICATION");
    public static final ScreenId IN_GAME_NUKES = nativeId("in_game_nukes", "IN_GAME_NUKES");
    public static final ScreenId IN_GAME_PEACE = nativeId("in_game_peace", "IN_GAME_PEACE");
    public static final ScreenId IN_GAME_POP_UP = nativeId("in_game_pop_up", "IN_GAME_POP_UP");
    public static final ScreenId IN_GAME_PROVINCE_ARMY = nativeId("in_game_province_army", "IN_GAME_PROVINCE_ARMY");
    public static final ScreenId IN_GAME_PROVINCE_ARMY_MOVE = nativeId("in_game_province_army_move", "IN_GAME_PROVINCE_ARMY_MOVE");
    public static final ScreenId IN_GAME_PROVINCE_ARMY_TOP_BAR = nativeId("in_game_province_army_top_bar", "IN_GAME_PROVINCE_ARMY_TOP_BAR");
    public static final ScreenId IN_GAME_PROVINCE_ARMY_UNITS = nativeId("in_game_province_army_units", "IN_GAME_PROVINCE_ARMY_UNITS");
    public static final ScreenId IN_GAME_PROVINCE_BONUSES = nativeId("in_game_province_bonuses", "IN_GAME_PROVINCE_BONUSES");
    public static final ScreenId IN_GAME_PROVINCE_INFO = nativeId("in_game_province_info", "IN_GAME_PROVINCE_INFO");
    public static final ScreenId IN_GAME_PROVINCE_INFO_ARMY = nativeId("in_game_province_info_army", "IN_GAME_PROVINCE_INFO_ARMY");
    public static final ScreenId IN_GAME_PROVINCE_INFO_BUILDINGS = nativeId("in_game_province_info_buildings", "IN_GAME_PROVINCE_INFO_BUILDINGS");
    public static final ScreenId IN_GAME_RECRUIT_ARMY = nativeId("in_game_recruit_army", "IN_GAME_RECRUIT_ARMY");
    public static final ScreenId IN_GAME_RECRUIT_ARMY_BATTLEFIELD = nativeId("in_game_recruit_army_battlefield", "IN_GAME_RECRUIT_ARMY_BATTLEFIELD");
    public static final ScreenId IN_GAME_REORGANIZE_UNITS = nativeId("in_game_reorganize_units", "IN_GAME_REORGANIZE_UNITS");
    public static final ScreenId IN_GAME_RIGHT = nativeId("in_game_right", "IN_GAME_RIGHT");
    public static final ScreenId IN_GAME_RIGHT_QUEUE = nativeId("in_game_right_queue", "IN_GAME_RIGHT_QUEUE");
    public static final ScreenId IN_GAME_SAVE_GAME = nativeId("in_game_save_game", "IN_GAME_SAVE_GAME");
    public static final ScreenId IN_GAME_SELECT_CIVILIZATIONS = nativeId("in_game_select_civilizations", "IN_GAME_SELECT_CIVILIZATIONS");
    public static final ScreenId IN_GAME_SELECT_CIVILIZATIONS_LIST = nativeId("in_game_select_civilizations_list", "IN_GAME_SELECT_CIVILIZATIONS_LIST");
    public static final ScreenId IN_GAME_SIEGE = nativeId("in_game_siege", "IN_GAME_SIEGE");
    public static final ScreenId IN_GAME_TAKE_LOAN = nativeId("in_game_take_loan", "IN_GAME_TAKE_LOAN");
    public static final ScreenId IN_GAME_TAKE_LOAN_REPAY = nativeId("in_game_take_loan_repay", "IN_GAME_TAKE_LOAN_REPAY");
    public static final ScreenId IN_GAME_TECHNOLOGY_TREE = nativeId("in_game_technology_tree", "IN_GAME_TECHNOLOGY_TREE");
    public static final ScreenId IN_GAME_TECHNOLOGY_TREE_EMPTY = nativeId("in_game_technology_tree_empty", "IN_GAME_TECHNOLOGY_TREE_EMPTY");
    public static final ScreenId IN_GAME_WAR = nativeId("in_game_war", "IN_GAME_WAR");
    public static final ScreenId IN_GAME_WARS = nativeId("in_game_wars", "IN_GAME_WARS");
    public static final ScreenId IN_GAME_WONDER = nativeId("in_game_wonder", "IN_GAME_WONDER");
    public static final ScreenId INIT_GAME_MENU = nativeId("init_game_menu", "INIT_GAME_MENU");
    public static final ScreenId INIT_GAME_MENU_LANGUAGE = nativeId("init_game_menu_language", "INIT_GAME_MENU_LANGUAGE");
    public static final ScreenId INIT_GAME_MENU_SELECT_MAP = nativeId("init_game_menu_select_map", "INIT_GAME_MENU_SELECT_MAP");
    public static final ScreenId LOAD_GAME = nativeId("load_game", "LOAD_GAMES_LIST");
    public static final ScreenId LOAD_STUFF = nativeId("load_stuff", "LOAD_STUFF");
    public static final ScreenId MAIN_MENU = nativeId("main_menu", "MAINMENU");
    public static final ScreenId MAIN_MENU_STATS = nativeId("main_menu_stats", "MAINMENU_STATS");
    public static final ScreenId MANAGE_MODS = nativeId("manage_mods", "MANAGE_MODS");
    public static final ScreenId MULTIPLAYER = nativeId("multiplayer", "MULTIPLAYER");
    public static final ScreenId MULTIPLAYER_CREATE_LOBBY = nativeId("multiplayer_create_lobby", "MULTIPLAYER_CREATE_LOBBY");
    public static final ScreenId MULTIPLAYER_LOBBY = nativeId("multiplayer_lobby", "MULTIPLAYER_LOBBY");
    public static final ScreenId NEW_GAME = nativeId("new_game", "NEW_GAME");
    public static final ScreenId NEW_GAME_ADD_CIV = nativeId("new_game_add_civ", "NEW_GAME_ADD_CIV");
    public static final ScreenId NEW_GAME_ADD_CIV_GOV = nativeId("new_game_add_civ_gov", "NEW_GAME_ADD_CIV_GOV");
    public static final ScreenId NEW_GAME_ADD_CIV_SELECT = nativeId("new_game_add_civ_select", "NEW_GAME_ADD_CIV_SELECT");
    public static final ScreenId NEW_GAME_ADD_CIV_SELECT_LIST = nativeId("new_game_add_civ_select_list", "NEW_GAME_ADD_CIV_SELECT_LIST");
    public static final ScreenId NEW_GAME_ADD_CIV_TECH = nativeId("new_game_add_civ_tech", "NEW_GAME_ADD_CIV_TECH");
    public static final ScreenId NEW_GAME_CIV = nativeId("new_game_civ", "NEW_GAME_CIV");
    public static final ScreenId NEW_GAME_FLAGS = nativeId("new_game_flags", "NEW_GAME_FLAGS");
    public static final ScreenId NEW_GAME_SETTINGS = nativeId("new_game_settings", "NEW_GAME_SETTINGS");
    public static final ScreenId PRINT_A_MAP = nativeId("print_a_map", "PRINT_A_MAP");
    public static final ScreenId SCENARIO_ALLIANCES = nativeId("scenario_alliances", "SCENARIO_ALLIANCES");
    public static final ScreenId SCENARIO_ARMIES = nativeId("scenario_armies", "SCENARIO_ARMIES");
    public static final ScreenId SCENARIO_ASSIGN = nativeId("scenario_assign", "SCENARIO_ASSIGN");
    public static final ScreenId SCENARIO_ASSIGN_CIVS = nativeId("scenario_assign_civs", "SCENARIO_ASSIGN_CIVS");
    public static final ScreenId SCENARIO_ASSIGN_IN_GAME = nativeId("scenario_assign_in_game", "SCENARIO_ASSIGN_IN_GAME");
    public static final ScreenId SCENARIO_ASSIGN_IN_GAME_CIVS = nativeId("scenario_assign_in_game_civs", "SCENARIO_ASSIGN_IN_GAME_CIVS");
    public static final ScreenId SCENARIO_BUILDINGS = nativeId("scenario_buildings", "SCENARIO_BUILDINGS");
    public static final ScreenId SCENARIO_CALENDAR = nativeId("scenario_calendar", "SCENARIO_CALENDAR");
    public static final ScreenId SCENARIO_CIVILIZATIONS = nativeId("scenario_civilizations", "SCENARIO_CIVILIZATIONS");
    public static final ScreenId SCENARIO_CIVILIZATIONS_LIST = nativeId("scenario_civilizations_list", "SCENARIO_CIVILIZATIONS_LIST");
    public static final ScreenId SCENARIO_CIVILIZATIONS_TEMPLATES = nativeId("scenario_civilizations_templates", "SCENARIO_CIVILIZATIONS_TEMPLATES");
    public static final ScreenId SCENARIO_CORES = nativeId("scenario_cores", "SCENARIO_CORES");
    public static final ScreenId SCENARIO_CORES_LIST = nativeId("scenario_cores_list", "SCENARIO_CORES_LIST");
    public static final ScreenId SCENARIO_CORES_LIST_IN_PROVINCE = nativeId("scenario_cores_list_in_province", "SCENARIO_CORES_LIST_IN_PROVINCE");
    public static final ScreenId SCENARIO_CREATE_ALLIANCE = nativeId("scenario_create_alliance", "SCENARIO_CREATE_ALLIANCE");
    public static final ScreenId SCENARIO_CREATE_ALLIANCE_EDIT = nativeId("scenario_create_alliance_edit", "SCENARIO_CREATE_ALLIANCE_EDIT");
    public static final ScreenId SCENARIO_DECLARE_WAR = nativeId("scenario_declare_war", "SCENARIO_DECLARE_WAR");
    public static final ScreenId SCENARIO_DEFENSIVE = nativeId("scenario_defensive", "SCENARIO_DEFENSIVE");
    public static final ScreenId SCENARIO_ECONOMY = nativeId("scenario_economy", "SCENARIO_ECONOMY");
    public static final ScreenId SCENARIO_GOVERNMENT = nativeId("scenario_government", "SCENARIO_GOVERNMENT");
    public static final ScreenId SCENARIO_GUARANTEE = nativeId("scenario_guarantee", "SCENARIO_GUARANTEE");
    public static final ScreenId SCENARIO_MILITARY_ACCESS = nativeId("scenario_military_access", "SCENARIO_MILITARY_ACCESS");
    public static final ScreenId SCENARIO_NON_AGGRESSION = nativeId("scenario_non_aggression", "SCENARIO_NON_AGGRESSION");
    public static final ScreenId SCENARIO_POPULATION = nativeId("scenario_population", "SCENARIO_POPULATION");
    public static final ScreenId SCENARIO_PREVIEW = nativeId("scenario_preview", "SCENARIO_PREVIEW");
    public static final ScreenId SCENARIO_RELATIONS = nativeId("scenario_relations", "SCENARIO_RELATIONS");
    public static final ScreenId SCENARIO_RELIGION = nativeId("scenario_religion", "SCENARIO_RELIGION");
    public static final ScreenId SCENARIO_RELIGION_LIST = nativeId("scenario_religion_list", "SCENARIO_RELIGION_LIST");
    public static final ScreenId SCENARIOS = nativeId("scenarios", "SCENARIOS");
    public static final ScreenId SCENARIOS_CAMPAIGN = nativeId("scenarios_campaign", "SCENARIOS_CAMPAIGN");
    public static final ScreenId SCENARIO_SETTINGS = nativeId("scenario_settings", "SCENARIO_SETTINGS");
    public static final ScreenId SCENARIO_TECHNOLOGIES = nativeId("scenario_technologies", "SCENARIO_TECHNOLOGIES");
    public static final ScreenId SCENARIO_TECHNOLOGIES_CIVS = nativeId("scenario_technologies_civs", "SCENARIO_TECHNOLOGIES_CIVS");
    public static final ScreenId SCENARIO_TRUCES = nativeId("scenario_truces", "SCENARIO_TRUCES");
    public static final ScreenId SCENARIO_VASSALS = nativeId("scenario_vassals", "SCENARIO_VASSALS");
    public static final ScreenId SCENARIO_WASTELAND = nativeId("scenario_wasteland", "SCENARIO_WASTELAND");
    public static final ScreenId SCENARIO_WASTELAND_CONTINENTS = nativeId("scenario_wasteland_continents", "SCENARIO_WASTELAND_CONTINENTS");
    public static final ScreenId SETTINGS = nativeId("settings", "SETTINGS");
    public static final ScreenId SETTINGS_RESOLUTION = nativeId("settings_resolution", "SETTINGS_RESOLUTION");
    public static final ScreenId SETTINGS_UI = nativeId("settings_ui", "SETTINGS_UI");
    public static final ScreenId WAR_ANIMATION_TIME = nativeId("war_animation_time", "WAR_ANIMATION_TIME");
    public static final ScreenId WORKSHOP = nativeId("workshop", "WORKSHOP");

    private ScreenIds() {
    }

    private static ScreenId nativeId(String id, String menuManagerField) {
        ScreenId sid = new ScreenId(id, menuManagerField);
        ALL.add(sid);
        BY_FIELD.put(menuManagerField, sid);
        return sid;
    }

    public static List<ScreenId> all() {
        return Collections.unmodifiableList(ALL);
    }

    /** Looks up a native screen id by its MenuManager field name, or null. */
    public static ScreenId byNativeField(String menuManagerField) {
        return menuManagerField == null ? null : BY_FIELD.get(menuManagerField);
    }
}
