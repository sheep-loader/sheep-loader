package sheep.loader.fs;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Partial language overrides for the game's libGDX I18NBundle properties files.
 *
 * <p>Mods place partial {@code .properties} files under {@code lang/}. The
 * loader maps them to {@code game/languages/...} targets and merges keys over
 * the base file at read time: existing keys are replaced, new keys are
 * appended, untouched lines/comments/formatting are preserved. Mods are applied
 * in load order so higher priority mods win.</p>
 */
public final class LanguageProperties {
    private LanguageProperties() {
    }

    /**
     * Maps a path relative to a mod's {@code lang/} directory to a virtual game
     * language path. Returns null for unsupported paths.
     *
     * <p>Examples: {@code default.properties}/{@code en.properties}/{@code Bundle.properties}
     * map to {@code game/languages/Bundle.properties}; {@code cn_sp.properties}
     * maps to {@code game/languages/Bundle_cn_sp.properties};
     * {@code civilizations/de.properties} maps to
     * {@code game/languages/civilizations/Bundle_de.properties}.</p>
     */
    public static String mapTarget(String relUnderLang) {
        if (relUnderLang == null) {
            return null;
        }
        String rel = relUnderLang.replace('\\', '/').trim();
        while (rel.startsWith("./")) {
            rel = rel.substring(2);
        }
        if (rel.startsWith("/") || rel.contains("..") || !rel.endsWith(".properties")) {
            return null;
        }
        int slash = rel.lastIndexOf('/');
        String dir = slash < 0 ? "" : rel.substring(0, slash + 1);
        String file = slash < 0 ? rel : rel.substring(slash + 1);
        if (!dir.isEmpty() && !"civilizations/".equals(dir) && !"loading/".equals(dir)) {
            return null;
        }
        String bundle;
        if ("Bundle.properties".equals(file) || "default.properties".equals(file) || "en.properties".equals(file)) {
            bundle = "Bundle.properties";
        } else if (file.startsWith("Bundle_")) {
            bundle = file;
        } else {
            String locale = file.substring(0, file.length() - ".properties".length());
            if (locale.isEmpty() || !locale.matches("[A-Za-z0-9_]+")) {
                return null;
            }
            bundle = "Bundle_" + locale + ".properties";
        }
        return "game/languages/" + dir + bundle;
    }

    /** Parses a partial properties document into key -> raw value (UTF-8, '=' or ':' separators, continuations). */
    public static Map<String, String> parseOverrides(String text) {
        Map<String, String> out = new LinkedHashMap<String, String>();
        if (text == null || text.isEmpty()) {
            return out;
        }
        List<String> lines = splitLines(text);
        String currentKey = null;
        StringBuilder currentValue = null;
        for (int idx = 0; idx < lines.size(); idx++) {
            String line = lines.get(idx);
            if (idx == 0 && !line.isEmpty() && line.charAt(0) == '\uFEFF') {
                line = line.substring(1);
            }
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("!")) {
                if (currentKey != null) {
                    out.put(currentKey, currentValue.toString());
                    currentKey = null;
                    currentValue = null;
                }
                continue;
            }
            int sep = findSeparator(line);
            if (sep >= 0) {
                if (currentKey != null) {
                    out.put(currentKey, currentValue.toString());
                }
                String key = line.substring(0, sep).trim();
                if (key.isEmpty()) {
                    currentKey = null;
                    currentValue = null;
                } else {
                    currentKey = key;
                    currentValue = new StringBuilder(line.substring(sep + 1).trim());
                }
            } else if (currentKey != null) {
                currentValue.append('\n').append(line);
            }
        }
        if (currentKey != null) {
            out.put(currentKey, currentValue.toString());
        }
        return out;
    }

    /** Merges a partial override document over a full base document. */
    public static String merge(String baseText, String overrideText) {
        Map<String, String> overrides = parseOverrides(overrideText);
        if (overrides.isEmpty()) {
            return baseText == null ? "" : baseText;
        }
        return applyOverrides(baseText, overrides);
    }

    public static String applyOverrides(String baseText, Map<String, String> overrides) {
        String base = baseText == null ? "" : baseText;
        if (overrides.isEmpty()) {
            return base;
        }
        String nl = base.contains("\r\n") ? "\r\n" : "\n";
        List<String> lines = splitLines(base);
        List<String> out = new ArrayList<String>();
        Set<String> baseKeys = new LinkedHashSet<String>();

        int i = 0;
        while (i < lines.size()) {
            String line = lines.get(i);
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("!")) {
                out.add(line);
                i++;
                continue;
            }
            int sep = findSeparator(line);
            if (sep < 0) {
                out.add(line);
                i++;
                continue;
            }
            String key = line.substring(0, sep).trim();
            baseKeys.add(key);
            int j = i + 1;
            while (j < lines.size() && isContinuation(lines.get(j))) {
                j++;
            }
            if (key.isEmpty()) {
                for (int k = i; k < j; k++) {
                    out.add(lines.get(k));
                }
            } else if (overrides.containsKey(key)) {
                addEntry(out, key, overrides.get(key));
            } else {
                for (int k = i; k < j; k++) {
                    out.add(lines.get(k));
                }
            }
            i = j;
        }

        boolean headerAdded = false;
        for (Map.Entry<String, String> e : overrides.entrySet()) {
            if (baseKeys.contains(e.getKey())) {
                continue;
            }
            if (!headerAdded) {
                if (!out.isEmpty() && !out.get(out.size() - 1).trim().isEmpty()) {
                    out.add("");
                }
                out.add("# Language overrides (Sheep loader)");
                headerAdded = true;
            }
            addEntry(out, e.getKey(), e.getValue());
        }
        return joinLines(out, nl);
    }

    private static void addEntry(List<String> out, String key, String value) {
        String[] parts = (value == null ? "" : value).split("\n", -1);
        out.add(key + " = " + parts[0]);
        for (int i = 1; i < parts.length; i++) {
            out.add(parts[i]);
        }
    }

    private static boolean isContinuation(String line) {
        String trimmed = line.trim();
        if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("!")) {
            return false;
        }
        return findSeparator(line) < 0;
    }

    private static int findSeparator(String line) {
        boolean escaped = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (escaped) {
                escaped = false;
                continue;
            }
            if (c == '\\') {
                escaped = true;
                continue;
            }
            if (c == '=') {
                return i;
            }
        }
        return -1;
    }

    private static List<String> splitLines(String text) {
        List<String> lines = new ArrayList<String>();
        if (text == null || text.isEmpty()) {
            return lines;
        }
        int start = 0;
        int n = text.length();
        for (int i = 0; i < n; i++) {
            char c = text.charAt(i);
            if (c == '\r' || c == '\n') {
                lines.add(text.substring(start, i));
                if (c == '\r' && i + 1 < n && text.charAt(i + 1) == '\n') {
                    i++;
                }
                start = i + 1;
            }
        }
        if (start < n) {
            lines.add(text.substring(start));
        }
        return lines;
    }

    private static String joinLines(List<String> lines, String nl) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                sb.append(nl);
            }
            sb.append(lines.get(i));
        }
        if (sb.length() > 0 && !sb.toString().endsWith("\n")) {
            sb.append(nl);
        }
        return sb.toString();
    }
}
