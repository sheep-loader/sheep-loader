package sheep.loader.util;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Locates the launchable game archive in a game directory.
 * Supported layouts:
 * <ul>
 *   <li>Steam v1.14+ / 2026-12 build: {@code game.jar} + {@code jre/}</li>
 *   <li>legacy 2024 builds: fat jar named {@code aoh3.exe}</li>
 * </ul>
 */
public final class GameTarget {
    public static final String LEGACY_EXE = "aoh3.exe";
    public static final String STEAM_JAR = "game.jar";

    private GameTarget() {
    }

    /** Returns {@code game.jar} when present, otherwise {@code aoh3.exe}, or null if neither exists. */
    public static Path resolve(Path gameDir) {
        if (gameDir == null) {
            return null;
        }
        Path jar = gameDir.resolve(STEAM_JAR);
        if (Files.isRegularFile(jar)) {
            return jar;
        }
        Path exe = gameDir.resolve(LEGACY_EXE);
        if (Files.isRegularFile(exe)) {
            return exe;
        }
        return null;
    }

    public static boolean isSteamJar(Path target) {
        return target != null && target.getFileName() != null && STEAM_JAR.equals(target.getFileName().toString());
    }

    public static String name(Path target) {
        return target == null || target.getFileName() == null ? "?" : target.getFileName().toString();
    }
}
