package sheep.loader;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EncryptedJarClassLoaderTest {
    @TempDir
    Path tmp;

    @Test
    void definesClassFromDecryptedEntriesWithoutWritingJar() throws Exception {
        Path src = tmp.resolve("src/encryptedtest/UniqueEncryptedClass.java");
        Files.createDirectories(src.getParent());
        Files.write(src, ("package encryptedtest;\n"
                + "public class UniqueEncryptedClass {\n"
                + "  public String hello() { return \"loaded-from-decrypted-memory\"; }\n"
                + "}\n").getBytes(StandardCharsets.UTF_8));
        Path classes = tmp.resolve("classes");
        Files.createDirectories(classes);
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler, "tests must run on a JDK");
        assertEquals(0, compiler.run(null, null, null, "-d", classes.toString(), src.toString()));
        Path classFile = classes.resolve("encryptedtest/UniqueEncryptedClass.class");
        Map<String, byte[]> entries = Collections.singletonMap("encryptedtest/UniqueEncryptedClass.class",
                Files.readAllBytes(classFile));

        // The original class file stays only in the in-memory entries map; no jar is written.
        ClassLoader loader = new EncryptedJarClassLoader("enc.fixture", entries,
                EncryptedJarClassLoaderTest.class.getClassLoader());
        Class<?> cls = Class.forName("encryptedtest.UniqueEncryptedClass", true, loader);
        assertSame(loader, cls.getClassLoader());
        Object instance = cls.getDeclaredConstructor().newInstance();
        assertEquals("loaded-from-decrypted-memory", cls.getMethod("hello").invoke(instance));
    }
}
