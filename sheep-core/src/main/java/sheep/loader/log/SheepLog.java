package sheep.loader.log;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Thread-safe loader log backed by {@code .sheep/logs/latest.log}. */
public final class SheepLog {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Path logFile;
    private BufferedWriter writer;
    private final boolean echoStderr;
    private final boolean silent;
    private final boolean colorConsole;
    private static final int RECENT_MAX = 500;
    private final Deque<String> recent = new ArrayDeque<String>();
    private final AtomicBoolean closed = new AtomicBoolean(false);

    private SheepLog() {
        this.logFile = null;
        this.echoStderr = false;
        this.silent = true;
        this.colorConsole = false;
    }

    /** No-op log for read-only diagnostics (does not rotate or write game logs). */
    public static SheepLog silent() {
        return new SheepLog();
    }

    public SheepLog(Path logsDir, String runLabel, boolean echoStderr) {
        this.silent = false;
        this.echoStderr = echoStderr;
        this.colorConsole = echoStderr && ("1".equals(System.getenv("SHEEP_LOG_COLOR"))
                || "true".equalsIgnoreCase(System.getenv("SHEEP_LOG_COLOR"))
                || Boolean.parseBoolean(System.getProperty("sheep.log.color", "false")));
        Path file = null;
        try {
            Files.createDirectories(logsDir);
            Path latest = logsDir.resolve("latest.log");
            Path previous = logsDir.resolve("previous.log");
            if (Files.exists(latest)) {
                try {
                    Files.move(latest, previous, StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException ignored) {
                    // A previous run may still hold the file; keep going with append.
                }
            }
            file = latest;
            writer = Files.newBufferedWriter(latest, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            file = null;
            writer = null;
            System.err.println("[sheep] unable to open log file: " + e);
        }
        this.logFile = file;
        write("INFO", "=== Sheep loader run " + (runLabel == null ? "" : runLabel + " ") + "at " + STAMP.format(LocalDateTime.now()) + " ===");
    }

    public Path logFile() {
        return logFile;
    }

    public boolean isDebugEcho() {
        return echoStderr;
    }

    public void info(String message) {
        write("INFO", message);
    }

    public void warn(String message) {
        write("WARN", message);
    }

    public void error(String message) {
        write("ERROR", message);
    }

    public void error(String message, Throwable cause) {
        write("ERROR", message + System.lineSeparator() + stackTrace(cause));
    }

    public void debug(String message) {
        if (echoStderr) {
            write("DEBUG", message);
        }
    }

    private static String stackTrace(Throwable cause) {
        if (cause == null) {
            return "";
        }
        StringWriter sw = new StringWriter();
        cause.printStackTrace(new PrintWriter(sw));
        return sw.toString().trim();
    }

    private synchronized void write(String level, String message) {
        if (silent || closed.get()) {
            return;
        }
        String line = "[" + TIME.format(LocalDateTime.now()) + "] [" + level + "] " + message;
        recent.addLast(line);
        while (recent.size() > RECENT_MAX) {
            recent.removeFirst();
        }
        if (writer != null) {
            try {
                writer.write(line);
                writer.newLine();
                writer.flush();
            } catch (IOException ignored) {
                // Nothing useful can be done if the log disk is unwritable.
            }
        }
        if (echoStderr || writer == null) {
            if (colorConsole) {
                String color = "ERROR".equals(level) ? "\u001B[31m" : ("WARN".equals(level) ? "\u001B[33m" : ("DEBUG".equals(level) ? "\u001B[90m" : "\u001B[0m"));
                System.err.println(color + line + "\u001B[0m");
            } else {
                System.err.println(line);
            }
        }
    }

    /** Last {@code max} log lines in memory (ring buffer, max 500), oldest first. */
    public synchronized List<String> recentLines(int max) {
        int limit = Math.max(0, Math.min(max, recent.size()));
        List<String> all = new ArrayList<String>(recent);
        return new ArrayList<String>(all.subList(all.size() - limit, all.size()));
    }

    public synchronized void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        if (writer != null) {
            try {
                writer.close();
            } catch (IOException ignored) {
            }
        }
    }
}
