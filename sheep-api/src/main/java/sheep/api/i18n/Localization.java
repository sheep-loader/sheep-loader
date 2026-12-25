package sheep.api.i18n;

import sheep.api.core.GameReflect;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Programmatic localization registry for custom UI/events. Keys registered here
 * do not modify the game's Bundle files; use a mod's {@code lang/*.properties}
 * overlay to change native UI strings.
 */
public final class Localization {
    private static final Map<String, Map<String, String>> LOCALES = new ConcurrentHashMap<String, Map<String, String>>();
    private static volatile String forcedLocale;

    private Localization() {
    }

    public static void setLocale(String locale) {
        forcedLocale = locale;
    }

    /** Active language tag: forced value, {@code sheep.locale}, game language settings, then JVM locale. */
    public static String currentLocale() {
        if (forcedLocale != null) return forcedLocale;
        String prop = System.getProperty("sheep.locale");
        if (prop != null && !prop.trim().isEmpty()) return prop.trim();
        String game = gameLocale();
        if (game != null && !game.isEmpty()) return game;
        Locale l = Locale.getDefault();
        String lang = l.getLanguage() == null ? "" : l.getLanguage().toLowerCase(Locale.ROOT);
        String country = l.getCountry() == null ? "" : l.getCountry().toUpperCase(Locale.ROOT);
        if ("zh".equals(lang)) {
            if ("TW".equals(country) || "HK".equals(country)) return "cn_tr";
            return "cn_sp";
        }
        return lang.isEmpty() ? "default" : lang;
    }

    private static String gameLocale() {
        try {
            Class<?> game = GameReflect.cls("aoc.kingdoms.lukasz.jakowski.Game");
            if (game == null) return null;
            Object settings = GameReflect.staticField(game, "settingsManager");
            if (settings != null) {
                Object tag = GameReflect.instanceField(settings, "LANGUAGE_TAG");
                if (tag instanceof String && !((String) tag).trim().isEmpty()) {
                    return ((String) tag).trim();
                }
            }
            Object lang = GameReflect.staticField(game, "lang");
            if (lang != null) {
                Object bundle = GameReflect.instanceField(lang, "bundle");
                if (bundle != null) {
                    Object locale = GameReflect.call(bundle, "getLocale", new Class<?>[0]);
                    if (locale instanceof Locale) {
                        String tag = ((Locale) locale).toString();
                        if (!tag.isEmpty()) return tag;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    public static void register(String locale, String key, String value) {
        if (locale == null || key == null) throw new NullPointerException("locale/key");
        Map<String, String> map = LOCALES.get(locale);
        if (map == null) {
            map = new ConcurrentHashMap<String, String>();
            Map<String, String> existing = LOCALES.putIfAbsent(locale, map);
            if (existing != null) map = existing;
        }
        if (value == null) map.remove(key);
        else map.put(key, value);
    }

    /** Registers all entries of a map for one locale. */
    public static void registerAll(String locale, Map<String, String> entries) {
        if (entries == null) return;
        for (Map.Entry<String, String> e : entries.entrySet()) {
            register(locale, e.getKey(), e.getValue());
        }
    }

    /** Registers a fallback value for every locale (looked up after locale-specific values). */
    public static void register(String key, String value) {
        register("default", key, value);
    }

    public static String get(String key, String fallback) {
        if (key == null) return fallback;
        String locale = currentLocale();
        Map<String, String> loc = LOCALES.get(locale);
        if (loc != null) {
            String v = loc.get(key);
            if (v != null) return v;
        }
        Map<String, String> def = LOCALES.get("default");
        if (def != null) {
            String v = def.get(key);
            if (v != null) return v;
        }
        return fallback == null ? key : fallback;
    }

    public static String get(String key) {
        return get(key, key);
    }

    /** Formats {@code {0}}, {@code {1}} placeholders using the localized pattern. */
    public static String format(String key, Object... args) {
        String pattern = get(key);
        if (args == null) return pattern;
        String out = pattern;
        for (int i = 0; i < args.length; i++) {
            out = out.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return out;
    }
}
