package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;

import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * One directed edge in the unified fragment graph — represents a single CPU instruction
 * (or a fixed multi-instruction macro such as the scratch {@code stx zps / ldy zps} idiom).
 *
 * <p>An edge consists of:
 * <ul>
 *   <li>A {@code precondition}: a {@link MachineState} predicate that must hold before the edge
 *       can be taken (e.g. carry must be clear before {@code ADC}).</li>
 *   <li>A {@code transition}: the state-transformation function applied when the edge is taken.</li>
 *   <li>The emitted {@link MicroOps} — the ordered typed micro-op payload <em>and</em> its aggregate
 *       cost metadata ({@code bytes}, {@code cycles}, {@code clobber}) used by the solver
 *       to rank edges and by {@link FragmentGraphPolicy} to enforce register-protection
 *       constraints.</li>
 * </ul>
 *
 * <p>The {@link MicroOps} payload <em>must</em> carry cost metadata
 * ({@link MicroOps#hasCost()} {@code == true}); otherwise edge ranking is undefined.
 *
 * <p>Use typed micro-ops and the {@link MicroOps#builder(Cpu65xx)} or
 * {@link MicroOps#of(Cpu65xx, MicroOp...)} factories so cost is derived from each op's
 * {@link MicroOp#info(Cpu65xx)}.
 */
public final class FragmentEdge {

    private final Predicate<MachineState> precondition;
    private final Function<MachineState, MachineState> transition;
    private final MicroOps ops;
    private final EdgeOrigin origin;
    private final String ruleName;

    private static final StackWalker EDGE_ORIGIN_WALKER = StackWalker.getInstance();
    private static final ThreadLocal<Boolean> CAPTURE_THREAD_ORIGIN = ThreadLocal.withInitial(() -> false);
    private static final EdgeOrigin UNKNOWN_ORIGIN = new EdgeOrigin("unknown", "unknown", "unknown", -1);

    public record EdgeOrigin(String className, String methodName, String fileName, int lineNumber) {
        public String sourceFunction() {
            int lastDot = className.lastIndexOf('.');
            String simpleClass = lastDot >= 0 ? className.substring(lastDot + 1) : className;
            return simpleClass + "." + methodName;
        }

        public String sourceFile() {
            if (lineNumber > 0) return fileName + ":" + lineNumber;
            return fileName;
        }
    }

    public static boolean isThreadCaptureOriginEnabled() {
        return Boolean.TRUE.equals(CAPTURE_THREAD_ORIGIN.get());
    }

    public static void setThreadCaptureOrigin(boolean enabled) {
        CAPTURE_THREAD_ORIGIN.set(enabled);
    }

    public static void clearThreadCaptureOrigin() {
        CAPTURE_THREAD_ORIGIN.remove();
    }

    /**
     * Primary constructor: build an edge from a cost-bearing {@link MicroOps}.
     */
    public FragmentEdge(
            Predicate<MachineState> precondition,
            Function<MachineState, MachineState> transition,
            MicroOps ops) {
        this("unregistered", precondition, transition, ops);
    }

    FragmentEdge(String ruleName, Predicate<MachineState> precondition,
                 Function<MachineState, MachineState> transition, MicroOps ops) {
        if (!ops.hasCost()) {
            throw new IllegalArgumentException("FragmentEdge requires MicroOps with cost metadata");
        }
        this.precondition = precondition;
        this.transition = transition;
        this.ops = ops;
        this.origin = isThreadCaptureOriginEnabled() ? captureOrigin() : UNKNOWN_ORIGIN;
        this.ruleName = ruleName;
    }

    /** Stable registry identifier, available even with source-location tracing disabled. */
    public String ruleName() {
        return ruleName;
    }

    /**
     * Convenience constructor: build a single-op edge with cost resolved from {@code cpu}.
     */
    public FragmentEdge(
            Predicate<MachineState> precondition,
            Function<MachineState, MachineState> transition,
            MicroOp op,
            Cpu65xx cpu) {
        this(precondition, transition, MicroOps.of(cpu, op));
    }

    /** Returns {@code true} if this edge may be taken from the given state. */
    public boolean canTake(MachineState state) {
        return precondition.test(state);
    }

    /** Applies the edge transition to produce the successor state. */
    public MachineState apply(MachineState state) {
        return FlagEffects.apply(state, transition.apply(state), ops);
    }

    /** The cost-bearing {@link MicroOps} payload of this edge. */
    public MicroOps microOps()    { return ops; }
    public List<MicroOp> ops()    { return ops.getOps(); }
    public int bytes()            { return ops.bytes(); }
    public double cycles()        { return ops.cycles(); }
    public CpuClobber clobber()   { return ops.clobber(); }
    public EdgeOrigin origin()    { return origin; }

    public String identityKey() {
        return ruleName + "\u001f" + opsToString()
                + "\u001f" + origin.sourceFunction()
                + "\u001f" + origin.sourceFile();
    }

    public String debugSummary() {
        return "rule=" + ruleName + " | edgeOps=[" + opsToString() + "]"
                + " | sourceFunction=" + origin.sourceFunction()
                + " | sourceFile=" + origin.sourceFile();
    }

    /** Compact human-readable description of the emitted micro-ops (used in verbose tracing). */
    public String opsToString() {
        StringBuilder sb = new StringBuilder();
        for (MicroOp op : ops.getOps()) {
            if (sb.length() > 0) sb.append("; ");
            sb.append(op);
        }
        return sb.toString();
    }

    private static EdgeOrigin captureOrigin() {
        return EDGE_ORIGIN_WALKER.walk(frames -> frames
                .filter(frame -> {
                    String className = frame.getClassName();
                    if (className.equals(FragmentEdge.class.getName())) return false;
                    return className.startsWith("dk.camelot64.kickc.");
                })
                .findFirst()
                .map(frame -> {
                    String fileName = frame.getFileName();
                    if (fileName == null || fileName.isBlank()) {
                        String className = frame.getClassName();
                        int lastDot = className.lastIndexOf('.');
                        String simpleClass = lastDot >= 0 ? className.substring(lastDot + 1) : className;
                        fileName = simpleClass + ".java";
                    }
                    return new EdgeOrigin(
                            frame.getClassName(),
                            frame.getMethodName(),
                            fileName,
                            frame.getLineNumber());
                })
                .orElse(UNKNOWN_ORIGIN));
    }
}
