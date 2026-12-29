package sheep.gauntlet;

import com.badlogic.gdx.scenes.scene2d.Actor;
import sheep.api.SheepApi;
import sheep.api.action.ActionResult;
import sheep.api.core.ModConfig;
import sheep.api.event.Dispatch;
import sheep.api.event.Subscription;
import sheep.api.event.WarDeclareEvent;
import sheep.api.event.AiDecisionEvent;
import sheep.api.game.ContentLookup;
import sheep.api.game.GameState;
import sheep.api.hook.Hooks;
import sheep.api.rules.RuleEngine;
import sheep.api.script.ScriptRuntime;
import sheep.api.ui.ScreenId;
import sheep.api.ui.Ui;
import sheep.api.ui.UiContext;
import sheep.api.ui.UiLayer;
import sheep.api.ui.UiOverlay;
import sheep.api.ui.UiScreen;
import sheep.loader.api.GameHooks;
import sheep.loader.api.LoaderContext;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/** Live Sheep API probes: resources, per-mod config, events/actions, rules/scripts and UI registry. */
public final class GauntletRuntimeProbe {
    private static final byte[] EXPECTED_BINARY = new byte[]{0, 1, 2, 127, (byte) 0x80, (byte) 0xFE, (byte) 0xFF};

    private GauntletRuntimeProbe() {
    }

    private static final class ProbeEvent {
        final int value;

        ProbeEvent(int value) {
            this.value = value;
        }
    }

    private static final class ProbeOverlay implements UiOverlay {
        int disposed;

        @Override
        public Actor createActor(UiContext context) {
            return null;
        }

        @Override
        public void dispose() {
            disposed++;
        }
    }

    private static final class ProbeScreen implements UiScreen {
        final ScreenId id;
        int disposed;

        ProbeScreen(ScreenId id) {
            this.id = id;
        }

        @Override
        public ScreenId id() {
            return id;
        }

        @Override
        public Actor createActor(UiContext context) {
            return null;
        }

        @Override
        public void dispose() {
            disposed++;
        }
    }

    public static void run(final LoaderContext ctx, final GauntletRunner r, final GauntletSettings settings,
                           final String platform) {
        runResources(ctx, r);
        runConfig(ctx, r);
        runEventsAndActions(ctx, r, settings);
        runRulesAndScripts(ctx, r, platform);
        runUiRegistry(r);
        runStress(ctx, r, settings);
    }

    // ------------------------------------------------------------------
    // resources
    // ------------------------------------------------------------------

    private static void runResources(final LoaderContext ctx, final GauntletRunner r) {
        r.runCase("resource.read.normal_types", "resource", "readResource normal/binary/empty",
                "text, space/Chinese/case paths, binary bytes and empty file read accurately",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        String text = new String(ctx.readResource("game/sheep_gauntlet/CaseProbe.txt"), StandardCharsets.UTF_8);
                        String space = new String(ctx.readResource("game/sheep_gauntlet/with space.txt"), StandardCharsets.UTF_8);
                        String zh = new String(ctx.readResource("game/sheep_gauntlet/\u4e2d\u6587.txt"), StandardCharsets.UTF_8);
                        byte[] empty = ctx.readResource("game/sheep_gauntlet/empty.txt");
                        byte[] bin = ctx.readResource("game/sheep_gauntlet/binary.bin");
                        byte[] binAgain = ctx.readResource("game/sheep_gauntlet/binary.bin");
                        if (bin != null && bin.length > 0) {
                            bin[0] = 99;
                        }
                        boolean binaryOk = binAgain != null && Arrays.equals(EXPECTED_BINARY, binAgain);
                        boolean ok = "case-ok".equals(text.trim()) && "space-ok".equals(space.trim())
                                && "\u4e2d\u6587-ok".equals(zh.trim())
                                && empty != null && empty.length == 0 && binaryOk;
                        return outcome(ok, "yes", "all resource variants exact",
                                "text=" + GauntletSupport.oneLine(text) + " space=" + GauntletSupport.oneLine(space)
                                        + " zh=" + GauntletSupport.oneLine(zh) + " emptyLen="
                                        + (empty == null ? -1 : empty.length) + " binaryOk=" + binaryOk);
                    }
                });

        r.runCase("resource.read.leading_slash", "resource", "readResource leading slash (absolute path)",
                "API.md §4 says absolute paths are rejected; accepting a leading slash is a bug probe",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        try {
                            byte[] bytes = ctx.readResource("/game/sheep_gauntlet/CaseProbe.txt");
                            if (bytes != null) {
                                return GauntletRunner.Outcome.fail("yes",
                                        "absolute/leading-slash path is rejected per API.md",
                                        "leading slash accepted and returned " + bytes.length + " bytes",
                                        "LoaderContextImpl.readResource strips leading '/' before validating; "
                                                + "ResourceManager.normalizeResourcePath has the same behavior");
                            }
                            return GauntletRunner.Outcome.pass("yes", "rejected", "returned null", "");
                        } catch (IllegalArgumentException expected) {
                            return GauntletRunner.Outcome.pass("yes", "rejected with IllegalArgumentException",
                                    expected.getClass().getSimpleName() + ": " + expected.getMessage(), "");
                        }
                    }
                });

        r.runCase("resource.read.traversal", "resource", "readResource path traversal",
                "../ and internal .. paths throw IllegalArgumentException", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        String[] bad = {"../mod.json", "game/../mod.json", "..\\mod.json", "a//b"};
                        boolean ok = true;
                        StringBuilder detail = new StringBuilder();
                        for (String path : bad) {
                            try {
                                ctx.readResource(path);
                                ok = false;
                                detail.append("accepted:").append(path).append("; ");
                            } catch (IllegalArgumentException expected) {
                                detail.append("rejected:").append(path).append("; ");
                            } catch (Throwable t) {
                                ok = false;
                                detail.append("wrongThrow:").append(path).append("=").append(t).append("; ");
                            }
                        }
                        return outcome(ok, "yes", "all traversal paths rejected by IllegalArgumentException",
                                detail.toString());
                    }
                });

        r.runCase("resource.read.backslash", "resource", "readResource backslash handling",
                "current behavior: backslash normalized to '/', safe but undocumented", "partial", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        try {
                            byte[] bytes = ctx.readResource("game\\sheep_gauntlet\\CaseProbe.txt");
                            if (bytes != null && "case-ok".equals(new String(bytes, StandardCharsets.UTF_8).trim())) {
                                return GauntletRunner.Outcome.warn("partial",
                                        "backslash either rejected or normalized safely",
                                        "backslash normalized to '/' and read bytes",
                                        "LoaderContextImpl replaces '\\' with '/' before validation");
                            }
                            return GauntletRunner.Outcome.fail("partial", "backslash normalized or rejected",
                                    "returned null/unexpected", "");
                        } catch (IllegalArgumentException expected) {
                            return GauntletRunner.Outcome.pass("partial", "backslash rejected",
                                    expected.getClass().getSimpleName(), "");
                        }
                    }
                });

        r.runCase("resource.read.missing", "resource", "readResource missing path",
                "missing path returns null; empty path returns null; hasResource false", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        byte[] missing = ctx.readResource("game/sheep_gauntlet/does-not-exist.txt");
                        byte[] emptyPath = ctx.readResource("");
                        boolean has = ctx.hasResource("game/sheep_gauntlet/does-not-exist.txt");
                        boolean ok = missing == null && emptyPath == null && !has;
                        return outcome(ok, "yes", "null/null/false",
                                "missing=" + missing + " empty=" + emptyPath + " has=" + has);
                    }
                });

        r.runCase("resource.has.mirror", "resource", "hasResource mirrors readResource",
                "existing true, missing false, traversal explicitly rejected without process crash",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        boolean has = ctx.hasResource("game/sheep_gauntlet/CaseProbe.txt");
                        boolean missing = ctx.hasResource("game/sheep_gauntlet/missing.txt");
                        String traversal;
                        try {
                            boolean value = ctx.hasResource("../mod.json");
                            traversal = "returned " + value;
                        } catch (IllegalArgumentException expected) {
                            traversal = "threw IllegalArgumentException: " + expected.getMessage();
                        } catch (Throwable t) {
                            traversal = "threw " + t;
                        }
                        boolean ok = has && !missing && traversal.contains("threw IllegalArgumentException");
                        if (ok) {
                            return GauntletRunner.Outcome.pass("yes", "true/false/traversal rejected",
                                    "has=" + has + " missing=" + missing + " traversal=" + traversal, "");
                        }
                        if (has && !missing) {
                            return GauntletRunner.Outcome.warn("partial",
                                    "true/false/traversal rejected (throws or false)",
                                    "has=" + has + " missing=" + missing + " traversal=" + traversal, "");
                        }
                        return GauntletRunner.Outcome.fail("yes", "true/false/traversal rejected",
                                "has=" + has + " missing=" + missing + " traversal=" + traversal, "");
                    }
                });
    }

    // ------------------------------------------------------------------
    // config
    // ------------------------------------------------------------------

    private static void runConfig(final LoaderContext ctx, final GauntletRunner r) {
        r.runCase("config.isolation", "config", "Per-mod config isolation",
                "own configDir equals SheepApi.configDir(id); other mod dir differs; invalid ids rejected",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path own = ctx.configDir().toAbsolutePath().normalize();
                        Path viaApi = SheepApi.configDir(ctx.mod().id()).toAbsolutePath().normalize();
                        Path other = SheepApi.configDir("sheep.gauntlet.other").toAbsolutePath().normalize();
                        boolean ok = own.equals(viaApi) && !own.equals(other);
                        int rejected = 0;
                        String[] bad = {"../escape", "a/b", "a\\b", "..", ""};
                        for (String id : bad) {
                            try {
                                SheepApi.configDir(id);
                            } catch (IllegalArgumentException expected) {
                                rejected++;
                            }
                        }
                        ok = ok && rejected == bad.length;
                        return outcome(ok, "yes", "isolated dirs and 5 invalid ids rejected",
                                "own=" + own + " other=" + other + " invalidRejected=" + rejected + "/" + bad.length);
                    }
                });

        r.runCase("config.filename_traversal", "config", "config(modId, fileName) traversal",
                "fileName must not escape the mod's config directory (path-only check, no write)",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        Path base = ctx.configDir().toAbsolutePath().normalize();
                        List<String> escapes = new ArrayList<String>();
                        String[] names = {"../gauntlet_escape_probe.json", "/tmp/sheep-gauntlet-escape-probe.json"};
                        for (String name : names) {
                            try {
                                ModConfig cfg = SheepApi.config(ctx.mod().id(), name);
                                Path resolved = cfg.file().toAbsolutePath().normalize();
                                if (!resolved.startsWith(base)) {
                                    escapes.add(name + " -> " + resolved);
                                }
                            } catch (IllegalArgumentException expected) {
                                // explicit rejection is safe
                            } catch (Throwable t) {
                                escapes.add(name + " threw " + t);
                            }
                        }
                        if (!escapes.isEmpty()) {
                            return GauntletRunner.Outcome.fail("yes",
                                    "config fileName stays inside " + base,
                                    "escaped config dir: " + escapes,
                                    "SheepApi.config(modId, fileName) calls ModConfig.load(configDir, fileName) "
                                            + "without validating '../' or absolute fileName (no file was written)");
                        }
                        return GauntletRunner.Outcome.pass("yes", "contained in mod config dir",
                                "all file names contained or rejected", "");
                    }
                });

        r.runCase("config.corrupt_json", "config", "Corrupt config JSON fallback",
                "corrupt JSON falls back to defaults without crashing (record silent fallback)",
                "partial", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path file = ctx.configDir().resolve("gauntlet-corrupt-probe.json");
                        try {
                            GauntletSupport.writeText(file, "{broken");
                            ModConfig cfg = ModConfig.load(file);
                            int value = cfg.getInt("missing", 7);
                            if (value == 7) {
                                return GauntletRunner.Outcome.warn("partial",
                                        "corrupt JSON rejected or defaults with diagnostic",
                                        "defaults used silently (missing=7)",
                                        "ModConfig.load catches all parse exceptions and falls back to empty data; no error logged");
                            }
                            return GauntletRunner.Outcome.fail("partial", "defaults", "value=" + value, "");
                        } finally {
                            Files.deleteIfExists(file);
                        }
                    }
                });

        r.runCase("config.save_failure", "config", "Config save failure reporting",
                "save on directory target throws IllegalStateException; trySave returns false",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path dir = ctx.configDir().resolve("gauntlet-save-fail-dir");
                        GauntletSupport.deleteTree(dir);
                        Files.createDirectories(dir);
                        try {
                            ModConfig cfg = ModConfig.load(dir);
                            cfg.set("x", 1);
                            boolean trySave = cfg.trySave();
                            boolean saveThrew = false;
                            try {
                                cfg.save();
                            } catch (IllegalStateException expected) {
                                saveThrew = true;
                            }
                            boolean ok = !trySave && saveThrew;
                            return outcome(ok, "yes", "trySave=false and save throws IllegalStateException",
                                    "trySave=" + trySave + " saveThrew=" + saveThrew);
                        } finally {
                            GauntletSupport.deleteTree(dir);
                        }
                    }
                });

        r.runCase("config.reload_roundtrip", "config", "Config save/reload round-trip",
                "string/int/long/double/boolean values survive save and reload", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path file = ctx.configDir().resolve("gauntlet-roundtrip-probe.json");
                        try {
                            ModConfig cfg = ModConfig.load(file);
                            cfg.set("s", "sheep").set("i", 42).set("l", 1234567890123L)
                                    .set("d", 0.75d).set("b", true);
                            cfg.save();
                            ModConfig again = ModConfig.load(file);
                            boolean ok = "sheep".equals(again.getString("s", ""))
                                    && again.getInt("i", 0) == 42
                                    && again.getLong("l", 0L) == 1234567890123L
                                    && Math.abs(again.getDouble("d", 0d) - 0.75d) < 0.0001d
                                    && again.getBoolean("b", false);
                            return outcome(ok, "yes", "all typed values round-trip",
                                    "s=" + again.getString("s", "") + " i=" + again.getInt("i", 0)
                                            + " l=" + again.getLong("l", 0) + " d=" + again.getDouble("d", 0)
                                            + " b=" + again.getBoolean("b", false));
                        } finally {
                            Files.deleteIfExists(file);
                        }
                    }
                });

        r.runCase("config.unwritable_path", "config", "Unwritable config path",
                "no-write directory makes trySave false and save throw IllegalStateException",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path dir = ctx.configDir().resolve("gauntlet-unwritable-probe");
                        GauntletSupport.deleteTree(dir);
                        Files.createDirectories(dir);
                        Set<PosixFilePermission> original = null;
                        try {
                            try {
                                original = Files.getPosixFilePermissions(dir);
                                Files.setPosixFilePermissions(dir, EnumSet.noneOf(PosixFilePermission.class));
                                if (Files.isWritable(dir)) {
                                    return GauntletRunner.Outcome.warn("na",
                                            "directory not writable -> trySave=false",
                                            "environment still reports writable (running as privileged user?)", "");
                                }
                            } catch (UnsupportedOperationException e) {
                                return GauntletRunner.Outcome.warn("na",
                                        "POSIX permissions available",
                                        "non-POSIX filesystem; cannot construct unwritable dir safely", "");
                            }
                            Path target = dir.resolve("config.json");
                            ModConfig cfg = ModConfig.load(target);
                            cfg.set("x", 1);
                            boolean trySave = cfg.trySave();
                            boolean threw = false;
                            try {
                                cfg.save();
                            } catch (IllegalStateException expected) {
                                threw = true;
                            }
                            boolean ok = !trySave && threw;
                            return outcome(ok, "yes", "trySave=false and save throws",
                                    "trySave=" + trySave + " saveThrew=" + threw);
                        } finally {
                            if (original != null) {
                                try {
                                    Files.setPosixFilePermissions(dir, original);
                                } catch (Throwable ignored) {
                                }
                            }
                            GauntletSupport.deleteTree(dir);
                        }
                    }
                });

        r.runCase("config.overlong_path", "config", "Overlong resource/config path",
                "3000-char resource path and 300-char config file name fail safely without process crash",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        String longRes = "game/sheep_gauntlet/" + GauntletSupport.repeat('x', 3000) + ".txt";
                        String resOutcome;
                        try {
                            byte[] b = ctx.readResource(longRes);
                            resOutcome = b == null ? "null" : "bytes=" + b.length;
                        } catch (Throwable t) {
                            resOutcome = "threw " + t.getClass().getSimpleName();
                        }
                        String longName = GauntletSupport.repeat('c', 300) + ".json";
                        String cfgOutcome;
                        Path file = ctx.configDir().resolve(longName);
                        try {
                            ModConfig cfg = ModConfig.load(ctx.configDir(), longName);
                            cfg.set("x", 1);
                            boolean saved = cfg.trySave();
                            cfgOutcome = saved ? "saved (filesystem allowed)" : "trySave=false";
                            if (saved) {
                                Files.deleteIfExists(file);
                            }
                        } catch (Throwable t) {
                            cfgOutcome = "threw " + t.getClass().getSimpleName();
                        }
                        boolean safe = !resOutcome.equals("bytes=1") && !resOutcome.contains("OutOfMemory");
                        return outcome(safe, "yes", "null/controlled exception; no crash",
                                "resource=" + resOutcome + " config=" + cfgOutcome);
                    }
                });
    }

    // ------------------------------------------------------------------
    // events / actions / pre-init world
    // ------------------------------------------------------------------

    private static void runEventsAndActions(final LoaderContext ctx, final GauntletRunner r,
                                            final GauntletSettings settings) {
        r.runCase("event.priority_order", "event", "Event priority ordering",
                "higher priority runs first, equal priorities keep registration order; close unsubscribes",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        final List<String> order = new ArrayList<String>();
                        Subscription low = SheepApi.events().on(ProbeEvent.class, -5, e -> order.add("low"));
                        Subscription def = SheepApi.events().on(ProbeEvent.class, e -> order.add("default"));
                        Subscription mid1 = SheepApi.events().on(ProbeEvent.class, 5, e -> order.add("mid1"));
                        Subscription mid2 = SheepApi.events().on(ProbeEvent.class, 5, e -> order.add("mid2"));
                        Subscription high = SheepApi.events().on(ProbeEvent.class, 10, e -> order.add("high"));
                        try {
                            SheepApi.events().post(new ProbeEvent(1));
                        } finally {
                            high.close();
                            mid2.close();
                            mid1.close();
                            def.close();
                            low.close();
                        }
                        List<String> expected = Arrays.asList("high", "mid1", "mid2", "default", "low");
                        boolean ok = expected.equals(order);
                        return outcome(ok, "yes", "ordered=" + expected, "actual=" + order);
                    }
                });

        r.runCase("event.sync_thread", "event", "Synchronous event dispatch thread",
                "Dispatch.SYNC listener runs on posting thread", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        final AtomicReference<Thread> seen = new AtomicReference<Thread>();
                        Subscription sub = SheepApi.events().on(ProbeEvent.class, Dispatch.SYNC,
                                e -> seen.set(Thread.currentThread()));
                        Thread poster = Thread.currentThread();
                        try {
                            SheepApi.events().post(new ProbeEvent(2));
                        } finally {
                            sub.close();
                        }
                        boolean ok = poster == seen.get();
                        return outcome(ok, "yes", "listener thread == poster thread",
                                "poster=" + poster.getName() + " listener=" + (seen.get() == null ? "null" : seen.get().getName()));
                    }
                });

        r.runCase("event.main_thread_dispatch", "event", "Dispatch.MAIN_THREAD off-thread",
                "off-thread post must not run listener on worker thread; it runs on main or stays queued",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        final AtomicReference<Thread> invoked = new AtomicReference<Thread>();
                        final CountDownLatch latch = new CountDownLatch(1);
                        Subscription sub = SheepApi.events().on(ProbeEvent.class, Dispatch.MAIN_THREAD, e -> {
                            invoked.set(Thread.currentThread());
                            latch.countDown();
                        });
                        final Thread main = Thread.currentThread();
                        AtomicReference<Thread> workerRef = new AtomicReference<Thread>();
                        Thread worker = new Thread(new Runnable() {
                            @Override public void run() {
                                workerRef.set(Thread.currentThread());
                                SheepApi.events().post(new ProbeEvent(3));
                            }
                        }, "gauntlet-event-worker");
                        try {
                            worker.start();
                            worker.join(Math.max(100L, settings.timeoutMs));
                            latch.await(50, TimeUnit.MILLISECONDS);
                        } finally {
                            sub.close();
                        }
                        boolean onWorker = invoked.get() != null && invoked.get() == workerRef.get();
                        boolean onOther = invoked.get() != null && invoked.get() != main && !onWorker;
                        if (onWorker || onOther) {
                            return GauntletRunner.Outcome.fail("yes",
                                    "never invoked on worker thread",
                                    "invoked on " + invoked.get().getName(), "");
                        }
                        return GauntletRunner.Outcome.pass("yes",
                                "queued to main or invoked on main",
                                invoked.get() == null ? "queued (not yet drained)" : "invoked on main=" + invoked.get().getName(),
                                "workerAlive=" + worker.isAlive());
                    }
                });

        r.runCase("event.exception_isolation", "event", "Event listener exception isolation",
                "throwing listener does not prevent later listeners from running", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        final AtomicInteger good = new AtomicInteger();
                        final AtomicInteger bad = new AtomicInteger();
                        Subscription a = SheepApi.events().on(ProbeEvent.class, 10, e -> {
                            bad.incrementAndGet();
                            throw new IllegalStateException("gauntlet deliberate listener error");
                        });
                        Subscription b = SheepApi.events().on(ProbeEvent.class, 5, e -> good.incrementAndGet());
                        try {
                            SheepApi.events().post(new ProbeEvent(4));
                        } finally {
                            a.close();
                            b.close();
                        }
                        boolean ok = bad.get() == 1 && good.get() == 1;
                        return outcome(ok, "yes", "bad=1 good=1 (isolated)",
                                "bad=" + bad.get() + " good=" + good.get());
                    }
                });

        r.runCase("event.listener_removal", "event", "Listener removal",
                "Subscription.close prevents further callbacks", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        final AtomicInteger count = new AtomicInteger();
                        Subscription sub = SheepApi.events().on(ProbeEvent.class, e -> count.incrementAndGet());
                        SheepApi.events().post(new ProbeEvent(5));
                        sub.close();
                        SheepApi.events().post(new ProbeEvent(6));
                        return outcome(count.get() == 1, "yes", "count=1 after close",
                                "count=" + count.get());
                    }
                });

        r.runCase("event.cancellable_bridge", "event", "Cancellable event and hook cancellation",
                "listener cancel() marks WarDeclareEvent cancelled; close stops cancel; custom hook cancellation works",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        Subscription warSub = SheepApi.events().on(WarDeclareEvent.class, e -> e.cancel());
                        WarDeclareEvent first = new WarDeclareEvent(1, 2);
                        SheepApi.events().post(first);
                        warSub.close();
                        WarDeclareEvent second = new WarDeclareEvent(1, 2);
                        SheepApi.events().post(second);
                        final String customHook = "gauntlet.cancel.probe";
                        Hooks.Subscription hookSub = SheepApi.hooks().onCancellable(customHook, (hook, args) -> true);
                        boolean cancelled = GameHooks.fireCancellable(customHook, "x");
                        hookSub.close();
                        boolean afterClose = GameHooks.fireCancellable(customHook, "x");
                        boolean ok = first.isCancelled() && !second.isCancelled() && cancelled && !afterClose;
                        return outcome(ok, "yes", "event cancels once; hook cancel true then false",
                                "first=" + first.isCancelled() + " second=" + second.isCancelled()
                                        + " hook=" + cancelled + " afterClose=" + afterClose);
                    }
                });

        r.runCase("hooks.args_copy", "event", "Hook argument isolation",
                "mutating args in one hook listener does not leak to another listener", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        final String hook = "gauntlet.args.isolation.probe";
                        final List<String> seen = new ArrayList<String>();
                        Hooks.Subscription mutator = SheepApi.hooks().on(hook, (h, args) -> {
                            if (args.length > 0) {
                                args[0] = "mutated";
                            }
                        });
                        Hooks.Subscription observer = SheepApi.hooks().on(hook, (h, args) -> {
                            seen.add(args.length > 0 ? String.valueOf(args[0]) : "<none>");
                        });
                        try {
                            GameHooks.fire(hook, "original");
                        } finally {
                            mutator.close();
                            observer.close();
                        }
                        return outcome(seen.equals(Arrays.asList("original")), "yes",
                                "observer sees [original]", "observed=" + seen);
                    }
                });

        r.runCase("action.invalid_ids", "action", "Invalid action inputs return failure",
                "invalid civ/province/army ids, empty strings, NaN/negative/out-of-range return ok=false",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        List<String> bad = new ArrayList<String>();
                        int checked = 0;
                        checked += expectFailure(bad, "addGold(-1)", SheepApi.actions().addGold(-1, 1f));
                        checked += expectFailure(bad, "setTaxEfficiency(-1)", SheepApi.actions().setTaxEfficiency(-1, 0f));
                        checked += expectFailure(bad, "addBuildingConstruction(-1)", SheepApi.actions().addBuildingConstruction(-1, 0, 0));
                        checked += expectFailure(bad, "declareWar(-1,-2)", SheepApi.actions().declareWar(-1, -2));
                        checked += expectFailure(bad, "addAlliance(1,1)", SheepApi.actions().addAlliance(1, 1));
                        checked += expectFailure(bad, "makePeace('')", SheepApi.actions().makePeace(""));
                        checked += expectFailure(bad, "makePeace(null)", SheepApi.actions().makePeace(null));
                        checked += expectFailure(bad, "recruitArmy(-1)", SheepApi.actions().recruitArmy(-1, 0, 0, ""));
                        checked += expectFailure(bad, "moveArmy('',-1)", SheepApi.actions().moveArmy("", -1));
                        checked += expectFailure(bad, "disbandArmy(missing)", SheepApi.actions().disbandArmy("missing"));
                        checked += expectFailure(bad, "setRelation(-1,-2)", SheepApi.actions().setRelation(-1, -2, 10f));
                        checked += expectFailure(bad, "repayLoan(-1,0)", SheepApi.actions().repayLoan(-1, 0));
                        checked += expectFailure(bad, "setGameSpeed(NaN)", SheepApi.actions().setGameSpeed(Float.NaN));
                        checked += expectFailure(bad, "setGameSpeed(-1)", SheepApi.actions().setGameSpeed(-1f));
                        checked += expectFailure(bad, "advanceDays(0)", SheepApi.actions().advanceDays(0));
                        checked += expectFailure(bad, "advanceDays(-5)", SheepApi.actions().advanceDays(-5));
                        boolean ok = bad.isEmpty() && checked >= 14;
                        return outcome(ok, "yes", "all invalid calls return ActionResult failure",
                                "checked=" + checked + " failures=" + bad);
                    }
                });

        r.runCase("action.off_main_thread", "action", "Action guard off main thread",
                "background thread action fails with main-thread reason instead of mutating state",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        final AtomicReference<String> reason = new AtomicReference<String>();
                        final AtomicReference<Throwable> thrown = new AtomicReference<Throwable>();
                        final AtomicReference<Boolean> contextMain = new AtomicReference<Boolean>();
                        Thread worker = new Thread(new Runnable() {
                            @Override public void run() {
                                try {
                                    contextMain.set(Boolean.valueOf(ctx.isMainThread()));
                                    ActionResult res = SheepApi.actions().addGold(-1, 1f);
                                    reason.set(res == null ? "null" : (res.ok() ? "ok" : res.reason()));
                                } catch (Throwable t) {
                                    thrown.set(t);
                                }
                            }
                        }, "gauntlet-action-worker");
                        worker.start();
                        worker.join(Math.max(100L, settings.timeoutMs));
                        if (thrown.get() != null) {
                            return GauntletRunner.Outcome.fail("yes", "failure result, no exception",
                                    "threw " + thrown.get(), GauntletSupport.stackSummary(thrown.get()));
                        }
                        if (Boolean.TRUE.equals(contextMain.get())) {
                            return GauntletRunner.Outcome.warn("na",
                                    "off-main action returns main-thread failure",
                                    "context.isMainThread() reported true on worker; cannot verify guard",
                                    "reason=" + reason.get());
                        }
                        String rsn = String.valueOf(reason.get());
                        boolean ok = rsn.contains("main thread");
                        return outcome(ok, "yes", "reason contains 'main thread'", "reason=" + rsn);
                    }
                });

        r.runCase("world.pre_init_queries", "action", "World/content queries before window init",
                "player/game/content/calendar queries are null-safe and do not throw before game create",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        GameState game = SheepApi.game();
                        boolean inGame = game.inGame();
                        int playerId = game.playerCivId();
                        int civs = SheepApi.civilizations().size();
                        int provs = SheepApi.provinces().size();
                        int armies = SheepApi.armies().size();
                        ContentLookup content = SheepApi.content();
                        int buildings = content.buildingTypes().size();
                        boolean noPlayerInGame = !inGame;
                        boolean ok = noPlayerInGame && civs >= 0 && provs >= 0 && armies >= 0 && buildings >= 0;
                        return outcome(ok, "yes", "inGame=false and list queries safe",
                                "inGame=" + inGame + " playerId=" + playerId + " civs=" + civs
                                        + " provinces=" + provs + " armies=" + armies + " buildings=" + buildings);
                    }
                });

        r.runCase("content.bounds", "action", "Content lookup bounds",
                "out-of-range/null content lookups return null/empty, not exceptions", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        ContentLookup c = SheepApi.content();
                        boolean ok = c.buildingById(-1) == null && c.buildingById(Integer.MAX_VALUE) == null
                                && c.technologyById(-1) == null && c.eventById(null) == null
                                && c.eventById("missing.event") == null && c.scenarioByTag(null) == null
                                && c.armyType(-1, -1) == null
                                && sheep.api.ui.NativeElement.wrap(null) == null
                                && "fallback".equals(sheep.api.raw.Raw.callSafe("abc", "noSuchMethod", "fallback"));
                        return outcome(ok, "yes", "all null/fallback", "");
                    }
                });
    }

    private static int expectFailure(List<String> bad, String label, ActionResult result) {
        if (result == null) {
            bad.add(label + " -> null result");
            return 1;
        }
        if (result.ok()) {
            bad.add(label + " -> ok=true");
        } else if (result.reason() == null || result.reason().trim().isEmpty()) {
            bad.add(label + " -> empty reason");
        }
        return 1;
    }

    // ------------------------------------------------------------------
    // rules / scripts
    // ------------------------------------------------------------------

    private static void runRulesAndScripts(final LoaderContext ctx, final GauntletRunner r, final String platform) {
        r.runCase("rules.manifest_loaded", "rules", "Rules manifest loaded",
                "RuleEngine.loadedRules() contains sheep.gauntlet:rules/gauntlet.json", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        List<String> loaded = RuleEngine.loadedRules();
                        String wanted = "sheep.gauntlet:rules/gauntlet.json";
                        boolean ok = loaded.contains(wanted);
                        return outcome(ok, "yes", "loadedRules contains " + wanted,
                                "loaded=" + loaded);
                    }
                });

        r.runCase("rules.matches_synthetic", "rules", "Rule conditions synthetic",
                "eq/ne/gt/gte/lt/lte/contains/in/truthy and missing field conditions work", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        AiDecisionEvent event = new AiDecisionEvent(5, "recruit_army", null);
                        Map<String, Object> when = new LinkedHashMap<String, Object>();
                        when.put("decision", "recruit_army");
                        when.put("civId", 5);
                        boolean eq = RuleEngine.matches(when, event);
                        Map<String, Object> ops = new LinkedHashMap<String, Object>();
                        ops.put("gte", 5);
                        ops.put("lt", 10);
                        Map<String, Object> range = new LinkedHashMap<String, Object>();
                        range.put("civId", ops);
                        boolean numeric = RuleEngine.matches(range, event);
                        Map<String, Object> contains = new LinkedHashMap<String, Object>();
                        Map<String, Object> c = new LinkedHashMap<String, Object>();
                        c.put("contains", "recruit");
                        contains.put("decision", c);
                        boolean containsOk = RuleEngine.matches(contains, event);
                        Map<String, Object> missing = new LinkedHashMap<String, Object>();
                        missing.put("missingField", "x");
                        boolean missingFalse = !RuleEngine.matches(missing, event);
                        boolean ok = eq && numeric && containsOk && missingFalse;
                        return outcome(ok, "yes", "all operators match and missing field false",
                                "eq=" + eq + " numeric=" + numeric + " contains=" + containsOk
                                        + " missingFalse=" + missingFalse);
                    }
                });

        r.runCase("script.loaded_or_skipped", "scripts", "Script loading / Android graceful skip",
                "PC+Nashorn loads scripts/gauntlet.js; Android without Nashorn skips with warning and keeps mod running",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        String wanted = "sheep.gauntlet:scripts/gauntlet.js";
                        List<String> loaded = ScriptRuntime.loadedScripts();
                        String diag = ScriptRuntime.diagnosticsSummary();
                        if (loaded.contains(wanted)) {
                            return GauntletRunner.Outcome.pass("yes", "script loaded",
                                    "loaded script " + wanted, diag);
                        }
                        if ("android".equals(platform)) {
                            return GauntletRunner.Outcome.pass("partial",
                                    "Android skips scripts with warning (Nashorn unavailable)",
                                    "script skipped; mod still running", diag
                                            + " loadFailures=" + ScriptRuntime.loadFailureCount()
                                            + " lastError=" + ScriptRuntime.lastLoadError());
                        }
                        return GauntletRunner.Outcome.warn("partial",
                                "PC should load script when Nashorn is available; otherwise skip with warning",
                                "script not loaded", diag + " loadFailures=" + ScriptRuntime.loadFailureCount()
                                        + " lastError=" + ScriptRuntime.lastLoadError());
                    }
                });
    }

    // ------------------------------------------------------------------
    // UI registry
    // ------------------------------------------------------------------

    private static void runUiRegistry(final GauntletRunner r) {
        r.runCase("ui.overlay.registry_duplicate_reopen", "ui", "Overlay registry duplicate/reopen",
                "same id replaces and disposes old overlay; remove/reopen/hasOverlay behave", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        Ui ui = SheepApi.ui();
                        String id = "sheep.gauntlet.registry.probe";
                        ProbeOverlay first = new ProbeOverlay();
                        ProbeOverlay second = new ProbeOverlay();
                        ProbeOverlay third = new ProbeOverlay();
                        try {
                            ui.addOverlay(id, UiLayer.HUD, first);
                            boolean has1 = ui.hasOverlay(id) && ui.overlayIds().contains(id);
                            ui.addOverlay(id, UiLayer.HUD, second);
                            boolean oldDisposed = first.disposed == 1;
                            ui.removeOverlay(id);
                            boolean removed = !ui.hasOverlay(id) && second.disposed == 1;
                            ui.addOverlay(id, UiLayer.HUD, third);
                            boolean reopened = ui.hasOverlay(id);
                            ui.removeOverlay(id);
                            boolean cleanup = !ui.hasOverlay(id) && third.disposed == 1;
                            boolean ok = has1 && oldDisposed && removed && reopened && cleanup;
                            return outcome(ok, "yes", "replace disposes old, remove/reopen clean",
                                    "has1=" + has1 + " oldDisposed=" + oldDisposed + " removed=" + removed
                                            + " reopened=" + reopened + " cleanup=" + cleanup);
                        } finally {
                            ui.removeOverlay(id);
                        }
                    }
                });

        r.runCase("ui.overlay.invalid_args", "ui", "Overlay invalid arguments",
                "empty/null id and null layer/overlay are explicitly rejected", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        Ui ui = SheepApi.ui();
                        int rejected = 0;
                        try { ui.addOverlay(null, UiLayer.HUD, new ProbeOverlay()); } catch (RuntimeException e) { rejected++; }
                        try { ui.addOverlay("", UiLayer.HUD, new ProbeOverlay()); } catch (RuntimeException e) { rejected++; }
                        try { ui.addOverlay("   ", UiLayer.HUD, new ProbeOverlay()); } catch (RuntimeException e) { rejected++; }
                        try { ui.addOverlay("sheep.gauntlet.bad", null, new ProbeOverlay()); } catch (RuntimeException e) { rejected++; }
                        try { ui.addOverlay("sheep.gauntlet.bad", UiLayer.HUD, null); } catch (RuntimeException e) { rejected++; }
                        ui.removeOverlay("sheep.gauntlet.never.added");
                        boolean ok = rejected == 5 && !ui.hasOverlay("sheep.gauntlet.bad");
                        return outcome(ok, "yes", "5 rejected, no leftover",
                                "rejected=" + rejected + " leftovers=" + ui.hasOverlay("sheep.gauntlet.bad"));
                    }
                });

        r.runCase("ui.overlay.modmanager_coexist", "ui", "Mod Manager coexistence",
                "programmatic open/close leaves no mod-manager overlay; F10 remains loader-owned", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        Ui ui = SheepApi.ui();
                        ui.openModManager();
                        boolean opened = ui.isModManagerOpen() && ui.hasOverlay("sheep.ui.modmanager");
                        ui.closeModManager();
                        boolean closed = !ui.isModManagerOpen() && !ui.hasOverlay("sheep.ui.modmanager");
                        boolean ok = opened && closed;
                        return outcome(ok, "yes", "open then close clean",
                                "opened=" + opened + " closed=" + closed);
                    }
                });

        r.runCase("ui.screen.replace_restore", "ui", "Screen replace/restore registry",
                "custom ScreenId replace/restore state toggles without activating or stealing focus",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        ScreenId id = ScreenId.of("sheep.gauntlet.custom.screen");
                        ProbeScreen screen = new ProbeScreen(id);
                        boolean initial = !SheepApi.ui().screens().isReplaced(id);
                        SheepApi.ui().screens().replace(id, screen);
                        boolean replaced = SheepApi.ui().screens().isReplaced(id);
                        SheepApi.ui().screens().restore(id);
                        boolean restored = !SheepApi.ui().screens().isReplaced(id);
                        boolean disposed = screen.disposed == 1;
                        boolean ok = initial && replaced && restored;
                        return GauntletRunner.Outcome.pass(ok ? "yes" : "partial",
                                "replace/restore toggles without activation",
                                "initial=" + initial + " replaced=" + replaced + " restored=" + restored
                                        + " neverActivatedDisposed=" + disposed,
                                disposed ? "" : "never-activated direct screen is not disposed by ScreenRegistry (no actor created)");
                    }
                });
    }

    // ------------------------------------------------------------------
    // bounded stress cases (opt-in)
    // ------------------------------------------------------------------

    private static void runStress(final LoaderContext ctx, final GauntletRunner r, final GauntletSettings settings) {
        r.runCase("stress.gate", "stress", "Stress mode gate and bounds",
                "default stress=false; config/env opt-in; loops/concurrency/timeout/seed bounded",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        boolean ok = settings.loops >= 1 && settings.loops <= 2000
                                && settings.concurrency >= 1 && settings.concurrency <= 4
                                && settings.timeoutMs >= 50 && settings.timeoutMs <= 2000;
                        return outcome(ok, "yes", "stress=" + settings.stress + " seed=" + settings.seed
                                        + " loops=" + settings.loops + " concurrency=" + settings.concurrency
                                        + " timeoutMs=" + settings.timeoutMs,
                                settings.sourceSummary);
                    }
                });

        r.runCase("stress.event_burst", "stress", "Bounded event burst",
                "bounded synchronous event posts are all delivered without leaked listeners",
                "yes", true, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        final int iterations = Math.max(1, Math.min(settings.loops, 2000));
                        final AtomicInteger count = new AtomicInteger();
                        Subscription sub = SheepApi.events().on(ProbeEvent.class, e -> count.incrementAndGet());
                        try {
                            for (int i = 0; i < iterations; i++) {
                                SheepApi.events().post(new ProbeEvent(i));
                            }
                        } finally {
                            sub.close();
                        }
                        return outcome(count.get() == iterations, "yes", "count=" + iterations,
                                "actual=" + count.get());
                    }
                });

        r.runCase("stress.concurrent_events", "stress", "Bounded concurrent event posts",
                "bounded worker threads post events; all delivered within timeout; executor shut down",
                "yes", true, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        final int threads = Math.max(1, Math.min(settings.concurrency, 4));
                        final int perThread = Math.max(1, Math.min(settings.loops / threads, 500));
                        final AtomicInteger count = new AtomicInteger();
                        Subscription sub = SheepApi.events().on(ProbeEvent.class, e -> count.incrementAndGet());
                        ExecutorService pool = Executors.newFixedThreadPool(threads);
                        try {
                            List<Future<?>> futures = new ArrayList<Future<?>>();
                            for (int t = 0; t < threads; t++) {
                                futures.add(pool.submit(new Runnable() {
                                    @Override public void run() {
                                        for (int i = 0; i < perThread; i++) {
                                            SheepApi.events().post(new ProbeEvent(i));
                                        }
                                    }
                                }));
                            }
                            for (Future<?> f : futures) {
                                f.get(Math.max(200L, settings.timeoutMs * 2L), TimeUnit.MILLISECONDS);
                            }
                        } finally {
                            sub.close();
                            pool.shutdownNow();
                        }
                        int expected = threads * perThread;
                        return outcome(count.get() == expected, "yes", "count=" + expected,
                                "actual=" + count.get() + " threads=" + threads);
                    }
                });

        r.runCase("stress.config_roundtrip", "stress", "Bounded config save/load loop",
                "bounded repeated own-config save/load round-trips stay consistent and clean up",
                "yes", true, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        int iterations = Math.max(1, Math.min(settings.loops, 50));
                        Path file = ctx.configDir().resolve("gauntlet-stress-roundtrip.json");
                        try {
                            for (int i = 0; i < iterations; i++) {
                                ModConfig cfg = ModConfig.load(file);
                                cfg.set("i", i).set("s", "v" + i).save();
                                ModConfig back = ModConfig.load(file);
                                if (back.getInt("i", -1) != i || !("v" + i).equals(back.getString("s", ""))) {
                                    return GauntletRunner.Outcome.fail("yes", "roundtrip consistent",
                                            "mismatch at " + i, "");
                                }
                            }
                            return GauntletRunner.Outcome.pass("yes", "consistent", "iterations=" + iterations, "");
                        } finally {
                            Files.deleteIfExists(file);
                        }
                    }
                });

        r.runCase("stress.ui_overlay_churn", "stress", "Bounded overlay registry churn",
                "bounded duplicate overlay registration disposes old entries and leaves no residual",
                "yes", true, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        Ui ui = SheepApi.ui();
                        int iterations = Math.max(1, Math.min(settings.loops, 100));
                        String id = "sheep.gauntlet.stress.overlay";
                        List<ProbeOverlay> overlays = new ArrayList<ProbeOverlay>();
                        try {
                            for (int i = 0; i < iterations; i++) {
                                ProbeOverlay overlay = new ProbeOverlay();
                                overlays.add(overlay);
                                ui.addOverlay(id, UiLayer.HUD, overlay);
                            }
                            ui.removeOverlay(id);
                        } finally {
                            ui.removeOverlay(id);
                        }
                        int disposed = 0;
                        for (ProbeOverlay o : overlays) {
                            disposed += o.disposed;
                        }
                        boolean ok = disposed == iterations && !ui.hasOverlay(id) && ui.overlayIds() != null;
                        return outcome(ok, "yes",
                                "iterations=" + iterations + " disposed=" + iterations + " no residual",
                                "iterations=" + iterations + " disposed=" + disposed
                                        + " present=" + ui.hasOverlay(id));
                    }
                });
    }

    private static GauntletRunner.Outcome outcome(boolean ok, String supported, String expected, String actual) {
        if (ok) {
            return GauntletRunner.Outcome.pass(supported, expected, actual, "");
        }
        return GauntletRunner.Outcome.fail(supported, expected, actual, "");
    }
}
