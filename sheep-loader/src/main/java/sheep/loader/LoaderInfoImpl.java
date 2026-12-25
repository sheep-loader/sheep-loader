package sheep.loader;

import sheep.loader.adapter.Adapter;
import sheep.loader.api.LoaderInfo;

import java.nio.file.Path;

final class LoaderInfoImpl implements LoaderInfo {
    private final Path gameRoot;
    private final Path sheepHome;
    private final Adapter adapter;

    LoaderInfoImpl(Path gameRoot, Path sheepHome, Adapter adapter) {
        this.gameRoot = gameRoot;
        this.sheepHome = sheepHome;
        this.adapter = adapter;
    }

    @Override
    public String loaderVersion() {
        return Adapter.LOADER_VERSION;
    }

    @Override
    public String adapterId() {
        return adapter.adapterId;
    }

    @Override
    public String gameVersion() {
        return adapter.gameVersion;
    }

    @Override
    public Path gameRoot() {
        return gameRoot;
    }

    @Override
    public Path sheepHome() {
        return sheepHome;
    }
}
