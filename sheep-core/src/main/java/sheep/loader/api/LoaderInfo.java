package sheep.loader.api;

import java.nio.file.Path;

/** Information about the running loader and game adapter. */
public interface LoaderInfo {
    String loaderVersion();

    String adapterId();

    String gameVersion();

    Path gameRoot();

    Path sheepHome();
}
