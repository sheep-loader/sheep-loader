package sheep.loader.api;

import java.nio.file.Path;
import java.util.List;

/** Services exposed by the loader to one mod initializer. */
public interface LoaderContext {
    ModInfo mod();

    SheepLogger logger();

    /** Writable per-mod configuration directory under {@code sheep-mod/.sheep/config/<modId>}. */
    Path configDir();

    LoaderInfo loader();

    /** Runs a task on the game main/render thread; runs immediately if already on it. */
    void runOnMainThread(Runnable task);

    boolean isModLoaded(String id);

    /** Returns metadata for an enabled mod, or null. */
    ModInfo modInfo(String id);

    /** Metadata of all enabled mods in load order. */
    List<ModInfo> loadedMods();
}
