package sheep.installer;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LinuxJavaLaunchTest {
    @TempDir
    Path tmp;

    private static void write(Path file, String text) throws Exception {
        Files.createDirectories(file.getParent());
        Files.write(file, text.getBytes(StandardCharsets.UTF_8));
    }

    private static String read(Path file) throws Exception {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    private static String resource(String name) throws Exception {
        InputStream in = InstallerMain.class.getResourceAsStream(name);
        assertTrue(in != null, "missing resource " + name);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            in.close();
        }
    }

    private static String sha256(Path file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] bytes = digest.digest(Files.readAllBytes(file));
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02x", b & 0xff));
        return sb.toString();
    }

    private static boolean hasBash() {
        try {
            Process p = new ProcessBuilder("bash", "--version").redirectErrorStream(true).start();
            InputStream in = p.getInputStream();
            byte[] buf = new byte[1024];
            while (in.read(buf) != -1) {
                // drain output so bash does not exit early on a closed pipe
            }
            return p.waitFor() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    private static void executable(Path file, String content) throws Exception {
        write(file, content);
        assertTrue(file.toFile().setExecutable(true));
    }

    private Path setupGameScript(String template, Path fakeBin) throws Exception {
        Path game = tmp.resolve("game");
        Files.createDirectories(game);
        write(game.resolve("game.jar"), "game-jar");
        write(game.resolve("jre/bin/java.exe"), "windows-java");
        write(game.resolve("sheep-mod/.sheep/loader/sheep-agent.jar"), "agent");
        for (String name : new String[]{"sheep-play.sh", "sheep-play-debug.sh", "sheep-safe-mode.sh"}) {
            Path script = game.resolve("sheep-mod/.sheep/bin/" + name);
            write(script, resource("/templates/" + name));
        }

        executable(fakeBin.resolve("fake-java"), "#!/usr/bin/env bash\nprintf '%s\\n' \"$@\" > \"$FAKE_JAVA_OUT\"\n");
        executable(fakeBin.resolve("fake-wine"), "#!/usr/bin/env bash\nprintf '%s\\n' \"$@\" > \"$FAKE_WINE_OUT\"\n");
        executable(fakeBin.resolve("winepath"), "#!/usr/bin/env bash\nprintf 'Z:\\\\sheep-game\\n'\n");
        return game;
    }

    private ProcessResult runScript(Path game, Path fakeBin, String template, String... scriptArgs) throws Exception {
        Path script = game.resolve("sheep-mod/.sheep/bin/" + template);
        Path javaOut = tmp.resolve(template + ".java.out");
        Path wineOut = tmp.resolve(template + ".wine.out");
        Files.deleteIfExists(javaOut);
        Files.deleteIfExists(wineOut);
        java.util.List<String> cmd = new java.util.ArrayList<String>();
        cmd.add("bash");
        cmd.add(script.toString());
        cmd.addAll(Arrays.asList(scriptArgs));
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(game.toFile());
        pb.redirectErrorStream(true);
        String path = fakeBin + ":" + System.getenv("PATH");
        pb.environment().put("PATH", path);
        pb.environment().put("SHEEP_JAVA", fakeBin.resolve("fake-java").toString());
        pb.environment().put("SHEEP_WINE", fakeBin.resolve("fake-wine").toString());
        pb.environment().put("FAKE_JAVA_OUT", javaOut.toString());
        pb.environment().put("FAKE_WINE_OUT", wineOut.toString());
        Process p = pb.start();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        InputStream in = p.getInputStream();
        byte[] buf = new byte[1024];
        int n;
        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        int code = p.waitFor();
        return new ProcessResult(code, new String(out.toByteArray(), StandardCharsets.UTF_8),
                Files.isRegularFile(javaOut) ? read(javaOut) : null,
                Files.isRegularFile(wineOut) ? read(wineOut) : null);
    }

    private static final class ProcessResult {
        final int code;
        final String output;
        final String javaArgs;
        final String wineArgs;

        ProcessResult(int code, String output, String javaArgs, String wineArgs) {
            this.code = code;
            this.output = output;
            this.javaArgs = javaArgs;
            this.wineArgs = wineArgs;
        }
    }

    @Test
    void linuxScriptsDefaultToWineAndUseNativeJavaOnlyWithFlag() throws Exception {
        Assumptions.assumeTrue(hasBash(), "bash is required for launcher script tests");
        Path fakeBin = tmp.resolve("fake-bin");
        Files.createDirectories(fakeBin);
        Path game = setupGameScript("sheep-play.sh", fakeBin);

        ProcessResult wine = runScript(game, fakeBin, "sheep-play.sh", "--game-arg");
        assertEquals(0, wine.code, wine.output);
        assertTrue(wine.wineArgs != null, "default launch must use Wine");
        assertFalse(wine.javaArgs != null, "default launch must not use native Java");
        assertTrue(wine.wineArgs.contains("aoc.kingdoms.lukasz.jakowski.desktop.DesktopLauncher"), wine.wineArgs);
        assertTrue(wine.wineArgs.contains("--game-arg"), wine.wineArgs);

        ProcessResult java = runScript(game, fakeBin, "sheep-play.sh", "--linux-java", "--game-arg", "with space");
        assertEquals(0, java.code, java.output);
        assertTrue(java.javaArgs != null, "--linux-java must use native Java");
        assertFalse(java.wineArgs != null, "--linux-java must not invoke Wine");
        assertTrue(java.javaArgs.contains("-Dsheep.gameDir=" + game.toAbsolutePath().normalize()), java.javaArgs);
        assertTrue(java.javaArgs.contains("-javaagent:" + game.toAbsolutePath().normalize()
                + "/sheep-mod/.sheep/loader/sheep-agent.jar"), java.javaArgs);
        assertTrue(java.javaArgs.contains("-cp"), java.javaArgs);
        assertTrue(java.javaArgs.contains(game.toAbsolutePath().normalize() + "/game.jar"), java.javaArgs);
        assertTrue(java.javaArgs.contains("--game-arg"), java.javaArgs);
        assertTrue(java.javaArgs.contains("with space"), java.javaArgs);
        assertFalse(java.javaArgs.contains("--linux-java"), java.javaArgs);

        ProcessResult safe = runScript(game, fakeBin, "sheep-safe-mode.sh", "--linux-java");
        assertEquals(0, safe.code, safe.output);
        assertTrue(safe.javaArgs.contains("-Dsheep.safeMode=true"), safe.javaArgs);
        assertFalse(safe.wineArgs != null);
    }

    @Test
    void portableDryRunUsesLinuxJavaOnlyWithFlag() throws Exception {
        Path game = tmp.resolve("portable-game");
        Files.createDirectories(game);
        Path gameJar = game.resolve("game.jar");
        write(gameJar, "portable-game-bytes");
        Path payload = tmp.resolve("payload");
        write(payload.resolve("loader/sheep-agent.jar"), "agent");
        write(payload.resolve("api/sheep-api.jar"), "api");
        write(payload.resolve("lib/runtime.jar"), "lib");
        write(payload.resolve("adapters").resolve(sha256(gameJar) + ".json"),
                "{\"adapterId\":\"test.adapter\",\"gameVersion\":\"test\",\"hooks\":[]}");

        String oldHome = System.getProperty("user.home");
        PrintStream oldOut = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        try {
            System.setProperty("user.home", tmp.toString());
            System.setOut(new PrintStream(captured, true, "UTF-8"));
            int code = InstallerMain.portableLaunch(game, payload,
                    Arrays.asList("--dry-run", "--linux-java"), Collections.<String>emptyList());
            assertEquals(0, code);
        } finally {
            System.setOut(oldOut);
            System.setProperty("user.home", oldHome);
        }
        String output = new String(captured.toByteArray(), StandardCharsets.UTF_8);
        assertTrue(output.contains("[dry-run]"), output);
        assertTrue(output.contains("-javaagent:"), output);
        assertTrue(output.contains("game.jar"), output);
        assertFalse(output.contains("wine"), output);
    }
}
