package sheep.api.script;

import sheep.api.SheepApi;
import sheep.api.action.Actions;
import sheep.api.core.ModConfig;
import sheep.api.core.Scheduler;
import sheep.api.event.*;
import sheep.api.game.*;
import sheep.api.hook.Hooks;
import sheep.api.resource.ResourceManager;
import sheep.api.ui.Ui;
import sheep.loader.api.SheepLogger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * JavaScript-facing facade bound as {@code Sheep} in script mods. Scripts are
 * trusted mod code (full Java interop is available through Nashorn).
 */
public final class ScriptFacade {
    private final String modId;
    private final String scriptId;
    private final SheepLogger log;
    private final List<AutoCloseable> closeables = new ArrayList<AutoCloseable>();
    private final List<Runnable> cancelables = new ArrayList<Runnable>();
    private boolean disposed;

    private static final Map<String, Class<?>> EVENT_TYPES = new LinkedHashMap<String, Class<?>>();

    static {
        EVENT_TYPES.put("loaderready", LoaderReadyEvent.class);
        EVENT_TYPES.put("gameready", GameReadyEvent.class);
        EVENT_TYPES.put("frame", FrameEvent.class);
        EVENT_TYPES.put("shutdown", GameShutdownEvent.class);
        EVENT_TYPES.put("datechanged", DateChangedEvent.class);
        EVENT_TYPES.put("monthchanged", MonthChangedEvent.class);
        EVENT_TYPES.put("yearchanged", YearChangedEvent.class);
        EVENT_TYPES.put("turnstart", TurnStartEvent.class);
        EVENT_TYPES.put("turnend", TurnEndEvent.class);
        EVENT_TYPES.put("economyincome", EconomyIncomeEvent.class);
        EVENT_TYPES.put("savegame", SaveGameEvent.class);
        EVENT_TYPES.put("loadgame", LoadGameEvent.class);
        EVENT_TYPES.put("menuopen", MenuOpenEvent.class);
        EVENT_TYPES.put("menuclose", MenuCloseEvent.class);
        EVENT_TYPES.put("screenopen", ScreenOpenEvent.class);
        EVENT_TYPES.put("screenclose", ScreenCloseEvent.class);
        EVENT_TYPES.put("nativescreenchanged", NativeScreenChangedEvent.class);
        EVENT_TYPES.put("nativeclick", NativeElementClickEvent.class);
        EVENT_TYPES.put("nativerightclick", NativeElementRightClickEvent.class);
        EVENT_TYPES.put("nativehover", NativeElementHoverEvent.class);
        EVENT_TYPES.put("wardeclare", WarDeclareEvent.class);
        EVENT_TYPES.put("wardeclared", WarDeclaredEvent.class);
        EVENT_TYPES.put("peacemade", PeaceMadeEvent.class);
        EVENT_TYPES.put("diplomacyaction", DiplomacyActionEvent.class);
        EVENT_TYPES.put("buildingqueue", BuildingQueueEvent.class);
        EVENT_TYPES.put("buildingqueued", BuildingQueuedEvent.class);
        EVENT_TYPES.put("buildingcompleted", BuildingCompletedEvent.class);
        EVENT_TYPES.put("buildingcanceled", BuildingCanceledEvent.class);
        EVENT_TYPES.put("buildingdestroyed", BuildingDestroyedEvent.class);
        EVENT_TYPES.put("recruit", RecruitEvent.class);
        EVENT_TYPES.put("recruitqueued", RecruitQueuedEvent.class);
        EVENT_TYPES.put("armymove", ArmyMoveEvent.class);
        EVENT_TYPES.put("armymoveordered", ArmyMoveOrderedEvent.class);
        EVENT_TYPES.put("provinceownerchange", ProvinceOwnerChangeEvent.class);
        EVENT_TYPES.put("provincecontrollerchanged", ProvinceControllerChangedEvent.class);
        EVENT_TYPES.put("technologyresearched", TechnologyResearchedEvent.class);
        EVENT_TYPES.put("researchchanged", ResearchChangedEvent.class);
        EVENT_TYPES.put("loantaken", LoanTakenEvent.class);
        EVENT_TYPES.put("loanrepaid", LoanRepaidEvent.class);
        EVENT_TYPES.put("battlestarted", BattleStartedEvent.class);
        EVENT_TYPES.put("battleended", BattleEndedEvent.class);
        EVENT_TYPES.put("battlecreated", BattleCreatedEvent.class);
        EVENT_TYPES.put("battleupdate", BattleUpdateEvent.class);
        EVENT_TYPES.put("siegestatus", SiegeStatusEvent.class);
        EVENT_TYPES.put("siegeprogress", SiegeProgressEvent.class);
        EVENT_TYPES.put("lawadopted", LawAdoptedEvent.class);
        EVENT_TYPES.put("eventdecision", EventDecisionEvent.class);
        EVENT_TYPES.put("eventtrigger", EventTriggerEvent.class);
        EVENT_TYPES.put("eventoutcome", EventOutcomeEvent.class);
        EVENT_TYPES.put("aiupdate", AiUpdateEvent.class);
        EVENT_TYPES.put("aidecision", AiDecisionEvent.class);
        EVENT_TYPES.put("peacetreaty", PeaceTreatyEvent.class);
        EVENT_TYPES.put("scenarioloaded", ScenarioLoadedEvent.class);
        EVENT_TYPES.put("newgamestarted", NewGameStartedEvent.class);
        EVENT_TYPES.put("saveloaded", SaveLoadedEvent.class);
        EVENT_TYPES.put("gamehook", GameHookEvent.class);
    }

    ScriptFacade(String modId, String scriptId, SheepLogger log) {
        this.modId = modId;
        this.scriptId = scriptId;
        this.log = log;
    }

    public String modId() { return modId; }
    public String scriptId() { return scriptId; }

    public void log(String message) {
        if (log != null) log.info(prefix() + (message == null ? "" : message));
    }

    public void warn(String message) {
        if (log != null) log.warn(prefix() + (message == null ? "" : message));
    }

    public void error(String message) {
        if (log != null) log.error(prefix() + (message == null ? "" : message));
    }

    private String prefix() {
        return "[script:" + modId + ":" + scriptId + "] ";
    }

    /** Resolves an event name (case-insensitive) to its typed event class; throws when unknown. */
    public static Class<?> eventTypeFor(String eventName) {
        if (eventName == null) throw new IllegalArgumentException("event name is required");
        Class<?> type = EVENT_TYPES.get(eventName.toLowerCase(java.util.Locale.ROOT));
        if (type == null) {
            throw new IllegalArgumentException("unknown event: " + eventName
                    + " (see docs/SCRIPTING.md for supported names)");
        }
        return type;
    }

    /** Event names are case-insensitive, e.g. "gameReady", "warDeclare", "frame". */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public Subscription on(String eventName, final Consumer<Object> listener) {
        if (eventName == null || listener == null) {
            throw new IllegalArgumentException("event name and listener are required");
        }
        final Class<?> type = eventTypeFor(eventName);
        final Subscription sub = SheepApi.events().on((Class) type, (Consumer) new Consumer<Object>() {
            @Override
            public void accept(Object event) {
                try {
                    listener.accept(event);
                } catch (Throwable t) {
                    ScriptFacade.this.error("event " + eventName + " listener failed: " + t, t);
                }
            }
        });
        synchronized (closeables) {
            if (!disposed) closeables.add(sub);
        }
        return sub;
    }

    public Hooks.Subscription onHook(String hook, final Consumer<Object[]> listener) {
        if (hook == null || listener == null) {
            throw new IllegalArgumentException("hook name and listener are required");
        }
        final Hooks.Subscription sub = SheepApi.hooks().on(hook, new Hooks.HookListener() {
            @Override
            public void onHook(String h, Object[] args) {
                try {
                    listener.accept(args);
                } catch (Throwable t) {
                    ScriptFacade.this.error("hook " + hook + " listener failed: " + t, t);
                }
            }
        });
        synchronized (closeables) {
            if (!disposed) closeables.add(sub);
        }
        return sub;
    }

    public Hooks.Subscription onCancellableHook(String hook, final Predicate<Object[]> listener) {
        if (hook == null || listener == null) {
            throw new IllegalArgumentException("hook name and listener are required");
        }
        final Hooks.Subscription sub = SheepApi.hooks().onCancellable(hook, new Hooks.CancellableHookListener() {
            @Override
            public boolean onHookCancellable(String h, Object[] args) {
                try {
                    return listener.test(args);
                } catch (Throwable t) {
                    ScriptFacade.this.error("cancellable hook " + hook + " listener failed: " + t, t);
                    return false;
                }
            }
        });
        synchronized (closeables) {
            if (!disposed) closeables.add(sub);
        }
        return sub;
    }

    public Scheduler.Cancellable scheduleFrames(int delayFrames, final Runnable task) {
        Scheduler.Cancellable c = SheepApi.scheduler().runLater(delayFrames, wrap(task, "scheduleFrames"));
        track(c);
        return c;
    }

    public Scheduler.Cancellable scheduleSeconds(double delaySeconds, final Runnable task) {
        Scheduler.Cancellable c = SheepApi.scheduler().runLaterSeconds(delaySeconds, wrap(task, "scheduleSeconds"));
        track(c);
        return c;
    }

    public Scheduler.Cancellable repeatFrames(int initialDelayFrames, int intervalFrames, final Runnable task) {
        Scheduler.Cancellable c = SheepApi.scheduler().repeat(initialDelayFrames, intervalFrames, wrap(task, "repeatFrames"));
        track(c);
        return c;
    }

    public Scheduler.Cancellable repeatSeconds(double initialDelaySeconds, double intervalSeconds, final Runnable task) {
        Scheduler.Cancellable c = SheepApi.scheduler().repeatSeconds(initialDelaySeconds, intervalSeconds, wrap(task, "repeatSeconds"));
        track(c);
        return c;
    }

    private Runnable wrap(final Runnable task, final String what) {
        if (task == null) throw new IllegalArgumentException("task is required");
        return new Runnable() {
            @Override
            public void run() {
                try {
                    task.run();
                } catch (Throwable t) {
                    ScriptFacade.this.error(what + " task failed: " + t, t);
                }
            }
        };
    }

    private void track(final Scheduler.Cancellable c) {
        synchronized (cancelables) {
            if (!disposed) cancelables.add(new Runnable() {
                @Override public void run() { c.cancel(); }
            });
        }
    }

    private void error(String message, Throwable t) {
        if (log != null) {
            if (t == null) log.error(prefix() + message);
            else log.error(prefix() + message, t);
        }
    }

    public ModConfig config(String fileName) {
        return SheepApi.config(modId, fileName);
    }

    public Actions actions() { return SheepApi.actions(); }
    public ContentLookup content() { return SheepApi.content(); }
    public Ui ui() { return SheepApi.ui(); }
    public Calendar calendar() { return SheepApi.calendar(); }
    public GameState game() { return SheepApi.game(); }
    public Hooks hooks() { return SheepApi.hooks(); }
    public EventBus events() { return SheepApi.events(); }
    public ResourceManager resources() { return SheepApi.resources(); }
    public Civilization playerCivilization() { return SheepApi.playerCivilization(); }
    public java.util.List<Civilization> civilizations() { return SheepApi.civilizations(); }
    public Civilization civilization(int id) { return SheepApi.civilization(id); }
    public java.util.List<Province> provinces() { return SheepApi.provinces(); }
    public Province province(int id) { return SheepApi.province(id); }
    public java.util.List<Army> armies() { return SheepApi.armies(); }
    public Diplomacy diplomacy(int civId) { return SheepApi.diplomacy(civId); }
    public Economy economy(int civId) { return SheepApi.economy(civId); }
    public List<String> eventNames() { return Collections.unmodifiableList(new ArrayList<String>(EVENT_TYPES.keySet())); }

    void dispose() {
        List<AutoCloseable> toClose;
        List<Runnable> toCancel;
        synchronized (closeables) {
            disposed = true;
            toClose = new ArrayList<AutoCloseable>(closeables);
            closeables.clear();
        }
        synchronized (cancelables) {
            toCancel = new ArrayList<Runnable>(cancelables);
            cancelables.clear();
        }
        for (AutoCloseable c : toClose) {
            try { c.close(); } catch (Throwable ignored) {}
        }
        for (Runnable r : toCancel) {
            try { r.run(); } catch (Throwable ignored) {}
        }
    }
}
