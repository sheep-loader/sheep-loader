package sheep.api.ui.impl;

import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Creates native game menu buttons (subclasses of button.Button generated with
 * ASM at runtime) whose actionElement() invokes a Java Runnable. Also used by
 * the persistent NativeUi.addButton injector.
 */
public final class NativeMenuButtonRegistry {
    private static final String BUTTON_CLASS = "aoc/kingdoms/lukasz/menu_element/button/Button";
    private static final String BUTTON_BINARY = "aoc.kingdoms.lukasz.menu_element.button.Button";
    private static final String BUTTON_DESC = "(Ljava/lang/String;IIIIIIZ)V";
    private static final String GENERATED = "sheep/api/ui/impl/GeneratedNativeButton";
    private static final AtomicLong SEQ = new AtomicLong();
    private static final Map<Long, Runnable> CALLBACKS = new ConcurrentHashMap<Long, Runnable>();

    private static volatile Class<?> generatedClass;
    private static volatile Constructor<?> generatedCtor;
    private static volatile Field callbackIdField;

    private NativeMenuButtonRegistry() {
    }

    public static final class Handle {
        public final Object raw;
        public final long callbackId;

        Handle(Object raw, long callbackId) {
            this.raw = raw;
            this.callbackId = callbackId;
        }
    }

    public static synchronized Handle create(String text, int x, int y, int width, int height, Runnable onClick) {
        ensureGenerated();
        if (onClick == null) throw new NullPointerException("onClick");
        int fontId = intCfg("FONT_BOLD", 0);
        int defaultHeight = intCfg("BUTTON_HEIGHT", 48);
        int w = width > 0 ? width : 320;
        int h = height > 0 ? height : defaultHeight;
        long id = SEQ.incrementAndGet();
        CALLBACKS.put(Long.valueOf(id), onClick);
        try {
            Object raw = generatedCtor.newInstance(text == null ? "" : text, Integer.valueOf(fontId), Integer.valueOf(-1),
                    Integer.valueOf(x), Integer.valueOf(y), Integer.valueOf(w), Integer.valueOf(h), Boolean.TRUE, Long.valueOf(id));
            return new Handle(raw, id);
        } catch (Throwable t) {
            CALLBACKS.remove(Long.valueOf(id));
            throw new IllegalStateException("Unable to create native button: " + t, t);
        }
    }

    public static void unregister(long callbackId) {
        CALLBACKS.remove(Long.valueOf(callbackId));
    }

    public static long callbackIdOf(Object raw) {
        if (raw == null) return -1L;
        try {
            Class<?> cls = generatedClass;
            if (cls != null && cls.isInstance(raw)) {
                Field f = callbackIdField;
                f.setAccessible(true);
                return f.getLong(raw);
            }
        } catch (Throwable ignored) {
        }
        return -1L;
    }

    /** Called from generated actionElement(). */
    public static void run(long callbackId) {
        Runnable r = CALLBACKS.get(Long.valueOf(callbackId));
        if (r == null) return;
        try {
            r.run();
        } catch (Throwable t) {
            try {
                if (com.badlogic.gdx.Gdx.app != null) {
                    com.badlogic.gdx.Gdx.app.error("[sheep-ui]", "Native menu button callback failed", t);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private static void ensureGenerated() {
        if (generatedClass != null) return;
        try {
            ClassLoader loader = NativeMenuButtonRegistry.class.getClassLoader();
            Class<?> buttonClass;
            try {
                buttonClass = Class.forName(BUTTON_BINARY, false, loader);
            } catch (ClassNotFoundException e) {
                buttonClass = Class.forName(BUTTON_BINARY);
                loader = buttonClass.getClassLoader();
            }
            byte[] bytes = generate(buttonClass);
            GeneratedLoader gl = new GeneratedLoader(loader);
            Class<?> cls = gl.define(GENERATED.replace('/', '.'), bytes);
            Constructor<?> ctor = cls.getConstructor(String.class, int.class, int.class, int.class, int.class,
                    int.class, int.class, boolean.class, long.class);
            Field field = cls.getDeclaredField("sheepCallbackId");
            field.setAccessible(true);
            generatedCtor = ctor;
            generatedClass = cls;
            callbackIdField = field;
        } catch (Throwable t) {
            throw new IllegalStateException("Unable to generate native button subclass: " + t, t);
        }
    }

    private static byte[] generate(Class<?> buttonClass) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, GENERATED, null,
                BUTTON_CLASS, null);
        FieldVisitor fv = cw.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "sheepCallbackId", "J", null, null);
        fv.visitEnd();

        MethodVisitor ctor = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>",
                "(Ljava/lang/String;IIIIIIZJ)V", null, null);
        ctor.visitCode();
        ctor.visitVarInsn(Opcodes.ALOAD, 0);
        ctor.visitVarInsn(Opcodes.ALOAD, 1);
        for (int slot = 2; slot <= 7; slot++) {
            ctor.visitVarInsn(Opcodes.ILOAD, slot);
        }
        ctor.visitVarInsn(Opcodes.ILOAD, 8);
        ctor.visitMethodInsn(Opcodes.INVOKESPECIAL, BUTTON_CLASS, "<init>", BUTTON_DESC, false);
        ctor.visitVarInsn(Opcodes.ALOAD, 0);
        ctor.visitVarInsn(Opcodes.LLOAD, 9);
        ctor.visitFieldInsn(Opcodes.PUTFIELD, GENERATED, "sheepCallbackId", "J");
        ctor.visitInsn(Opcodes.RETURN);
        ctor.visitMaxs(0, 0);
        ctor.visitEnd();

        MethodVisitor action = cw.visitMethod(Opcodes.ACC_PUBLIC, "actionElement", "()V", null, null);
        action.visitCode();
        action.visitVarInsn(Opcodes.ALOAD, 0);
        action.visitFieldInsn(Opcodes.GETFIELD, GENERATED, "sheepCallbackId", "J");
        action.visitMethodInsn(Opcodes.INVOKESTATIC, "sheep/api/ui/impl/NativeMenuButtonRegistry", "run", "(J)V", false);
        action.visitInsn(Opcodes.RETURN);
        action.visitMaxs(0, 0);
        action.visitEnd();

        cw.visitEnd();
        return cw.toByteArray();
    }

    private static int intCfg(String fieldName, int fallback) {
        try {
            ClassLoader loader = NativeMenuButtonRegistry.class.getClassLoader();
            Class<?> cfg = Class.forName("aoc.kingdoms.lukasz.jakowski.CFG", false, loader);
            Field f = cfg.getField(fieldName);
            return f.getInt(null);
        } catch (Throwable t) {
            return fallback;
        }
    }

    private static final class GeneratedLoader extends ClassLoader {
        GeneratedLoader(ClassLoader parent) {
            super(parent);
        }

        Class<?> define(String name, byte[] bytes) {
            return defineClass(name, bytes, 0, bytes.length);
        }
    }
}
