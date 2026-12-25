package sheep.api.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sheep.api.SheepApi;
import sheep.api.action.Actions;
import sheep.api.event.ArmyMoveOrderedEvent;
import sheep.api.event.GameHookEvent;
import sheep.api.event.DiplomacyActionEvent;
import sheep.api.event.LoadGameEvent;
import sheep.api.event.MenuCloseEvent;
import sheep.api.event.MenuOpenEvent;
import sheep.api.event.NativeElementClickEvent;
import sheep.api.event.PeaceMadeEvent;
import sheep.api.event.SaveGameEvent;
import sheep.api.event.SaveLoadedEvent;
import sheep.api.event.ScenarioLoadedEvent;
import sheep.api.event.NewGameStartedEvent;
import sheep.api.event.TurnEndEvent;
import sheep.api.event.TurnStartEvent;
import sheep.api.event.WarDeclaredEvent;
import sheep.api.hook.Hooks;
import sheep.api.raw.Raw;
import sheep.api.ui.NativeElement;
import sheep.api.i18n.Localization;
import sheep.api.resource.ResourceManager;
import sheep.api.ui.ScreenIds;
import sheep.loader.api.GameHooks;
import sheep.loader.api.LoaderContext;
import sheep.loader.api.LoaderInfo;
import sheep.loader.api.ModInfo;
import sheep.loader.api.SheepLogger;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ApiFeaturesTest {
    @TempDir
    Path tmp;

    private static final class SilentLogger implements SheepLogger {
        @Override public void info(String message) {}
        @Override public void warn(String message) {}
        @Override public void error(String message) {}
        @Override public void error(String message, Throwable cause) {}
        @Override public String toString() { return "test"; }
    }

    private LoaderContext fakeContext() {
        final ModInfo mod = new ModInfo("sheep.api", "Sheep API", "test", tmp, true);
        final LoaderInfo loader = new LoaderInfo() {
            @Override public String loaderVersion() { return "test"; }
            @Override public String adapterId() { return "test-adapter"; }
            @Override public String gameVersion() { return "test-game"; }
            @Override public Path gameRoot() { return tmp; }
            @Override public Path sheepHome() { return tmp; }
        };
        return new LoaderContext() {
            @Override public ModInfo mod() { return mod; }
            @Override public SheepLogger logger() { return new SilentLogger(); }
            @Override public Path configDir() { return tmp.resolve("config"); }
            @Override public LoaderInfo loader() { return loader; }
            @Override public void runOnMainThread(Runnable task) { task.run(); }
            @Override public boolean isModLoaded(String id) { return "sheep.api".equals(id); }
            @Override public ModInfo modInfo(String id) { return "sheep.api".equals(id) ? mod : null; }
            @Override public List<ModInfo> loadedMods() { return Arrays.asList(mod); }
        };
    }

    @Test
    void loaderHooksBridgeToTypedSheepApiEvents() {
        SheepApiRuntime.init(fakeContext());
        final List<String> seen = new ArrayList<String>();
        SheepApi.events().on(TurnEndEvent.class, e -> seen.add("turnEnd:" + e.days()));
        SheepApi.events().on(TurnStartEvent.class, e -> seen.add("turnStart:" + e.days()));
        SheepApi.events().on(SaveGameEvent.class, e -> seen.add("save:" + (e.isBefore() ? "before" : "after")));
        SheepApi.events().on(LoadGameEvent.class, e -> seen.add("load:" + (e.isBefore() ? "before" : "after")));
        SheepApi.events().on(WarDeclaredEvent.class, e -> seen.add("war:" + e.attackerCivId() + ">" + e.defenderCivId()));
        SheepApi.events().on(PeaceMadeEvent.class, e -> seen.add("peace:" + e.warKey()));
        SheepApi.events().on(DiplomacyActionEvent.class, e -> seen.add("diplo:" + e.action() + ":" + e.civA() + ":" + e.civB()));
        SheepApi.events().on(ArmyMoveOrderedEvent.class, e -> seen.add("move:" + e.civId() + ":" + e.fromProvinceId() + ">" + e.toProvinceId() + ":" + e.armyKey()));
        SheepApi.events().on(MenuOpenEvent.class, e -> seen.add("menuOpen:" + e.viewId()));
        SheepApi.events().on(MenuCloseEvent.class, e -> seen.add("menuClose:" + e.viewId()));
        SheepApi.events().on(NativeElementClickEvent.class, e -> seen.add("click:" + e.index() + ":" + e.text()));
        SheepApi.events().on(ScenarioLoadedEvent.class, e -> seen.add("scenario:" + e.scenarioTag()));
        SheepApi.events().on(NewGameStartedEvent.class, e -> seen.add("newgame:" + e.scenarioTag() + ":" + e.playerCivId()));
        SheepApi.events().on(SaveLoadedEvent.class, e -> seen.add("saveload:" + e.scenarioTag() + ":" + e.playerCivId() + ":" + e.saveKey()));

        final List<String> generic = new ArrayList<String>();
        SheepApi.events().on(GameHookEvent.class, e -> generic.add(e.hook() + ":" + e.intArg(0, -1)));
        final List<String> any = new ArrayList<String>();
        Hooks.Subscription anySub = SheepApi.hooks().onAny((hook, args) -> any.add(hook));
        GameHooks.fire(GameHooks.TURN_BEFORE, 3);
        GameHooks.fire(GameHooks.TURN_AFTER, 3);
        GameHooks.fire(GameHooks.SAVE_BEFORE);
        GameHooks.fire(GameHooks.SAVE_AFTER);
        GameHooks.fire(GameHooks.LOAD_BEFORE);
        GameHooks.fire(GameHooks.LOAD_AFTER);
        GameHooks.fire(GameHooks.WAR_DECLARED, 1, 2);
        GameHooks.fire(GameHooks.PEACE_MADE, "war_1_2");
        GameHooks.fire(GameHooks.DIPLOMACY_ACTION, "alliance.add", 3, 4);
        GameHooks.fire(GameHooks.ARMY_MOVE_ORDERED, null, 5, 6, "armyKey", 0, 0);
        GameHooks.fire(GameHooks.MENU_VIEW_CHANGED, 7, 8);
        GameHooks.fire(GameHooks.MENU_ELEMENT_CLICK, null, 2, null, "Play", "BUTTON");
        GameHooks.fire(GameHooks.SCENARIO_LOADED, "1440");
        GameHooks.fire(GameHooks.NEW_GAME_STARTED, "1440", 3);
        GameHooks.fire(GameHooks.SAVE_LOADED, "1440", 3, "Autosave1");

        assertTrue(seen.contains("turnEnd:3"), seen.toString());
        assertTrue(seen.contains("turnStart:3"), seen.toString());
        assertTrue(seen.contains("save:before"), seen.toString());
        assertTrue(seen.contains("save:after"), seen.toString());
        assertTrue(seen.contains("load:before"), seen.toString());
        assertTrue(seen.contains("load:after"), seen.toString());
        assertTrue(seen.contains("war:1>2"), seen.toString());
        assertTrue(seen.contains("peace:war_1_2"), seen.toString());
        assertTrue(seen.contains("diplo:alliance.add:3:4"), seen.toString());
        assertTrue(seen.contains("move:-1:5>6:armyKey"), seen.toString());
        assertTrue(seen.contains("menuClose:7"), seen.toString());
        assertTrue(seen.contains("menuOpen:8"), seen.toString());
        assertTrue(seen.contains("click:2:Play"), seen.toString());
        assertTrue(seen.contains("scenario:1440"), seen.toString());
        assertTrue(seen.contains("newgame:1440:3"), seen.toString());
        assertTrue(seen.contains("saveload:1440:3:Autosave1"), seen.toString());
        assertTrue(generic.contains("turn.before:3"), generic.toString());
        assertTrue(generic.contains("war.declared:1"), generic.toString());
        assertTrue(any.contains("turn.before") && any.contains("menu.element.click"), any.toString());
        anySub.close();

        assertEquals("sheep.api", SheepApi.modId());
        assertEquals(1, SheepApi.mods().size());
        assertNotNull(SheepApi.ui());
        assertNotNull(SheepApi.actions());
        assertNotNull(ScreenIds.MAIN_MENU);
    }

    @Test
    void rawReflectionEscapeHatchAndGenericHooksAndContentLookup() {
        assertEquals(Integer.valueOf(42), Raw.callStatic("java.lang.Integer", "parseInt", "42"));
        assertEquals("ABC", Raw.call("abc", "toUpperCase"));
        assertEquals(Integer.valueOf(Integer.MAX_VALUE), Raw.getStatic("java.lang.Integer", "MAX_VALUE"));
        Object list = Raw.create("java.util.ArrayList");
        Raw.call(list, "add", "x");
        Raw.call(list, "add", "y");
        assertEquals(Integer.valueOf(2), Raw.call(list, "size"));
        assertEquals("x", ((java.util.List<?>) list).get(0));
        assertTrue(Raw.hasClass("java.lang.String"));
        assertTrue(Raw.hasMethod(Raw.type("java.lang.String"), "toUpperCase"));
        assertFalse(Raw.hasMethod(Raw.type("java.lang.String"), "noSuchMethod"));
        assertThrows(IllegalArgumentException.class, () -> Raw.callStatic("java.lang.Integer", "noSuchMethod"));
        assertThrows(IllegalArgumentException.class, () -> Raw.get("x", "noSuchField"));
        assertEquals("fallback", Raw.callSafe("abc", "noSuchMethod", "fallback"));
        assertNull(sheep.api.game.ContentLookup.INSTANCE.buildings());
        assertNull(sheep.api.game.ContentLookup.INSTANCE.list("no.such.Class", "field"));
        assertNull(NativeElement.wrap(null));
    }

    @Test
    void expandedActionsFailSafelyWithoutGameState() {
        Actions a = SheepApi.actions();
        assertFalse(a.setProvinceOwner(-1, -1));
        assertFalse(a.setProvinceController(-1, -1));
        assertFalse(a.completeBuilding(-1, 0, 0));
        assertFalse(a.destroyBuilding(-1, 0, 0));
        assertFalse(a.setRelation(-1, -2, 10f));
        assertFalse(a.removeTruce(-1, -2));
        assertFalse(a.removeVassal(-1));
        assertFalse(a.disbandArmy("missing"));
        assertFalse(a.cancelAllRecruits(-1));
        assertFalse(a.advanceDays(1));
        assertFalse(a.moveCapital(-1, -1));
        assertFalse(a.setStabilityLost(-1, 50f));
    }

    @Test
    void localizationFormattingResourcesAndSafeActions() {
        Localization.setLocale("cn_sp");
        Localization.register("cn_sp", "hello", "你好 {0}");
        Localization.register("hello", "Hello {0}");
        assertEquals("你好 世界", Localization.format("hello", "世界"));
        Localization.setLocale("de");
        assertEquals("Hello Welt", Localization.format("hello", "Welt"));
        Localization.setLocale((String) null);
        assertEquals("MyMod:key", Localization.get("MyMod:key"));

        assertEquals("1.23K", TextFormat.compact(1234));
        assertEquals("2M", TextFormat.compact(2_000_000));
        assertTrue(TextFormat.number(1234567.5).contains("1,234,567"));

        ResourceManager rm = ResourceManager.INSTANCE;
        assertTrue(rm.classpathExists("sheep-api.mixins.json"));
        assertTrue(rm.readClasspathUtf8("sheep-api.mixins.json").contains("MixinAA_Game"));
        assertThrows(IllegalArgumentException.class, () -> rm.readClasspathBytes("/absolute"));

        assertFalse(Actions.INSTANCE.declareWar(-1, -2));
        assertFalse(Actions.INSTANCE.addGold(-1, 10f));
        assertEquals(0, SheepApi.playerArmies().size());
    }
}
