package sheep.api.raw;

import sheep.api.core.GameReflect;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

/**
 * Explicit reflection escape hatch: read/write any static or instance field,
 * call any method, and construct any class visible to the game's system
 * classloader. This is the "can do anything" layer of Sheep API; use the typed
 * accessors/actions first when available. All game calls must run on the main
 * thread unless the target method is documented thread-safe.
 */
public final class Raw {
    public static final String GAME = "aoc.kingdoms.lukasz.jakowski.Game";
    public static final String CALENDAR = "aoc.kingdoms.lukasz.jakowski.Game_Calendar";
    public static final String MENU_MANAGER = "aoc.kingdoms.lukasz.menu.MenuManager";
    public static final String FILE_MANAGER = "aoc.kingdoms.lukasz.jakowski.FileManager";
    public static final String PROVINCE = "aoc.kingdoms.lukasz.map.province.Province";
    public static final String CIVILIZATION = "aoc.kingdoms.lukasz.map.civilization.Civilization";
    public static final String DIPLOMACY_MANAGER = "aoc.kingdoms.lukasz.map.diplomacy.DiplomacyManager";
    public static final String EVENTS_MANAGER = "aoc.kingdoms.lukasz.events.EventsManager";
    public static final String SAVE_GAME_MANAGER = "aoc.kingdoms.lukasz.jakowski.SaveLoad.SaveGameManager";
    public static final String LOAD_SAVED_GAME_MANAGER = "aoc.kingdoms.lukasz.jakowski.SaveLoad.LoadSavedGameManager";
    public static final String LANGUAGE_MANAGER = "aoc.kingdoms.lukasz.jakowski.LanguageManager";

    private Raw() {
    }

    // ------------------------------------------------------------------
    // Lookup
    // ------------------------------------------------------------------

    public static Class<?> type(String className) {
        Class<?> c = GameReflect.cls(className);
        if (c == null) {
            throw new IllegalArgumentException("class not found: " + className);
        }
        return c;
    }

    public static boolean hasClass(String className) {
        return GameReflect.cls(className) != null;
    }

    public static boolean hasField(Class<?> owner, String field) {
        return owner != null && GameReflect.field(owner, field) != null;
    }

    public static boolean hasMethod(Class<?> owner, String method, Object... args) {
        return owner != null && GameReflect.resolveMethod(owner, method, args == null ? new Object[0] : args) != null;
    }

    public static Object enumConstant(String enumClass, String constant) {
        Class<?> c = type(enumClass);
        if (!c.isEnum()) {
            throw new IllegalArgumentException("not an enum: " + enumClass);
        }
        @SuppressWarnings({"unchecked", "rawtypes"})
        Object v = Enum.valueOf((Class<? extends Enum>) c, constant);
        return v;
    }

    // ------------------------------------------------------------------
    // Static fields / calls / construction
    // ------------------------------------------------------------------

    public static Object getStatic(String owner) {
        String[] parts = splitOwnerField(owner);
        return getStatic(parts[0], parts[1]);
    }

    public static Object getStatic(String owner, String field) {
        Class<?> c = type(owner);
        Field f = GameReflect.field(c, field);
        if (f == null) {
            throw new IllegalArgumentException("static field not found: " + owner + "." + field);
        }
        try {
            f.setAccessible(true);
            return f.get(null);
        } catch (Exception e) {
            throw failure("read static field " + owner + "." + field, e);
        }
    }

    public static void setStatic(String owner, String field, Object value) {
        Class<?> c = type(owner);
        Field f = GameReflect.field(c, field);
        if (f == null) {
            throw new IllegalArgumentException("static field not found: " + owner + "." + field);
        }
        try {
            f.setAccessible(true);
            f.set(null, coerce(f.getType(), value));
        } catch (Exception e) {
            throw failure("write static field " + owner + "." + field, e);
        }
    }

    public static Object callStatic(String owner, String method, Object... args) {
        Class<?> c = type(owner);
        Method m = GameReflect.resolveMethod(c, method, args == null ? new Object[0] : args);
        if (m == null) {
            throw new IllegalArgumentException("static method not found: " + owner + "." + method + "/" + (args == null ? 0 : args.length));
        }
        try {
            return GameReflect.invoke(m, null, args);
        } catch (Exception e) {
            throw failure("call static method " + owner + "." + method, unwrap(e));
        }
    }

    public static Object create(String className, Object... args) {
        Class<?> c = type(className);
        try {
            return GameReflect.construct(c, args == null ? new Object[0] : args);
        } catch (Exception e) {
            throw failure("construct " + className, unwrap(e));
        }
    }

    // ------------------------------------------------------------------
    // Instance fields / calls
    // ------------------------------------------------------------------

    public static Object get(Object target, String field) {
        if (target == null) {
            throw new NullPointerException("target is null when reading field " + field);
        }
        Field f = GameReflect.field(target.getClass(), field);
        if (f == null) {
            throw new IllegalArgumentException("field not found: " + target.getClass().getName() + "." + field);
        }
        try {
            f.setAccessible(true);
            return f.get(target);
        } catch (Exception e) {
            throw failure("read field " + target.getClass().getName() + "." + field, e);
        }
    }

    public static void set(Object target, String field, Object value) {
        if (target == null) {
            throw new NullPointerException("target is null when writing field " + field);
        }
        Field f = GameReflect.field(target.getClass(), field);
        if (f == null) {
            throw new IllegalArgumentException("field not found: " + target.getClass().getName() + "." + field);
        }
        try {
            f.setAccessible(true);
            f.set(target, coerce(f.getType(), value));
        } catch (Exception e) {
            throw failure("write field " + target.getClass().getName() + "." + field, e);
        }
    }

    public static Object call(Object target, String method, Object... args) {
        if (target == null) {
            throw new NullPointerException("target is null when calling " + method);
        }
        Method m = GameReflect.resolveMethod(target.getClass(), method, args == null ? new Object[0] : args);
        if (m == null) {
            throw new IllegalArgumentException("method not found: " + target.getClass().getName() + "." + method + "/" + (args == null ? 0 : args.length));
        }
        try {
            return GameReflect.invoke(m, target, args);
        } catch (Exception e) {
            throw failure("call " + target.getClass().getName() + "." + method, unwrap(e));
        }
    }

    // ------------------------------------------------------------------
    // Safe variants (return fallback instead of throwing)
    // ------------------------------------------------------------------

    public static Object getStaticSafe(String owner, String field, Object fallback) {
        try {
            return getStatic(owner, field);
        } catch (Throwable t) {
            return fallback;
        }
    }

    public static Object callStaticSafe(String owner, String method, Object fallback, Object... args) {
        try {
            return callStatic(owner, method, args);
        } catch (Throwable t) {
            return fallback;
        }
    }

    public static Object callSafe(Object target, String method, Object fallback, Object... args) {
        try {
            return call(target, method, args);
        } catch (Throwable t) {
            return fallback;
        }
    }

    // ------------------------------------------------------------------
    // Common game roots / collections
    // ------------------------------------------------------------------

    public static Class<?> gameClass() { return type(GAME); }
    public static Class<?> calendarClass() { return type(CALENDAR); }
    public static Class<?> menuManagerClass() { return type(MENU_MANAGER); }
    public static Class<?> provinceClass() { return type(PROVINCE); }
    public static Class<?> civilizationClass() { return type(CIVILIZATION); }
    public static Class<?> diplomacyManagerClass() { return type(DIPLOMACY_MANAGER); }

    public static Object gameThread() { return getStatic(GAME, "gameThread"); }
    public static Object gameThreadTurns() { return getStatic(GAME, "gameThreadTurns"); }
    public static Object gameThreadEvents() { return getStatic(GAME, "gameThreadEvents"); }
    public static Object gameThreadUpdate() { return getStatic(GAME, "gameThreadUpdate"); }
    public static Object player() { return getStatic(GAME, "player"); }
    public static Object menuManager() { return getStatic(GAME, "menuManager"); }
    public static Object map() { return getStatic(GAME, "map"); }
    public static Object aiManager() { return getStatic(GAME, "aiManager"); }
    public static Object mapModes() { return getStatic(GAME, "mapModes"); }
    public static Object eventsManager() { return type(EVENTS_MANAGER); }
    public static Object languageManager() { return getStatic(GAME, "lang"); }

    public static List<?> listStatic(String owner, String field) {
        Object v = getStatic(owner, field);
        return v instanceof List ? (List<?>) v : null;
    }

    public static Map<?, ?> mapStatic(String owner, String field) {
        Object v = getStatic(owner, field);
        return v instanceof Map ? (Map<?, ?>) v : null;
    }

    public static List<?> list(Object target, String field) {
        Object v = get(target, field);
        return v instanceof List ? (List<?>) v : null;
    }

    public static Map<?, ?> map(Object target, String field) {
        Object v = get(target, field);
        return v instanceof Map ? (Map<?, ?>) v : null;
    }

    public static Object gameObject(int index, String listField, String getter) {
        List<?> list = listStatic(GAME, listField);
        if (list == null || index < 0 || index >= list.size()) {
            throw new IndexOutOfBoundsException("index " + index + " for " + listField);
        }
        if (getter == null || getter.isEmpty()) {
            return list.get(index);
        }
        return callStatic(GAME, getter, index);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static String[] splitOwnerField(String ownerField) {
        if (ownerField == null) throw new NullPointerException("owner#field");
        int idx = ownerField.lastIndexOf('#');
        if (idx <= 0 || idx >= ownerField.length() - 1) {
            throw new IllegalArgumentException("expected ownerClass#fieldName: " + ownerField);
        }
        return new String[]{ownerField.substring(0, idx), ownerField.substring(idx + 1)};
    }

    private static Object coerce(Class<?> target, Object value) {
        if (value == null) {
            return null;
        }
        if (target.isInstance(value)) {
            return value;
        }
        if (value instanceof Number) {
            Number n = (Number) value;
            if (target == int.class || target == Integer.class) return Integer.valueOf(n.intValue());
            if (target == long.class || target == Long.class) return Long.valueOf(n.longValue());
            if (target == float.class || target == Float.class) return Float.valueOf(n.floatValue());
            if (target == double.class || target == Double.class) return Double.valueOf(n.doubleValue());
            if (target == short.class || target == Short.class) return Short.valueOf(n.shortValue());
            if (target == byte.class || target == Byte.class) return Byte.valueOf(n.byteValue());
        }
        if ((target == boolean.class || target == Boolean.class) && value instanceof Boolean) {
            return value;
        }
        if (target == char.class || target == Character.class) {
            if (value instanceof Character) return value;
            if (value instanceof Number) return Character.valueOf((char) ((Number) value).intValue());
        }
        return value;
    }

    private static Throwable unwrap(Throwable t) {
        if (t instanceof java.lang.reflect.InvocationTargetException && t.getCause() != null) {
            return t.getCause();
        }
        return t;
    }

    private static RuntimeException failure(String action, Throwable cause) {
        return new IllegalStateException("Raw." + action + " failed: " + cause, cause);
    }
}
