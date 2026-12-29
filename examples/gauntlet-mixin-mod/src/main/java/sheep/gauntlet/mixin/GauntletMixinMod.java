package sheep.gauntlet.mixin;

import sheep.loader.api.LoaderContext;
import sheep.loader.api.ModInitializer;

/** Entrypoint for the PC-only Mixin probe mod; only initializes passive reporting. */
public final class GauntletMixinMod implements ModInitializer {
    @Override
    public void onLoad(LoaderContext context) {
        try {
            GauntletMixinProbe.init(context == null ? null : context.configDir());
            if (context != null) {
                context.logger().info("[GAUNTLET][PASS] mixin-mod.onLoad id=" + context.mod().id()
                        + " version=" + context.mod().version() + " adapter=" + context.loader().adapterId());
            }
        } catch (Throwable ignored) {
            // Mixin probe must never abort startup; optional injectors use require=0.
        }
    }
}
