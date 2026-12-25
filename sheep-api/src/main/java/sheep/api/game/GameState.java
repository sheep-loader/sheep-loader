package sheep.api.game;

import sheep.api.core.GameReflect;

/** Read-only game state probes. Main thread only. */
public final class GameState {
    public static final GameState INSTANCE = new GameState();

    private GameState() {
    }

    /** True when the main menu view is currently active. */
    public boolean inMainMenu() {
        Object mm = GameReflect.staticField(GameReflect.cls("aoc.kingdoms.lukasz.jakowski.Game"), "menuManager");
        if (mm == null) {
            return false;
        }
        try {
            int view = ((Number) mm.getClass().getMethod("getViewID").invoke(mm)).intValue();
            int mainMenu = ((Number) mm.getClass().getField("MAINMENU").get(mm)).intValue();
            return view == mainMenu;
        } catch (Throwable t) {
            return false;
        }
    }

    public int currentViewId() {
        Object mm = GameReflect.staticField(GameReflect.cls("aoc.kingdoms.lukasz.jakowski.Game"), "menuManager");
        if (mm == null) {
            return -1;
        }
        try {
            return ((Number) mm.getClass().getMethod("getViewID").invoke(mm)).intValue();
        } catch (Throwable t) {
            return -1;
        }
    }

    public int scenarioId() {
        return GameReflect.intField(GameReflect.cls("aoc.kingdoms.lukasz.jakowski.Game"), "scenarioID", -1);
    }

    public int difficultyId() {
        return GameReflect.intField(GameReflect.cls("aoc.kingdoms.lukasz.jakowski.Game"), "difficultyID", -1);
    }

    public boolean sandbox() {
        return GameReflect.booleanField(GameReflect.cls("aoc.kingdoms.lukasz.jakowski.Game"), "SANDBOX", false);
    }

    public boolean spectatorMode() {
        return GameReflect.booleanField(GameReflect.cls("aoc.kingdoms.lukasz.jakowski.Game"), "SPECTATOR_MODE", false);
    }

    public boolean fogOfWar() {
        return GameReflect.booleanField(GameReflect.cls("aoc.kingdoms.lukasz.jakowski.Game"), "FOG_OF_WAR", false);
    }

    public int playerCivId() {
        Object player = GameReflect.staticField(GameReflect.cls("aoc.kingdoms.lukasz.jakowski.Game"), "player");
        return player == null ? -1 : GameReflect.intField(player, "iCivID", -1);
    }

    /** True when a scenario/save has been loaded and the player exists. */
    public boolean inGame() {
        Object player = GameReflect.staticField(GameReflect.cls("aoc.kingdoms.lukasz.jakowski.Game"), "player");
        if (player == null) {
            return false;
        }
        Object map = GameReflect.staticField(GameReflect.cls("aoc.kingdoms.lukasz.jakowski.Game"), "map");
        return map != null && currentViewId() >= 0 && !inMainMenu();
    }
}
