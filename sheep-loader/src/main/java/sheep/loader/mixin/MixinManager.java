package sheep.loader.mixin;

import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;

import java.lang.instrument.Instrumentation;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Owns Mixin bootstrap, mod config registration and the class transformation
 * entry point used by the composite agent transformer.
 */
public final class MixinManager {
    private static volatile IMixinTransformer transformer;
    private static volatile boolean finished;
    private static volatile boolean hasConfigs;
    private static final List<String> configs = Collections.synchronizedList(new ArrayList<String>());
    private static final ThreadLocal<Boolean> IN_TRANSFORM = new ThreadLocal<Boolean>();

    private MixinManager() {
    }

    public static synchronized void bootstrap(Instrumentation inst, Path gameRoot) {
        if (transformer != null) {
            return;
        }
        SheepMixinService.setup(inst, gameRoot);
        System.setProperty("mixin.bootstrapService", SheepMixinServiceBootstrap.class.getName());
        System.setProperty("mixin.service", SheepMixinService.class.getName());
        // Keep Mixin's own diagnostics quiet unless explicitly requested.
        if (System.getProperty("mixin.debug") == null) {
            System.setProperty("mixin.debug", "false");
        }
        MixinBootstrap.init();
    }

    /** Registers a Mixin config resource available on the system classpath. Must be called after bootstrap. */
    public static void registerConfig(String configName) {
        if (configName == null || configName.trim().isEmpty()) {
            return;
        }
        if (!configs.contains(configName)) {
            configs.add(configName);
            Mixins.addConfiguration(configName);
            hasConfigs = true;
        }
    }

    /** Advances the Mixin environment to DEFAULT after configs are registered. */
    public static synchronized void finishBootstrap() {
        if (finished) {
            return;
        }
        movePhase(MixinEnvironment.Phase.INIT);
        movePhase(MixinEnvironment.Phase.DEFAULT);
        IMixinTransformer t = SheepMixinService.transformer();
        if (t == null) {
            try {
                Object active = MixinEnvironment.getDefaultEnvironment().getActiveTransformer();
                if (active instanceof IMixinTransformer) {
                    t = (IMixinTransformer) active;
                }
            } catch (Throwable ignored) {
            }
        }
        transformer = t;
        finished = true;
    }

    private static void movePhase(MixinEnvironment.Phase phase) {
        try {
            Method m = MixinEnvironment.class.getDeclaredMethod("gotoPhase", MixinEnvironment.Phase.class);
            m.setAccessible(true);
            m.invoke(null, phase);
        } catch (Throwable t) {
            throw new IllegalStateException("Unable to advance Mixin phase to " + phase, t);
        }
    }

    public static boolean isReady() {
        return finished && transformer != null;
    }

    public static boolean hasConfigs() {
        return hasConfigs;
    }

    public static List<String> configs() {
        synchronized (configs) {
            return new ArrayList<String>(configs);
        }
    }

    public static byte[] applyMixin(String internalClassName, byte[] bytes) {
        IMixinTransformer t = transformer;
        if (!hasConfigs || t == null || bytes == null) {
            return bytes;
        }
        if (!shouldTransform(internalClassName)) {
            return bytes;
        }
        if (Boolean.TRUE.equals(IN_TRANSFORM.get())) {
            return bytes;
        }
        IN_TRANSFORM.set(Boolean.TRUE);
        try {
            String dotted = internalClassName.replace('/', '.');
            byte[] result = t.transformClassBytes(dotted, dotted, bytes);
            return result != null ? result : bytes;
        } catch (Throwable error) {
            throw new MixinApplyException("Mixin transformation failed for " + internalClassName + ": " + error, error);
        } finally {
            IN_TRANSFORM.remove();
        }
    }

    private static boolean shouldTransform(String internalName) {
        if (internalName == null) {
            return false;
        }
        if (internalName.startsWith("java/") || internalName.startsWith("javax/")
                || internalName.startsWith("sun/") || internalName.startsWith("com/sun/")
                || internalName.startsWith("jdk/") || internalName.startsWith("org/spongepowered/")
                || internalName.startsWith("org/objectweb/asm/") || internalName.startsWith("sheep/loader/")) {
            return false;
        }
        return true;
    }
}
