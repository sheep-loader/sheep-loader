package sheep.api.ui;

/** Typed wrapper for native slider elements. */
public final class NativeSlider extends NativeElement {
    NativeSlider(Object raw) {
        super(raw);
    }

    public int value1() {
        return intPublic("getValue1", 0);
    }

    public int value2() {
        return intPublic("getValue2", 0);
    }

    public NativeSlider setMin(int min) {
        invokePublic("setMin", new Class<?>[]{int.class}, min);
        return this;
    }

    public NativeSlider setMax(int max) {
        invokePublic("setMax", new Class<?>[]{int.class}, max);
        return this;
    }

    public NativeSlider updateSlider(int value) {
        invokePublic("updateSlider", new Class<?>[]{int.class}, value);
        return this;
    }
}
