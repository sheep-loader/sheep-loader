package sheep.loader.api;

/** Logger provided to loader-facing mod entrypoints. Messages are written to the loader log. */
public interface SheepLogger {
    void info(String message);

    void warn(String message);

    void error(String message);

    void error(String message, Throwable cause);
}
