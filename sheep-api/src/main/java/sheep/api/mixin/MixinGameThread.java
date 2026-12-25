package sheep.api.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sheep.api.core.SheepApiRuntime;

/** Fires month/year events after the corresponding game thread update methods. */
@Mixin(targets = "aoc.kingdoms.lukasz.jakowski.GameThreads.GameThread")
public abstract class MixinGameThread {
    @Inject(method = "updateNewMonth()V", at = @At("RETURN"))
    private void sheep$afterMonth(CallbackInfo ci) {
        SheepApiRuntime.onMonthChanged(SheepApiRuntime.currentTurn());
    }

    @Inject(method = "updateNewYear()V", at = @At("RETURN"))
    private void sheep$afterYear(CallbackInfo ci) {
        SheepApiRuntime.onYearChanged(SheepApiRuntime.currentTurn());
    }
}
