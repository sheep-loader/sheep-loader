package sheep.api;

import sheep.api.core.SheepApiRuntime;
import sheep.loader.api.LoaderContext;
import sheep.loader.api.ModInitializer;

/** Loader entrypoint of the sheep-api mod. */
public final class SheepApiMod implements ModInitializer {
    @Override
    public void onLoad(LoaderContext context) {
        SheepApiRuntime.init(context);
    }
}
