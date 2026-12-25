package sheep.api.i18n;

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

    public static String currentLocale() {
        if (forcedLocale != null) return forcedLocale;
        String prop = System.getProperty("sheep.locale");
        if (prop != null && !prop.trim().isEmpty()) return prop.trim();
        Locale l = Locale.getDefault();
        String lang = l.getLanguage() == null ? "" : l.getLanguage().toLowerCase(Locale.ROOT);
        String country = l.getCountry() == null ? "" : l.getCountry().toUpperCase(Locale.ROOT);
        if ("zh".equals(lang)) {
            if ("TW".equals(country) || "HK".equals(country)) return "cn_tr";
            return "cn_sp";
        }
        return lang.isEmpty() ? "default" : lang;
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
