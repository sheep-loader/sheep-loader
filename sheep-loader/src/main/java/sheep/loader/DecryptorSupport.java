package sheep.loader;

import sheep.loader.crypto.EncryptedArchiveHandler;
import sheep.loader.crypto.EncryptedModSupport;
import sheep.loader.log.SheepLog;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Loads the installed sheep.crypto decryptor mod's provider class for the loader runtime. */
final class DecryptorSupport {
    private DecryptorSupport() {
    }

    static EncryptedArchiveHandler load(Path sheepHome, SheepLog log) {
        Path source = EncryptedModSupport.findDecryptorSource(sheepHome);
        if (source == null) {
            return null;
        }
        try {
            List<URL> urls = new ArrayList<URL>();
            if (Files.isRegularFile(source)) {
                urls.add(source.toUri().toURL());
            } else {
                Path lib = source.resolve("lib");
                if (Files.isDirectory(lib)) {
                    try (DirectoryStream<Path> stream = Files.newDirectoryStream(lib, "*.jar")) {
                        for (Path jar : stream) {
                            if (Files.isRegularFile(jar)) {
                                urls.add(jar.toUri().toURL());
                            }
                        }
                    }
                }
                if (urls.isEmpty()) {
                    urls.add(source.toUri().toURL());
                }
            }
            URLClassLoader loader = new URLClassLoader(urls.toArray(new URL[0]),
                    SheepRuntime.class.getClassLoader());
            Class<?> cls = Class.forName(EncryptedModSupport.PROVIDER_CLASS, true, loader);
            Object instance = cls.getDeclaredConstructor().newInstance();
            if (!(instance instanceof EncryptedArchiveHandler)) {
                throw new IllegalStateException("decryptor provider does not implement EncryptedArchiveHandler");
            }
            if (log != null) {
                log.info("Loaded content decryptor from " + source.getFileName());
            }
            return (EncryptedArchiveHandler) instance;
        } catch (Throwable t) {
            if (log != null) {
                log.warn("Unable to load decryptor mod " + source.getFileName() + ": " + t.getMessage());
            }
            return null;
        }
    }
}
