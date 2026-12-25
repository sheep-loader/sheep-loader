package sheep.loader.mixin;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.launch.platform.container.ContainerHandleURI;
import org.spongepowered.asm.launch.platform.container.IContainerHandle;
import org.spongepowered.asm.logging.ILogger;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;
import org.spongepowered.asm.mixin.transformer.IMixinTransformerFactory;
import org.spongepowered.asm.service.IClassBytecodeProvider;
import org.spongepowered.asm.service.IClassProvider;
import org.spongepowered.asm.service.IClassTracker;
import org.spongepowered.asm.service.IMixinAuditTrail;
import org.spongepowered.asm.service.IMixinInternal;
import org.spongepowered.asm.service.IMixinService;
import org.spongepowered.asm.service.ITransformer;
import org.spongepowered.asm.service.ITransformerProvider;
import org.spongepowered.asm.util.ReEntranceLock;
import sheep.loader.util.GameTarget;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.instrument.Instrumentation;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SpongePowered Mixin service bridge for the Sheep Java agent.
 *
 * <p>Game classes, Mixin runtime and mod jars all live in the system class
 * loader (mod jars are appended by the loader before Mixin bootstraps), so raw
 * class bytes and resources are read through that loader.</p>
 */
public final class SheepMixinService implements IMixinService, IClassProvider, IClassBytecodeProvider,
        IClassTracker, ITransformerProvider {
    private static volatile Instrumentation instrumentation;
    private static volatile Path gameRoot;
    private static volatile IMixinTransformer transformer;

    private final ReEntranceLock lock = new ReEntranceLock(1);
    private final Set<String> invalidClasses = ConcurrentHashMap.newKeySet();

    static void setup(Instrumentation inst, Path root) {
        instrumentation = inst;
        gameRoot = root;
    }

    static IMixinTransformer transformer() {
        return transformer;
    }

    // ------------------------------------------------------------------
    // IMixinService
    // ------------------------------------------------------------------

    @Override
    public String getName() {
        return "Sheep/Agent";
    }

    @Override
    public boolean isValid() {
        return true;
    }

    @Override
    public void prepare() {
    }

    @Override
    public MixinEnvironment.Phase getInitialPhase() {
        return MixinEnvironment.Phase.PREINIT;
    }

    @Override
    public void offer(org.spongepowered.asm.service.IMixinInternal internal) {
        if (internal instanceof IMixinTransformerFactory) {
            transformer = ((IMixinTransformerFactory) internal).createTransformer();
        }
    }

    @Override
    public void init() {
    }

    @Override
    public void beginPhase() {
    }

    @Override
    public void checkEnv(Object bootSource) {
    }

    @Override
    public ReEntranceLock getReEntranceLock() {
        return lock;
    }

    @Override
    public IClassProvider getClassProvider() {
        return this;
    }

    @Override
    public IClassBytecodeProvider getBytecodeProvider() {
        return this;
    }

    @Override
    public ITransformerProvider getTransformerProvider() {
        return this;
    }

    @Override
    public IClassTracker getClassTracker() {
        return this;
    }

    @Override
    public IMixinAuditTrail getAuditTrail() {
        return null;
    }

    @Override
    public Collection<String> getPlatformAgents() {
        return Collections.singletonList("org.spongepowered.asm.launch.platform.MixinPlatformAgentDefault");
    }

    @Override
    public IContainerHandle getPrimaryContainer() {
        try {
            if (gameRoot != null) {
                java.nio.file.Path target = GameTarget.resolve(gameRoot);
                if (target != null) {
                    return new ContainerHandleURI(target.toUri());
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    @Override
    public Collection<IContainerHandle> getMixinContainers() {
        return Collections.emptyList();
    }

    @Override
    public InputStream getResourceAsStream(String name) {
        InputStream in = ClassLoader.getSystemResourceAsStream(name);
        if (in == null) {
            in = SheepMixinService.class.getClassLoader().getResourceAsStream(name);
        }
        return in;
    }

    @Override
    public String getSideName() {
        return "CLIENT";
    }

    @Override
    public MixinEnvironment.CompatibilityLevel getMinCompatibilityLevel() {
        return MixinEnvironment.CompatibilityLevel.JAVA_8;
    }

    @Override
    public MixinEnvironment.CompatibilityLevel getMaxCompatibilityLevel() {
        return MixinEnvironment.CompatibilityLevel.JAVA_8;
    }

    @Override
    public ILogger getLogger(String name) {
        return new SheepMixinLogger(name);
    }

    // ------------------------------------------------------------------
    // IClassProvider
    // ------------------------------------------------------------------

    @Override
    public URL[] getClassPath() {
        ClassLoader cl = ClassLoader.getSystemClassLoader();
        if (cl instanceof URLClassLoader) {
            return ((URLClassLoader) cl).getURLs();
        }
        return new URL[0];
    }

    @Override
    public Class<?> findClass(String name) throws ClassNotFoundException {
        return findClass(name, false);
    }

    @Override
    public Class<?> findClass(String name, boolean initialize) throws ClassNotFoundException {
        return Class.forName(name, initialize, ClassLoader.getSystemClassLoader());
    }

    @Override
    public Class<?> findAgentClass(String name, boolean initialize) throws ClassNotFoundException {
        return Class.forName(name, initialize, SheepMixinService.class.getClassLoader());
    }

    // ------------------------------------------------------------------
    // IClassBytecodeProvider
    // ------------------------------------------------------------------

    public byte[] getClassBytes(String name, String transformedName) throws IOException {
        try {
            byte[] bytes = getClassBytes(name, true);
            if (bytes == null && transformedName != null && !transformedName.equals(name)) {
                bytes = getClassBytes(transformedName, true);
            }
            return bytes;
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    public byte[] getClassBytes(String name, boolean runTransformers) throws ClassNotFoundException, IOException {
        String resource = name.replace('.', '/') + ".class";
        InputStream in = null;
        try {
            in = ClassLoader.getSystemResourceAsStream(resource);
            if (in == null) {
                in = SheepMixinService.class.getClassLoader().getResourceAsStream(resource);
            }
            if (in == null) {
                throw new ClassNotFoundException(name);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[16384];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    @Override
    public ClassNode getClassNode(String name) throws ClassNotFoundException, IOException {
        return getClassNode(name, true, 0);
    }

    @Override
    public ClassNode getClassNode(String name, boolean runTransformers) throws ClassNotFoundException, IOException {
        return getClassNode(name, runTransformers, 0);
    }

    @Override
    public ClassNode getClassNode(String name, boolean runTransformers, int flags) throws ClassNotFoundException, IOException {
        byte[] bytes = getClassBytes(name, runTransformers);
        ClassReader reader = new ClassReader(bytes);
        ClassNode node = new ClassNode(Opcodes.ASM9);
        reader.accept(node, flags);
        return node;
    }

    // ------------------------------------------------------------------
    // IClassTracker
    // ------------------------------------------------------------------

    @Override
    public void registerInvalidClass(String className) {
        if (className != null) {
            invalidClasses.add(className.replace('/', '.'));
        }
    }

    @Override
    public boolean isClassLoaded(String className) {
        if (className == null) {
            return false;
        }
        String dotted = className.replace('/', '.');
        if (invalidClasses.contains(dotted)) {
            return true;
        }
        Instrumentation inst = instrumentation;
        if (inst == null) {
            return false;
        }
        try {
            for (Class<?> cls : inst.getAllLoadedClasses()) {
                if (dotted.equals(cls.getName())) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    @Override
    public String getClassRestrictions(String className) {
        return "";
    }

    // ------------------------------------------------------------------
    // ITransformerProvider
    // ------------------------------------------------------------------

    @Override
    public Collection<ITransformer> getTransformers() {
        return Collections.emptyList();
    }

    @Override
    public Collection<ITransformer> getDelegatedTransformers() {
        return Collections.emptyList();
    }

    @Override
    public void addTransformerExclusion(String name) {
    }
}
