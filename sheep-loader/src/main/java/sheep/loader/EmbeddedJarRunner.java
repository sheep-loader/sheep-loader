package sheep.loader;

import sheep.loader.util.EmbeddedCode;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarFile;
import java.util.jar.Manifest;

/** Runs an embedded JAR declared in mod.json on demand, never at startup. */
final class EmbeddedJarRunner {
    private EmbeddedJarRunner() {
    }

    static Object run(byte[] jarBytes, Path cachedJar, String entryClass, String method, String[] args, ClassLoader parent) throws Exception {
        if (jarBytes == null || jarBytes.length < 4
                || jarBytes[0] != 'P' || jarBytes[1] != 'K') {
            throw new IllegalArgumentException("embeddedCode.jar is not a valid JAR/ZIP");
        }
        Path parentDir = cachedJar.getParent();
        if (parentDir != null) {
            Files.createDirectories(parentDir);
        }
        if (!Files.isRegularFile(cachedJar) || Files.size(cachedJar) != jarBytes.length) {
            Files.write(cachedJar, jarBytes);
        }
        String entry = entryClass == null ? "" : entryClass.trim();
        if (entry.isEmpty()) {
            try (JarFile jar = new JarFile(cachedJar.toFile())) {
                Manifest manifest = jar.getManifest();
                if (manifest != null) {
                    String main = manifest.getMainAttributes().getValue("Main-Class");
                    if (main != null) {
                        entry = main.trim();
                    }
                }
            }
        }
        if (entry.isEmpty()) {
            throw new IllegalArgumentException("embedded jar has no Main-Class; set embeddedCode.entry in mod.json");
        }
        ClassLoader previous = Thread.currentThread().getContextClassLoader();
        URLClassLoader loader = new URLClassLoader(new URL[]{cachedJar.toUri().toURL()},
                parent != null ? parent : ClassLoader.getSystemClassLoader());
        try {
            Thread.currentThread().setContextClassLoader(loader);
            return EmbeddedCode.invoke(loader, entry, method, args);
        } finally {
            Thread.currentThread().setContextClassLoader(previous);
            try {
                loader.close();
            } catch (IOException ignored) {
            }
        }
    }
}
