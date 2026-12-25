package sheep.api.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sheep.api.core.SheepApiRuntime;

/** Fires {@code DateChangedEvent} after the game updates its calendar. */
@Mixin(targets = "aoc.kingdoms.lukasz.jakowski.Game_Calendar")
public abstract class MixinGameCalendar {
    @Shadow
    public static int TURN_ID;
    @Shadow
    public static int currentDay;
    @Shadow
    public static int currentMonth;
    @Shadow
    public static int currentYear;

    @Inject(method = "updateDateNextTurn()V", at = @At("RETURN"))
    private static void sheep$afterDateUpdate(CallbackInfo ci) {
        SheepApiRuntime.onDateChanged(TURN_ID, currentDay, currentMonth, currentYear);
    }
}
