package sheep.loader.json;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** One parsed patch file contributed by a mod. */
public final class PatchRule {
    public final String modId;
    public final String target;
    public final List<Op> ops;
    public final String source;

    public PatchRule(String modId, String target, List<Op> ops, String source) {
        this.modId = modId;
        this.target = target;
        this.ops = Collections.unmodifiableList(new ArrayList<Op>(ops));
        this.source = source;
    }

    public static final class Op {
        public final String op;
        public final String path;
        public final Object value;

        public Op(String op, String path, Object value) {
            this.op = op;
            this.path = path;
            this.value = value;
        }

        @Override
        public String toString() {
            return op + " " + path;
        }
    }
}
