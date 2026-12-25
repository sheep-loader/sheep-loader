package sheep.loader.mod;

import sheep.loader.json.Json;
import sheep.loader.log.SheepLog;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Optional {@code sheep-mod/config.json}. Unknown keys are ignored. */
public final class ModConfig {
    public final Set<String> disabled;
    public final List<String> order;

    private ModConfig(Set<String> disabled, List<String> order) {
        this.disabled = Collections.unmodifiableSet(disabled);
        this.order = Collections.unmodifiableList(order);
    }

    public static ModConfig defaults() {
        return new ModConfig(Collections.<String>emptySet(), Collections.<String>emptyList());
    }

    /** Returns a copy with additional mod ids disabled (used by --disable / safe mode). */
    public static ModConfig withDisabled(ModConfig base, Set<String> extraDisabled) {
        Set<String> merged = new LinkedHashSet<String>();
        if (base != null) {
            merged.addAll(base.disabled);
        }
        if (extraDisabled != null) {
            merged.addAll(extraDisabled);
        }
        List<String> order = base == null ? Collections.<String>emptyList() : base.order;
        return new ModConfig(merged, order);
    }

    public static ModConfig load(Path sheepHome, SheepLog log) {
        Path file = sheepHome.resolve("config.json");
        if (!Files.isRegularFile(file)) {
            return defaults();
        }
        try {
            String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            Map<String, Object> root = Json.parseObject(text);
            Set<String> disabled = new LinkedHashSet<String>();
            Object rawDisabled = root.get("disabled");
            if (rawDisabled != null) {
                List<Object> arr = Json.asArray(rawDisabled);
                if (arr == null) {
                    throw new IllegalArgumentException("'disabled' must be an array of mod ids");
                }
                for (Object item : arr) {
                    if (!(item instanceof String)) {
                        throw new IllegalArgumentException("'disabled' must be an array of mod ids");
                    }
                    disabled.add((String) item);
                }
            }
            List<String> order = new ArrayList<String>();
            Object rawOrder = root.get("order");
            if (rawOrder != null) {
                List<Object> arr = Json.asArray(rawOrder);
                if (arr == null) {
                    throw new IllegalArgumentException("'order' must be an array of mod ids");
                }
                for (Object item : arr) {
                    if (!(item instanceof String)) {
                        throw new IllegalArgumentException("'order' must be an array of mod ids");
                    }
                    order.add((String) item);
                }
            }
            log.info("Loaded config.json (disabled=" + disabled.size() + ", order entries=" + order.size() + ")");
            return new ModConfig(disabled, order);
        } catch (IOException | RuntimeException e) {
            log.error("Invalid sheep-mod/config.json; using defaults: " + e.getMessage());
            return defaults();
        }
    }
}
