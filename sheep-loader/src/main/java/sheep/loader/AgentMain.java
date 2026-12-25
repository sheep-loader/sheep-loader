package sheep.loader;

import java.io.IOException;
import java.lang.instrument.Instrumentation;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.jar.JarFile;

/** Java agent entry point ({@code Premain-Class}). */
public final class AgentMain {
    private static final List<JarFile> APPENDED_LIBS = new ArrayList<JarFile>();

    private AgentMain() {
    }

    public static void premain(String agentArgs, Instrumentation inst) {
        Path gameRoot;
        String gameDirProp = System.getProperty("sheep.gameDir");
        if (gameDirProp != null && !gameDirProp.trim().isEmpty()) {
            gameRoot = Paths.get(gameDirProp).toAbsolutePath().normalize();
        } else {
            gameRoot = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
        }
        String homeProp = System.getProperty("sheep.home");
        Path sheepHome;
        if (homeProp != null && !homeProp.trim().isEmpty()) {
            Path p = Paths.get(homeProp);
            sheepHome = (p.isAbsolute() ? p : gameRoot.resolve(p)).normalize();
        } else {
            sheepHome = gameRoot.resolve("sheep-mod");
        }
        boolean debug = Boolean.parseBoolean(System.getProperty("sheep.debug", "false"));
        try {
            // Mixin/ASM runtime libraries are installed under .sheep/lib and kept out of the game files.
            appendRuntimeLibs(inst, sheepHome.resolve(".sheep").resolve("lib"));
            sheep.loader.log.ConsoleCapture.install(sheepHome.resolve(".sheep").resolve("logs"));
            SheepRuntime.boot(inst, gameRoot, sheepHome, debug);
        } catch (Throwable t) {
            Path logFile = sheepHome.resolve(".sheep").resolve("logs").resolve("latest.log");
            System.err.println("[sheep] Loader failed to start: " + t.getMessage());
            System.err.println("[sheep] See log: " + logFile);
            if (debug) {
                t.printStackTrace(System.err);
            }
            throw new RuntimeException("[sheep] Loader failed to start; see " + logFile, t);
        }
    }

    private static void appendRuntimeLibs(Instrumentation inst, Path libDir) throws IOException {
        if (!Files.isDirectory(libDir)) {
            return;
        }
        List<Path> jars = new ArrayList<Path>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(libDir, "*.jar")) {
            for (Path p : stream) {
                if (Files.isRegularFile(p)) {
                    jars.add(p);
                }
            }
        }
        Collections.sort(jars);
        for (Path jar : jars) {
            JarFile jarFile = new JarFile(jar.toFile());
            inst.appendToSystemClassLoaderSearch(jarFile);
            APPENDED_LIBS.add(jarFile);
        }
    }
}
