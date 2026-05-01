package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.kickc.fragment.microop.MicroOp;

import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * One directed edge in the unified fragment graph — represents a single CPU instruction
 * (or a fixed two-instruction pair such as the scratch {@code stx $ff / ldy $ff} idiom).
 *
 * <p>An edge consists of:
 * <ul>
 *   <li>A {@code precondition}: a {@link MachineState} predicate that must hold before the edge
 *       can be taken (e.g. carry must be clear before {@code ADC}).</li>
 *   <li>A {@code transition}: the state-transformation function applied when the edge is taken.</li>
 *   <li>The emitted {@link MicroOp micro-ops} (used to build the assembly output).</li>
 *   <li>Cost metrics: {@code bytes} (primary ordering) and {@code cycles} (secondary ordering).</li>
 *   <li>A {@link CpuClobber} bitmask used by the {@link FragmentGraphPolicy} to enforce
 *       register-protection constraints.</li>
 * </ul>
 */
public final class FragmentEdge {

    private final Predicate<MachineState> precondition;
    private final Function<MachineState, MachineState> transition;
    private final List<MicroOp> ops;
    private final int bytes;
    private final double cycles;
    private final CpuClobber clobber;

    public FragmentEdge(
            Predicate<MachineState> precondition,
            Function<MachineState, MachineState> transition,
            List<MicroOp> ops,
            int bytes,
            double cycles,
            CpuClobber clobber) {
        this.precondition = precondition;
        this.transition   = transition;
        this.ops          = List.copyOf(ops);
        this.bytes        = bytes;
        this.cycles       = cycles;
        this.clobber      = clobber;
    }

    /** Returns {@code true} if this edge may be taken from the given state. */
    public boolean canTake(MachineState state) {
        return precondition.test(state);
    }

    /** Applies the edge transition to produce the successor state. */
    public MachineState apply(MachineState state) {
        return transition.apply(state);
    }

    public List<MicroOp> ops()    { return ops; }
    public int bytes()            { return bytes; }
    public double cycles()        { return cycles; }
    public CpuClobber clobber()   { return clobber; }

    /** Compact human-readable description of the emitted micro-ops (used in verbose tracing). */
    public String opsToString() {
        StringBuilder sb = new StringBuilder();
        for (MicroOp op : ops) {
            if (sb.length() > 0) sb.append("; ");
            sb.append(op);
        }
        return sb.toString();
    }
}
