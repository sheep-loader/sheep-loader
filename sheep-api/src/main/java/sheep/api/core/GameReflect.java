package sheep.api.core;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * Reflection helpers for reading/writing game state without compile-time game
 * classes in sheep-api. All methods are safe-by-default (return fallback/null
 * on failure); use {@link sheep.api.raw.Raw} when explicit exceptions are wanted.
 */
public final class GameReflect {
    private GameReflect() {
    }

    public static Class<?> cls(String name) {
        try {
            return Class.forName(name, false, ClassLoader.getSystemClassLoader());
        } catch (Throwable t) {
            return null;
        }
    }

    public static Field field(Class<?> c, String name) {
        Class<?> cur = c;
        while (cur != null) {
            try {
                Field f = cur.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException e) {
                cur = cur.getSuperclass();
            } catch (Throwable t) {
                return null;
            }
        }
        return null;
    }

    public static int intField(Class<?> c, String name, int fallback) {
        Field f = field(c, name);
        if (f == null) {
            return fallback;
        }
        try {
            f.setAccessible(true);
            return f.getInt(null);
        } catch (Throwable t) {
            return fallback;
        }
    }

    public static boolean booleanField(Class<?> c, String name, boolean fallback) {
        Field f = field(c, name);
        if (f == null) {
            return fallback;
        }
        try {
            f.setAccessible(true);
            return f.getBoolean(null);
        } catch (Throwable t) {
            return fallback;
        }
    }

    public static Object staticField(Class<?> c, String name) {
        Field f = field(c, name);
        if (f == null) {
            return null;
        }
        try {
            f.setAccessible(true);
            return f.get(null);
        } catch (Throwable t) {
            return null;
        }
    }

    public static boolean setStaticField(Class<?> c, String name, Object value) {
        Field f = field(c, name);
        if (f == null) {
            return false;
        }
        try {
            f.setAccessible(true);
            f.set(null, value);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static Object callStatic(Class<?> c, String name, Class<?>[] types, Object... args) {
        if (c == null) {
            return null;
        }
        try {
            Method m = findMethod(c, name, types);
            if (m == null) {
                return null;
            }
            m.setAccessible(true);
            return m.invoke(null, args);
        } catch (Throwable t) {
            return null;
        }
    }

    public static Object instanceField(Object obj, String name) {
        if (obj == null) {
            return null;
        }
        Field f = field(obj.getClass(), name);
        if (f == null) {
            return null;
        }
        try {
            return f.get(obj);
        } catch (Throwable t) {
            return null;
        }
    }

    public static int intField(Object obj, String name, int fallback) {
        Object v = instanceField(obj, name);
        return v instanceof Number ? ((Number) v).intValue() : fallback;
    }

    public static float floatField(Object obj, String name, float fallback) {
        Object v = instanceField(obj, name);
        return v instanceof Number ? ((Number) v).floatValue() : fallback;
    }

    public static double doubleField(Object obj, String name, double fallback) {
        Object v = instanceField(obj, name);
        return v instanceof Number ? ((Number) v).doubleValue() : fallback;
    }

    public static boolean booleanField(Object obj, String name, boolean fallback) {
        Object v = instanceField(obj, name);
        return v instanceof Boolean ? (Boolean) v : fallback;
    }

    public static boolean setInstanceField(Object obj, String name, Object value) {
        if (obj == null) {
            return false;
        }
        Field f = field(obj.getClass(), name);
        if (f == null) {
            return false;
        }
        try {
            f.set(obj, value);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static Object call(Object obj, String name, Class<?>[] types, Object... args) {
        if (obj == null) {
            return null;
        }
        try {
            Method m = findMethod(obj.getClass(), name, types);
            if (m == null) {
                return null;
            }
            m.setAccessible(true);
            return m.invoke(obj, args);
        } catch (Throwable t) {
            return null;
        }
    }

    public static java.util.List<?> staticList(Class<?> c, String name) {
        Object v = staticField(c, name);
        return v instanceof java.util.List ? (java.util.List<?>) v : null;
    }

    // ------------------------------------------------------------------
    // Explicit, argument-matching helpers (used by Raw)
    // ------------------------------------------------------------------

    public static Method findMethod(Class<?> c, String name, Class<?>[] types) {
        Class<?> cur = c;
        while (cur != null) {
            try {
                return cur.getDeclaredMethod(name, types);
            } catch (NoSuchMethodException e) {
                cur = cur.getSuperclass();
            } catch (Throwable t) {
                return null;
            }
        }
        return null;
    }

    /** Finds a method by name and actual arguments (supports primitive wrapper matching). */
    public static Method resolveMethod(Class<?> c, String name, Object[] args) {
        int argc = args == null ? 0 : args.length;
        List<Method> candidates = new ArrayList<Method>();
        Class<?> cur = c;
        while (cur != null) {
            for (Method m : cur.getDeclaredMethods()) {
                if (!m.getName().equals(name) || m.getParameterTypes().length != argc) {
                    continue;
                }
                if (m.isBridge() || m.isSynthetic()) {
                    continue;
                }
                if (argsCompatible(m.getParameterTypes(), args)) {
                    candidates.add(m);
                }
            }
            cur = cur.getSuperclass();
        }
        if (candidates.isEmpty()) {
            return null;
        }
        // Prefer an exact runtime-type match when available.
        for (Method m : candidates) {
            Class<?>[] pt = m.getParameterTypes();
            boolean exact = true;
            for (int i = 0; i < pt.length; i++) {
                Object a = args[i];
                if (a != null && pt[i] != a.getClass()) {
                    if (!(isPrimitiveWrapper(pt[i], a.getClass()))) {
                        exact = false;
                        break;
                    }
                }
            }
            if (exact) {
                return m;
            }
        }
        return candidates.get(0);
    }

    private static boolean argsCompatible(Class<?>[] types, Object[] args) {
        if (args == null) {
            return types.length == 0;
        }
        for (int i = 0; i < types.length; i++) {
            Object a = args[i];
            if (a == null) {
                if (types[i].isPrimitive()) {
                    return false;
                }
                continue;
            }
            Class<?> t = types[i];
            if (t.isInstance(a)) {
                continue;
            }
            if (t.isPrimitive()) {
                if (!isPrimitiveWrapper(t, a.getClass())) {
                    return false;
                }
            } else if (!t.isAssignableFrom(a.getClass())) {
                return false;
            }
        }
        return true;
    }

    private static boolean isPrimitiveWrapper(Class<?> primitive, Class<?> wrapper) {
        if (primitive == boolean.class) return wrapper == Boolean.class;
        if (primitive == byte.class) return wrapper == Byte.class;
        if (primitive == short.class) return wrapper == Short.class;
        if (primitive == char.class) return wrapper == Character.class;
        if (primitive == int.class) return wrapper == Integer.class;
        if (primitive == long.class) return wrapper == Long.class;
        if (primitive == float.class) return wrapper == Float.class;
        if (primitive == double.class) return wrapper == Double.class;
        return false;
    }

    public static Object invoke(Method method, Object target, Object[] args) throws Exception {
        if (method == null) {
            throw new NoSuchMethodException("method is null");
        }
        method.setAccessible(true);
        return method.invoke(Modifier.isStatic(method.getModifiers()) ? null : target, args == null ? new Object[0] : args);
    }

    public static Object construct(Class<?> c, Object[] args) throws Exception {
        int argc = args == null ? 0 : args.length;
        for (Constructor<?> ctor : c.getDeclaredConstructors()) {
            if (ctor.getParameterTypes().length == argc && argsCompatible(ctor.getParameterTypes(), args)) {
                ctor.setAccessible(true);
                return ctor.newInstance(args == null ? new Object[0] : args);
            }
        }
        throw new NoSuchMethodException("no matching constructor for " + c.getName() + " with " + argc + " argument(s)");
    }
}
