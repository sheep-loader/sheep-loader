package sheep.api.script;

import sheep.api.SheepApi;
import sheep.loader.api.LoaderContext;
import sheep.loader.api.ModInfo;
import sheep.loader.api.SheepLogger;
import sheep.loader.json.Json;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineFactory;
import javax.script.ScriptEngineManager;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Loads JavaScript script mods through the JSR-223 engine bundled with the
 * game's Java 8 runtime (Nashorn). Script mods are regular data mods whose
 * mod.json declares e.g. {@code "scripts": ["main.js"]}; script files live
 * under the mod's {@code scripts/} directory (excluded from overlay files).
 */
public final class ScriptRuntime {
    private static final List<String> LOADED = Collections.synchronizedList(new ArrayList<String>());

    private ScriptRuntime() {
    }

    public static List<String> loadedScripts() {
        synchronized (LOADED) {
            return Collections.unmodifiableList(new ArrayList<String>(LOADED));
        }
    }

    public static void loadAll(LoaderContext context) {
        if (context == null) return;
        SheepLogger log = context.logger();
        ScriptEngineManager manager = new ScriptEngineManager(ScriptRuntime.class.getClassLoader());
        ScriptEngine probe = createEngine(manager);
        if (probe == null) {
            log.warn("Script mods skipped: no JavaScript (Nashorn) engine in this JRE");
            return;
        }
        for (ModInfo mod : context.loadedMods()) {
            if ("sheep.api".equals(mod.id())) continue;
            List<String> scripts = manifestScripts(mod);
            for (String script : scripts) {
                loadScript(manager, context, mod, script);
            }
        }
    }

    static ScriptEngine createEngine() {
        return createEngine(new ScriptEngineManager(ScriptRuntime.class.getClassLoader()));
    }

    static ScriptEngine createEngine(ScriptEngineManager manager) {
        if (manager == null) return null;
        ScriptEngine engine = manager.getEngineByName("nashorn");
        if (engine == null) engine = manager.getEngineByName("Nashorn");
        if (engine == null) engine = manager.getEngineByName("JavaScript");
        if (engine == null) engine = manager.getEngineByName("javascript");
        if (engine != null) return engine;
        for (ScriptEngineFactory factory : manager.getEngineFactories()) {
            for (String name : factory.getNames()) {
                String lower = name.toLowerCase(java.util.Locale.ROOT);
                if (lower.contains("nashorn") || lower.contains("javascript") || lower.contains("ecmascript")) {
                    try {
                        return factory.getScriptEngine();
                    } catch (Throwable ignored) {
                    }
                }
            }
        }
        return null;
    }

    private static void loadScript(ScriptEngineManager manager, LoaderContext context, ModInfo mod, String scriptPath) {
        SheepLogger log = context.logger();
        String id = mod.id() + ":" + scriptPath;
        String source;
        try {
            source = readResourceText(mod, scriptPath);
        } catch (Throwable t) {
            log.error("Script " + id + " could not be read: " + t.getMessage());
            return;
        }
        if (source == null) {
            log.error("Script " + id + " not found in mod " + mod.id());
            return;
        }
        ScriptEngine engine = createEngine(manager);
        if (engine == null) {
            log.error("Script " + id + " skipped: unable to create JavaScript engine");
            return;
        }
        ScriptFacade facade = new ScriptFacade(mod.id(), scriptPath, log);
        engine.put("Sheep", facade);
        engine.put("modId", mod.id());
        engine.put("scriptId", scriptPath);
        try {
            engine.eval(source);
            LOADED.add(id);
            log.info("Loaded script mod script " + id);
        } catch (Throwable t) {
            facade.dispose();
            log.error("Script " + id + " failed to load: " + t.getMessage(), t);
        }
    }

    /** Reads script declarations from a mod's mod.json: scripts array (or single script string). */
    static List<String> manifestScripts(ModInfo mod) {
        List<String> out = new ArrayList<String>();
        try {
            String json = readResourceText(mod, "mod.json");
            if (json == null) return out;
            Map<String, Object> root = Json.parseObject(json);
            Object raw = root.get("scripts");
            if (raw == null) raw = root.get("script");
            if (raw instanceof String) {
                String s = ((String) raw).trim();
                if (!s.isEmpty()) out.add(s);
            } else if (raw instanceof List) {
                for (Object item : (List<?>) raw) {
                    if (item instanceof String && !((String) item).trim().isEmpty()) {
                        out.add(((String) item).trim());
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    static String readResourceText(ModInfo mod, String relativePath) throws IOException {
        byte[] bytes = readResourceBytes(mod, relativePath);
        return bytes == null ? null : new String(bytes, StandardCharsets.UTF_8);
    }

    static byte[] readResourceBytes(ModInfo mod, String relativePath) throws IOException {
        if (mod == null || relativePath == null) return null;
        String path = relativePath.replace('\\', '/');
        while (path.startsWith("/")) path = path.substring(1);
        if (path.isEmpty()) return null;
        for (String part : path.split("/")) {
            if (part.isEmpty() || ".".equals(part) || "..".equals(part)) {
                throw new IOException("invalid script path: " + relativePath);
            }
        }
        Path source = mod.source();
        if (source == null) return null;
        if (mod.archive()) {
            if (!Files.isRegularFile(source)) return null;
            try (ZipFile zip = new ZipFile(source.toFile())) {
                ZipEntry entry = zip.getEntry(path);
                if (entry == null || entry.isDirectory()) return null;
                try (InputStream in = zip.getInputStream(entry)) {
                    return readAll(in);
                }
            }
        }
        if (!Files.isDirectory(source)) return null;
        Path root = source.toAbsolutePath().normalize();
        Path file = root.resolve(path).normalize();
        if (!file.startsWith(root) || !Files.isRegularFile(file)) return null;
        return Files.readAllBytes(file);
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        return out.toByteArray();
    }
}
