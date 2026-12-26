package sheep.api.ui.impl;

import sheep.loader.json.Json;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Data helpers for the built-in in-game mod manager: scan installed mods,
 * read/write {@code sheep-mod/config.json} (disabled/order) and read log tails.
 * Independent of libGDX so it can be unit tested.
 */
public final class ModManagerData {
    private ModManagerData() {
    }

    public static final class InstalledMod {
        public final String id;
        public final String name;
        public final String version;
        public final String source;
        public final boolean archive;
        public final boolean loaded;
        public final boolean disabled;

        InstalledMod(String id, String name, String version, String source, boolean archive,
                     boolean loaded, boolean disabled) {
            this.id = id;
            this.name = name;
            this.version = version;
            this.source = source;
            this.archive = archive;
            this.loaded = loaded;
            this.disabled = disabled;
        }
    }

    /** Reads installed mods from {@code sheep-mod} and the current config. */
    public static List<InstalledMod> scan(Path sheepHome, Collection<String> loadedIds) {
        if (sheepHome == null || !Files.isDirectory(sheepHome)) {
            return Collections.emptyList();
        }
        ConfigState cfg = loadConfig(sheepHome);
        Set<String> loaded = new LinkedHashSet<String>();
        if (loadedIds != null) loaded.addAll(loadedIds);
        List<InstalledMod> out = new ArrayList<InstalledMod>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(sheepHome)) {
            for (Path child : stream) {
                String fileName = child.getFileName().toString();
                if (fileName.startsWith(".")) continue;
                boolean archive = Files.isRegularFile(child)
                        && fileName.toLowerCase(Locale.ROOT).endsWith(".jar");
                boolean directory = Files.isDirectory(child) && Files.isRegularFile(child.resolve("mod.json"));
                if (!archive && !directory) continue;
                String json = directory ? readText(child.resolve("mod.json")) : readJarEntry(child, "mod.json");
                if (json == null) continue;
                String id = fileName;
                String name = fileName;
                String version = "?";
                try {
                    Map<String, Object> manifest = Json.parseObject(json);
                    id = Json.asString(manifest.get("id"), id);
                    name = Json.asString(manifest.get("name"), id);
                    version = Json.asString(manifest.get("version"), "?");
                } catch (Exception ignored) {
                    name = fileName + " (invalid mod.json)";
                }
                out.add(new InstalledMod(id, name, version, fileName, archive,
                        loaded.contains(id), cfg.disabled.contains(id)));
            }
        } catch (IOException ignored) {
        }
        final List<String> order = cfg.order;
        Collections.sort(out, new Comparator<InstalledMod>() {
            @Override
            public int compare(InstalledMod a, InstalledMod b) {
                int ia = order.indexOf(a.id);
                int ib = order.indexOf(b.id);
                if (ia < 0) ia = Integer.MAX_VALUE;
                if (ib < 0) ib = Integer.MAX_VALUE;
                if (ia != ib) return Integer.compare(ia, ib);
                return a.id.compareTo(b.id);
            }
        });
        return out;
    }

    public static final class ConfigState {
        public final Set<String> disabled;
        public final List<String> order;

        ConfigState(Set<String> disabled, List<String> order) {
            this.disabled = disabled;
            this.order = order;
        }
    }

    public static ConfigState loadConfig(Path sheepHome) {
        Set<String> disabled = new LinkedHashSet<String>();
        List<String> order = new ArrayList<String>();
        Path file = sheepHome.resolve("config.json");
        if (!Files.isRegularFile(file)) {
            return new ConfigState(disabled, order);
        }
        try {
            Map<String, Object> root = readRoot(file);
            Object d = root.get("disabled");
            if (d instanceof List) {
                for (Object item : (List<?>) d) {
                    if (item instanceof String) disabled.add((String) item);
                }
            }
            Object o = root.get("order");
            if (o instanceof List) {
                for (Object item : (List<?>) o) {
                    if (item instanceof String) order.add((String) item);
                }
            }
        } catch (Exception ignored) {
        }
        return new ConfigState(disabled, order);
    }

    /** Updates a mod's disabled flag in {@code sheep-mod/config.json}, preserving order and other keys. */
    public static void setDisabled(Path sheepHome, String modId, boolean disabled) throws IOException {
        if (sheepHome == null || modId == null || modId.trim().isEmpty()) {
            throw new IllegalArgumentException("sheepHome and modId are required");
        }
        Map<String, Object> root = loadRootForWrite(sheepHome);
        Set<String> disabledSet = new LinkedHashSet<String>();
        Object existing = root.get("disabled");
        if (existing instanceof List) {
            for (Object item : (List<?>) existing) {
                if (item instanceof String) disabledSet.add((String) item);
            }
        }
        if (disabled) {
            disabledSet.add(modId);
        } else {
            disabledSet.remove(modId);
        }
        root.put("disabled", new ArrayList<Object>(disabledSet));
        if (!(root.get("order") instanceof List)) {
            root.put("order", new ArrayList<Object>());
        }
        writeRoot(sheepHome, root);
    }

    /**
     * Moves a mod one step up/down in the load order. {@code currentOrder} is
     * the full displayed order (low -> high); returns the updated order after
     * writing {@code config.json} while preserving disabled/other keys.
     */
    public static List<String> move(Path sheepHome, List<String> currentOrder, String modId, int delta) throws IOException {
        if (sheepHome == null || modId == null) throw new IllegalArgumentException("sheepHome and modId are required");
        List<String> order = new ArrayList<String>(currentOrder);
        int index = order.indexOf(modId);
        if (index < 0) return order;
        int target = index + delta;
        if (target < 0 || target >= order.size()) return order;
        String other = order.get(target);
        order.set(target, modId);
        order.set(index, other);
        Map<String, Object> root = loadRootForWrite(sheepHome);
        root.put("order", new ArrayList<Object>(order));
        if (!(root.get("disabled") instanceof List)) {
            root.put("disabled", new ArrayList<Object>());
        }
        writeRoot(sheepHome, root);
        return order;
    }

    private static Map<String, Object> loadRootForWrite(Path sheepHome) throws IOException {
        Files.createDirectories(sheepHome);
        Path file = sheepHome.resolve("config.json");
        try {
            return Files.isRegularFile(file) ? readRoot(file) : new LinkedHashMap<String, Object>();
        } catch (Exception e) {
            throw new IOException("config.json is not valid JSON: " + e.getMessage(), e);
        }
    }

    private static void writeRoot(Path sheepHome, Map<String, Object> root) throws IOException {
        Path file = sheepHome.resolve("config.json");
        Path tmp = file.resolveSibling("config.json.tmp");
        Files.write(tmp, Json.stringify(root, true).getBytes(StandardCharsets.UTF_8));
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    private static Map<String, Object> readRoot(Path file) throws IOException {
        Map<String, Object> root = Json.parseObject(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
        return root == null ? new LinkedHashMap<String, Object>() : root;
    }

    /** Returns the last {@code maxLines} lines of {@code .sheep/logs/latest.log}, or a placeholder. */
    public static String readLogTail(Path sheepHome, int maxLines) {
        Path log = sheepHome == null ? null : sheepHome.resolve(".sheep").resolve("logs").resolve("latest.log");
        if (log == null || !Files.isRegularFile(log)) {
            return "(latest.log not available yet)";
        }
        try {
            List<String> lines = Files.readAllLines(log, StandardCharsets.UTF_8);
            int from = Math.max(0, lines.size() - Math.max(1, maxLines));
            StringBuilder sb = new StringBuilder();
            for (int i = from; i < lines.size(); i++) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(lines.get(i));
            }
            if (sb.length() > 8000) {
                sb.delete(0, sb.length() - 8000);
            }
            return sb.toString();
        } catch (IOException e) {
            return "(unable to read latest.log: " + e.getMessage() + ")";
        }
    }

    private static String readText(Path file) {
        try {
            return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    private static String readJarEntry(Path jar, String name) {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            ZipEntry entry = zip.getEntry(name);
            if (entry == null || entry.isDirectory()) return null;
            try (InputStream in = zip.getInputStream(entry)) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                return new String(out.toByteArray(), StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            return null;
        }
    }
}
