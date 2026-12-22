package dk.camelot64.kickc.fragment.microop;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.CpuClobber;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * An ordered, immutable sequence of {@link MicroOp}s, optionally enriched with
 * aggregate cost metadata ({@code bytes}, {@code cycles}, {@code clobber}).
 *
 * <p>This is the unified carrier for both:
 * <ul>
 *   <li>The codegen-input sequence handed to {@code CpuTarget.lowerAll(MicroOps)}
 *       (no cost required — cost accessors will throw).</li>
 *   <li>The micro-op payload of a {@code FragmentEdge}, where cost <em>is</em>
 *       required so the A* solver can rank edges (use {@link #of(Cpu65xx, MicroOp...)}
 *       or {@link #builder(Cpu65xx)} to compute cost from each op's
 *       {@link MicroOp#info(Cpu65xx)}).</li>
 * </ul>
 *
 * <p>Bindings (e.g., {@code "m1"}, {@code "z1"}) are embedded directly inside
 * each {@link Addr} instance, so the sequence is self-contained.
 *
 * <p>See [FRAG-MICROOP-SELECTOR].
 */
public final class MicroOps {

    private final List<MicroOp> ops;
    private final Cpu65xx cpu;
    private final boolean hasCost;
    private final int bytes;
    private final double cycles;
    private final CpuClobber clobber;

    /** Target used to resolve native and expanded instruction effects for an edge. */
    public Cpu65xx cpu() { return cpu; }

    private MicroOps(List<MicroOp> ops, Cpu65xx cpu, boolean hasCost, int bytes, double cycles, CpuClobber clobber) {
        this.ops = Collections.unmodifiableList(new ArrayList<>(ops));
        this.cpu = cpu;
        this.hasCost = hasCost;
        this.bytes = bytes;
        this.cycles = cycles;
        this.clobber = clobber;
    }

    // -------------------------------------------------------------------------
    // Accessors
    // -------------------------------------------------------------------------

    /** Return an immutable view of the micro-ops in emission order. */
    public List<MicroOp> getOps() {
        return ops;
    }

    public boolean isEmpty() {
        return ops.isEmpty();
    }

    /** {@code true} if this {@code MicroOps} carries aggregate cost metadata. */
    public boolean hasCost() {
        return hasCost;
    }

    /** Total byte size of the sequence. @throws IllegalStateException if {@link #hasCost()} is false. */
    public int bytes() {
        requireCost();
        return bytes;
    }

    /** Total cycle count of the sequence. @throws IllegalStateException if {@link #hasCost()} is false. */
    public double cycles() {
        requireCost();
        return cycles;
    }

    /** Combined register-clobber mask of the sequence. @throws IllegalStateException if {@link #hasCost()} is false. */
    public CpuClobber clobber() {
        requireCost();
        return clobber;
    }

    private void requireCost() {
        if (!hasCost) {
            throw new IllegalStateException(
                    "MicroOps has no cost metadata — construct via of(Cpu65xx,...), builder(Cpu65xx), or concat(...)");
        }
    }

    @Override
    public String toString() {
        return ops.toString();
    }

    // -------------------------------------------------------------------------
    // Factories — cost-less (codegen-input sequences)
    // -------------------------------------------------------------------------

    /** Convenience factory for a single-op sequence (no cost metadata). */
    public static MicroOps of(MicroOp op) {
        return new MicroOps(List.of(op), null, false, 0, 0.0, CpuClobber.CLOBBER_NONE);
    }

    /** Builder producing a cost-less {@link MicroOps}. */
    public static Builder builder() {
        return new Builder(null);
    }

    // -------------------------------------------------------------------------
    // Factories — cost-resolving (FragmentEdge payloads)
    // -------------------------------------------------------------------------

    /**
     * Build a {@link MicroOps} aggregating each op's {@link MicroOp#info(Cpu65xx)}.
     *
     * @throws IllegalArgumentException if any op cannot be emitted on this CPU
     */
    public static MicroOps of(Cpu65xx cpu, MicroOp... ops) {
        Builder b = new Builder(cpu);
        for (MicroOp op : ops) b.add(op);
        return b.build();
    }

    /** Resolve legality and aggregate costs in one pass. Unsupported candidates return null. */
    public static MicroOps tryOf(Cpu65xx cpu, MicroOp... ops) {
        Builder b = new Builder(java.util.Objects.requireNonNull(cpu));
        for (MicroOp op : ops) if (!b.tryAdd(op)) return null;
        return b.build();
    }

    /** Builder that aggregates cost from each op's {@link MicroOp#info(Cpu65xx)}. */
    public static Builder builder(Cpu65xx cpu) {
        return new Builder(cpu);
    }

    /**
     * Concatenate several cost-bearing {@link MicroOps} into a single cost-bearing
     * {@link MicroOps}. Costs are summed from the inputs (no per-op CPU lookup needed),
     * so this is the safe way to flatten a solver path of edge payloads.
     *
     * @throws IllegalArgumentException if any input lacks cost metadata
     *         (i.e. {@code hasCost() == false}).
     */
    public static MicroOps concat(Iterable<MicroOps> parts) {
        List<MicroOp> all = new ArrayList<>();
        int totalBytes = 0;
        double totalCycles = 0.0;
        CpuClobber totalClobber = CpuClobber.CLOBBER_NONE;
        Cpu65xx target = null;
        for (MicroOps part : parts) {
            if (target == null) target = part.cpu;
            else if (part.cpu != null && target != part.cpu)
                throw new IllegalArgumentException("Cannot combine instructions for different CPUs");
            if (!part.hasCost()) {
                throw new IllegalArgumentException(
                        "MicroOps.concat requires all inputs to carry cost metadata");
            }
            all.addAll(part.ops);
            totalBytes  += part.bytes;
            totalCycles += part.cycles;
            totalClobber = new CpuClobber(totalClobber, part.clobber);
        }
        return new MicroOps(all, target, true, totalBytes, totalCycles, totalClobber);
    }

    // -------------------------------------------------------------------------
    // Builder
    // -------------------------------------------------------------------------

    public static final class Builder {

        private final Cpu65xx cpu; // null → cost-less mode
        private final List<MicroOp> ops = new ArrayList<>();
        private int bytes;
        private double cycles;
        private CpuClobber clobber = CpuClobber.CLOBBER_NONE;
        private double optionalStart;
        private Double fallThroughRate;

        private Builder(Cpu65xx cpu) {
            this.cpu = cpu;
        }

        /** Append one micro-op. */
        public Builder add(MicroOp op) {
            if (!tryAdd(op))
                throw new IllegalArgumentException("Unsupported micro-op on " + cpu.getName() + ": " + op);
            return this;
        }

        /** Append only if this CPU can emit the operation. Rejection leaves the builder unchanged. */
        public boolean tryAdd(MicroOp op) {
            if (cpu != null) {
                MicroOp.OpcodeInfo info = op.info(cpu);
                if (info == null) return false;
                bytes += info.bytes();
                cycles += info.cycles();
                if (op instanceof MicroOp.Branch branch) {
                    fallThroughRate = branch.fallThroughRate();
                    optionalStart = cycles;
                } else if (fallThroughRate != null) {
                    // Price only a complete, straight-line conditional update. Bytes
                    // and register effects still include every instruction. The CPU
                    // tables assume 50% taken and ignore unknown page placement.
                    if (op instanceof MicroOp.Label join && join.name().equals("!:")) {
                        double taken = 1 - fallThroughRate;
                        cycles += taken - 0.5 - taken * (cycles - optionalStart);
                        fallThroughRate = null;
                    } else if (!(op instanceof MicroOp.Load || op instanceof MicroOp.Store
                            || op instanceof MicroOp.Adc || op instanceof MicroOp.Sbc
                            || op instanceof MicroOp.Inc || op instanceof MicroOp.Dec
                            || op instanceof MicroOp.IncReg || op instanceof MicroOp.DecReg)) {
                        fallThroughRate = null;
                    }
                }
                clobber = new CpuClobber(clobber, info.clobber());
            }
            ops.add(op);
            return true;
        }

        /** Append all micro-ops from an iterable. */
        public Builder addAll(Iterable<? extends MicroOp> more) {
            for (MicroOp op : more) add(op);
            return this;
        }

        /** Append all micro-ops from another sequence (its cost, if any, is ignored — recomputed/aggregated by this builder). */
        public Builder addAll(MicroOps other) {
            return addAll(other.ops);
        }

        public MicroOps build() {
            return new MicroOps(ops, cpu, cpu != null, bytes, cycles, clobber);
        }
    }
}



