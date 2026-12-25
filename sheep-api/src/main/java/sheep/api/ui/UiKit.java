package sheep.api.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.CheckBox;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ProgressBar;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;

import java.util.function.Consumer;

/** Small programmatic widget kit used by custom overlays. */
public final class UiKit {
    private final Skin skin;
    private final UiTheme theme;

    public UiKit(Skin skin, UiTheme theme) {
        this.skin = skin;
        this.theme = theme;
    }

    public Skin skin() {
        return skin;
    }

    public UiTheme theme() {
        return theme;
    }

    public Label label(String text) {
        Label l = new Label(text, skin, "default");
        l.setColor(theme.text);
        return l;
    }

    public Label mutedLabel(String text) {
        Label l = new Label(text, skin, "default");
        l.setColor(theme.mutedText);
        return l;
    }

    public Label title(String text) {
        Label l = new Label(text, skin, "title");
        l.setColor(theme.text);
        return l;
    }

    public TextButton button(String text, final Runnable onClick) {
        TextButton b = new TextButton(text, skin, "default");
        if (onClick != null) {
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    onClick.run();
                }
            });
        }
        return b;
    }

    /** Vertical container with theme padding. */
    public Table column() {
        Table t = new Table(skin);
        t.defaults().pad(theme.pad / 2f);
        t.top().left();
        return t;
    }

    /** Panel table with themed background and padding. */
    public Table panel() {
        Table t = new Table(skin);
        t.setBackground(skin.newDrawable("white", theme.panel));
        t.pad(theme.pad * 1.5f);
        t.defaults().pad(theme.pad / 2f);
        return t;
    }

    public TextField textField(String text, String hint) {
        TextField field = new TextField(text == null ? "" : text, skin);
        field.setMessageText(hint == null ? "" : hint);
        return field;
    }

    public CheckBox checkBox(String text, boolean checked, final Consumer<Boolean> onChange) {
        final CheckBox box = new CheckBox(text == null ? "" : text, skin);
        box.setChecked(checked);
        if (onChange != null) {
            box.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    onChange.accept(box.isChecked());
                }
            });
        }
        return box;
    }

    public ProgressBar progressBar(float min, float max, float step, float initial) {
        ProgressBar bar = new ProgressBar(min, max, step, false, skin);
        bar.setValue(initial);
        return bar;
    }

    public Slider slider(float min, float max, float step, float initial, final Consumer<Float> onChange) {
        final Slider slider = new Slider(min, max, step, false, skin);
        slider.setValue(initial);
        if (onChange != null) {
            slider.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    onChange.accept(slider.getValue());
                }
            });
        }
        return slider;
    }

    public SelectBox<String> selectBox(String... items) {
        SelectBox<String> box = new SelectBox<String>(skin);
        if (items != null) {
            box.setItems(items);
        }
        return box;
    }

    public ScrollPane scrollPane(Actor content) {
        ScrollPane pane = new ScrollPane(content, skin);
        pane.setFadeScrollBars(false);
        pane.setScrollingDisabled(true, false);
        return pane;
    }

    public Window window(String title) {
        Window window = new Window(title == null ? "" : title, skin);
        window.setMovable(true);
        window.setResizable(false);
        window.pad(theme.pad);
        return window;
    }

    private static final java.util.concurrent.atomic.AtomicInteger DIALOG_IDS = new java.util.concurrent.atomic.AtomicInteger();

    /**
     * Shows a modal dialog overlay with a title, message and one OK button.
     * Must be called on the main thread after UI initialization. Returns the overlay id.
     */
    public String showModalDialog(String title, String message, String okText, final Runnable onOk) {
        final Ui ui = sheep.api.ui.impl.UiRuntime.ui();
        final String id = "sheep.ui.dialog." + DIALOG_IDS.incrementAndGet();
        ui.addOverlay(id, UiLayer.MODAL, new UiOverlay() {
            @Override
            public Actor createActor(final UiContext ctx) {
                Table root = new Table(ctx.kit().skin());
                root.setFillParent(true);
                root.setBackground(ctx.kit().skin().newDrawable("white", new Color(0f, 0f, 0f, 0.55f)));
                Table panel = ctx.kit().panel();
                Label heading = ctx.kit().title(title == null ? "" : title);
                heading.setColor(ctx.theme().accent);
                panel.add(heading).padBottom(10f).row();
                panel.add(ctx.kit().label(message == null ? "" : message)).padBottom(16f).row();
                panel.add(ctx.kit().button(okText == null ? "OK" : okText, new Runnable() {
                    @Override
                    public void run() {
                        ui.removeOverlay(id);
                        if (onOk != null) {
                            onOk.run();
                        }
                    }
                })).width(160f).height(46f).row();
                root.add(panel).width(560f);
                return root;
            }
        });
        return id;
    }

    /**
     * Shows a modal confirm dialog with OK and Cancel buttons. Returns the overlay id.
     * Must be called on the main thread; callbacks run on the main thread.
     */
    public String showConfirmDialog(String title, String message, String okText, String cancelText,
                                    final Runnable onOk, final Runnable onCancel) {
        final Ui ui = sheep.api.ui.impl.UiRuntime.ui();
        final String id = "sheep.ui.dialog." + DIALOG_IDS.incrementAndGet();
        ui.addOverlay(id, UiLayer.MODAL, new UiOverlay() {
            @Override
            public Actor createActor(final UiContext ctx) {
                Table root = new Table(ctx.kit().skin());
                root.setFillParent(true);
                root.setBackground(ctx.kit().skin().newDrawable("white", new Color(0f, 0f, 0f, 0.55f)));
                Table panel = ctx.kit().panel();
                Label heading = ctx.kit().title(title == null ? "" : title);
                heading.setColor(ctx.theme().accent);
                panel.add(heading).padBottom(10f).row();
                panel.add(ctx.kit().label(message == null ? "" : message)).padBottom(16f).row();
                Table buttons = new Table(ctx.kit().skin());
                buttons.add(ctx.kit().button(okText == null ? "OK" : okText, new Runnable() {
                    @Override
                    public void run() {
                        ui.removeOverlay(id);
                        if (onOk != null) onOk.run();
                    }
                })).width(160f).height(46f).padRight(8f);
                buttons.add(ctx.kit().button(cancelText == null ? "Cancel" : cancelText, new Runnable() {
                    @Override
                    public void run() {
                        ui.removeOverlay(id);
                        if (onCancel != null) onCancel.run();
                    }
                })).width(160f).height(46f);
                panel.add(buttons).right().row();
                root.add(panel).width(560f);
                return root;
            }
        });
        return id;
    }

    /**
     * Shows a modal single-line text input dialog. {@code onSubmit} receives the
     * entered text when OK is pressed. Returns the overlay id.
     */
    public String showInputDialog(String title, String message, String initialText, String hint,
                                  String okText, final java.util.function.Consumer<String> onSubmit) {
        final Ui ui = sheep.api.ui.impl.UiRuntime.ui();
        final String id = "sheep.ui.dialog." + DIALOG_IDS.incrementAndGet();
        ui.addOverlay(id, UiLayer.MODAL, new UiOverlay() {
            @Override
            public Actor createActor(final UiContext ctx) {
                Table root = new Table(ctx.kit().skin());
                root.setFillParent(true);
                root.setBackground(ctx.kit().skin().newDrawable("white", new Color(0f, 0f, 0f, 0.55f)));
                Table panel = ctx.kit().panel();
                Label heading = ctx.kit().title(title == null ? "" : title);
                heading.setColor(ctx.theme().accent);
                panel.add(heading).padBottom(10f).row();
                if (message != null && !message.isEmpty()) {
                    panel.add(ctx.kit().label(message)).padBottom(10f).row();
                }
                final TextField field = ctx.kit().textField(initialText == null ? "" : initialText, hint);
                panel.add(field).width(460f).height(48f).padBottom(14f).row();
                Table buttons = new Table(ctx.kit().skin());
                buttons.add(ctx.kit().button(okText == null ? "OK" : okText, new Runnable() {
                    @Override
                    public void run() {
                        String value = field.getText();
                        ui.removeOverlay(id);
                        if (onSubmit != null) onSubmit.accept(value);
                    }
                })).width(160f).height(46f).padRight(8f);
                buttons.add(ctx.kit().button("Cancel", new Runnable() {
                    @Override
                    public void run() {
                        ui.removeOverlay(id);
                    }
                })).width(160f).height(46f);
                panel.add(buttons).right().row();
                root.add(panel).width(600f);
                return root;
            }
        });
        return id;
    }

    public Color color(float r, float g, float b, float a) {
        return new Color(r, g, b, a);
    }
}
