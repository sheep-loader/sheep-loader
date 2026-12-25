package sheep.api.resource;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Reads resources from the mod classpath (all code mod jars share the system
 * classloader) or from game files through the overlay-aware Gdx.files wrapper.
 */
public final class ResourceManager {
    public static final ResourceManager INSTANCE = new ResourceManager();

    private ResourceManager() {
    }

    public byte[] readClasspathBytes(String path) {
        if (path == null || path.startsWith("/")) {
            throw new IllegalArgumentException("classpath resource must be a relative path");
        }
        InputStream in = ResourceManager.class.getClassLoader().getResourceAsStream(path);
        if (in == null) {
            throw new IllegalArgumentException("classpath resource not found: " + path);
        }
        try {
            try {
                return readAll(in);
            } finally {
                in.close();
            }
        } catch (IOException e) {
            throw new IllegalStateException("failed reading classpath resource " + path + ": " + e.getMessage(), e);
        }
    }

    public String readClasspathUtf8(String path) {
        return new String(readClasspathBytes(path), StandardCharsets.UTF_8);
    }

    public boolean classpathExists(String path) {
        return path != null && !path.startsWith("/")
                && ResourceManager.class.getClassLoader().getResource(path) != null;
    }

    /** Reads a game-relative file through Gdx.files (overlay-aware). */
    public byte[] readGameBytes(String gameRelativePath) {
        if (Gdx.files == null) {
            throw new IllegalStateException("Gdx.files is not available yet");
        }
        FileHandle handle = Gdx.files.internal(gameRelativePath);
        return handle.readBytes();
    }

    public String readGameUtf8(String gameRelativePath) {
        return new String(readGameBytes(gameRelativePath), StandardCharsets.UTF_8);
    }

    public boolean gameFileExists(String gameRelativePath) {
        return Gdx.files != null && Gdx.files.internal(gameRelativePath).exists();
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) {
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }
}
