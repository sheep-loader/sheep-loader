package sheep.gauntlet;

import sheep.loader.api.LoaderInfo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Locale;
import java.util.Random;

/** Small bounded helpers shared by the gauntlet probes. Never throws for logging/reporting. */
public final class GauntletSupport {
    public static final int LOG_FIELD_LIMIT = 420;
    public static final int REPORT_DETAIL_LIMIT = 4000;
    public static final int STACK_LIMIT = 1600;

    private GauntletSupport() {
    }

    public static boolean isAndroid(LoaderInfo info) {
        if (info == null) {
            return false;
        }
        return startsWithIgnoreCase(info.adapterId(), "aoh3-android")
                || startsWithIgnoreCase(info.gameVersion(), "aoh3-android")
                || "android".equalsIgnoreCase(info.adapterId());
    }

    private static boolean startsWithIgnoreCase(String value, String prefix) {
        return value != null && value.toLowerCase(Locale.ROOT).startsWith(prefix.toLowerCase(Locale.ROOT));
    }

    public static String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        if (value.length() <= max) {
            return value;
        }
        if (max <= 3) {
            return value.substring(0, Math.max(0, max));
        }
        return value.substring(0, max - 3) + "...";
    }

    public static String oneLine(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(Math.min(value.length(), LOG_FIELD_LIMIT + 16));
        for (int i = 0; i < value.length() && sb.length() < LOG_FIELD_LIMIT; i++) {
            char c = value.charAt(i);
            if (c == '\n') {
                sb.append("\\n");
            } else if (c == '\r') {
                sb.append("\\r");
            } else if (c == '\t') {
                sb.append(' ');
            } else if (c < 0x20) {
                sb.append('?');
            } else {
                sb.append(c);
            }
        }
        return truncate(sb.toString(), LOG_FIELD_LIMIT);
    }

    public static String exceptionSummary(Throwable t) {
        if (t == null) {
            return "";
        }
        Throwable root = t;
        int depth = 0;
        while (root.getCause() != null && root.getCause() != root && depth++ < 8) {
            root = root.getCause();
        }
        String message = root.getMessage();
        return root.getClass().getName() + (message == null || message.isEmpty() ? "" : ": " + message)
                + (root == t ? "" : " (root of " + t.getClass().getName() + ")");
    }

    public static String stackSummary(Throwable t) {
        if (t == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(t.getClass().getName());
        if (t.getMessage() != null) {
            sb.append(": ").append(t.getMessage());
        }
        StackTraceElement[] frames = t.getStackTrace();
        int limit = Math.min(frames.length, 10);
        for (int i = 0; i < limit; i++) {
            sb.append(" | ").append(frames[i].toString());
        }
        return truncate(sb.toString(), STACK_LIMIT);
    }

    public static void writeText(Path file, String text) throws IOException {
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        Files.write(file, text.getBytes(StandardCharsets.UTF_8));
    }

    public static void writeBytes(Path file, byte[] bytes) throws IOException {
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        Files.write(file, bytes);
    }

    public static String readText(Path file) throws IOException {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    public static void deleteTree(Path root) {
        if (root == null || !Files.exists(root)) {
            return;
        }
        try {
            Files.walkFileTree(root, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    Files.deleteIfExists(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                    Files.deleteIfExists(dir);
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (Throwable ignored) {
        }
    }

    public static String repeat(char c, int count) {
        int n = Math.max(0, Math.min(count, 4096));
        char[] chars = new char[n];
        java.util.Arrays.fill(chars, c);
        return new String(chars);
    }

    public static String randomText(Random rng, int length) {
        int n = Math.max(0, Math.min(length, 256));
        StringBuilder sb = new StringBuilder(n);
        String alphabet = "abcXYZ0123{}[],:\"'\\ /\u4e2d\u6587_-";
        for (int i = 0; i < n; i++) {
            sb.append(alphabet.charAt(rng.nextInt(alphabet.length())));
        }
        return sb.toString();
    }

    public static String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length() + 16);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }
}
