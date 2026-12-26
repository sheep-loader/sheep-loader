package sheep.api.core;

import sheep.api.SheepApi;
import sheep.api.event.Subscription;
import sheep.api.script.ScriptRuntime;
import sheep.loader.api.ModInfo;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Built-in in-game self test; writes sheep-mod/.sheep/reports/selftest-report.json. */
public final class SelfTest {
    private SelfTest() {
    }

    public static final class Check {
        public final String name;
        public final boolean ok;
        public final String detail;

        Check(String name, boolean ok, String detail) {
            this.name = name;
            this.ok = ok;
            this.detail = detail == null ? "" : detail;
        }
    }

    public static final class Result {
        public final List<Check> checks;
        public final Path reportPath;

        Result(List<Check> checks, Path reportPath) {
            this.checks = checks;
            this.reportPath = reportPath;
        }

        public int passed() {
            int n = 0;
            for (Check c : checks) if (c.ok) n++;
            return n;
        }

        public int failed() {
            return checks.size() - passed();
        }

        public boolean ok() {
            return failed() == 0;
        }

        public String summary() {
            StringBuilder sb = new StringBuilder();
            sb.append("Sheep self-test: ").append(ok() ? "OK" : "FAILED")
                    .append(" (").append(passed()).append("/").append(checks.size()).append(" passed)");
            if (reportPath != null) sb.append("\nReport: ").append(reportPath);
            for (Check c : checks) {
                if (!c.ok) sb.append("\n  [FAIL] ").append(c.name).append(": ").append(c.detail);
            }
            return sb.toString();
        }
    }

    public static Result run() {
        List<Check> checks = new ArrayList<Check>();
        SheepApiRuntime rt = SheepApiRuntime.get();
        check(checks, "runtime", rt != null, rt == null ? "SheepApiRuntime not initialized" : "initialized");
        check(checks, "loader", SheepApi.loaderVersion() != null && SheepApi.adapterId() != null,
                "loader=" + SheepApi.loaderVersion() + " api=" + SheepApi.API_VERSION + " adapter=" + SheepApi.adapterId());
        List<ModInfo> mods = SheepApi.mods();
        boolean hasApi = false;
        for (ModInfo m : mods) if ("sheep.api".equals(m.id())) hasApi = true;
        check(checks, "mods", hasApi, mods.size() + " loaded mod(s)");
        try {
            Path cfgDir = SheepApi.configDir("sheep.selftest");
            Files.createDirectories(cfgDir);
            Path file = cfgDir.resolve("probe.tmp");
            Files.write(file, "ok".getBytes(StandardCharsets.UTF_8));
            boolean ok = "ok".equals(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
            Files.deleteIfExists(file);
            check(checks, "config", ok, cfgDir.toString());
        } catch (Throwable t) {
            check(checks, "config", false, String.valueOf(t));
        }
        try {
            final AtomicBoolean got = new AtomicBoolean();
            Subscription sub = SheepApi.events().on(String.class, new java.util.function.Consumer<String>() {
                @Override public void accept(String s) { got.set("sheep-selftest".equals(s)); }
            });
            SheepApi.events().post("sheep-selftest");
            sub.close();
            check(checks, "events", got.get(), "EventBus post/receive");
        } catch (Throwable t) {
            check(checks, "events", false, String.valueOf(t));
        }
        try {
            check(checks, "scheduler", SheepApi.scheduler() != null, "Scheduler available");
            check(checks, "content", SheepApi.content() != null, "ContentLookup available");
            check(checks, "world", SheepApi.civilizations() != null && SheepApi.provinces() != null,
                    "civilizations=" + SheepApi.civilizations().size() + " provinces=" + SheepApi.provinces().size());
            check(checks, "calendar", SheepApi.calendar() != null, SheepApi.calendar().toString());
            check(checks, "ui", SheepApi.ui() != null, "UI available");
            check(checks, "scripts", true, ScriptRuntime.loadedScripts().size() + " script(s) loaded");
        } catch (Throwable t) {
            check(checks, "runtime-checks", false, String.valueOf(t));
        }
        Path report = null;
        try {
            Path dir = SheepApi.sheepHome().resolve(".sheep").resolve("reports");
            Files.createDirectories(dir);
            report = dir.resolve("selftest-report.json");
            Files.write(report, toJson(checks).getBytes(StandardCharsets.UTF_8));
            check(checks, "report", Files.isRegularFile(report), report.toString());
        } catch (Throwable t) {
            check(checks, "report", false, String.valueOf(t));
        }
        Result result = new Result(checks, report);
        try {
            SheepApi.log().info(result.summary().replace('\n', ' '));
        } catch (Throwable ignored) {
        }
        return result;
    }

    private static void check(List<Check> checks, String name, boolean ok, String detail) {
        checks.add(new Check(name, ok, detail));
    }

    private static String toJson(List<Check> checks) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n  \"tool\": \"sheep-selftest\",\n");
        sb.append("  \"generatedAt\": \"").append(Instant.now()).append("\",\n");
        Result r = new Result(checks, null);
        sb.append("  \"ok\": ").append(r.ok()).append(",\n");
        sb.append("  \"passed\": ").append(r.passed()).append(",\n");
        sb.append("  \"failed\": ").append(r.failed()).append(",\n");
        sb.append("  \"checks\": [\n");
        for (int i = 0; i < checks.size(); i++) {
            Check c = checks.get(i);
            sb.append("    {\"name\": \"").append(esc(c.name)).append("\", \"ok\": ").append(c.ok)
                    .append(", \"detail\": \"").append(esc(c.detail)).append("\"}");
            if (i + 1 < checks.size()) sb.append(',');
            sb.append("\n");
        }
        sb.append("  ]\n}\n");
        return sb.toString();
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }
}
