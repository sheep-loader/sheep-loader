package sheep.loader.fs;

import java.io.IOException;

/**
 * Supplies the original (unmodified) bytes of game files for overlay patch
 * resolution. Desktop uses the game directory; Android uses APK assets.
 */
public interface BaseFileSource {
    boolean exists(String rel);

    byte[] readAllBytes(String rel) throws IOException;
}
