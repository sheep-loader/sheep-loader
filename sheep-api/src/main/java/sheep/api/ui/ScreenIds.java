package sheep.api.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Stable screen ids mapped to native MenuManager view constants. */
public final class ScreenIds {
    private static final List<ScreenId> ALL = new ArrayList<ScreenId>();

    public static final ScreenId MAIN_MENU = nativeId("main_menu", "MAINMENU");
    public static final ScreenId MAIN_MENU_STATS = nativeId("main_menu_stats", "MAINMENU_STATS");
    public static final ScreenId NEW_GAME = nativeId("new_game", "NEW_GAME");
    public static final ScreenId NEW_GAME_CIV = nativeId("new_game_civ", "NEW_GAME_CIV");
    public static final ScreenId NEW_GAME_SETTINGS = nativeId("new_game_settings", "NEW_GAME_SETTINGS");
    public static final ScreenId SCENARIOS = nativeId("scenarios", "SCENARIOS");
    public static final ScreenId SCENARIOS_CAMPAIGN = nativeId("scenarios_campaign", "SCENARIOS_CAMPAIGN");
    public static final ScreenId LOAD_GAME = nativeId("load_game", "LOAD_GAMES_LIST");
    public static final ScreenId SETTINGS = nativeId("settings", "SETTINGS");
    public static final ScreenId WORKSHOP = nativeId("workshop", "WORKSHOP");
    public static final ScreenId MANAGE_MODS = nativeId("manage_mods", "MANAGE_MODS");
    public static final ScreenId IN_GAME = nativeId("in_game", "IN_GAME");
    public static final ScreenId IN_GAME_MAPMODES = nativeId("in_game_mapmodes", "IN_GAME_MAPMODES");
    public static final ScreenId IN_GAME_PROVINCE_ARMY = nativeId("in_game_province_army", "IN_GAME_PROVINCE_ARMY");
    public static final ScreenId IN_GAME_ESCAPE = nativeId("in_game_escape", "IN_GAME_ESCAPE");
    public static final ScreenId IN_GAME_RECRUIT_ARMY = nativeId("in_game_recruit_army", "IN_GAME_RECRUIT_ARMY");
    public static final ScreenId IN_GAME_GENERALS = nativeId("in_game_generals", "IN_GAME_GENERALS");
    public static final ScreenId IN_GAME_BUILDINGS = nativeId("in_game_buildings", "IN_GAME_BUILDINGS");
    public static final ScreenId IN_GAME_ARMIES = nativeId("in_game_armies", "IN_GAME_ARMIES");
    public static final ScreenId IN_GAME_CIV = nativeId("in_game_civ", "IN_GAME_CIV");
    public static final ScreenId IN_GAME_COURT = nativeId("in_game_court", "IN_GAME_COURT");
    public static final ScreenId IN_GAME_TECHNOLOGY_TREE = nativeId("in_game_technology_tree", "IN_GAME_TECHNOLOGY_TREE");
    public static final ScreenId IN_GAME_BUDGET = nativeId("in_game_budget", "IN_GAME_BUDGET");
    public static final ScreenId IN_GAME_EVENT = nativeId("in_game_event", "IN_GAME_EVENT");
    public static final ScreenId IN_GAME_CURRENT_SITUATION = nativeId("in_game_current_situation", "IN_GAME_CURRENT_SITUATION");
    public static final ScreenId IN_GAME_MESSAGES = nativeId("in_game_messages", "IN_GAME_MESSAGES");
    public static final ScreenId IN_GAME_WARS = nativeId("in_game_wars", "IN_GAME_WARS");
    public static final ScreenId IN_GAME_WAR = nativeId("in_game_war", "IN_GAME_WAR");
    public static final ScreenId IN_GAME_PEACE = nativeId("in_game_peace", "IN_GAME_PEACE");
    public static final ScreenId IN_GAME_SAVE_GAME = nativeId("in_game_save_game", "IN_GAME_SAVE_GAME");
    public static final ScreenId IN_GAME_CONSOLE = nativeId("in_game_console", "IN_GAME_CONSOLE");
    public static final ScreenId IN_GAME_PROVINCE_INFO = nativeId("in_game_province_info", "IN_GAME_PROVINCE_INFO");
    public static final ScreenId IN_GAME_GOODS = nativeId("in_game_goods", "IN_GAME_GOODS");
    public static final ScreenId IN_GAME_LEGACIES = nativeId("in_game_legacies", "IN_GAME_LEGACIES");
    public static final ScreenId IN_GAME_INFO = nativeId("in_game_info", "IN_GAME_INFO");
    public static final ScreenId GAME_LOST = nativeId("game_lost", "GAME_LOST");
    public static final ScreenId EDITOR = nativeId("editor", "EDITOR");
    public static final ScreenId SCENARIO_PREVIEW = nativeId("scenario_preview", "SCENARIO_PREVIEW");

    private ScreenIds() {
    }

    private static ScreenId nativeId(String id, String menuManagerField) {
        ScreenId sid = new ScreenId(id, menuManagerField);
        ALL.add(sid);
        return sid;
    }

    public static List<ScreenId> all() {
        return Collections.unmodifiableList(ALL);
    }
}
