package sheep.api.event;

/** Fired on the main thread after each rendered frame. */
public final class FrameEvent {
    private final long frame;

    public FrameEvent(long frame) {
        this.frame = frame;
    }

    public long frame() {
        return frame;
    }
}
