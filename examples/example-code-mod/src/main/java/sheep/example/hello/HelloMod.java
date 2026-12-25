package sheep.example.hello;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import sheep.api.SheepApi;
import sheep.api.event.DateChangedEvent;
import sheep.api.event.EconomyIncomeEvent;
import sheep.api.event.FrameEvent;
import sheep.api.event.GameReadyEvent;
import sheep.api.event.GameShutdownEvent;
import sheep.api.event.LoaderReadyEvent;
import sheep.api.event.MonthChangedEvent;
import sheep.api.event.YearChangedEvent;
import sheep.api.ui.UiContext;
import sheep.api.ui.UiLayer;
import sheep.api.ui.UiOverlay;
import sheep.loader.api.LoaderContext;
import sheep.loader.api.ModInitializer;

/**
 * Example API mod: depends on sheep.api, subscribes to events and registers a
 * custom Scene2D HUD overlay. It never touches game files directly.
 */
public final class HelloMod implements ModInitializer {
    private long frames;
    private int dateLogs;

    @Override
    public void onLoad(final LoaderContext loader) {
        loader.logger().info("onLoad (example API mod, sheep-api " + SheepApi.API_VERSION + ")");
        // Per-mod isolated config directory: sheep-mod/.sheep/config/<modId>/config.json
        sheep.api.core.ModConfig config = SheepApi.config(loader.mod().id(), "config.json");
        if (!config.data().containsKey("hudEnabled")) {
            config.set("hudEnabled", Boolean.TRUE).set("frameLogInterval", 600);
            if (!config.trySave()) {
                loader.logger().warn("Unable to save example config");
            }
        }
        final int frameLogInterval = Math.max(60, config.getInt("frameLogInterval", 600));
        SheepApi.events().on(LoaderReadyEvent.class, e -> loader.logger().info("LoaderReadyEvent: Sheep API is ready"));
        SheepApi.events().on(sheep.api.event.WarDeclareEvent.class, e -> {
            // Cancellable before-event: call e.cancel() to veto a war declaration.
            loader.logger().info("WarDeclareEvent (cancellable): " + e.attackerCivId() + " -> " + e.defenderCivId());
        });
        SheepApi.events().on(GameReadyEvent.class, e -> loader.logger().info("GameReadyEvent: game create() finished"));
        SheepApi.events().on(FrameEvent.class, e -> {
            frames++;
            if (frames == 1 || frames % frameLogInterval == 0) {
                loader.logger().info("FrameEvent: frames=" + frames);
            }
        });
        SheepApi.events().on(DateChangedEvent.class, e -> {
            if (dateLogs < 5) {
                dateLogs++;
                loader.logger().info("DateChangedEvent: " + e.year() + "-" + e.month() + "-" + e.day() + " turn=" + e.turn());
            }
        });
        SheepApi.events().on(MonthChangedEvent.class, e -> loader.logger().info("MonthChangedEvent: turn=" + e.turn()));
        SheepApi.events().on(YearChangedEvent.class, e -> loader.logger().info("YearChangedEvent: turn=" + e.turn()));
        SheepApi.events().on(GameShutdownEvent.class, e -> loader.logger().info("GameShutdownEvent"));
        SheepApi.events().on(EconomyIncomeEvent.class, new java.util.function.Consumer<EconomyIncomeEvent>() {
            private int logs;

            @Override
            public void accept(EconomyIncomeEvent e) {
                if (logs < 3) {
                    logs++;
                    loader.logger().info("EconomyIncomeEvent: civ=" + e.civId() + " income=" + e.income());
                }
            }
        });

        // Example custom HUD overlay (Scene2D, drawn above the native UI).
        SheepApi.ui().addOverlay("sheep.example.hello.hud", UiLayer.HUD, new UiOverlay() {
            @Override
            public Actor createActor(UiContext ctx) {
                Table panel = ctx.kit().panel();
                Label title = ctx.kit().title("Sheep API");
                title.setColor(ctx.theme().accent);
                panel.add(title).left().row();
                panel.add(ctx.kit().label("Custom HUD overlay (Scene2D)")).left().row();
                panel.add(ctx.kit().mutedLabel("mods: " + loader.mod().id())).left().row();
                panel.pack();
                ctx.placeTopLeft(panel, 24f, 96f);
                return panel;
            }
        });

        // Experimental full-screen replacement is opt-in so the default example stays on the native UI.
        // Enable it for a manual test with the environment variable SHEEP_EXAMPLE_CUSTOM_MENU=1.
        boolean customMenu = "1".equals(System.getenv("SHEEP_EXAMPLE_CUSTOM_MENU"))
                || "true".equalsIgnoreCase(System.getenv("SHEEP_EXAMPLE_CUSTOM_MENU"));
        if (customMenu) {
            loader.logger().info("Custom main menu replacement enabled (experimental)");
            registerCustomMenu(loader);
        }
    }

    private void registerCustomMenu(final LoaderContext loader) {
        // Example full-screen replacement: replace the native main menu with a custom Scene2D screen.
        // Pressing "Restore native menu" removes the replacement, bringing the original menu back.
        SheepApi.ui().screens().replace(sheep.api.ui.ScreenIds.MAIN_MENU, new sheep.api.ui.UiScreen() {
            @Override
            public sheep.api.ui.ScreenId id() {
                return sheep.api.ui.ScreenIds.MAIN_MENU;
            }

            @Override
            public Actor createActor(final UiContext ctx) {
                Table root = new Table(ctx.kit().skin());
                root.setFillParent(true);
                root.setBackground(ctx.kit().skin().newDrawable("white", new com.badlogic.gdx.graphics.Color(0.03f, 0.05f, 0.08f, 0.92f)));
                Table panel = ctx.kit().panel();
                Label title = ctx.kit().title("AGE OF HISTORY III");
                title.setColor(ctx.theme().accent);
                panel.add(title).padBottom(8f).row();
                panel.add(ctx.kit().mutedLabel("Custom main menu rendered by Sheep API (Scene2D)")).padBottom(18f).row();
                panel.add(ctx.kit().button("Restore native menu", new Runnable() {
                    @Override
                    public void run() {
                        loader.logger().info("Restoring native MAIN_MENU screen");
                        SheepApi.ui().screens().restore(sheep.api.ui.ScreenIds.MAIN_MENU);
                    }
                })).width(360f).height(54f).padBottom(8f).row();
                panel.add(ctx.kit().button("Quit game", new Runnable() {
                    @Override
                    public void run() {
                        com.badlogic.gdx.Gdx.app.exit();
                    }
                })).width(360f).height(54f).row();
                root.add(panel).width(620f);
                return root;
            }
        });
    }
}
