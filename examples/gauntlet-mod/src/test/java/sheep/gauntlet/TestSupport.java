package sheep.gauntlet;

import sheep.loader.api.LoaderContext;
import sheep.loader.api.LoaderInfo;
import sheep.loader.api.ModInfo;
import sheep.loader.api.SheepLogger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Minimal fake loader context for headless gauntlet tests (no game files). */
final class TestSupport {
    private TestSupport() {
    }

    static final class CaptureLogger implements SheepLogger {
        final List<String> lines = new ArrayList<String>();
        final List<String> errors = new ArrayList<String>();
        final boolean echoGauntlet;

        CaptureLogger(boolean echoGauntlet) {
            this.echoGauntlet = echoGauntlet;
        }

        @Override
        public void info(String message) {
            lines.add(message);
            if (echoGauntlet && message != null && message.contains("[GAUNTLET]")) {
                System.out.println(message);
            }
        }

        @Override
        public void warn(String message) {
            lines.add(message);
            if (echoGauntlet && message != null && message.contains("[GAUNTLET]")) {
                System.out.println(message);
            }
        }

        @Override
        public void error(String message) {
            errors.add(message);
            lines.add("ERROR " + message);
        }

        @Override
        public void error(String message, Throwable cause) {
            errors.add(message + (cause == null ? "" : " :: " + cause));
            lines.add("ERROR " + message);
        }
    }

    static LoaderInfo loaderInfo(final Path root) {
        try {
            Files.createDirectories(root);
        } catch (Exception ignored) {
        }
        return new LoaderInfo() {
            @Override public String loaderVersion() { return "0.9.5-test"; }
            @Override public String adapterId() { return "aoh3-win32-test"; }
            @Override public String gameVersion() { return "aoh3-win32-test"; }
            @Override public Path gameRoot() { return root.resolve("game"); }
            @Override public Path sheepHome() { return root.resolve("sheep-mod"); }
        };
    }

    static ModInfo gauntletMod(Path source) {
        return new ModInfo("sheep.gauntlet", "Sheep Gauntlet \u96f7\u533a\u6d4b\u8bd5 Mod", "0.1.0", source, false);
    }

    static LoaderContext context(final ModInfo mod, final List<ModInfo> loadedMods, final Path configDir,
                                 final Path root, final SheepLogger logger) {
        final LoaderInfo info = loaderInfo(root);
        final Thread mainThread = Thread.currentThread();
        final List<Runnable> mainQueue = Collections.synchronizedList(new ArrayList<Runnable>());
        if (configDir != null) {
            try {
                Files.createDirectories(configDir);
            } catch (Exception ignored) {
            }
        }
        return new LoaderContext() {
            @Override public ModInfo mod() { return mod; }
            @Override public SheepLogger logger() { return logger; }
            @Override public Path configDir() { return configDir; }
            @Override public boolean isMainThread() { return Thread.currentThread() == mainThread; }
            @Override public LoaderInfo loader() { return info; }
            @Override public void runOnMainThread(Runnable task) {
                if (Thread.currentThread() == mainThread) {
                    task.run();
                } else {
                    mainQueue.add(task);
                }
            }
            @Override public boolean isModLoaded(String id) {
                for (ModInfo m : loadedMods) if (m.id().equals(id)) return true;
                return false;
            }
            @Override public ModInfo modInfo(String id) {
                for (ModInfo m : loadedMods) if (m.id().equals(id)) return m;
                return null;
            }
            @Override public List<ModInfo> loadedMods() {
                return Collections.unmodifiableList(new ArrayList<ModInfo>(loadedMods));
            }
            @Override public boolean reloadData() { return true; }
            @Override public boolean isDevMode() { return true; }
            @Override public byte[] readResource(String relativePath) throws java.io.IOException {
                if (relativePath == null) {
                    throw new IllegalArgumentException("resource path is required");
                }
                if (relativePath.startsWith("/") || relativePath.startsWith("\\")) {
                    throw new IllegalArgumentException("resource path must be relative: " + relativePath);
                }
                String normalized = relativePath.replace('\\', '/');
                if (normalized.isEmpty()) {
                    return null;
                }
                for (String part : normalized.split("/")) {
                    if ("..".equals(part) || ".".equals(part) || part.isEmpty()) {
                        throw new IllegalArgumentException("invalid resource path: " + relativePath);
                    }
                }
                Path source = mod.source();
                if (source == null || !Files.isDirectory(source)) {
                    return null;
                }
                Path root = source.toAbsolutePath().normalize();
                Path file = root.resolve(normalized).normalize();
                if (!file.startsWith(root) || !Files.isRegularFile(file)) {
                    return null;
                }
                return Files.readAllBytes(file);
            }
        };
    }
}
