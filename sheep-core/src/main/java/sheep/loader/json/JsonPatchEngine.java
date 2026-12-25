package sheep.loader.json;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Applies declarative JSON patch operations to a parsed document.
 *
 * <p>Paths start with {@code $}. Object members are written as {@code .name};
 * array indexes as {@code [0]} or {@code .0}. Supported operations:</p>
 * <ul>
 *   <li>{@code set}: replace an existing value, set an array element, or add/overwrite an object member.</li>
 *   <li>{@code remove}: remove an object member or array element.</li>
 *   <li>{@code merge}: deep-merge objects; arrays are concatenated; other values replace.</li>
 *   <li>{@code append}: append one value to the array at the path.</li>
 * </ul>
 * A patch file is atomic: if any operation fails, the caller keeps the previous document.
 */
public final class JsonPatchEngine {
    private JsonPatchEngine() {
    }

    public static Object apply(Object root, List<PatchRule.Op> ops) throws PatchException {
        Object current = root;
        for (int i = 0; i < ops.size(); i++) {
            PatchRule.Op op = ops.get(i);
            try {
                current = applyOne(current, op);
            } catch (PatchException e) {
                throw new PatchException("operation #" + (i + 1) + " (" + op + "): " + e.getMessage());
            } catch (RuntimeException e) {
                throw new PatchException("operation #" + (i + 1) + " (" + op + "): " + e);
            }
        }
        return current;
    }

    private static Object applyOne(Object root, PatchRule.Op op) throws PatchException {
        List<Object> tokens = parsePath(op.path);
        String kind = op.op == null ? "" : op.op.toLowerCase(java.util.Locale.ROOT);
        switch (kind) {
            case "set":
                return setAt(root, tokens, 0, op.value);
            case "remove":
                return removeAt(root, tokens, 0);
            case "merge": {
                if (tokens.isEmpty()) {
                    return deepMerge(root, op.value);
                }
                Object old = getAt(root, tokens, 0);
                if (old == null) {
                    throw new PatchException("merge target does not exist");
                }
                Object merged = deepMerge(old, op.value);
                return setAt(root, tokens, 0, merged);
            }
            case "append": {
                Object target = getAt(root, tokens, 0);
                List<Object> list = Json.asArray(target);
                if (list == null) {
                    throw new PatchException("append target is not an array");
                }
                list.add(op.value);
                return root;
            }
            default:
                throw new PatchException("unsupported patch operation '" + op.op + "'");
        }
    }

    /** Parses a JSON path such as {@code $.Government[0].Cost} or {@code $.0.Cost}. */
    public static List<Object> parsePath(String path) throws PatchException {
        if (path == null || path.isEmpty() || path.charAt(0) != '$') {
            throw new PatchException("path must start with '$': " + path);
        }
        List<Object> tokens = new ArrayList<Object>();
        int i = 1;
        while (i < path.length()) {
            char c = path.charAt(i);
            if (c == '.') {
                i++;
                int start = i;
                while (i < path.length() && path.charAt(i) != '.' && path.charAt(i) != '[') {
                    i++;
                }
                if (i == start) {
                    throw new PatchException("empty path segment in " + path);
                }
                String seg = path.substring(start, i);
                if (isDigits(seg)) {
                    tokens.add(Integer.valueOf(seg));
                } else {
                    tokens.add(seg);
                }
            } else if (c == '[') {
                int end = path.indexOf(']', i + 1);
                if (end < 0) {
                    throw new PatchException("unclosed '[' in " + path);
                }
                String seg = path.substring(i + 1, end).trim();
                if (seg.length() >= 2 && (seg.startsWith("\"") || seg.startsWith("'"))) {
                    seg = seg.substring(1, seg.length() - 1);
                    tokens.add(seg);
                } else if (isDigits(seg)) {
                    tokens.add(Integer.valueOf(seg));
                } else {
                    throw new PatchException("invalid array index in " + path);
                }
                i = end + 1;
            } else {
                throw new PatchException("unexpected character '" + c + "' in path " + path);
            }
        }
        return tokens;
    }

    private static boolean isDigits(String s) {
        if (s.isEmpty()) {
            return false;
        }
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isDigit(s.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private static int listIndex(List<Object> list, Object token) throws PatchException {
        if (!(token instanceof Integer)) {
            throw new PatchException("expected array index but found '" + token + "'");
        }
        int idx = (Integer) token;
        if (idx < 0 || idx >= list.size()) {
            throw new PatchException("array index " + idx + " out of bounds (size " + list.size() + ")");
        }
        return idx;
    }

    private static Object getAt(Object node, List<Object> tokens, int pos) throws PatchException {
        if (pos == tokens.size()) {
            return node;
        }
        Object token = tokens.get(pos);
        if (node instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) node;
            if (!(token instanceof String)) {
                throw new PatchException("object member access requires a name, got [" + token + "]");
            }
            if (!map.containsKey(token)) {
                throw new PatchException("object member '" + token + "' does not exist");
            }
            return getAt(map.get(token), tokens, pos + 1);
        }
        if (node instanceof List) {
            List<?> list = (List<?>) node;
            int idx = listIndex(castList(node), token);
            return getAt(list.get(idx), tokens, pos + 1);
        }
        throw new PatchException("cannot descend into " + describe(node) + " at '" + token + "'");
    }

    @SuppressWarnings("unchecked")
    private static List<Object> castList(Object node) {
        return (List<Object>) node;
    }

    private static Object setAt(Object node, List<Object> tokens, int pos, Object value) throws PatchException {
        if (pos == tokens.size()) {
            return value;
        }
        Object token = tokens.get(pos);
        if (node instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = (Map<String, Object>) node;
            if (!(token instanceof String)) {
                throw new PatchException("object member access requires a name, got [" + token + "]");
            }
            String key = (String) token;
            if (pos == tokens.size() - 1) {
                map.put(key, value);
            } else {
                if (!map.containsKey(key)) {
                    throw new PatchException("object member '" + key + "' does not exist");
                }
                map.put(key, setAt(map.get(key), tokens, pos + 1, value));
            }
            return map;
        }
        if (node instanceof List) {
            List<Object> list = castList(node);
            int idx = listIndex(list, token);
            if (pos == tokens.size() - 1) {
                list.set(idx, value);
            } else {
                list.set(idx, setAt(list.get(idx), tokens, pos + 1, value));
            }
            return list;
        }
        throw new PatchException("cannot set into " + describe(node) + " at '" + token + "'");
    }

    private static Object removeAt(Object node, List<Object> tokens, int pos) throws PatchException {
        if (tokens.isEmpty()) {
            throw new PatchException("cannot remove the document root");
        }
        Object token = tokens.get(pos);
        boolean last = pos == tokens.size() - 1;
        if (node instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = (Map<String, Object>) node;
            if (!(token instanceof String)) {
                throw new PatchException("object member access requires a name, got [" + token + "]");
            }
            String key = (String) token;
            if (!map.containsKey(key)) {
                throw new PatchException("object member '" + key + "' does not exist");
            }
            if (last) {
                map.remove(key);
            } else {
                removeAt(map.get(key), tokens, pos + 1);
            }
            return map;
        }
        if (node instanceof List) {
            List<Object> list = castList(node);
            int idx = listIndex(list, token);
            if (last) {
                list.remove(idx);
            } else {
                removeAt(list.get(idx), tokens, pos + 1);
            }
            return list;
        }
        throw new PatchException("cannot remove from " + describe(node) + " at '" + token + "'");
    }

    private static Object deepMerge(Object oldValue, Object newValue) {
        if (oldValue instanceof Map && newValue instanceof Map) {
            Map<String, Object> result = new LinkedHashMap<String, Object>();
            Map<?, ?> oldMap = (Map<?, ?>) oldValue;
            for (Map.Entry<?, ?> e : oldMap.entrySet()) {
                result.put(String.valueOf(e.getKey()), e.getValue());
            }
            Map<?, ?> newMap = (Map<?, ?>) newValue;
            for (Map.Entry<?, ?> e : newMap.entrySet()) {
                String key = String.valueOf(e.getKey());
                if (result.containsKey(key)) {
                    result.put(key, deepMerge(result.get(key), e.getValue()));
                } else {
                    result.put(key, e.getValue());
                }
            }
            return result;
        }
        if (oldValue instanceof List && newValue instanceof List) {
            List<Object> result = new ArrayList<Object>((List<?>) oldValue);
            result.addAll((List<?>) newValue);
            return result;
        }
        return newValue;
    }

    private static String describe(Object node) {
        if (node == null) {
            return "null";
        }
        if (node instanceof Map) {
            return "object";
        }
        if (node instanceof List) {
            return "array";
        }
        return node.getClass().getSimpleName();
    }
}
