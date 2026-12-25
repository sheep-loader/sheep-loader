package sheep.api;

import sheep.api.action.Actions;
import sheep.api.core.EventBusImpl;
import sheep.api.core.ModConfig;
import sheep.api.core.Scheduler;
import sheep.api.core.SheepApiRuntime;
import sheep.api.event.EventBus;
import sheep.api.game.Army;
import sheep.api.game.Calendar;
import sheep.api.game.ContentLookup;
import sheep.api.game.Diplomacy;
import sheep.api.game.Economy;
import sheep.api.game.GameState;
import sheep.api.resource.ResourceManager;
import sheep.api.ui.Ui;
import sheep.api.hook.Hooks;
import sheep.api.ui.impl.UiRuntime;
import sheep.loader.api.LoaderContext;
import sheep.loader.api.ModInfo;
import sheep.loader.api.SheepLogger;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

/**
 * Public facade of the Sheep API mod. Available after the {@code sheep.api}
 * mod initializer has run (before the game window starts).
 */
public final class SheepApi {
    public static final String API_VERSION = "0.6.0";
    private static volatile SheepApiRuntime runtime;

    private SheepApi() {
    }

    public static void setRuntime(SheepApiRuntime rt) {
        runtime = rt;
    }

    private static SheepApiRuntime require() {
        SheepApiRuntime rt = runtime;
        if (rt == null) {
            throw new IllegalStateException("Sheep API is not initialized (is the sheep.api mod installed and enabled?)");
        }
        return rt;
    }

    public static EventBus events() {
        return require().eventsInternal();
    }

    public static Scheduler scheduler() {
        return require().schedulerInternal();
    }

    public static Path configDir() {
        return require().context().configDir();
    }

    public static ModConfig config(String fileName) {
        return ModConfig.load(configDir(), fileName);
    }

    public static String modId() {
        return require().context().mod().id();
    }

    public static boolean isModLoaded(String modId) {
        return require().context().isModLoaded(modId);
    }

    public static String loaderVersion() {
        return require().context().loader().loaderVersion();
    }

    public static String adapterId() {
        return require().context().loader().adapterId();
    }

    public static Path gameRoot() {
        return require().context().loader().gameRoot();
    }

    /** Read-only access to game date/time values. */
    public static Calendar calendar() {
        return Calendar.INSTANCE;
    }

    /** Read-only access to high-level game state. */
    public static GameState game() {
        return GameState.INSTANCE;
    }

    public static sheep.api.game.Civilization playerCivilization() {
        return sheep.api.game.Civilization.player();
    }

    public static sheep.api.game.Civilization civilization(int civId) {
        return sheep.api.game.Civilization.find(civId);
    }

    public static java.util.List<sheep.api.game.Civilization> civilizations() {
        return sheep.api.game.Civilization.all();
    }

    public static sheep.api.game.Province province(int provinceId) {
        return sheep.api.game.Province.find(provinceId);
    }

    public static java.util.List<sheep.api.game.Province> provinces() {
        return sheep.api.game.Province.all();
    }

    /** UI registry: custom overlays/screens, themes and native UI bridge. */
    public static Ui ui() {
        return UiRuntime.ui();
    }

    /** Programmatic gameplay actions (main thread only). */
    public static Actions actions() {
        return Actions.INSTANCE;
    }

    /** Loader hook subscriptions (same hooks that drive the typed events, plus onAny). */
    public static Hooks hooks() {
        return Hooks.INSTANCE;
    }

    /** Generic static content/definition tables access. */
    public static ContentLookup content() {
        return ContentLookup.INSTANCE;
    }

    public static Diplomacy diplomacy(int civId) {
        return Diplomacy.of(civId);
    }

    public static boolean atWar(int civA, int civB) {
        return Diplomacy.atWar(civA, civB);
    }

    public static boolean allied(int civA, int civB) {
        return Diplomacy.allied(civA, civB);
    }

    public static List<Army> armies() {
        return Army.all();
    }

    public static List<Army> armiesOf(int civId) {
        return Army.ofCiv(civId);
    }

    public static List<Army> playerArmies() {
        return Army.playerArmies();
    }

    public static Economy economy(int civId) {
        return Economy.of(civId);
    }

    public static ResourceManager resources() {
        return ResourceManager.INSTANCE;
    }

    public static List<ModInfo> mods() {
        List<ModInfo> list = require().context().loadedMods();
        return list == null ? Collections.<ModInfo>emptyList() : list;
    }

    public static ModInfo modInfo(String modId) {
        return require().context().modInfo(modId);
    }

    public static SheepLogger log() {
        return require().context().logger();
    }
}
