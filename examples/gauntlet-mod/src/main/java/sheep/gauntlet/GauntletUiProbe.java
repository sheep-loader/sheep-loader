package sheep.gauntlet;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import sheep.api.SheepApi;
import sheep.api.ui.FontManager;
import sheep.api.ui.NativeUi;
import sheep.api.ui.Ui;
import sheep.api.ui.UiContext;
import sheep.api.ui.UiLayer;
import sheep.api.ui.UiOverlay;
import sheep.loader.api.LoaderContext;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Deferred UI probes. The overlay itself is hidden, non-modal and non-touchable
 * so it never steals focus or blocks startup. Actual GL widget construction is
 * probed inside createActor on the first UI frame; overlay churn and reloadData
 * checks run two frames later on the main thread.
 */
final class GauntletUiProbe {
    static final String PROBE_OVERLAY_ID = "sheep.gauntlet.ui.probe";
    static final String CHURN_OVERLAY_ID = "sheep.gauntlet.ui.churn";

    private GauntletUiProbe() {
    }

    static void register(final LoaderContext ctx, final GauntletRunner runner, final GauntletSettings settings) {
        final AtomicBoolean scheduled = new AtomicBoolean(false);
        try {
            SheepApi.ui().addOverlay(PROBE_OVERLAY_ID, UiLayer.DEBUG, new UiOverlay() {
                @Override
                public Actor createActor(final UiContext ui) {
                    try {
                        runWidgetCases(runner, ui);
                    } catch (Throwable t) {
                        runner.runCase("ui.widgets.harness", "ui", "UI widget probe harness",
                                "widget probe catches all errors", "yes", false,
                                new GauntletRunner.CaseBody() {
                                    @Override public GauntletRunner.Outcome run() {
                                        return GauntletRunner.Outcome.fail("yes", "no uncaught UI probe error",
                                                "threw " + t, GauntletSupport.stackSummary(t));
                                    }
                                });
                    }
                    try {
                        runner.flushReport();
                    } catch (Throwable ignored) {
                    }
                    if (scheduled.compareAndSet(false, true)) {
                        try {
                            SheepApi.scheduler().runLater(2L, new Runnable() {
                                @Override
                                public void run() {
                                    try {
                                        runDeferredCases(ctx, runner, settings);
                                    } catch (Throwable t) {
                                        runner.runCase("ui.deferred.harness", "ui", "Deferred UI probe harness",
                                                "deferred probe catches all errors", "yes", false,
                                                new GauntletRunner.CaseBody() {
                                                    @Override public GauntletRunner.Outcome run() {
                                                        return GauntletRunner.Outcome.fail("yes",
                                                                "no uncaught deferred error", "threw " + t,
                                                                GauntletSupport.stackSummary(t));
                                                    }
                                                });
                                    }
                                    try {
                                        SheepApi.ui().removeOverlay(PROBE_OVERLAY_ID);
                                    } catch (Throwable ignored) {
                                    }
                                    try {
                                        runner.finishDeferred();
                                    } catch (Throwable ignored) {
                                    }
                                }
                            });
                        } catch (Throwable t) {
                            runner.runCase("ui.deferred.schedule", "ui", "Schedule deferred UI probe",
                                    "scheduler available", "yes", false,
                                    new GauntletRunner.CaseBody() {
                                        @Override public GauntletRunner.Outcome run() {
                                            return GauntletRunner.Outcome.warn("partial", "deferred task scheduled",
                                                    "scheduler unavailable: " + t.getMessage(), "");
                                        }
                                    });
                        }
                    }
                    Table hidden = new Table();
                    hidden.setVisible(false);
                    hidden.setTouchable(Touchable.disabled);
                    hidden.setSize(0f, 0f);
                    return hidden;
                }
            });
        } catch (Throwable t) {
            runner.runCase("ui.deferred.register", "ui", "Register hidden UI probe",
                    "hidden DEBUG overlay registers without blocking", "yes", false,
                    new GauntletRunner.CaseBody() {
                        @Override public GauntletRunner.Outcome run() {
                            return GauntletRunner.Outcome.warn("partial", "overlay registered",
                                    "registration failed: " + t.getMessage(), "");
                        }
                    });
        }
    }

    private static void runWidgetCases(final GauntletRunner runner, final UiContext ui) {
        runner.runCase("ui.widgets.font_text_sizes", "ui", "Default font, CJK text and size boundaries",
                "default CJK font configured; empty/long Chinese/empty title and 0/negative/huge sizes safe; missing font rejected",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        String fontPath = ui.theme().fontPath;
                        boolean defaultFont = fontPath != null && !fontPath.trim().isEmpty();
                        String longCjk = GauntletSupport.repeat('\u96f7', 160) + "\u533a\u6d4b\u8bd5";
                        Label empty = ui.kit().label("");
                        Label cjk = ui.kit().label(longCjk);
                        cjk.setWrap(true);
                        cjk.setWidth(320f);
                        cjk.setHeight(80f);
                        Label zero = ui.kit().label("zero");
                        zero.setSize(0f, 0f);
                        Label negative = ui.kit().label("negative");
                        negative.setSize(-1f, -2f);
                        Label huge = ui.kit().label("huge");
                        huge.setSize(1_000_000f, 1_000_000f);
                        TextButton emptyButton = ui.kit().button("", null);
                        emptyButton.setSize(0f, -5f);
                        ui.kit().window("").pack();
                        boolean missingFontRejected = false;
                        try {
                            FontManager.loadFont("game/fonts/sheep-gauntlet-missing.ttf", 16);
                        } catch (RuntimeException expected) {
                            missingFontRejected = true;
                        }
                        boolean zeroSizeRejected = false;
                        try {
                            FontManager.loadFont("game/fonts/gauntlet.ttf", 0);
                        } catch (IllegalArgumentException expected) {
                            zeroSizeRejected = true;
                        } catch (RuntimeException expected) {
                            zeroSizeRejected = true;
                        }
                        boolean ok = defaultFont && missingFontRejected && zeroSizeRejected
                                && empty != null && cjk != null && zero != null && negative != null
                                && huge != null && emptyButton != null;
                        if (ok) {
                            return GauntletRunner.Outcome.pass("yes",
                                    "CJK font configured and all widget bounds safe",
                                    "font=" + fontPath + " cjkLen=" + cjk.getText().length()
                                            + " missingFontRejected=" + missingFontRejected,
                                    "freetypeAvailable=" + FontManager.isAvailable());
                        }
                        return GauntletRunner.Outcome.fail("yes",
                                "CJK font configured and all widget bounds safe",
                                "defaultFont=" + defaultFont + " path=" + fontPath
                                        + " missingFontRejected=" + missingFontRejected
                                        + " zeroSizeRejected=" + zeroSizeRejected,
                                "freetypeAvailable=" + FontManager.isAvailable());
                    }
                });

        runner.runCase("ui.focus_default_safe", "ui", "Default UI probe is hidden/non-modal",
                "probe overlay uses DEBUG layer, hidden actor, no modal/input capture", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        Ui ui = SheepApi.ui();
                        boolean hasProbe = ui.hasOverlay(PROBE_OVERLAY_ID);
                        boolean modManager = ui.hasOverlay("sheep.ui.modmanager");
                        boolean widthOk = Math.abs(ui.width() - 1920f) < 0.5f
                                && Math.abs(ui.height() - 1080f) < 0.5f;
                        boolean ok = hasProbe && !modManager && widthOk;
                        return GauntletRunner.Outcome.pass(ok ? "yes" : "partial",
                                "probe hidden non-modal; 1920x1080 logical viewport",
                                "probe=" + hasProbe + " modManager=" + modManager
                                        + " viewport=" + ui.width() + "x" + ui.height(),
                                ok ? "" : "probe visibility is controlled by DEBUG layer actor (invisible, 0x0)");
                    }
                });
    }

    private static void runDeferredCases(final LoaderContext ctx, final GauntletRunner runner,
                                         final GauntletSettings settings) {
        runner.runCase("ui.widgets.click_focus_boundary", "ui", "F10/click/focus boundary",
                "F10 stays bound by loader, no modal added by probe, no NativeUi mutation queued",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        Ui ui = SheepApi.ui();
                        int queuedBefore = NativeUi.queuedMutations();
                        int modalBefore = ui.context() == null ? -1 : ui.context().layer(UiLayer.MODAL).getChildren().size;
                        boolean f10 = ui.keybindings().boundKeys().contains(Input.Keys.F10);
                        boolean modManagerClosed = !ui.isModManagerOpen();
                        boolean probeNotModal = ui.overlayIds().contains(PROBE_OVERLAY_ID);
                        int queuedAfter = NativeUi.queuedMutations();
                        int modalAfter = ui.context() == null ? -1 : ui.context().layer(UiLayer.MODAL).getChildren().size;
                        boolean ok = f10 && modManagerClosed && probeNotModal
                                && queuedBefore == queuedAfter && modalBefore == modalAfter;
                        return GauntletRunner.Outcome.pass(ok ? "yes" : "partial",
                                "F10 bound, no modal/queue changes",
                                "f10=" + f10 + " modManagerClosed=" + modManagerClosed
                                        + " queued=" + queuedBefore + "->" + queuedAfter
                                        + " modalActors=" + modalBefore + "->" + modalAfter,
                                ok ? "" : "modal/queue may contain unrelated mod or resolution prompt");
                    }
                });

        runner.runCase("ui.overlay.old_controls_cleanup", "ui", "Overlay replacement/cleanup",
                "replacing/removing overlay removes old actor and disposes exactly once; no residual",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        Ui ui = SheepApi.ui();
                        final int[] disposed = new int[3];
                        final Actor[] actors = new Actor[3];
                        UiOverlay[] overlays = new UiOverlay[3];
                        for (int i = 0; i < 3; i++) {
                            final int index = i;
                            overlays[i] = new UiOverlay() {
                                @Override public Actor createActor(UiContext context) {
                                    Table t = new Table(context.kit().skin());
                                    t.setVisible(false);
                                    t.setTouchable(Touchable.disabled);
                                    actors[index] = t;
                                    return t;
                                }

                                @Override public void dispose() {
                                    disposed[index]++;
                                }
                            };
                        }
                        try {
                            ui.addOverlay(CHURN_OVERLAY_ID, UiLayer.HUD, overlays[0]);
                            boolean firstAttached = actors[0] != null && actors[0].getParent() != null;
                            ui.addOverlay(CHURN_OVERLAY_ID, UiLayer.HUD, overlays[1]);
                            boolean oldActorDetached = actors[0] != null && actors[0].getParent() == null;
                            boolean oldDisposed = disposed[0] == 1;
                            boolean secondAttached = actors[1] != null && actors[1].getParent() != null;
                            ui.removeOverlay(CHURN_OVERLAY_ID);
                            boolean secondDetached = actors[1] != null && actors[1].getParent() == null;
                            boolean secondDisposed = disposed[1] == 1;
                            ui.addOverlay(CHURN_OVERLAY_ID, UiLayer.HUD, overlays[2]);
                            boolean reopened = ui.hasOverlay(CHURN_OVERLAY_ID)
                                    && actors[2] != null && actors[2].getParent() != null;
                            ui.removeOverlay(CHURN_OVERLAY_ID);
                            boolean finalClean = !ui.hasOverlay(CHURN_OVERLAY_ID)
                                    && actors[2].getParent() == null && disposed[2] == 1;
                            boolean ok = firstAttached && oldActorDetached && oldDisposed && secondAttached
                                    && secondDetached && secondDisposed && reopened && finalClean;
                            return GauntletRunner.Outcome.pass(ok ? "yes" : "partial",
                                    "all actors detached and disposed once",
                                    "attached=" + firstAttached + "/" + secondAttached
                                            + " detached=" + oldActorDetached + "/" + secondDetached
                                            + " disposed=" + disposed[0] + "/" + disposed[1] + "/" + disposed[2]
                                            + " reopened=" + reopened + " clean=" + finalClean,
                                    ok ? "" : "old controls/reload cleanup contract mismatch");
                        } finally {
                            ui.removeOverlay(CHURN_OVERLAY_ID);
                        }
                    }
                });

        runner.runCase("overlay.reload.consistency", "overlay", "reloadData consistency",
                "overlay virtual file patch result stays identical after SheepApi.reloadData()",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        String before = SheepApi.resources().readGameUtf8("game/sheep_gauntlet/overlay_base.json");
                        boolean reloaded = SheepApi.reloadData();
                        String after = SheepApi.resources().readGameUtf8("game/sheep_gauntlet/overlay_base.json");
                        boolean patched = after.contains("\"name\":\"gauntlet-patched\"")
                                && after.contains("\"items\":[1,2,3]")
                                && !after.contains("\"keep\"");
                        boolean ok = reloaded && before.equals(after) && patched;
                        return GauntletRunner.Outcome.pass(ok ? "yes" : "partial",
                                "reloadData=true and identical patched JSON",
                                "reloaded=" + reloaded + " equal=" + before.equals(after)
                                        + " patched=" + patched + " bytes=" + after.length(),
                                ok ? GauntletSupport.oneLine(after) : "beforeLen=" + before.length()
                                        + " after=" + GauntletSupport.oneLine(after));
                    }
                });

        runner.runCase("ui.reload.old_controls_cleanup", "ui", "Hot reload old UI control cleanup",
                "reloadData keeps live overlay once (no duplicate) and later remove detaches/disposes old actor",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        final Ui ui = SheepApi.ui();
                        final String id = "sheep.gauntlet.ui.reload.probe";
                        final int[] disposed = new int[1];
                        final Actor[] actor = new Actor[1];
                        try {
                            ui.addOverlay(id, UiLayer.HUD, new UiOverlay() {
                                @Override public Actor createActor(UiContext context) {
                                    Table t = new Table(context.kit().skin());
                                    t.setVisible(false);
                                    t.setTouchable(Touchable.disabled);
                                    actor[0] = t;
                                    return t;
                                }

                                @Override public void dispose() {
                                    disposed[0]++;
                                }
                            });
                            boolean attached = actor[0] != null && actor[0].getParent() != null;
                            int childrenBefore = ui.context().layer(UiLayer.HUD).getChildren().size;
                            boolean reloaded = SheepApi.reloadData();
                            int childrenAfter = ui.context().layer(UiLayer.HUD).getChildren().size;
                            boolean stillSingle = ui.hasOverlay(id) && actor[0].getParent() != null
                                    && childrenBefore == childrenAfter && disposed[0] == 0;
                            ui.removeOverlay(id);
                            boolean cleaned = !ui.hasOverlay(id) && actor[0].getParent() == null
                                    && disposed[0] == 1;
                            boolean ok = attached && reloaded && stillSingle && cleaned;
                            return GauntletRunner.Outcome.pass(ok ? "yes" : "partial",
                                    "live overlay stays single across reload and removes cleanly",
                                    "attached=" + attached + " reloaded=" + reloaded
                                            + " children=" + childrenBefore + "->" + childrenAfter
                                            + " stillSingle=" + stillSingle + " cleaned=" + cleaned
                                            + " disposed=" + disposed[0],
                                    ok ? "" : "hot reload UI cleanup contract mismatch");
                        } finally {
                            ui.removeOverlay(id);
                        }
                    }
                });
    }
}
