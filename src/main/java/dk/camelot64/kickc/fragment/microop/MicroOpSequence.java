package dk.camelot64.kickc.fragment.microop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * An ordered, immutable sequence of {@link MicroOp}s produced by the fragment generator.
 * <p>
 * This is the unit passed to {@link CpuTarget#lowerAll(MicroOpSequence)} for code generation.
 * Bindings (e.g., {@code "m1"}, {@code "z1"}) are embedded directly inside each
 * {@link Addr} instance, so the sequence is self-contained.
 * <p>
 * See [FRAG-MICROOP-SELECTOR].
 */
public final class MicroOpSequence {

    private final List<MicroOp> ops;

    private MicroOpSequence(List<MicroOp> ops) {
        this.ops = Collections.unmodifiableList(new ArrayList<>(ops));
    }

    /** Return an immutable view of the micro-ops in emission order. */
    public List<MicroOp> getOps() {
        return ops;
    }

    public boolean isEmpty() {
        return ops.isEmpty();
    }

    @Override
    public String toString() {
        return ops.toString();
    }

    // -------------------------------------------------------------------------
    // Builder
    // -------------------------------------------------------------------------

    public static Builder builder() {
        return new Builder();
    }

    /** Convenience factory for a single-op sequence. */
    public static MicroOpSequence of(MicroOp op) {
        return builder().add(op).build();
    }

    public static final class Builder {

        private final List<MicroOp> ops = new ArrayList<>();

        /** Append one micro-op. */
        public Builder add(MicroOp op) {
            ops.add(op);
            return this;
        }

        /** Append all micro-ops from an iterable. */
        public Builder addAll(Iterable<? extends MicroOp> more) {
            for (MicroOp op : more) {
                ops.add(op);
            }
            return this;
        }

        /** Append all micro-ops from another sequence. */
        public Builder addAll(MicroOpSequence seq) {
            ops.addAll(seq.ops);
            return this;
        }

        public MicroOpSequence build() {
            return new MicroOpSequence(ops);
        }
    }
}

