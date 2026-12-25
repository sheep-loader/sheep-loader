package sheep.api.ui.impl;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.CheckBox;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.List;
import com.badlogic.gdx.scenes.scene2d.ui.ProgressBar;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.utils.viewport.FitViewport;
import sheep.api.core.Scheduler;
import sheep.api.core.SheepApiRuntime;
import sheep.api.ui.FontManager;
import sheep.api.ui.ScreenId;
import sheep.api.ui.ScreenRegistry;
import sheep.api.ui.Ui;
import sheep.api.ui.UiContext;
import sheep.api.ui.UiKit;
import sheep.api.ui.UiLayer;
import sheep.api.ui.UiOverlay;
import sheep.api.ui.UiScreen;
import sheep.api.ui.UiScreenFactory;
import sheep.api.ui.UiTheme;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Owns the Scene2D stage used for custom Sheep UI: full-screen replacements,
 * HUD overlays, windows, modals and tooltips. Initialized lazily on the first
 * rendered frame after the GL context exists.
 */
public final class UiRuntime {
    public static final float LOGICAL_WIDTH = 1920f;
    public static final float LOGICAL_HEIGHT = 1080f;
    private static final UiImpl UI = new UiImpl();

    private UiRuntime() {
    }

    public static Ui ui() {
        return UI;
    }

    public static void onGameReady() {
        UI.gameReady = true;
    }

    public static void onFrame() {
        UI.frame();
    }

    public static void onShutdown() {
        UI.shutdown();
    }

    /**
     * Called by the MenuManager Mixin: suppresses native menu drawing/actions while a screen is replaced.
     * Never throws into the game render/input loop; on any error the native UI simply stays active.
     */
    public static boolean shouldSuppressNative() {
        try {
            return UI.shouldSuppressNativeNow();
        } catch (Throwable t) {
            return false;
        }
    }

    private static final class Entry {
        final UiLayer layer;
        final UiOverlay overlay;
        Actor actor;

        Entry(UiLayer layer, UiOverlay overlay) {
            this.layer = layer;
            this.overlay = overlay;
        }
    }

    private static final class ScreenEntry {
        final ScreenId id;
        final UiScreenFactory factory;
        final UiScreen direct;
        UiScreen screen;
        Actor actor;
        boolean created;
        boolean failed;

        ScreenEntry(ScreenId id, UiScreenFactory factory, UiScreen direct) {
            this.id = id;
            this.factory = factory;
            this.direct = direct;
        }
    }

    private static final class UiImpl implements Ui, UiContext.UiImplAccess, ScreenRegistry {
        final UiTheme theme = new UiTheme();
        final Map<String, Entry> overlays = new LinkedHashMap<String, Entry>();
        final Map<ScreenId, ScreenEntry> replacements = new LinkedHashMap<ScreenId, ScreenEntry>();
        final EnumMap<UiLayer, Group> layers = new EnumMap<UiLayer, Group>(UiLayer.class);
        boolean gameReady;
        boolean initialized;
        boolean initFailed;
        Stage stage;
        SpriteBatch batch;
        FitViewport viewport;
        Skin skin;
        UiKit kit;
        UiContext context;
        Group screenLayer;
        ScreenEntry activeScreen;
        ScreenId currentScreenId;
        int lastNativeViewId = Integer.MIN_VALUE;
        InputProcessor previousInput;
        InputMultiplexer installedMultiplexer;

        // ------------------------------------------------------------------
        // Overlays
        // ------------------------------------------------------------------

        @Override
        public void addOverlay(String id, UiLayer layer, UiOverlay overlay) {
            if (id == null || id.trim().isEmpty()) {
                throw new IllegalArgumentException("overlay id must not be empty");
            }
            if (layer == null || overlay == null) {
                throw new NullPointerException("layer and overlay are required");
            }
            Entry old = overlays.remove(id);
            if (old != null) {
                removeEntry(old);
            }
            Entry e = new Entry(layer, overlay);
            overlays.put(id, e);
            if (initialized) {
                createEntry(e);
            }
        }

        @Override
        public void removeOverlay(String id) {
            Entry e = overlays.remove(id);
            if (e != null) {
                removeEntry(e);
            }
        }

        @Override
        public boolean hasOverlay(String id) {
            return overlays.containsKey(id);
        }

        @Override
        public Set<String> overlayIds() {
            return new LinkedHashSet<String>(overlays.keySet());
        }

        @Override
        public UiTheme theme() {
            return theme;
        }

        @Override
        public UiKit kit() {
            return kit;
        }

        @Override
        public UiContext context() {
            return context;
        }

        @Override
        public float width() {
            return LOGICAL_WIDTH;
        }

        @Override
        public float height() {
            return LOGICAL_HEIGHT;
        }

        private final java.util.concurrent.atomic.AtomicInteger toastSeq = new java.util.concurrent.atomic.AtomicInteger();

        @Override
        public void toast(String message) {
            toast(message, 160);
        }

        @Override
        public void toast(final String message, int durationFrames) {
            final String id = "sheep.ui.toast." + toastSeq.incrementAndGet();
            final String text = message == null ? "" : message;
            addOverlay(id, UiLayer.TOOLTIP, new UiOverlay() {
                @Override
                public Actor createActor(UiContext ctx) {
                    Table root = new Table(ctx.kit().skin());
                    root.setFillParent(true);
                    root.top().padTop(32f);
                    Table panel = ctx.kit().panel();
                    panel.add(ctx.kit().label(text)).maxWidth(760f);
                    root.add(panel);
                    return root;
                }
            });
            int frames = Math.max(1, durationFrames);
            Scheduler scheduler = SheepApiRuntime.schedulerInternal();
            if (scheduler != null) {
                scheduler.runLater(frames, new Runnable() {
                    @Override
                    public void run() {
                        removeOverlay(id);
                    }
                });
            } else {
                removeOverlay(id);
            }
        }

        @Override
        public Group layerGroup(UiLayer layer) {
            return layers.get(layer);
        }

        private void removeEntry(Entry e) {
            if (e.actor != null) {
                e.actor.remove();
            }
            try {
                e.overlay.dispose();
            } catch (Throwable ignored) {
            }
        }

        private void createEntry(Entry e) {
            try {
                e.actor = e.overlay.createActor(context);
                if (e.actor != null) {
                    layers.get(e.layer).addActor(e.actor);
                }
            } catch (Throwable t) {
                Gdx.app.error("[sheep-ui]", "Overlay createActor failed (" + e.layer + ")", t);
            }
        }

        // ------------------------------------------------------------------
        // Screens
        // ------------------------------------------------------------------

        @Override
        public ScreenRegistry screens() {
            return this;
        }

        @Override
        public ScreenId currentScreen() {
            return currentScreenId != null ? currentScreenId : NativeBridge.currentScreenId();
        }

        @Override
        public void replace(ScreenId id, UiScreenFactory factory) {
            if (id == null || factory == null) {
                throw new NullPointerException("id and factory are required");
            }
            putScreen(new ScreenEntry(id, factory, null));
        }

        @Override
        public void replace(ScreenId id, UiScreen screen) {
            if (id == null || screen == null) {
                throw new NullPointerException("id and screen are required");
            }
            putScreen(new ScreenEntry(id, null, screen));
        }

        private void putScreen(ScreenEntry e) {
            ScreenEntry old = replacements.remove(e.id);
            if (old != null) {
                disposeScreenEntry(old);
            }
            replacements.put(e.id, e);
        }

        @Override
        public void restore(ScreenId id) {
            ScreenEntry old = replacements.remove(id);
            if (old != null) {
                disposeScreenEntry(old);
            }
        }

        @Override
        public boolean isReplaced(ScreenId id) {
            return replacements.containsKey(id);
        }

        private void disposeScreenEntry(ScreenEntry e) {
            boolean wasActive = (activeScreen == e);
            if (e.actor != null) {
                e.actor.remove();
            }
            if (e.screen != null) {
                if (wasActive) {
                    try {
                        e.screen.onHide();
                    } catch (Throwable ignored) {
                    }
                }
                try {
                    e.screen.dispose();
                } catch (Throwable ignored) {
                }
            }
            if (wasActive) {
                SheepApiRuntime.onScreenClose(e.id);
                activeScreen = null;
            }
        }

        boolean shouldSuppressNativeNow() {
            // Only suppress the native view once our replacement screen was actually
            // created and is currently active. On the transition frame the native UI
            // keeps drawing while the custom screen is built/drawn; if creation fails
            // the native screen stays visible instead of leaving a black frame.
            ScreenEntry active = activeScreen;
            if (active == null || active.failed || active.actor == null || active.screen == null) {
                return false;
            }
            ScreenId cur = NativeBridge.currentScreenId();
            if (cur == null || !cur.equals(active.id)) {
                return false;
            }
            return replacements.get(cur) == active;
        }

        private void ensureScreenCreated(ScreenEntry e) {
            if (e.created) {
                return;
            }
            e.created = true;
            try {
                e.screen = e.direct != null ? e.direct : e.factory.create(e.id);
                if (e.screen == null) {
                    throw new IllegalStateException("factory returned null for " + e.id);
                }
                e.actor = e.screen.createActor(context);
                if (e.actor != null) {
                    e.actor.setVisible(true);
                }
            } catch (Throwable t) {
                e.failed = true;
                Gdx.app.error("[sheep-ui]", "Failed to create custom screen " + e.id + "; native screen remains active", t);
            }
        }

        private void refreshScreen(float delta) {
            int viewId = NativeBridge.currentViewId();
            ScreenId cur = NativeBridge.currentScreenId();
            currentScreenId = cur;
            if (viewId != lastNativeViewId) {
                lastNativeViewId = viewId;
                SheepApiRuntime.onNativeScreenChanged(viewId, cur);
            }
            ScreenEntry wanted = cur == null ? null : replacements.get(cur);
            if (wanted != null && wanted.failed) {
                wanted = null;
            }
            if (wanted != activeScreen) {
                if (activeScreen != null) {
                    if (activeScreen.actor != null) {
                        activeScreen.actor.remove();
                    }
                    if (activeScreen.screen != null) {
                        try {
                            activeScreen.screen.onHide();
                        } catch (Throwable ignored) {
                        }
                    }
                    SheepApiRuntime.onScreenClose(activeScreen.id);
                }
                activeScreen = wanted;
                if (wanted != null) {
                    ensureScreenCreated(wanted);
                    if (wanted.failed) {
                        activeScreen = null;
                    } else {
                        if (wanted.actor != null && wanted.actor.getParent() == null) {
                            screenLayer.addActor(wanted.actor);
                        }
                        SheepApiRuntime.onScreenOpen(wanted.id);
                    }
                }
            }
            if (activeScreen != null && activeScreen.screen != null) {
                try {
                    activeScreen.screen.update(context, delta);
                } catch (Throwable t) {
                    Gdx.app.error("[sheep-ui]", "Screen update failed (" + activeScreen.id + ")", t);
                }
            }
        }

        // ------------------------------------------------------------------
        // Lifecycle
        // ------------------------------------------------------------------

        private void init() {
            viewport = new FitViewport(LOGICAL_WIDTH, LOGICAL_HEIGHT);
            batch = new SpriteBatch();
            stage = new Stage(viewport, batch);
            skin = new Skin();

            BitmapFont font = null;
            BitmapFont titleFont = null;
            if (theme.fontPath != null && !theme.fontPath.trim().isEmpty()) {
                try {
                    font = FontManager.loadFont(theme.fontPath, theme.fontSize);
                    titleFont = FontManager.loadFont(theme.fontPath, Math.max(theme.fontSize + 8, Math.round(theme.fontSize * 1.6f)));
                } catch (Throwable t) {
                    Gdx.app.error("[sheep-ui]", "Custom font failed (" + theme.fontPath + "); falling back to default BitmapFont", t);
                    font = null;
                    titleFont = null;
                }
            }
            if (font == null) {
                font = new BitmapFont();
                font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            }
            skin.add("default-font", font);
            if (titleFont == null) {
                titleFont = new BitmapFont();
                titleFont.getData().setScale(1.8f);
                titleFont.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            }
            skin.add("title-font", titleFont);

            Pixmap pix = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            pix.setColor(Color.WHITE);
            pix.fill();
            Texture white = new Texture(pix);
            pix.dispose();
            skin.add("white", white);

            Label.LabelStyle labelStyle = new Label.LabelStyle(font, theme.text);
            skin.add("default", labelStyle, Label.LabelStyle.class);
            Label.LabelStyle titleStyle = new Label.LabelStyle(titleFont, theme.text);
            skin.add("title", titleStyle, Label.LabelStyle.class);

            TextButton.TextButtonStyle buttonStyle = new TextButton.TextButtonStyle();
            buttonStyle.font = font;
            buttonStyle.fontColor = theme.text;
            buttonStyle.downFontColor = theme.text;
            buttonStyle.overFontColor = Color.WHITE;
            buttonStyle.up = skin.newDrawable("white", theme.button);
            buttonStyle.over = skin.newDrawable("white", theme.buttonHover);
            buttonStyle.down = skin.newDrawable("white", theme.buttonPressed);
            buttonStyle.disabled = skin.newDrawable("white", new Color(0.16f, 0.18f, 0.22f, 0.8f));
            buttonStyle.pressedOffsetY = -1f;
            skin.add("default", buttonStyle, TextButton.TextButtonStyle.class);

            TextField.TextFieldStyle fieldStyle = new TextField.TextFieldStyle();
            fieldStyle.font = font;
            fieldStyle.fontColor = theme.text;
            fieldStyle.focusedFontColor = Color.WHITE;
            fieldStyle.background = skin.newDrawable("white", new Color(0.08f, 0.10f, 0.14f, 1f));
            fieldStyle.focusedBackground = skin.newDrawable("white", new Color(0.13f, 0.16f, 0.22f, 1f));
            fieldStyle.cursor = skin.newDrawable("white", theme.accent);
            fieldStyle.selection = skin.newDrawable("white", new Color(theme.accent.r, theme.accent.g, theme.accent.b, 0.35f));
            skin.add("default", fieldStyle, TextField.TextFieldStyle.class);

            CheckBox.CheckBoxStyle checkStyle = new CheckBox.CheckBoxStyle();
            checkStyle.font = font;
            checkStyle.fontColor = theme.text;
            checkStyle.checkboxOff = skin.newDrawable("white", theme.button);
            checkStyle.checkboxOn = skin.newDrawable("white", theme.accent);
            checkStyle.checkboxOver = skin.newDrawable("white", theme.buttonHover);
            skin.add("default", checkStyle, CheckBox.CheckBoxStyle.class);

            ProgressBar.ProgressBarStyle progressStyle = new ProgressBar.ProgressBarStyle();
            progressStyle.background = skin.newDrawable("white", theme.buttonPressed);
            progressStyle.knobBefore = skin.newDrawable("white", theme.accent);
            skin.add("default", progressStyle, ProgressBar.ProgressBarStyle.class);

            Slider.SliderStyle sliderStyle = new Slider.SliderStyle();
            sliderStyle.background = skin.newDrawable("white", theme.buttonPressed);
            sliderStyle.knob = skin.newDrawable("white", theme.accent);
            skin.add("default", sliderStyle, Slider.SliderStyle.class);

            ScrollPane.ScrollPaneStyle scrollStyle = new ScrollPane.ScrollPaneStyle();
            scrollStyle.vScroll = skin.newDrawable("white", new Color(0.08f, 0.10f, 0.14f, 0.8f));
            scrollStyle.vScrollKnob = skin.newDrawable("white", theme.panelBorder);
            scrollStyle.hScroll = skin.newDrawable("white", new Color(0.08f, 0.10f, 0.14f, 0.8f));
            scrollStyle.hScrollKnob = skin.newDrawable("white", theme.panelBorder);
            skin.add("default", scrollStyle, ScrollPane.ScrollPaneStyle.class);

            List.ListStyle listStyle = new List.ListStyle();
            listStyle.font = font;
            listStyle.fontColorSelected = theme.text;
            listStyle.fontColorUnselected = theme.mutedText;
            listStyle.selection = skin.newDrawable("white", theme.buttonHover);
            listStyle.background = skin.newDrawable("white", theme.background);
            skin.add("default", listStyle, List.ListStyle.class);

            SelectBox.SelectBoxStyle selectStyle = new SelectBox.SelectBoxStyle();
            selectStyle.font = font;
            selectStyle.fontColor = theme.text;
            selectStyle.overFontColor = Color.WHITE;
            selectStyle.background = skin.newDrawable("white", theme.button);
            selectStyle.backgroundOver = skin.newDrawable("white", theme.buttonHover);
            selectStyle.scrollStyle = scrollStyle;
            selectStyle.listStyle = listStyle;
            skin.add("default", selectStyle, SelectBox.SelectBoxStyle.class);

            Window.WindowStyle windowStyle = new Window.WindowStyle();
            windowStyle.titleFont = font;
            windowStyle.titleFontColor = theme.accent;
            windowStyle.background = skin.newDrawable("white", theme.panel);
            skin.add("default", windowStyle, Window.WindowStyle.class);

            kit = new UiKit(skin, theme);
            context = new UiContext(stage, theme, kit, this);

            screenLayer = new Group();
            screenLayer.setSize(LOGICAL_WIDTH, LOGICAL_HEIGHT);
            screenLayer.setTransform(false);
            stage.addActor(screenLayer);

            for (UiLayer layer : UiLayer.values()) {
                Group g = new Group();
                g.setSize(LOGICAL_WIDTH, LOGICAL_HEIGHT);
                g.setTransform(false);
                layers.put(layer, g);
                stage.addActor(g);
            }
            for (Entry e : overlays.values()) {
                createEntry(e);
            }

            previousInput = Gdx.input.getInputProcessor();
            UiInputProcessor uiInput = new UiInputProcessor(stage, this);
            if (previousInput != null) {
                installedMultiplexer = new InputMultiplexer(uiInput, previousInput);
                Gdx.input.setInputProcessor(installedMultiplexer);
            } else {
                Gdx.input.setInputProcessor(uiInput);
            }
            initialized = true;
        }

        boolean hasModal() {
            for (Entry e : overlays.values()) {
                if (e.layer == UiLayer.MODAL) {
                    if (e.actor == null || e.actor.isVisible()) {
                        return true;
                    }
                }
            }
            return false;
        }

        boolean capturesAllInputNow() {
            if (activeScreen != null && activeScreen.screen != null && activeScreen.screen.captureAllInput()) {
                return true;
            }
            return hasModal();
        }

        void frame() {
            if (!gameReady) {
                return;
            }
            if (!initialized) {
                if (initFailed) {
                    return;
                }
                try {
                    init();
                } catch (Throwable t) {
                    initFailed = true;
                    Gdx.app.error("[sheep-ui]", "Custom UI initialization failed; native UI remains active", t);
                    return;
                }
            }
            float delta = Math.min(Gdx.graphics.getDeltaTime(), 0.1f);
            viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
            float w = viewport.getWorldWidth();
            float h = viewport.getWorldHeight();
            screenLayer.setSize(w, h);
            for (Group g : layers.values()) {
                g.setSize(w, h);
            }
            refreshScreen(delta);
            for (Entry e : overlays.values()) {
                if (e.actor == null) {
                    continue;
                }
                try {
                    e.overlay.update(context, delta);
                } catch (Throwable t) {
                    Gdx.app.error("[sheep-ui]", "Overlay update failed", t);
                }
            }
            viewport.apply();
            stage.act(delta);
            stage.draw();
        }

        void shutdown() {
            if (!initialized) {
                return;
            }
            initialized = false;
            activeScreen = null;
            for (ScreenEntry e : replacements.values()) {
                if (e.screen != null) {
                    try {
                        e.screen.dispose();
                    } catch (Throwable ignored) {
                    }
                }
            }
            replacements.clear();
            for (Entry e : overlays.values()) {
                try {
                    e.overlay.dispose();
                } catch (Throwable ignored) {
                }
            }
            try {
                if (Gdx.input != null && previousInput != null) {
                    InputProcessor current = Gdx.input.getInputProcessor();
                    if (current == installedMultiplexer) {
                        Gdx.input.setInputProcessor(previousInput);
                    }
                }
            } catch (Throwable ignored) {
            }
            try {
                if (stage != null) {
                    stage.dispose();
                }
            } catch (Throwable ignored) {
            }
            try {
                if (batch != null) {
                    batch.dispose();
                }
            } catch (Throwable ignored) {
            }
            try {
                if (skin != null) {
                    skin.dispose();
                }
            } catch (Throwable ignored) {
            }
            try {
                FontManager.disposeAll();
            } catch (Throwable ignored) {
            }
            initialized = false;
        }
    }

    private static final class UiInputProcessor implements InputProcessor {
        private final Stage stage;
        private final UiImpl ui;

        UiInputProcessor(Stage stage, UiImpl ui) {
            this.stage = stage;
            this.ui = ui;
        }

        @Override
        public boolean keyDown(int keycode) {
            return stage.keyDown(keycode) || ui.capturesAllInputNow();
        }

        @Override
        public boolean keyUp(int keycode) {
            return stage.keyUp(keycode) || ui.capturesAllInputNow();
        }

        @Override
        public boolean keyTyped(char character) {
            return stage.keyTyped(character) || ui.capturesAllInputNow();
        }

        @Override
        public boolean touchDown(int screenX, int screenY, int pointer, int button) {
            return stage.touchDown(screenX, screenY, pointer, button) || ui.capturesAllInputNow();
        }

        @Override
        public boolean touchUp(int screenX, int screenY, int pointer, int button) {
            return stage.touchUp(screenX, screenY, pointer, button) || ui.capturesAllInputNow();
        }

        @Override
        public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
            return ui.capturesAllInputNow();
        }

        @Override
        public boolean touchDragged(int screenX, int screenY, int pointer) {
            return stage.touchDragged(screenX, screenY, pointer) || ui.capturesAllInputNow();
        }

        @Override
        public boolean mouseMoved(int screenX, int screenY) {
            return stage.mouseMoved(screenX, screenY) || ui.capturesAllInputNow();
        }

        @Override
        public boolean scrolled(float amountX, float amountY) {
            return stage.scrolled(amountX, amountY) || ui.capturesAllInputNow();
        }
    }
}
