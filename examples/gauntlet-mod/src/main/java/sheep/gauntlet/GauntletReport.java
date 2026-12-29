package sheep.gauntlet;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Writes the gauntlet's machine-readable report without any external dependency. */
public final class GauntletReport {
    private GauntletReport() {
    }

    public static boolean write(Path file, GauntletRunner runner) {
        if (file == null || runner == null) {
            return false;
        }
        try {
            String json = toJson(runner);
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            Path tmp = file.resolveSibling(file.getFileName().toString() + ".tmp-" + System.nanoTime());
            Files.write(tmp, json.getBytes(StandardCharsets.UTF_8));
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static String toJson(GauntletRunner runner) {
        List<GauntletCase> cases = runner.cases();
        int pass = 0;
        int warn = 0;
        int fail = 0;
        int na = 0;
        for (GauntletCase c : cases) {
            if (c.isPass()) {
                pass++;
            } else if (c.isWarn()) {
                warn++;
            } else if (c.isFail()) {
                fail++;
            }
            if ("na".equalsIgnoreCase(c.supported) || "no".equalsIgnoreCase(c.supported)) {
                na++;
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"tool\": \"sheep-gauntlet\",\n");
        sb.append("  \"mod\": \"").append(GauntletSupport.escapeJson(runner.modId())).append("\",\n");
        sb.append("  \"version\": \"").append(GauntletSupport.escapeJson(runner.modVersion())).append("\",\n");
        sb.append("  \"generatedAt\": \"").append(GauntletSupport.escapeJson(runner.generatedAt())).append("\",\n");
        sb.append("  \"stress\": ").append(runner.settings().stress).append(",\n");
        sb.append("  \"seed\": ").append(runner.settings().seed).append(",\n");
        sb.append("  \"settings\": {");
        appendJsonMapInline(sb, runner.contextInfo());
        sb.append("},\n");
        sb.append("  \"summary\": {\"pass\": ").append(pass)
                .append(", \"warn\": ").append(warn)
                .append(", \"fail\": ").append(fail)
                .append(", \"total\": ").append(cases.size())
                .append(", \"supportedNa\": ").append(na)
                .append(", \"disabled\": ").append(runner.disabledCount())
                .append(", \"skippedStress\": ").append(runner.skippedStress().size())
                .append(", \"filtered\": ").append(runner.filteredCount())
                .append("},\n");
        sb.append("  \"skippedStress\": [");
        List<String> skipped = runner.skippedStress();
        for (int i = 0; i < skipped.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append('"').append(GauntletSupport.escapeJson(skipped.get(i))).append('"');
        }
        sb.append("],\n");
        sb.append("  \"cases\": [\n");
        for (int i = 0; i < cases.size(); i++) {
            GauntletCase c = cases.get(i);
            sb.append("    {");
            appendField(sb, "id", c.id, true, true);
            appendField(sb, "area", c.area, true, false);
            appendField(sb, "name", c.name, true, false);
            appendField(sb, "status", c.status, true, false);
            appendField(sb, "supported", c.supported, true, false);
            appendField(sb, "expected", c.expected, true, false);
            appendField(sb, "actual", c.actual, true, false);
            appendField(sb, "detail", GauntletSupport.truncate(c.detail, GauntletSupport.REPORT_DETAIL_LIMIT), true, false);
            appendField(sb, "exception", GauntletSupport.truncate(c.exception, GauntletSupport.REPORT_DETAIL_LIMIT), true, false);
            appendField(sb, "stack", GauntletSupport.truncate(c.stack, GauntletSupport.REPORT_DETAIL_LIMIT), true, false);
            appendField(sb, "stressOnly", String.valueOf(c.stressOnly), false, false);
            appendField(sb, "durationMs", String.valueOf(c.durationMs), false, false);
            sb.append('}');
            if (i + 1 < cases.size()) {
                sb.append(',');
            }
            sb.append('\n');
        }
        sb.append("  ]\n");
        sb.append("}\n");
        return sb.toString();
    }

    private static void appendField(StringBuilder sb, String key, String value, boolean quoted, boolean first) {
        if (!first) {
            sb.append(", ");
        }
        if (quoted) {
            sb.append('"').append(key).append("\": \"").append(GauntletSupport.escapeJson(value == null ? "" : value)).append('"');
        } else {
            sb.append('"').append(key).append("\": ").append(value == null ? "null" : value);
        }
    }

    private static void appendJsonMapInline(StringBuilder sb, Map<String, String> map) {
        int i = 0;
        for (Map.Entry<String, String> e : map.entrySet()) {
            if (i++ > 0) {
                sb.append(", ");
            }
            sb.append('"').append(GauntletSupport.escapeJson(e.getKey())).append("\": \"")
                    .append(GauntletSupport.escapeJson(e.getValue())).append('"');
        }
    }

    /** Tiny category map helper for callers. */
    public static Map<String, String> info(String... kv) {
        Map<String, String> map = new LinkedHashMap<String, String>();
        if (kv != null) {
            for (int i = 0; i + 1 < kv.length; i += 2) {
                map.put(kv[i], kv[i + 1] == null ? "" : kv[i + 1]);
            }
        }
        return map;
    }
}
