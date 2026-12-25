package sheep.loader.fs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Desktop base-file source backed by the game directory. */
public final class FsBaseFileSource implements BaseFileSource {
    private final Path gameRoot;

    public FsBaseFileSource(Path gameRoot) {
        this.gameRoot = gameRoot.toAbsolutePath().normalize();
    }

    @Override
    public boolean exists(String rel) {
        return rel != null && Files.isRegularFile(gameRoot.resolve(rel));
    }

    @Override
    public byte[] readAllBytes(String rel) throws IOException {
        return Files.readAllBytes(gameRoot.resolve(rel));
    }
}
