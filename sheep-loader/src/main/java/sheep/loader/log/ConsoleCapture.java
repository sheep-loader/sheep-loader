package sheep.loader.log;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.io.UnsupportedEncodingException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Mirrors game/loader stdout and stderr into {@code .sheep/logs/game-output.log}
 * while keeping the original console streams intact. Installed once by the agent.
 */
public final class ConsoleCapture {
    private static boolean installed;
    private static PrintStream fileStream;

    private ConsoleCapture() {
    }

    public static synchronized void install(Path logsDir) {
        if (installed) {
            return;
        }
        try {
            Files.createDirectories(logsDir);
            File file = logsDir.resolve("game-output.log").toFile();
            fileStream = new PrintStream(new BufferedOutputStream(new FileOutputStream(file, false)), true, "UTF-8");
            PrintStream originalOut = System.out;
            PrintStream originalErr = System.err;
            System.setOut(new PrintStream(new TeeOutputStream(originalOut, fileStream), true, "UTF-8"));
            System.setErr(new PrintStream(new TeeOutputStream(originalErr, fileStream), true, "UTF-8"));
            installed = true;
            Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
                @Override
                public void run() {
                    close();
                }
            }, "sheep-console-capture-close"));
        } catch (Exception e) {
            try {
                Files.createDirectories(logsDir);
                Files.write(logsDir.resolve("console-capture-error.txt"),
                        String.valueOf(e).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            } catch (IOException ignored) {
            }
        }
    }

    public static synchronized void close() {
        if (fileStream != null) {
            fileStream.flush();
            fileStream.close();
            fileStream = null;
        }
    }

    private static final class TeeOutputStream extends OutputStream {
        private final OutputStream original;
        private final OutputStream mirror;

        TeeOutputStream(OutputStream original, OutputStream mirror) {
            this.original = original;
            this.mirror = mirror;
        }

        @Override
        public void write(int b) throws IOException {
            original.write(b);
            synchronized (mirror) {
                mirror.write(b);
            }
        }

        @Override
        public void write(byte[] b, int off, int len) throws IOException {
            original.write(b, off, len);
            synchronized (mirror) {
                mirror.write(b, off, len);
            }
        }

        @Override
        public void flush() throws IOException {
            original.flush();
            synchronized (mirror) {
                mirror.flush();
            }
        }
    }
}
