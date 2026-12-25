package sheep.api.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sheep.api.core.SheepApiRuntime;

/** Fires a mutable EconomyIncomeEvent around Game.getIncomeFromEconomy(int). */
@Mixin(targets = "aoc.kingdoms.lukasz.jakowski.Game")
public abstract class MixinGameEconomy {
    @Inject(method = "getIncomeFromEconomy(I)F", at = @At("RETURN"), cancellable = true)
    private static void sheep$onIncome(int civId, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(SheepApiRuntime.onEconomyIncome(civId, cir.getReturnValue()));
    }
}
