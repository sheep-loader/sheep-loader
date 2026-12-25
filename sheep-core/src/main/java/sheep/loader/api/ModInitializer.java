package sheep.loader.api;

/**
 * Loader-level entrypoint, similar to Fabric's ModInitializer. Implementations
 * are constructed and invoked once before the game window starts. Mixin
 * configs declared in mod.json are already registered at this point.
 */
public interface ModInitializer {
    void onLoad(LoaderContext context) throws Exception;
}
