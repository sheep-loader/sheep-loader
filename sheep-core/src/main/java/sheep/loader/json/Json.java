package sheep.loader.json;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lenient JSON reader (unquoted keys and values, single quotes, trailing commas,
 * line/block comments) plus a strict JSON writer. Values are represented as
 * {@link LinkedHashMap}, {@link ArrayList}, {@link String}, {@link Long},
 * {@link Double}, {@link Boolean} and {@code null}.
 */
public final class Json {
    private Json() {
    }

    public static Object parse(String text) {
        if (text == null) {
            throw new JsonException("null input");
        }
        Parser p = new Parser(text);
        p.skipSpaceAndComments();
        if (p.eof()) {
            throw new JsonException("empty JSON document");
        }
        Object value = p.readValue();
        p.skipSpaceAndComments();
        if (!p.eof()) {
            throw p.error("unexpected trailing character '" + p.peek() + "'");
        }
        return value;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String text) {
        Object value = parse(text);
        if (!(value instanceof Map)) {
            throw new JsonException("expected JSON object");
        }
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> asObject(Object value) {
        if (value instanceof Map) {
            return (Map<String, Object>) value;
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    public static List<Object> asArray(Object value) {
        if (value instanceof List) {
            return (List<Object>) value;
        }
        return null;
    }

    public static String asString(Object value, String fallback) {
        return value instanceof String ? (String) value : fallback;
    }

    public static boolean asBoolean(Object value, boolean fallback) {
        return value instanceof Boolean ? (Boolean) value : fallback;
    }

    public static String stringify(Object value) {
        return stringify(value, false);
    }

    public static String stringify(Object value, boolean pretty) {
        StringBuilder sb = new StringBuilder();
        write(sb, value, pretty, 0);
        return sb.toString();
    }

    private static void write(StringBuilder sb, Object value, boolean pretty, int depth) {
        if (value == null) {
            sb.append("null");
        } else if (value instanceof String) {
            writeString(sb, (String) value);
        } else if (value instanceof Boolean) {
            sb.append(value.toString());
        } else if (value instanceof Number) {
            writeNumber(sb, (Number) value);
        } else if (value instanceof Map) {
            writeObject(sb, (Map<?, ?>) value, pretty, depth);
        } else if (value instanceof List) {
            writeArray(sb, (List<?>) value, pretty, depth);
        } else {
            throw new JsonException("cannot serialize value of type " + value.getClass().getName());
        }
    }

    private static void writeNumber(StringBuilder sb, Number number) {
        if (number instanceof Double || number instanceof Float) {
            double d = number.doubleValue();
            if (Double.isNaN(d) || Double.isInfinite(d)) {
                throw new JsonException("non-finite number cannot be written as JSON");
            }
            sb.append(number.toString());
        } else if (number instanceof Long || number instanceof Integer || number instanceof Short || number instanceof Byte) {
            sb.append(number.toString());
        } else {
            sb.append(number.toString());
        }
    }

    private static void writeObject(StringBuilder sb, Map<?, ?> map, boolean pretty, int depth) {
        if (map.isEmpty()) {
            sb.append("{}");
            return;
        }
        sb.append('{');
        boolean first = true;
        for (Map.Entry<?, ?> e : map.entrySet()) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            if (pretty) {
                newline(sb, depth + 1);
            }
            writeString(sb, String.valueOf(e.getKey()));
            sb.append(':');
            if (pretty) {
                sb.append(' ');
            }
            write(sb, e.getValue(), pretty, depth + 1);
        }
        if (pretty) {
            newline(sb, depth);
        }
        sb.append('}');
    }

    private static void writeArray(StringBuilder sb, List<?> list, boolean pretty, int depth) {
        if (list.isEmpty()) {
            sb.append("[]");
            return;
        }
        sb.append('[');
        boolean first = true;
        for (Object item : list) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            if (pretty) {
                newline(sb, depth + 1);
            }
            write(sb, item, pretty, depth + 1);
        }
        if (pretty) {
            newline(sb, depth);
        }
        sb.append(']');
    }

    private static void newline(StringBuilder sb, int depth) {
        sb.append('\n');
        for (int i = 0; i < depth; i++) {
            sb.append("  ");
        }
    }

    private static void writeString(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        sb.append('"');
    }

    private static final class Parser {
        private final String s;
        private final int n;
        private int i;
        private boolean skippedNewline;

        Parser(String s) {
            this.s = s;
            this.n = s.length();
        }

        boolean eof() {
            return i >= n;
        }

        char peek() {
            return s.charAt(i);
        }

        JsonException error(String message) {
            int line = 1;
            int col = 1;
            for (int k = 0; k < i && k < n; k++) {
                if (s.charAt(k) == '\n') {
                    line++;
                    col = 1;
                } else {
                    col++;
                }
            }
            return new JsonException(message + " at line " + line + ", column " + col);
        }

        void skipSpaceAndComments() {
            skippedNewline = false;
            while (i < n) {
                char c = s.charAt(i);
                if (c == '\uFEFF' || c == ' ' || c == '\t') {
                    i++;
                } else if (c == '\r' || c == '\n') {
                    skippedNewline = true;
                    i++;
                } else if (c == '/' && i + 1 < n && s.charAt(i + 1) == '/') {
                    i += 2;
                    while (i < n && s.charAt(i) != '\n') {
                        i++;
                    }
                    skippedNewline = true;
                } else if (c == '/' && i + 1 < n && s.charAt(i + 1) == '*') {
                    int end = s.indexOf("*/", i + 2);
                    if (end < 0) {
                        throw error("unterminated block comment");
                    }
                    if (s.substring(i, end).indexOf('\n') >= 0 || s.substring(i, end).indexOf('\r') >= 0) {
                        skippedNewline = true;
                    }
                    i = end + 2;
                } else {
                    break;
                }
            }
        }

        Object readValue() {
            skipSpaceAndComments();
            if (eof()) {
                throw error("unexpected end of input");
            }
            char c = peek();
            if (c == '{') {
                return readObject();
            }
            if (c == '[') {
                return readArray();
            }
            if (c == '"' || c == '\'') {
                return readString(c);
            }
            if (c == '-' || c == '+' || (c >= '0' && c <= '9')) {
                return readNumber();
            }
            return readBareValue();
        }

        Map<String, Object> readObject() {
            expect('{');
            Map<String, Object> map = new LinkedHashMap<String, Object>();
            skipSpaceAndComments();
            if (!eof() && peek() == '}') {
                i++;
                return map;
            }
            while (true) {
                skipSpaceAndComments();
                if (eof()) {
                    throw error("unterminated object");
                }
                if (peek() == '}') {
                    i++;
                    return map;
                }
                String key = readKey();
                skipSpaceAndComments();
                expect(':');
                Object value = readValue();
                map.put(key, value);
                skipSpaceAndComments();
                if (eof()) {
                    throw error("unterminated object");
                }
                char c = peek();
                if (c == ',') {
                    i++;
                    skipSpaceAndComments();
                    if (!eof() && peek() == '}') {
                        i++;
                        return map;
                    }
                } else if (c == '}') {
                    i++;
                    return map;
                } else if (skippedNewline) {
                    // Lenient: the game's data files sometimes omit commas between members on separate lines.
                } else {
                    throw error("expected ',' or '}' but found '" + c + "'");
                }
            }
        }

        List<Object> readArray() {
            expect('[');
            List<Object> list = new ArrayList<Object>();
            skipSpaceAndComments();
            if (!eof() && peek() == ']') {
                i++;
                return list;
            }
            while (true) {
                skipSpaceAndComments();
                if (eof()) {
                    throw error("unterminated array");
                }
                if (peek() == ']') {
                    i++;
                    return list;
                }
                list.add(readValue());
                skipSpaceAndComments();
                if (eof()) {
                    throw error("unterminated array");
                }
                char c = peek();
                if (c == ',') {
                    i++;
                    skipSpaceAndComments();
                    if (!eof() && peek() == ']') {
                        i++;
                        return list;
                    }
                } else if (c == ']') {
                    i++;
                    return list;
                } else if (skippedNewline) {
                    // Lenient: allow one array element per line without commas.
                } else {
                    throw error("expected ',' or ']' but found '" + c + "'");
                }
            }
        }

        String readKey() {
            skipSpaceAndComments();
            if (eof()) {
                throw error("expected object key");
            }
            char c = peek();
            if (c == '"' || c == '\'') {
                return readString(c);
            }
            int start = i;
            while (i < n) {
                char ch = s.charAt(i);
                if (ch == ':') {
                    break;
                }
                if (ch == '\n' || ch == '\r' || ch == '{' || ch == '}' || ch == '[' || ch == ']' || ch == ',') {
                    throw error("invalid unquoted object key");
                }
                i++;
            }
            String key = s.substring(start, i).trim();
            if (key.isEmpty()) {
                throw error("empty object key");
            }
            return key;
        }

        String readString(char quote) {
            expect(quote);
            StringBuilder sb = new StringBuilder();
            while (!eof()) {
                char c = s.charAt(i++);
                if (c == quote) {
                    return sb.toString();
                }
                if (c == '\\') {
                    if (eof()) {
                        throw error("unterminated escape");
                    }
                    char e = s.charAt(i++);
                    switch (e) {
                        case '"':
                            sb.append('"');
                            break;
                        case '\'':
                            sb.append('\'');
                            break;
                        case '\\':
                            sb.append('\\');
                            break;
                        case '/':
                            sb.append('/');
                            break;
                        case 'b':
                            sb.append('\b');
                            break;
                        case 'f':
                            sb.append('\f');
                            break;
                        case 'n':
                            sb.append('\n');
                            break;
                        case 'r':
                            sb.append('\r');
                            break;
                        case 't':
                            sb.append('\t');
                            break;
                        case 'u':
                            if (i + 4 > n) {
                                throw error("incomplete unicode escape");
                            }
                            String hex = s.substring(i, i + 4);
                            try {
                                sb.append((char) Integer.parseInt(hex, 16));
                            } catch (NumberFormatException ex) {
                                throw error("invalid unicode escape \\u" + hex);
                            }
                            i += 4;
                            break;
                        default:
                            // Lenient: keep unknown escapes as the literal character.
                            sb.append(e);
                    }
                } else {
                    sb.append(c);
                }
            }
            throw error("unterminated string");
        }

        Object readNumber() {
            int start = i;
            if (peek() == '+' || peek() == '-') {
                i++;
            }
            int digits = 0;
            while (i < n && Character.isDigit(s.charAt(i))) {
                i++;
                digits++;
            }
            boolean fp = false;
            if (i < n && s.charAt(i) == '.') {
                fp = true;
                i++;
                while (i < n && Character.isDigit(s.charAt(i))) {
                    i++;
                    digits++;
                }
            }
            if (digits == 0) {
                throw error("invalid number");
            }
            if (i < n && (s.charAt(i) == 'e' || s.charAt(i) == 'E')) {
                fp = true;
                i++;
                if (i < n && (s.charAt(i) == '+' || s.charAt(i) == '-')) {
                    i++;
                }
                int expDigits = 0;
                while (i < n && Character.isDigit(s.charAt(i))) {
                    i++;
                    expDigits++;
                }
                if (expDigits == 0) {
                    throw error("invalid exponent");
                }
            }
            String raw = s.substring(start, i);
            // Java-style numeric suffixes appear in some game files (for example 0.1f or 2.0d).
            if (i < n) {
                char suffix = s.charAt(i);
                if (suffix == 'f' || suffix == 'F' || suffix == 'd' || suffix == 'D') {
                    fp = true;
                    i++;
                } else if (!fp && (suffix == 'l' || suffix == 'L')) {
                    i++;
                }
            }
            try {
                if (!fp) {
                    try {
                        return Long.valueOf(raw);
                    } catch (NumberFormatException ignored) {
                        // fall through to double for very large integers
                    }
                }
                return Double.valueOf(raw);
            } catch (NumberFormatException e) {
                throw error("invalid number '" + raw + "'");
            }
        }

        Object readBareValue() {
            int start = i;
            while (i < n) {
                char c = s.charAt(i);
                if (c == ',' || c == '}' || c == ']' || c == '\r' || c == '\n') {
                    break;
                }
                if (c == '/' && i + 1 < n && (s.charAt(i + 1) == '/' || s.charAt(i + 1) == '*')) {
                    break;
                }
                i++;
            }
            // Bare values may contain spaces ("Barclay de Tolly"); trailing blanks before a delimiter are ignored.
            String token = s.substring(start, i).trim();
            if (token.isEmpty()) {
                throw error("unexpected character '" + peek() + "'");
            }
            if ("true".equals(token)) {
                return Boolean.TRUE;
            }
            if ("false".equals(token)) {
                return Boolean.FALSE;
            }
            if ("null".equals(token)) {
                return null;
            }
            return token;
        }

        void expect(char c) {
            skipSpaceAndComments();
            if (eof() || peek() != c) {
                throw error("expected '" + c + "'");
            }
            i++;
        }
    }
}
