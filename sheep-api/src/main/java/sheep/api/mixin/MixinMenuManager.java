package sheep.api.mixin;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sheep.api.ui.impl.UiRuntime;

/** Hooks native menu drawing and pointer actions so custom UiScreen replacements can take over. */
@Mixin(targets = "aoc.kingdoms.lukasz.menu.MenuManager")
public abstract class MixinMenuManager {
    @Inject(method = "draw(Lcom/badlogic/gdx/graphics/g2d/SpriteBatch;)V", at = @At("HEAD"), cancellable = true)
    private void sheep$suppressDraw(SpriteBatch batch, CallbackInfo ci) {
        if (UiRuntime.shouldSuppressNative()) {
            ci.cancel();
        }
    }

    @Inject(method = "draw(Lcom/badlogic/gdx/graphics/g2d/SpriteBatch;III)V", at = @At("HEAD"), cancellable = true)
    private void sheep$suppressDraw3(SpriteBatch batch, int a, int b, int c, CallbackInfo ci) {
        if (UiRuntime.shouldSuppressNative()) {
            ci.cancel();
        }
    }

    @Inject(method = "drawToast(Lcom/badlogic/gdx/graphics/g2d/SpriteBatch;)V", at = @At("HEAD"), cancellable = true)
    private void sheep$suppressToast(SpriteBatch batch, CallbackInfo ci) {
        if (UiRuntime.shouldSuppressNative()) {
            ci.cancel();
        }
    }

    @Inject(method = "actionDown(II)Z", at = @At("HEAD"), cancellable = true)
    private void sheep$suppressActionDown(int x, int y, CallbackInfoReturnable<Boolean> cir) {
        if (UiRuntime.shouldSuppressNative()) {
            cir.setReturnValue(Boolean.FALSE);
        }
    }

    @Inject(method = "actionMove(II)Z", at = @At("HEAD"), cancellable = true)
    private void sheep$suppressActionMove(int x, int y, CallbackInfoReturnable<Boolean> cir) {
        if (UiRuntime.shouldSuppressNative()) {
            cir.setReturnValue(Boolean.FALSE);
        }
    }

    @Inject(method = "actionUp(IIII)Z", at = @At("HEAD"), cancellable = true)
    private void sheep$suppressActionUp(int x, int y, int a, int b, CallbackInfoReturnable<Boolean> cir) {
        if (UiRuntime.shouldSuppressNative()) {
            cir.setReturnValue(Boolean.FALSE);
        }
    }
}
