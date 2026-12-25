package sheep.loader.mixin;

import org.spongepowered.asm.service.IMixinServiceBootstrap;

/** Bootstrap hook selected through the {@code mixin.bootstrapService} system property. */
public final class SheepMixinServiceBootstrap implements IMixinServiceBootstrap {
    @Override
    public String getName() {
        return "SheepMixin";
    }

    @Override
    public String getServiceClassName() {
        return SheepMixinService.class.getName();
    }

    @Override
    public void bootstrap() {
    }
}
