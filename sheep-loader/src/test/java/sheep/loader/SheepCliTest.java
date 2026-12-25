package sheep.loader;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sheep.loader.cli.SheepCli;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class SheepCliTest {
    @TempDir
    Path tmp;

    private static String runCheck(Path mod, Path gameDir) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        int code = SheepCli.checkMod(mod, gameDir, new PrintStream(bytes));
        return code + "\n" + new String(bytes.toByteArray(), StandardCharsets.UTF_8);
    }

    @Test
    void checkModValidatesDirectoryAndJarMods() throws IOException {
        Path dir = tmp.resolve("mods/ok-dir");
        Files.createDirectories(dir.resolve("game/sheep_example"));
        Files.write(dir.resolve("mod.json"), "{id:'ok.dir', name:'OK Dir', version:'1.2.3', loaderApi:'^0.2.0'}"
                .getBytes(StandardCharsets.UTF_8));
        Files.write(dir.resolve("game/sheep_example/README.txt"), "hi".getBytes(StandardCharsets.UTF_8));
        String out = runCheck(dir, null);
        assertTrue(out.startsWith("0\n"), out);
        assertTrue(out.contains("Result: OK"), out);
        assertTrue(out.contains("resources   : 1"), out);

        Path jar = tmp.resolve("mods/ok.jar");
        Files.createDirectories(jar.getParent());
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(jar))) {
            put(zip, "mod.json", "{id:'ok.jar', version:'1.0.0', loaderApi:'^0.2.0', entrypoints:{main:'com.example.Missing'}}");
            put(zip, "com/example/Other.class", "not-a-class");
        }
        String bad = runCheck(jar, null);
        assertTrue(bad.startsWith("1\n"), bad);
        assertTrue(bad.contains("entrypoint class com.example.Missing was not found"), bad);

        Path fakeJar = tmp.resolve("mods/renamed.jar.xxx");
        Files.createDirectories(fakeJar.getParent());
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(fakeJar))) {
            put(zip, "mod.json", "{id:'fake.jar', version:'1.0.0'}");
        }
        String fakeOut = runCheck(fakeJar, null);
        assertTrue(fakeOut.startsWith("1\n"), fakeOut);
        assertTrue(fakeOut.contains("Unsupported mod package extension"), fakeOut);

        Path brokenDir = tmp.resolve("mods/broken");
        Files.createDirectories(brokenDir);
        Files.write(brokenDir.resolve("mod.json"), "{id:'bad id!', version:'1.0.0'}".getBytes(StandardCharsets.UTF_8));
        String broken = runCheck(brokenDir, null);
        assertTrue(broken.startsWith("1\n"), broken);
    }

    @Test
    void checkModMissingPathReturnsProblem() {
        String out = runCheck(tmp.resolve("does-not-exist"), null);
        assertTrue(out.startsWith("1\n"), out);
        assertTrue(out.contains("does not exist"), out);
    }

    private static void put(ZipOutputStream zip, String name, String text) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(text.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
