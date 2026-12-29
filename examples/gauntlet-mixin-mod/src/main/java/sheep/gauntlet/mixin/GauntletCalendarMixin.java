package sheep.gauntlet.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** PC-only static method injections and argument forwarding probe. */
@Mixin(targets = "aoc.kingdoms.lukasz.jakowski.Game_Calendar")
public abstract class GauntletCalendarMixin {
    @Inject(method = "updateDateNextTurn()V", at = @At("RETURN"), require = 0)
    private static void gauntlet$afterDateUpdate(CallbackInfo ci) {
        try {
            GauntletMixinProbe.hitOnce(GauntletMixinProbe.POINT_DATE_RETURN, "static no-arg");
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "nextDays(I)V", at = @At("HEAD"), require = 0)
    private static void gauntlet$nextDaysHead(int days, CallbackInfo ci) {
        try {
            GauntletMixinProbe.hitOnce(GauntletMixinProbe.POINT_NEXT_DAYS_HEAD, "days=" + days);
        } catch (Throwable ignored) {
        }
    }
}
