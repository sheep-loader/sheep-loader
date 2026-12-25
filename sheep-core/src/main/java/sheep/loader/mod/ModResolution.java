package sheep.loader.mod;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Result of discovering and ordering mods. {@code ordered} is low-to-high priority. */
public final class ModResolution {
    public final List<ModManifest> ordered;
    public final Map<String, String> errors;
    public final List<String> disabledByConfig;

    public ModResolution(List<ModManifest> ordered, Map<String, String> errors, List<String> disabledByConfig) {
        this.ordered = Collections.unmodifiableList(ordered);
        this.errors = Collections.unmodifiableMap(new LinkedHashMap<String, String>(errors));
        this.disabledByConfig = Collections.unmodifiableList(disabledByConfig);
    }
}
