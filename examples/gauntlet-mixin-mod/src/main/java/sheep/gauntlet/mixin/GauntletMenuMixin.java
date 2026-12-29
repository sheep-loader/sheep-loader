package sheep.gauntlet.mixin;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PC-only overloaded virtual method probes. cancellable=true is declared to
 * verify injection metadata, but the callbacks NEVER cancel or change return
 * values, so "Suppress native UI" style behavior is not altered.
 */
@Mixin(targets = "aoc.kingdoms.lukasz.menu.MenuManager")
public abstract class GauntletMenuMixin {
    @Inject(method = "draw(Lcom/badlogic/gdx/graphics/g2d/SpriteBatch;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void gauntlet$draw1Head(SpriteBatch batch, CallbackInfo ci) {
        try {
            GauntletMixinProbe.hitOnce(GauntletMixinProbe.POINT_DRAW1_HEAD, "batch=" + (batch != null));
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "draw(Lcom/badlogic/gdx/graphics/g2d/SpriteBatch;III)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void gauntlet$draw4Head(SpriteBatch batch, int a, int b, int c, CallbackInfo ci) {
        try {
            GauntletMixinProbe.hitOnce(GauntletMixinProbe.POINT_DRAW4_HEAD,
                    "batch=" + (batch != null) + ",ints=" + a + "," + b + "," + c);
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "actionDown(II)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void gauntlet$actionDownHead(int x, int y, CallbackInfoReturnable<Boolean> cir) {
        try {
            GauntletMixinProbe.hitOnce(GauntletMixinProbe.POINT_ACTION_DOWN_HEAD, "x=" + x + ",y=" + y);
        } catch (Throwable ignored) {
        }
    }
}
