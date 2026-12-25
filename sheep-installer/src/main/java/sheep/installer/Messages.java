package sheep.installer;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;

/** Tiny UTF-8 properties localization helper for the installer/manager UI. */
final class Messages {
    private static final Properties FALLBACK = load("/i18n/messages.properties");
    private static Properties active = FALLBACK;
    private static String localeTag = "en";

    private Messages() {
    }

    static void setLocale(String tag) {
        if (tag == null || tag.trim().isEmpty()) {
            Locale l = Locale.getDefault();
            String lang = l.getLanguage() == null ? "" : l.getLanguage().toLowerCase(Locale.ROOT);
            String country = l.getCountry() == null ? "" : l.getCountry().toUpperCase(Locale.ROOT);
            if ("zh".equals(lang)) {
                tag = ("TW".equals(country) || "HK".equals(country)) ? "zh_TW" : "zh_CN";
            } else {
                tag = "en";
            }
        }
        localeTag = tag;
        if ("zh_CN".equals(tag) || "zh_TW".equals(tag) || "en".equals(tag)) {
            Properties p = load("/i18n/messages_" + tag + ".properties");
            active = p.isEmpty() ? FALLBACK : p;
        } else {
            active = FALLBACK;
        }
    }

    static String locale() {
        return localeTag;
    }

    static String get(String key, Object... args) {
        String value = active.getProperty(key, FALLBACK.getProperty(key, key));
        if (args != null) {
            for (int i = 0; i < args.length; i++) {
                value = value.replace("{" + i + "}", String.valueOf(args[i]));
            }
        }
        return value;
    }

    private static Properties load(String resource) {
        Properties p = new Properties();
        try (InputStream in = Messages.class.getResourceAsStream(resource)) {
            if (in != null) {
                p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (Exception ignored) {
        }
        return p;
    }
}
