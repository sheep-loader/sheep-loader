package sheep.api.core;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import sheep.loader.hook.SettlementHookCatalog;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;

/** Offline contract test: every native settlement catalog selector exists in the Steam game build. */
class NativeSettlementProbeTest {
    private static final Path STEAM_JAR = Paths.get("/home/sheep_mc/aoh3-system/Age_of_History_3_steam/game.jar");

    @Test
    void everySettlementCatalogMethodExistsInSteamBuild() throws Exception {
        Assumptions.assumeTrue(Files.isRegularFile(STEAM_JAR), "Steam game.jar fixture unavailable");
        List<String> missing = new ArrayList<String>();
        try (ZipFile zip = new ZipFile(STEAM_JAR.toFile())) {
            for (SettlementHookCatalog.Entry entry : SettlementHookCatalog.all()) {
                String selector = entry.selector;
                int hash = selector.indexOf('#');
                int paren = selector.indexOf('(', hash);
                assertTrue(hash > 0 && paren > hash, "invalid selector: " + selector);
                String owner = selector.substring(0, hash);
                String name = selector.substring(hash + 1, paren);
                String desc = selector.substring(paren);
                ZipEntry ze = zip.getEntry(owner + ".class");
                if (ze == null) {
                    missing.add(entry.id + ": class " + owner);
                    continue;
                }
                Set<String> methods = new HashSet<String>();
                try (InputStream in = zip.getInputStream(ze)) {
                    new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                        @Override public MethodVisitor visitMethod(int access, String n, String d, String sig, String[] ex) {
                            methods.add(n + d);
                            return null;
                        }
                    }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                }
                if (!methods.contains(name + desc)) {
                    missing.add(entry.id + ": " + selector);
                }
            }
        }
        assertTrue(missing.isEmpty(), "Missing settlement catalog methods in Steam build:\n  "
                + String.join("\n  ", missing));
    }
}
