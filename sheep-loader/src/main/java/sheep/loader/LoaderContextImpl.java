package sheep.loader;

import sheep.loader.api.LoaderContext;
import sheep.loader.api.LoaderInfo;
import sheep.loader.api.ModInfo;
import sheep.loader.api.SheepLogger;
import sheep.loader.mod.ModManifest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

final class LoaderContextImpl implements LoaderContext, SheepLogger {
    private final SheepRuntime runtime;
    private final ModManifest manifest;
    private final ModInfo modInfo;
    private final LoaderInfo loaderInfo;
    private final Path configDir;
    private final Map<String, byte[]> decryptedEntries;

    LoaderContextImpl(SheepRuntime runtime, ModManifest manifest, ModInfo modInfo, LoaderInfo loaderInfo) {
        this(runtime, manifest, modInfo, loaderInfo, null);
    }

    LoaderContextImpl(SheepRuntime runtime, ModManifest manifest, ModInfo modInfo, LoaderInfo loaderInfo,
                      Map<String, byte[]> decryptedEntries) {
        this.runtime = runtime;
        this.manifest = manifest;
        this.modInfo = modInfo;
        this.loaderInfo = loaderInfo;
        this.decryptedEntries = decryptedEntries;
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
    public boolean isMainThread() {
        return runtime.onMainThread();
    }

    @Override
    public byte[] readResource(String relativePath) throws IOException {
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
        if (decryptedEntries != null) {
            byte[] decrypted = decryptedEntries.get(normalized);
            if (decrypted != null) {
                return decrypted.clone();
            }
        }
        Path source = modInfo.source();
        if (source == null) {
            return null;
        }
        if (modInfo.archive()) {
            if (!Files.isRegularFile(source)) {
                return null;
            }
            try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(source.toFile())) {
                java.util.zip.ZipEntry entry = zip.getEntry(normalized);
                if (entry == null || entry.isDirectory()) {
                    return null;
                }
                try (java.io.InputStream in = zip.getInputStream(entry)) {
                    return readAll(in);
                }
            }
        }
        if (!Files.isDirectory(source)) {
            return null;
        }
        Path root = source.toAbsolutePath().normalize();
        Path file = root.resolve(normalized).normalize();
        if (!file.startsWith(root) || !Files.isRegularFile(file)) {
            return null;
        }
        return Files.readAllBytes(file);
    }

    @Override
    public boolean hasEmbeddedCode() {
        return manifest != null && manifest.embeddedJar != null;
    }

    @Override
    public Object runEmbeddedCode(String... args) throws Exception {
        if (manifest == null || manifest.embeddedJar == null) {
            throw new IllegalStateException("mod " + modInfo.id() + " did not declare embeddedCode.jar in mod.json");
        }
        byte[] bytes = readResource(manifest.embeddedJar);
        if (bytes == null) {
            throw new java.io.FileNotFoundException("embedded jar not found: " + manifest.embeddedJar);
        }
        String fileName = java.nio.file.Paths.get(manifest.embeddedJar).getFileName().toString();
        Path cached = runtime.cacheDir().resolve("embedded").resolve(manifest.id).resolve(fileName);
        runtime.log().info("[mod:" + modInfo.id() + "] running embedded jar " + manifest.embeddedJar);
        try {
            return EmbeddedJarRunner.run(bytes, cached, manifest.embeddedEntry, manifest.embeddedMethod,
                    args == null ? new String[0] : args, ClassLoader.getSystemClassLoader());
        } catch (Exception e) {
            runtime.log().error("[mod:" + modInfo.id() + "] embedded jar failed: " + manifest.embeddedJar, e);
            throw e;
        }
    }

    private static byte[] readAll(java.io.InputStream in) throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) {
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    @Override
    public LoaderInfo loader() {
        return loaderInfo;
    }

    @Override
    public boolean reloadData() {
        return runtime.reloadOverlays();
    }

    @Override
    public boolean isDevMode() {
        return runtime.isDevMode();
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
