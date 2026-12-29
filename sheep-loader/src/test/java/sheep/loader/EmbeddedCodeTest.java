package sheep.loader;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class EmbeddedCodeTest {
    @TempDir
    Path tmp;

    public static final class EntryPoint {
        public static String run(String[] args) {
            return "run:" + (args.length == 0 ? "" : args[0]);
        }

        public static String ping() {
            return "pong";
        }
    }

    private static byte[] buildJar(String mainClass) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bos)) {
            if (mainClass != null) {
                zip.putNextEntry(new ZipEntry("META-INF/MANIFEST.MF"));
                zip.write(("Manifest-Version: 1.0\r\nMain-Class: " + mainClass + "\r\n\r\n").getBytes("UTF-8"));
                zip.closeEntry();
            }
            String resource = EntryPoint.class.getName().replace('.', '/') + ".class";
            try (InputStream in = EntryPoint.class.getClassLoader().getResourceAsStream(resource)) {
                assertNotNull(in, "test entry class resource missing");
                zip.putNextEntry(new ZipEntry(resource));
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) {
                    zip.write(buf, 0, n);
                }
                zip.closeEntry();
            }
        }
        return bos.toByteArray();
    }

    @Test
    void runsDeclaredJarEntryWithArgsOrNoArgMethod() throws Exception {
        Path cached = tmp.resolve("cache/tool.jar");
        byte[] jar = buildJar(EntryPoint.class.getName());
        Object result = EmbeddedJarRunner.run(jar, cached, null, "run", new String[]{"hello"}, EntryPoint.class.getClassLoader());
        assertEquals("run:hello", result);
        Object pong = EmbeddedJarRunner.run(jar, cached, EntryPoint.class.getName(), "ping", new String[0], EntryPoint.class.getClassLoader());
        assertEquals("pong", pong);
        assertTrue(Files.isRegularFile(cached));
    }

    @Test
    void rejectsJarWithoutMainClassOrEntry() throws Exception {
        byte[] jar = buildJar(null);
        assertThrows(IllegalArgumentException.class, () ->
                EmbeddedJarRunner.run(jar, tmp.resolve("cache/no-main.jar"), null, "main", new String[0], EntryPoint.class.getClassLoader()));
        assertThrows(NoSuchMethodException.class, () ->
                EmbeddedJarRunner.run(jar, tmp.resolve("cache/missing.jar"), EntryPoint.class.getName(), "missing", new String[0], EntryPoint.class.getClassLoader()));
    }
}
