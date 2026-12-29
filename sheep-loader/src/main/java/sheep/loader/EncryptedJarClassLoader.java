package sheep.loader;

import java.net.URL;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Map;

/** Defines decrypted mod classes in memory without writing plaintext jars to disk. */
final class EncryptedJarClassLoader extends ClassLoader {
    private final String modId;
    private final Map<String, byte[]> entries;

    EncryptedJarClassLoader(String modId, Map<String, byte[]> entries, ClassLoader parent) {
        super(parent);
        this.modId = modId;
        this.entries = entries;
    }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        byte[] bytes = entries.get(name.replace('.', '/') + ".class");
        if (bytes == null) {
            throw new ClassNotFoundException(name);
        }
        return defineClass(name, bytes, 0, bytes.length);
    }

    @Override
    protected URL findResource(String name) {
        return null;
    }

    @Override
    protected Enumeration<URL> findResources(String name) {
        return Collections.enumeration(Collections.<URL>emptyList());
    }

    @Override
    public String toString() {
        return "EncryptedJarClassLoader[" + modId + "]";
    }
}
