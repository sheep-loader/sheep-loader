package sheep.api.ui;

/** Stable logical identifier for a native or custom UI screen. */
public final class ScreenId {
    private final String id;
    private final String menuManagerField;

    ScreenId(String id, String menuManagerField) {
        this.id = id;
        this.menuManagerField = menuManagerField;
    }

    /** Creates a custom screen id (not mapped to a native view). */
    public static ScreenId of(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("screen id must not be empty");
        }
        return new ScreenId(id, null);
    }

    public String id() {
        return id;
    }

    /** Name of the public int field on MenuManager for native screens, or null for custom screens. */
    public String nativeField() {
        return menuManagerField;
    }

    public boolean isNative() {
        return menuManagerField != null;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ScreenId && ((ScreenId) o).id.equals(id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return id;
    }
}
