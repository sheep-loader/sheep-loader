package sheep.example.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sheep.loader.SheepRuntime;

/** Proof-of-concept raw Mixin mod: injects directly into AA_Game.create() without sheep-api. */
@Mixin(targets = "aoc.kingdoms.lukasz.jakowski.AA_Game")
public abstract class ExampleLifecycleMixin {
    @Inject(method = "create()V", at = @At("RETURN"))
    private void sheep$afterCreate(CallbackInfo ci) {
        try {
            SheepRuntime rt = SheepRuntime.get();
            if (rt != null) {
                rt.log().info("[example-mixin] raw Mixin injected into AA_Game.create() RETURN");
            }
        } catch (Throwable ignored) {
        }
    }
}
