package sheep.loader;

import sheep.loader.api.LoaderContext;
import sheep.loader.api.LoaderInfo;
import sheep.loader.api.ModInfo;
import sheep.loader.api.SheepLogger;
import sheep.loader.mod.ModManifest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

final class LoaderContextImpl implements LoaderContext, SheepLogger {
    private final SheepRuntime runtime;
    private final ModInfo modInfo;
    private final LoaderInfo loaderInfo;
    private final Path configDir;

    LoaderContextImpl(SheepRuntime runtime, ModManifest manifest, ModInfo modInfo, LoaderInfo loaderInfo) {
        this.runtime = runtime;
        this.modInfo = modInfo;
        this.loaderInfo = loaderInfo;
        Path dir = runtime.sheepHome().resolve(".sheep").resolve("config").resolve(manifest.id);
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            runtime.log().warn("Unable to create config dir for " + manifest.id + ": " + e.getMessage());
        }
        this.configDir = dir;
    }

    @Override
    public ModInfo mod() {
        return modInfo;
    }

    @Override
    public SheepLogger logger() {
        return this;
    }

    @Override
    public Path configDir() {
        return configDir;
    }

    @Override
    public LoaderInfo loader() {
        return loaderInfo;
    }

    @Override
    public void runOnMainThread(Runnable task) {
        runtime.runOnMainThread(task);
    }

    @Override
    public boolean isModLoaded(String id) {
        return runtime.modInfo(id) != null;
    }

    @Override
    public ModInfo modInfo(String id) {
        return runtime.modInfo(id);
    }

    @Override
    public java.util.List<ModInfo> loadedMods() {
        return runtime.activeModInfos();
    }

    private String prefix() {
        return "[mod:" + modInfo.id() + "] ";
    }

    @Override
    public void info(String message) {
        runtime.log().info(prefix() + message);
    }

    @Override
    public void warn(String message) {
        runtime.log().warn(prefix() + message);
    }

    @Override
    public void error(String message) {
        runtime.log().error(prefix() + message);
    }

    @Override
    public void error(String message, Throwable cause) {
        runtime.log().error(prefix() + message, cause);
    }
}
