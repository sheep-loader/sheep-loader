package sheep.loader.util;

import java.util.ArrayList;
import java.util.List;

/**
 * Small semantic-version helper for loader API and mod dependency checks.
 * Supported requirements: {@code *}, {@code 1.2.3}, {@code >=1.0.0},
 * {@code >1.0}, {@code <=2.0.0}, {@code <2.0.0}, {@code =1.2.3},
 * {@code ^1.2.3}, {@code ~1.2.3}, and comma-separated AND comparisons.
 */
public final class SemVer {
    private SemVer() {
    }

    public static final class Version implements Comparable<Version> {
        final int[] parts;
        final String preRelease;

        private Version(int[] parts, String preRelease) {
            this.parts = parts;
            this.preRelease = preRelease;
        }

        public static Version parse(String raw) {
            if (raw == null) {
                throw new IllegalArgumentException("empty version");
            }
            String s = raw.trim();
            if (s.startsWith("v") || s.startsWith("V")) {
                s = s.substring(1);
            }
            if (s.isEmpty()) {
                throw new IllegalArgumentException("empty version");
            }
            String pre = "";
            int plus = s.indexOf('+');
            if (plus >= 0) {
                s = s.substring(0, plus);
            }
            int dash = s.indexOf('-');
            if (dash >= 0) {
                pre = s.substring(dash + 1);
                s = s.substring(0, dash);
            }
            String[] rawParts = s.split("\\.");
            int[] numbers = new int[Math.max(3, rawParts.length)];
            for (int i = 0; i < rawParts.length; i++) {
                numbers[i] = parseNumber(rawParts[i], raw);
            }
            return new Version(numbers, pre);
        }

        private static int parseNumber(String part, String raw) {
            if (part.isEmpty()) {
                throw new IllegalArgumentException("invalid version: " + raw);
            }
            for (int i = 0; i < part.length(); i++) {
                if (!Character.isDigit(part.charAt(i))) {
                    throw new IllegalArgumentException("invalid version: " + raw);
                }
            }
            try {
                return Integer.parseInt(part);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("invalid version: " + raw);
            }
        }

        public int major() {
            return parts[0];
        }

        public int minor() {
            return parts[1];
        }

        public int patch() {
            return parts[2];
        }

        @Override
        public int compareTo(Version other) {
            int n = Math.max(parts.length, other.parts.length);
            for (int i = 0; i < n; i++) {
                int a = i < parts.length ? parts[i] : 0;
                int b = i < other.parts.length ? other.parts[i] : 0;
                if (a != b) {
                    return Integer.compare(a, b);
                }
            }
            boolean aPre = preRelease != null && !preRelease.isEmpty();
            boolean bPre = other.preRelease != null && !other.preRelease.isEmpty();
            if (aPre && !bPre) {
                return -1;
            }
            if (!aPre && bPre) {
                return 1;
            }
            if (aPre) {
                return preRelease.compareTo(other.preRelease);
            }
            return 0;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Version && compareTo((Version) o) == 0;
        }

        @Override
        public int hashCode() {
            int h = 1;
            for (int p : parts) {
                h = 31 * h + p;
            }
            return h;
        }

        @Override
        public String toString() {
            return major() + "." + minor() + "." + patch() + (preRelease == null || preRelease.isEmpty() ? "" : "-" + preRelease);
        }
    }

    public static boolean satisfies(String version, String requirement) {
        Version v;
        try {
            v = Version.parse(version);
        } catch (IllegalArgumentException e) {
            return false;
        }
        return satisfies(v, requirement);
    }

    public static boolean satisfies(Version v, String requirement) {
        if (requirement == null || requirement.trim().isEmpty() || "*".equals(requirement.trim())) {
            return true;
        }
        String[] clauses = requirement.split(",");
        for (String clause : clauses) {
            if (!satisfiesOne(v, clause.trim())) {
                return false;
            }
        }
        return true;
    }

    private static boolean satisfiesOne(Version v, String clause) {
        if (clause.isEmpty() || "*".equals(clause)) {
            return true;
        }
        if (clause.startsWith("^")) {
            Version base = Version.parse(clause.substring(1));
            if (v.compareTo(base) < 0) {
                return false;
            }
            Version upper;
            if (base.major() > 0) {
                upper = Version.parse((base.major() + 1) + ".0.0");
            } else if (base.minor() > 0) {
                upper = Version.parse("0." + (base.minor() + 1) + ".0");
            } else {
                upper = Version.parse("0.0." + (base.patch() + 1));
            }
            return v.compareTo(upper) < 0;
        }
        if (clause.startsWith("~")) {
            Version base = Version.parse(clause.substring(1));
            Version upper = Version.parse(base.major() + "." + (base.minor() + 1) + ".0");
            return v.compareTo(base) >= 0 && v.compareTo(upper) < 0;
        }
        String[] operators = {">=", "<=", ">", "<", "="};
        for (String op : operators) {
            if (clause.startsWith(op)) {
                Version base = Version.parse(clause.substring(op.length()));
                int cmp = v.compareTo(base);
                switch (op) {
                    case ">=":
                        return cmp >= 0;
                    case "<=":
                        return cmp <= 0;
                    case ">":
                        return cmp > 0;
                    case "<":
                        return cmp < 0;
                    default:
                        return cmp == 0;
                }
            }
        }
        return v.compareTo(Version.parse(clause)) == 0;
    }

    /** Utility for installer/doctor messages. */
    public static List<String> normalizeRequirement(String requirement) {
        List<String> out = new ArrayList<String>();
        if (requirement != null) {
            for (String s : requirement.split(",")) {
                if (!s.trim().isEmpty()) {
                    out.add(s.trim());
                }
            }
        }
        return out;
    }
}
