package sheep.loader.mixin;

public final class MixinApplyException extends RuntimeException {
    public MixinApplyException(String message, Throwable cause) {
        super(message, cause);
    }
}
