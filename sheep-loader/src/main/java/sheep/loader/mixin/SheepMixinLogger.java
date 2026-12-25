package sheep.loader.mixin;

import org.spongepowered.asm.logging.Level;
import org.spongepowered.asm.logging.LoggerAdapterAbstract;

/**
 * Mixin logger: suppresses verbose DEBUG/TRACE output, forwards warnings and
 * errors to the loader log, and only prints info when loader debug is enabled.
 */
final class SheepMixinLogger extends LoggerAdapterAbstract {
    SheepMixinLogger(String name) {
        super(name);
    }

    @Override
    public String getType() {
        return "SheepMixin";
    }

    @Override
    public void log(Level level, String message, Object... params) {
        emit(level, format(message, params), null);
    }

    @Override
    public void log(Level level, String message, Throwable t) {
        emit(level, message, t);
    }

    @Override
    public <T extends Throwable> T throwing(T t) {
        emit(Level.ERROR, "Mixin threw an exception", t);
        return t;
    }

    @Override
    public void catching(Level level, Throwable t) {
        emit(level, "Mixin caught an exception", t);
    }

    private static String format(String message, Object[] params) {
        if (message == null || params == null || params.length == 0) {
            return String.valueOf(message);
        }
        StringBuilder sb = new StringBuilder();
        int param = 0;
        int start = 0;
        while (param < params.length) {
            int idx = message.indexOf("{}", start);
            if (idx < 0) {
                break;
            }
            sb.append(message, start, idx).append(String.valueOf(params[param++]));
            start = idx + 2;
        }
        sb.append(message.substring(Math.min(start, message.length())));
        while (param < params.length) {
            sb.append(' ').append(String.valueOf(params[param++]));
        }
        return sb.toString();
    }

    private static void emit(Level level, String message, Throwable t) {
        if (level == Level.DEBUG || level == Level.TRACE) {
            return;
        }
        String text = "[mixin] " + message;
        try {
            sheep.loader.SheepRuntime rt = sheep.loader.SheepRuntime.get();
            if (rt != null) {
                if (level == Level.WARN) {
                    if (t != null) {
                        rt.log().warn(text + ": " + t);
                    } else {
                        rt.log().warn(text);
                    }
                } else if (level == Level.ERROR || level == Level.FATAL) {
                    if (t != null) {
                        rt.log().error(text, t);
                    } else {
                        rt.log().error(text);
                    }
                } else if (level == Level.INFO && rt.isDebug()) {
                    rt.log().debug(text);
                }
                return;
            }
        } catch (Throwable ignored) {
        }
        if (level == Level.WARN || level == Level.ERROR || level == Level.FATAL) {
            System.err.println(text);
            if (t != null) {
                t.printStackTrace(System.err);
            }
        }
    }
}
