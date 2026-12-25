package sheep.api.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * TTF/OTF font loader backed by the game's bundled libGDX FreeType runtime.
 * Uses reflection so sheep-api does not need a compile-time gdx-freetype dependency.
 * Must be called on the main thread after the GL context exists (e.g. in
 * UiOverlay.createActor or a GameReadyEvent listener queued to the main thread).
 */
public final class FontManager {
    public static final String FONT_NOTO_CJK = "game/fonts/NotoSansCJKkr-Regular.otf";
    public static final String FONT_DOS_GOTHIC = "game/fonts/DOSGothic.ttf";
    public static final String FONT_GARAMOND = "game/fonts/EBGaramond-Bold.ttf";
    public static final String FONT_ROBOTO = "game/fonts/Roboto-Regular.ttf";

    private static final Map<String, Entry> CACHE = new HashMap<String, Entry>();
    private static final List<Entry> ENTRIES = new ArrayList<Entry>();

    private FontManager() {
    }

    private static final class Entry {
        final String key;
        final BitmapFont font;
        final Object generator;
        boolean disposed;

        Entry(String key, BitmapFont font, Object generator) {
            this.key = key;
            this.font = font;
            this.generator = generator;
        }
    }

    /** True when a FreeType generator class is visible (bundled with AoH3 desktop). */
    public static boolean isAvailable() {
        return classOrNull("com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator") != null;
    }

    /** Loads a game-relative (or overlay-provided) TTF/OTF via Gdx.files.internal. */
    public static BitmapFont loadFont(String gameRelativePath, int size) {
        return loadFont(gameRelativePath, size, "", true);
    }

    /**
     * Loads a font with an explicit character set.
     * @param incremental true generates missing glyphs on demand (recommended for CJK)
     */
    public static BitmapFont loadFont(String gameRelativePath, int size, String characters, boolean incremental) {
        if (gameRelativePath == null || gameRelativePath.isEmpty()) {
            throw new IllegalArgumentException("font path is required");
        }
        if (size <= 0) {
            throw new IllegalArgumentException("font size must be > 0");
        }
        if (Gdx.files == null) {
            throw new IllegalStateException("Gdx.files is not available yet");
        }
        FileHandle handle = Gdx.files.internal(gameRelativePath);
        if (!handle.exists()) {
            throw new IllegalArgumentException("font file not found: " + gameRelativePath);
        }
        return loadFontHandle(handle, size, characters, incremental, gameRelativePath);
    }

    /** Loads a TTF/OTF from an arbitrary FileHandle (e.g. extracted mod resource). */
    public static BitmapFont loadFontHandle(FileHandle handle, int size, String characters, boolean incremental, String cacheId) {
        String key = cacheId + "|" + size + "|" + incremental + "|" + (characters == null ? "" : characters);
        Entry cached = CACHE.get(key);
        if (cached != null && !cached.disposed) {
            return cached.font;
        }
        Object generator = null;
        try {
            Class<?> genCls = Class.forName("com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator");
            Class<?> paramCls = Class.forName("com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator$FreeTypeFontParameter");
            Constructor<?> ctor = genCls.getConstructor(FileHandle.class);
            generator = ctor.newInstance(handle);
            Object param = paramCls.newInstance();
            setInt(paramCls, param, "size", size);
            setBoolean(paramCls, param, "incremental", incremental);
            setObject(paramCls, param, "characters", characters == null ? "" : characters);
            setObject(paramCls, param, "minFilter", Texture.TextureFilter.Linear);
            setObject(paramCls, param, "magFilter", Texture.TextureFilter.Linear);
            Method generate = genCls.getMethod("generateFont", paramCls);
            BitmapFont font = (BitmapFont) generate.invoke(generator, param);
            Entry entry = new Entry(key, font, generator);
            CACHE.put(key, entry);
            ENTRIES.add(entry);
            return font;
        } catch (Throwable t) {
            if (generator != null) {
                disposeQuietly(generator);
            }
            throw new IllegalStateException("Unable to load font " + cacheId + " via FreeType: " + t, t);
        }
    }

    /** Loads a CJK-capable font bundled with the game (Noto Sans CJK, falling back to DOSGothic). */
    public static BitmapFont loadDefaultCjkFont(int size) {
        if (Gdx.files != null && Gdx.files.internal(FONT_NOTO_CJK).exists()) {
            return loadFont(FONT_NOTO_CJK, size);
        }
        if (Gdx.files != null && Gdx.files.internal(FONT_DOS_GOTHIC).exists()) {
            return loadFont(FONT_DOS_GOTHIC, size);
        }
        throw new IllegalStateException("No bundled CJK font found (looked for " + FONT_NOTO_CJK + " and " + FONT_DOS_GOTHIC + ")");
    }

    /** Path used by loadDefaultCjkFont at the time of call (for UiTheme.fontPath). */
    public static String defaultCjkFontPath() {
        if (Gdx.files != null && Gdx.files.internal(FONT_NOTO_CJK).exists()) {
            return FONT_NOTO_CJK;
        }
        return FONT_DOS_GOTHIC;
    }

    /** Loads a TTF/OTF stored as a resource inside a mod jar (classpath resource). */
    public static BitmapFont loadClasspathFont(String resourcePath, int size, String characters) {
        if (resourcePath == null || resourcePath.isEmpty() || resourcePath.startsWith("/")) {
            throw new IllegalArgumentException("font resource path must be a relative path");
        }
        try {
            File dir = new File(System.getProperty("java.io.tmpdir", "."), "sheep-fonts");
            if (!dir.isDirectory() && !dir.mkdirs()) {
                throw new IllegalStateException("Unable to create font cache dir: " + dir);
            }
            String safe = resourcePath.replaceAll("[^A-Za-z0-9._-]", "_");
            File out = new File(dir, Integer.toHexString(resourcePath.hashCode()) + "-" + safe);
            if (!out.isFile() || out.length() == 0) {
                InputStream in = FontManager.class.getClassLoader().getResourceAsStream(resourcePath);
                if (in == null) {
                    throw new IllegalArgumentException("font resource not found on classpath: " + resourcePath);
                }
                try (InputStream src = in; FileOutputStream fos = new FileOutputStream(out)) {
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = src.read(buf)) != -1) {
                        fos.write(buf, 0, n);
                    }
                }
            }
            return loadFontHandle(new FileHandle(out), size, characters == null ? "" : characters, true, "classpath:" + resourcePath);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Unable to load classpath font " + resourcePath + ": " + e.getMessage(), e);
        }
    }

    /** Disposes all cached fonts/generators (called on game shutdown by UiRuntime). */
    public static synchronized void disposeAll() {
        for (Entry e : ENTRIES) {
            if (e.disposed) continue;
            e.disposed = true;
            try {
                e.font.dispose();
            } catch (Throwable ignored) {
            }
            disposeQuietly(e.generator);
        }
        ENTRIES.clear();
        CACHE.clear();
    }

    private static void disposeQuietly(Object generator) {
        try {
            Method dispose = generator.getClass().getMethod("dispose");
            dispose.invoke(generator);
        } catch (Throwable ignored) {
        }
    }

    private static Class<?> classOrNull(String name) {
        try {
            return Class.forName(name, false, FontManager.class.getClassLoader());
        } catch (Throwable t) {
            return null;
        }
    }

    private static void setInt(Class<?> c, Object obj, String field, int value) throws Exception {
        Field f = c.getField(field);
        f.setInt(obj, value);
    }

    private static void setBoolean(Class<?> c, Object obj, String field, boolean value) throws Exception {
        Field f = c.getField(field);
        f.setBoolean(obj, value);
    }

    private static void setObject(Class<?> c, Object obj, String field, Object value) throws Exception {
        Field f = c.getField(field);
        f.set(obj, value);
    }
}
