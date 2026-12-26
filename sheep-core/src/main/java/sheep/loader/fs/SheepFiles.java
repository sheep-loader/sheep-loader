package sheep.loader.fs;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.files.FileHandle;
import sheep.loader.util.FileUtil;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * {@link Files} decorator that serves reads from the Sheep overlay while
 * keeping the original libGDX file objects for everything else. Writes are
 * never redirected into mod packages or the overlay cache.
 */
public final class SheepFiles implements Files {
    private final Files delegate;
    private volatile OverlayEngine overlay;
    private final Path gameRoot;

    public SheepFiles(Files delegate, OverlayEngine overlay, Path gameRoot) {
        this.delegate = delegate;
        this.overlay = overlay;
        this.gameRoot = gameRoot == null ? null : gameRoot.toAbsolutePath().normalize();
    }

    /** Overlay decorator without absolute-path rewriting (used on Android). */
    public SheepFiles(Files delegate, OverlayEngine overlay) {
        this(delegate, overlay, null);
    }

    public Files delegate() {
        return delegate;
    }

    public OverlayEngine overlay() {
        return overlay;
    }

    /** Replaces the overlay source used for subsequent reads (data hot reload). */
    public void setOverlay(OverlayEngine overlay) {
        if (overlay != null) {
            this.overlay = overlay;
        }
    }

    FileHandle wrap(FileHandle handle, String rel) {
        if (rel == null || rel.isEmpty()) {
            return handle;
        }
        if (overlay.affects(rel) || overlay.isVirtualDirectory(rel)) {
            return new SheepFileHandle(this, handle, rel);
        }
        return handle;
    }

    @Override
    public FileHandle getFileHandle(String path, FileType type) {
        FileHandle handle = delegate.getFileHandle(path, type);
        if (type == FileType.Internal || type == FileType.Local) {
            String rel = OverlayEngine.normalizeRequestPath(path);
            if (rel != null && !rel.isEmpty() && overlay.affects(rel)) {
                return new SheepFileHandle(this, handle, rel);
            }
        } else if (type == FileType.Absolute) {
            return wrapAbsolute(handle, path);
        }
        return handle;
    }

    @Override
    public FileHandle classpath(String path) {
        return delegate.classpath(path);
    }

    @Override
    public FileHandle internal(String path) {
        FileHandle handle = delegate.internal(path);
        String rel = OverlayEngine.normalizeRequestPath(path);
        return wrap(handle, rel);
    }

    @Override
    public FileHandle external(String path) {
        return delegate.external(path);
    }

    @Override
    public FileHandle absolute(String path) {
        return wrapAbsolute(delegate.absolute(path), path);
    }

    private FileHandle wrapAbsolute(FileHandle handle, String path) {
        if (gameRoot == null) {
            return handle;
        }
        try {
            Path abs = Paths.get(path).toAbsolutePath().normalize();
            if (!abs.startsWith(gameRoot)) {
                return handle;
            }
            String rawRel = gameRoot.relativize(abs).toString().replace('\\', '/');
            String rel = FileUtil.normalizeRelative(rawRel);
            return wrap(handle, rel);
        } catch (RuntimeException e) {
            return handle;
        }
    }

    @Override
    public FileHandle local(String path) {
        FileHandle handle = delegate.local(path);
        String rel = OverlayEngine.normalizeRequestPath(path);
        return wrap(handle, rel);
    }

    @Override
    public String getExternalStoragePath() {
        return delegate.getExternalStoragePath();
    }

    @Override
    public boolean isExternalStorageAvailable() {
        return delegate.isExternalStorageAvailable();
    }

    @Override
    public String getLocalStoragePath() {
        return delegate.getLocalStoragePath();
    }

    @Override
    public boolean isLocalStorageAvailable() {
        return delegate.isLocalStorageAvailable();
    }
}
