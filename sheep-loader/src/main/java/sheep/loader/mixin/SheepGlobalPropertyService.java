package sheep.loader.mixin;

import org.spongepowered.asm.service.IGlobalPropertyService;
import org.spongepowered.asm.service.IPropertyKey;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Simple in-memory blackboard for Mixin, registered through {@code META-INF/services}. */
public final class SheepGlobalPropertyService implements IGlobalPropertyService {
    private final Map<String, IPropertyKey> keys = new ConcurrentHashMap<String, IPropertyKey>();
    private final Map<IPropertyKey, Object> values = new ConcurrentHashMap<IPropertyKey, Object>();

    @Override
    public IPropertyKey resolveKey(String name) {
        IPropertyKey key = keys.get(name);
        if (key == null) {
            Key created = new Key(name);
            IPropertyKey existing = keys.putIfAbsent(name, created);
            key = existing != null ? existing : created;
        }
        return key;
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T> T getProperty(IPropertyKey key) {
        return key == null ? null : (T) values.get(key);
    }

    @Override
    public void setProperty(IPropertyKey key, Object value) {
        if (key == null) {
            return;
        }
        if (value == null) {
            values.remove(key);
        } else {
            values.put(key, value);
        }
    }

    @Override
    public <T> T getProperty(IPropertyKey key, T defaultValue) {
        T value = getProperty(key);
        return value != null ? value : defaultValue;
    }

    @Override
    public String getPropertyString(IPropertyKey key, String defaultValue) {
        Object value = getProperty(key);
        return value != null ? String.valueOf(value) : defaultValue;
    }

    private static final class Key implements IPropertyKey {
        private final String name;

        Key(String name) {
            this.name = name;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Key && ((Key) o).name.equals(name);
        }

        @Override
        public int hashCode() {
            return name.hashCode();
        }

        @Override
        public String toString() {
            return name;
        }
    }
}
