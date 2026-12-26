package sheep.installer;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Best-effort locator for Steam Workshop content of Age of History 3 (app id 2772750). */
final class WorkshopBridge {
    static final String APP_ID = "2772750";

    private WorkshopBridge() {
    }

    static final class Item {
        final String id;
        final Path path;
        final boolean sheepMod;
        final boolean officialMod;

        Item(String id, Path path, boolean sheepMod, boolean officialMod) {
            this.id = id;
            this.path = path;
            this.sheepMod = sheepMod;
            this.officialMod = officialMod;
        }
    }

    static List<Path> contentDirs(Path gameDir) {
        Set<Path> candidates = new LinkedHashSet<Path>();
        String env = System.getenv("SHEEP_WORKSHOP_DIR");
        if (env != null && !env.trim().isEmpty()) {
            candidates.add(Paths.get(env.trim()));
        }
        if (gameDir != null) {
            Path p = gameDir.toAbsolutePath().normalize();
            // .../steamapps/common/<game> -> .../steamapps/workshop/content/2772750
            Path steamapps = p.getParent() == null ? null : p.getParent().getParent();
            if (steamapps != null) {
                candidates.add(steamapps.resolve("workshop").resolve("content").resolve(APP_ID));
                // .../common/<game> -> .../steamapps/workshop/... (for layouts with common/../..)
            }
        }
        String home = System.getProperty("user.home", ".");
        candidates.add(Paths.get(home, "Steam", "steamapps", "workshop", "content", APP_ID));
        candidates.add(Paths.get(home, ".steam", "steam", "steamapps", "workshop", "content", APP_ID));
        candidates.add(Paths.get(home, ".local", "share", "Steam", "steamapps", "workshop", "content", APP_ID));
        List<Path> out = new ArrayList<Path>();
        for (Path p : candidates) {
            try {
                if (Files.isDirectory(p)) out.add(p.toAbsolutePath().normalize());
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    static List<Item> items(Path gameDir) {
        List<Item> out = new ArrayList<Item>();
        Set<String> seen = new LinkedHashSet<String>();
        for (Path dir : contentDirs(gameDir)) {
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
                for (Path child : stream) {
                    if (!Files.isDirectory(child)) continue;
                    String id = child.getFileName().toString();
                    if (!seen.add(id)) continue;
                    boolean sheep = Files.isRegularFile(child.resolve("mod.json"));
                    boolean official = Files.isRegularFile(child.resolve("mod.txt"));
                    out.add(new Item(id, child, sheep, official));
                }
            } catch (IOException ignored) {
            }
        }
        Collections.sort(out, new java.util.Comparator<Item>() {
            @Override public int compare(Item a, Item b) { return a.id.compareTo(b.id); }
        });
        return out;
    }

    static String describe(Path gameDir) {
        StringBuilder sb = new StringBuilder();
        List<Path> dirs = contentDirs(gameDir);
        sb.append("Workshop content dirs:\n");
        if (dirs.isEmpty()) sb.append("  (none found; set SHEEP_WORKSHOP_DIR to override)\n");
        for (Path d : dirs) sb.append("  - ").append(d).append('\n');
        List<Item> items = items(gameDir);
        sb.append("Items (").append(items.size()).append("):\n");
        for (Item i : items) {
            sb.append("  ").append(i.id).append(i.sheepMod ? " [sheep mod.json]" : "")
                    .append(i.officialMod ? " [official mod.txt: managed natively by the game]" : "")
                    .append(i.sheepMod || i.officialMod ? "" : " [unknown format]").append('\n');
        }
        return sb.toString();
    }
}
