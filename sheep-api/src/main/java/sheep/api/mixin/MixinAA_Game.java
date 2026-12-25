package sheep.api.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sheep.api.core.SheepApiRuntime;

/** Sheep API lifecycle Mixin: fires API events from AA_Game without touching game files. */
@Mixin(targets = "aoc.kingdoms.lukasz.jakowski.AA_Game")
public abstract class MixinAA_Game {
    @Inject(method = "create()V", at = @At("RETURN"))
    private void sheep$onGameReady(CallbackInfo ci) {
        SheepApiRuntime.onGameReady();
    }

    @Inject(method = "render()V", at = @At("RETURN"))
    private void sheep$onFrame(CallbackInfo ci) {
        SheepApiRuntime.onFrame();
    }

    @Inject(method = "dispose()V", at = @At("HEAD"))
    private void sheep$onDispose(CallbackInfo ci) {
        SheepApiRuntime.onShutdown();
    }
}
