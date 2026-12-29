package sheep.gauntlet.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * PC-only passive lifecycle injections. HEAD/RETURN/TAIL on AA_Game virtual
 * methods; no cancellation and no mutations of game state.
 */
@Mixin(targets = "aoc.kingdoms.lukasz.jakowski.AA_Game")
public abstract class GauntletLifecycleMixin {
    @Inject(method = "create()V", at = @At("HEAD"), require = 0)
    private void gauntlet$createHead(CallbackInfo ci) {
        try {
            GauntletMixinProbe.hit(GauntletMixinProbe.POINT_CREATE_HEAD, "args=none");
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "create()V", at = @At("RETURN"), require = 0)
    private void gauntlet$createReturn(CallbackInfo ci) {
        try {
            GauntletMixinProbe.hit(GauntletMixinProbe.POINT_CREATE_RETURN, "args=none");
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "render()V", at = @At("RETURN"), require = 0)
    private void gauntlet$renderReturn(CallbackInfo ci) {
        try {
            GauntletMixinProbe.hitOnce(GauntletMixinProbe.POINT_RENDER_RETURN, "first render frame");
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "dispose()V", at = @At("HEAD"), require = 0)
    private void gauntlet$disposeHead(CallbackInfo ci) {
        try {
            GauntletMixinProbe.hit(GauntletMixinProbe.POINT_DISPOSE_HEAD, "args=none");
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "dispose()V", at = @At("TAIL"), require = 0)
    private void gauntlet$disposeTail(CallbackInfo ci) {
        try {
            GauntletMixinProbe.hit(GauntletMixinProbe.POINT_DISPOSE_TAIL, "args=none");
            GauntletMixinProbe.onDisposeTail();
        } catch (Throwable ignored) {
        }
    }
}
