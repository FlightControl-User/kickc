package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.operators.OperatorCastPtr;
import dk.camelot64.kickc.model.operators.Operators;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A fragment synthesis goal: describes the initial machine state, the desired goal machine state,
 * the set of named bindings (with their addressing attributes), the available resource set, and the CPU.
 *
 * <p>Factory methods:
 * <ul>
 *   <li>{@link #byteAssign} – Phase 1 data-move: {@code dst = src}</li>
 *   <li>{@link #byteAlu}    – Phase 2 byte ALU:   {@code dst = left OP right}</li>
 *   <li>{@link #multiByteAssign} – Phase 5a wide copy / truncate / zero-extend</li>
 * </ul>
 */
public final class FragmentGoal {

    public enum Kind {
        BYTE_ASSIGN,
        BYTE_COMPARE_BRANCH,
        BYTE_ALU,
        BYTE_SHIFT,
        MULTI_BYTE_ASSIGN,
        MULTI_BYTE_ALU,
        MULTI_BYTE_SHIFT,
        MULTI_BYTE_INC_DEC,
        MULTI_BYTE_COMPARE_BRANCH
    }

    public sealed interface GoalSpec permits MultiByteAluSpec, MultiByteShiftSpec, MultiByteIncDecSpec, ByteShiftBySpec, MultiByteCompareBranchSpec, MemcpySpec {
    }

    public record MultiByteAluSpec(
            String dstBinding, boolean dstZp,
            String leftBinding, boolean leftZp,
            String rightBinding, boolean rightZp, boolean rightConst,
            int width, AluOp aluOp) implements GoalSpec {
    }

    public record MultiByteShiftSpec(
            String dstBinding, boolean dstZp,
            String srcBinding, boolean srcZp,
            int width, int count, boolean left, boolean signed) implements GoalSpec {
    }

    public record MultiByteIncDecSpec(
            String dstBinding, boolean dstZp,
            String srcBinding, boolean srcZp,
            int width, boolean increment) implements GoalSpec {
    }

    public record ByteShiftBySpec(
            ResourceNode dstNode,
            String dstBinding,
            ShiftOp shiftOp,
            ValueSlot countValue,
            ValueSlot srcValue) implements GoalSpec {
    }

    /**
     * Spec for multi-byte compare/branch goals.
     *
     * @param leftBinding  binding name for the left operand
     * @param leftZp       true if left operand is in zero page
     * @param rightBinding binding name for the right operand
     * @param rightZp      true if right operand is in zero page
     * @param rightConst   true if right operand is a constant
     * @param width        byte width of the comparison (2, 3, or 4)
     * @param compareOp    comparison operation name (EQ, NEQ, LT, GE)
     * @param signed       true for signed comparison
     */
    public record MultiByteCompareBranchSpec(
            String leftBinding, boolean leftZp,
            String rightBinding, boolean rightZp, boolean rightConst,
            int width, String compareOp, boolean signed) implements GoalSpec {
    }

    private final Kind kind;
    private final MachineState startState;
    private final MachineState goalState;
    /** binding-key → true if zero-page, false if absolute/constant */
    private final Map<MemKey, Boolean> bindings;
    private final ResourceSet resources;
    private final Cpu65xx cpu;
    private final GoalSpec goalSpec;

    private FragmentGoal(Kind kind, MachineState startState, MachineState goalState,
                         Map<MemKey, Boolean> bindings, ResourceSet resources, Cpu65xx cpu,
                         GoalSpec goalSpec) {
        this.kind = kind;
        this.startState = startState;
        this.goalState  = goalState;
        this.bindings   = Collections.unmodifiableMap(new LinkedHashMap<>(bindings));
        this.resources  = resources;
        this.cpu        = cpu;
        this.goalSpec   = goalSpec;
    }

    // ------------------------------------------------------------------
    // Accessors
    // ------------------------------------------------------------------

    public Kind kind()               { return kind; }
    public MachineState startState() { return startState; }
    public MachineState goalState()  { return goalState; }
    /** All named bindings and their ZP flag. Constant bindings have names starting with {@code 'c'}. */
    public Map<MemKey, Boolean> bindings() { return bindings; }
    public ResourceSet resources()  { return resources; }
    public Cpu65xx cpu()            { return cpu; }
    public GoalSpec goalSpec()      { return goalSpec; }

    private static ValueSlot.Binding wideGoalPlaceholder(String prefix, String binding, int byteIndex) {
        return new ValueSlot.Binding(prefix + ":" + binding + ":" + byteIndex);
    }

    // ------------------------------------------------------------------
    // Factory: byte-assign  dst = src
    // ------------------------------------------------------------------

    /**
     * Creates a goal for a simple byte assignment {@code dst ← src}.
     *
     * @param srcNode    source resource node (A, X, Y, M, C …)
     * @param srcBinding binding name when srcNode is M or C (e.g. {@code "m1"}, {@code "c1"}),
     *                   {@code null} for register-to-register
     * @param dstNode    destination resource node
     * @param dstBinding binding name when dstNode is M, {@code null} otherwise
     * @param resources  active resource set
     * @param cpu        target CPU
     */
    public static FragmentGoal byteAssign(
            ResourceNode srcNode, String srcBinding,
            ResourceNode dstNode, String dstBinding,
            ResourceSet resources, Cpu65xx cpu) {

        // The "value" to be moved.  For M/C sources: Binding(srcBinding).  For registers: an
        // abstract sentinel binding named after the source register string.
        ValueSlot srcValue;
        if (srcNode == ResourceNode.M || srcNode == ResourceNode.C) {
            srcValue = new ValueSlot.Binding(srcBinding);
        } else {
            // Register source: give it a symbolic name so transitions can carry it along.
            srcValue = new ValueSlot.Binding(srcNode.name().toLowerCase() + "val");
        }

        // Build start state
        MachineState start = MachineState.empty();
        if (srcNode == ResourceNode.M) {
            start = start.withMem(new MemKey.Binding(srcBinding), srcValue);
        } else if (srcNode == ResourceNode.C) {
            start = start.withMem(new MemKey.Binding(srcBinding), srcValue);  // constants also sit in memSlots as read-only
        } else {
            start = start.withRegister(srcNode, srcValue);
        }

        // Build goal state
        MachineState goal = MachineState.empty();
        if (dstNode == ResourceNode.M) {
            goal = goal.withMem(new MemKey.Binding(dstBinding), srcValue);
        } else {
            goal = goal.withRegister(dstNode, srcValue);
        }

        // Collect bindings
        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();
        if (srcBinding != null) bindingMap.put(new MemKey.Binding(srcBinding), srcBinding.charAt(0) == 'z');
        if (dstBinding != null && !dstBinding.equals(srcBinding))
            bindingMap.put(new MemKey.Binding(dstBinding), dstBinding.charAt(0) == 'z');

        return new FragmentGoal(Kind.BYTE_ASSIGN, start, goal, bindingMap, resources, cpu, null);
    }

    // ------------------------------------------------------------------
    // Factory: multi-byte assign   dst[0..N-1] = src[0..M-1]
    // ------------------------------------------------------------------

    /**
     * Creates a goal for a flat multi-byte assignment (Phase 5a).
     *
     * <p>The copy is expressed as a single wide goal over byte-offset bindings so the
     * unified A* solver can optimise the whole fragment at once.
     */
    public static FragmentGoal multiByteAssign(
            String dstBinding, boolean dstZp, int dstWidth,
            String srcBinding, boolean srcZp, boolean srcConst, int srcWidth,
            ResourceSet resources, Cpu65xx cpu) {
        return multiByteAssign(dstBinding, dstZp, dstWidth, srcBinding, srcZp, srcConst, 0, srcWidth, resources, cpu);
    }

    /**
     * Creates a goal for a flat multi-byte assignment using a byte-offset slice of the source.
     *
     * <p>This allows structural reuse for word extraction and truncating/widening casts without
     * reintroducing generator-local scripted copy loops.
     */
    public static FragmentGoal multiByteAssign(
            String dstBinding, boolean dstZp, int dstWidth,
            String srcBinding, boolean srcZp, boolean srcConst, int srcOffset, int srcWidth,
            ResourceSet resources, Cpu65xx cpu) {

        MachineState start = MachineState.empty();
        MachineState goal = MachineState.empty();
        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();

        int copyWidth = Math.min(dstWidth, srcWidth);
        for (int i = 0; i < copyWidth; i++) {
            MemKey.BindingOff srcKey = new MemKey.BindingOff(srcBinding, srcOffset + i);
            MemKey.BindingOff dstKey = new MemKey.BindingOff(dstBinding, i);
            // Use slotName() as the ValueSlot.Binding name so producer-table demand analysis
            // can correlate value trees back to MemKey identity without legacy string parsing.
            ValueSlot srcValue = new ValueSlot.Binding(srcKey.slotName());

            start = start.withMem(srcKey, srcValue);
            goal = goal.withMem(dstKey, srcValue);

            bindingMap.put(srcKey, srcConst ? false : srcZp);
            bindingMap.put(dstKey, dstZp);
        }

        if (dstWidth > srcWidth) {
            ValueSlot zero = new ValueSlot.Binding("0");
            start = start.withMem(new MemKey.Binding("0"), zero);
            bindingMap.put(new MemKey.Binding("0"), false);
            for (int i = copyWidth; i < dstWidth; i++) {
                MemKey.BindingOff dstKey = new MemKey.BindingOff(dstBinding, i);
                goal = goal.withMem(dstKey, zero);
                bindingMap.put(dstKey, dstZp);
            }
        }

        return new FragmentGoal(Kind.MULTI_BYTE_ASSIGN, start, goal, bindingMap, resources, cpu, null);
    }

    /**
     * Creates a multi-byte widen goal from a byte-valued source.
     *
     * <p>The low byte is the source value itself; higher bytes are either zero-filled or
     * sign-extended from that same byte.
     */
    public static FragmentGoal multiByteWidenAssign(
            String dstBinding, boolean dstZp, int dstWidth,
            ValueSlot srcValue, boolean signExtend,
            ResourceSet resources, Cpu65xx cpu) {

        MachineState start = MachineState.empty();
        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();
        start = seedInputsForValue(start, srcValue, bindingMap);

        MachineState goal = MachineState.empty();
        goal = goal.withMem(new MemKey.BindingOff(dstBinding, 0), srcValue);
        bindingMap.put(new MemKey.BindingOff(dstBinding, 0), dstZp);

        if (dstWidth > 1) {
            ValueSlot fillValue;
            if (signExtend) {
                fillValue = new ValueSlot.SignExtend(srcValue);
            } else {
                fillValue = new ValueSlot.Binding("0");
                start = start.withMem(new MemKey.Binding("0"), fillValue);
                bindingMap.put(new MemKey.Binding("0"), false);
            }
            for (int i = 1; i < dstWidth; i++) {
                goal = goal.withMem(new MemKey.BindingOff(dstBinding, i), fillValue);
                bindingMap.put(new MemKey.BindingOff(dstBinding, i), dstZp);
            }
        }

        return new FragmentGoal(Kind.MULTI_BYTE_ASSIGN, start, goal, bindingMap, resources, cpu, null);
    }

    /**
     * Creates a multi-byte widen goal from a sliced wide binding source.
     *
     * <p>Copied bytes are modelled as {@link ValueSlot.ByteOf} terms of the source binding and
     * the remainder is filled by zero-extension or sign-extension from the highest copied source byte.
     */
    public static FragmentGoal multiByteWidenAssign(
            String dstBinding, boolean dstZp, int dstWidth,
            String srcBinding, boolean srcZp, boolean srcConst, int srcOffset, int srcWidth,
            boolean signExtend,
            ResourceSet resources, Cpu65xx cpu) {

        MachineState start = MachineState.empty();
        MachineState goal = MachineState.empty();
        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();

        ValueSlot source = new ValueSlot.Binding(srcBinding);
        start = start.withMem(new MemKey.Binding(srcBinding), source);
        bindingMap.put(new MemKey.Binding(srcBinding), srcConst ? false : srcZp);

        int copyWidth = Math.min(dstWidth, srcWidth);
        for (int i = 0; i < srcWidth; i++) {
            MemKey.BindingOff srcKey = new MemKey.BindingOff(srcBinding, srcOffset + i);
            ValueSlot srcByte = new ValueSlot.ByteOf(source, srcOffset + i);
            start = start.withMem(srcKey, srcByte);
            bindingMap.put(srcKey, srcConst ? false : srcZp);
            if (i < copyWidth) {
                MemKey.BindingOff dstKey = new MemKey.BindingOff(dstBinding, i);
                goal = goal.withMem(dstKey, srcByte);
                bindingMap.put(dstKey, dstZp);
            }
        }

        if (dstWidth > srcWidth) {
            ValueSlot fillValue;
            if (signExtend) {
                fillValue = new ValueSlot.SignExtend(new ValueSlot.ByteOf(source, srcOffset + srcWidth - 1));
            } else {
                fillValue = new ValueSlot.Binding("0");
                start = start.withMem(new MemKey.Binding("0"), fillValue);
                bindingMap.put(new MemKey.Binding("0"), false);
            }
            for (int i = copyWidth; i < dstWidth; i++) {
                MemKey.BindingOff dstKey = new MemKey.BindingOff(dstBinding, i);
                goal = goal.withMem(dstKey, fillValue);
                bindingMap.put(dstKey, dstZp);
            }
        }

        return new FragmentGoal(Kind.MULTI_BYTE_ASSIGN, start, goal, bindingMap, resources, cpu, null);
    }

    /**
     * Creates a wide assignment whose destination bytes are arbitrary structural value terms.
     *
     * <p>This is the graph-first representation for byte composition and byte replacement
     * operations such as {@code makelong4()}, {@code word}/{@code dword} constructors,
     * {@code word0}/{@code word1} extraction, and {@code setbyteN}/{@code setwordN}.
     */
    public static FragmentGoal multiByteAssignValues(
            String dstBinding, boolean dstZp,
            List<ValueSlot> dstByteValues,
            ResourceSet resources, Cpu65xx cpu) {

        MachineState start = MachineState.empty();
        MachineState goal = MachineState.empty();
        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();

        for (ValueSlot byteValue : dstByteValues) {
            start = seedInputsForValue(start, byteValue, bindingMap);
        }

        List<Integer> goalOrder = java.util.stream.IntStream.range(0, dstByteValues.size())
                .boxed()
                .sorted(java.util.Comparator.comparingInt(i -> byteVectorGoalPriority(dstByteValues.get(i), dstBinding)))
                .toList();
        for (int i : goalOrder) {
            ValueSlot byteValue = dstByteValues.get(i);
            MemKey.BindingOff dstKey = new MemKey.BindingOff(dstBinding, i);
            goal = goal.withMem(dstKey, byteValue);
            bindingMap.put(dstKey, dstZp);
        }

        return new FragmentGoal(Kind.MULTI_BYTE_ASSIGN, start, goal, bindingMap, resources, cpu, null);
    }

    private static int byteVectorGoalPriority(ValueSlot byteValue, String dstBinding) {
        if (byteValue instanceof ValueSlot.Binding b) {
            return switch (b.name()) {
                case "aval" -> 0;
                case "xval", "yval", "zval" -> 1;
                default -> 2;
            };
        }
        java.util.Set<String> refs = new java.util.LinkedHashSet<>();
        ValueSlot.collectBindings(byteValue, refs);
        for (String ref : refs) {
            if (ref.equals(dstBinding) || ref.startsWith(dstBinding + "+")) return 1;
        }
        return 2;
    }

    public static FragmentGoal multiByteAlu(
            String dstBinding, boolean dstZp,
            String leftBinding, boolean leftZp,
            String rightBinding, boolean rightZp, boolean rightConst,
            int width, AluOp aluOp,
            ResourceSet resources, Cpu65xx cpu) {

        MachineState start = MachineState.empty();
        MachineState goal = MachineState.empty();
        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();

        for (int i = 0; i < width; i++) {
            MemKey.BindingOff leftKey = new MemKey.BindingOff(leftBinding, i);
            MemKey.BindingOff rightKey = new MemKey.BindingOff(rightBinding, i);
            MemKey.BindingOff dstKey = new MemKey.BindingOff(dstBinding, i);

            start = start.withMem(leftKey, new ValueSlot.Binding(leftKey.slotName()));
            start = start.withMem(rightKey, new ValueSlot.Binding(rightKey.slotName()));
            goal = goal.withMem(dstKey, wideGoalPlaceholder("mbalu", dstBinding, i));

            bindingMap.put(leftKey, leftZp);
            bindingMap.put(rightKey, rightConst ? false : rightZp);
            bindingMap.put(dstKey, dstZp);
        }

        return new FragmentGoal(
                Kind.MULTI_BYTE_ALU,
                start,
                goal,
                bindingMap,
                resources,
                cpu,
                new MultiByteAluSpec(dstBinding, dstZp, leftBinding, leftZp, rightBinding, rightZp, rightConst, width, aluOp));
    }

    public static FragmentGoal multiByteShift(
            String dstBinding, boolean dstZp,
            String srcBinding, boolean srcZp,
            int width, int count,
            boolean left, boolean signed,
            ResourceSet resources, Cpu65xx cpu) {

        MachineState start = MachineState.empty();
        MachineState goal = MachineState.empty();
        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();

        for (int i = 0; i < width; i++) {
            MemKey.BindingOff srcKey = new MemKey.BindingOff(srcBinding, i);
            MemKey.BindingOff dstKey = new MemKey.BindingOff(dstBinding, i);
            start = start.withMem(srcKey, new ValueSlot.Binding(srcKey.slotName()));
            goal = goal.withMem(dstKey, wideGoalPlaceholder("mbshift", dstBinding, i));
            bindingMap.put(srcKey, srcZp);
            bindingMap.put(dstKey, dstZp);
        }

        return new FragmentGoal(
                Kind.MULTI_BYTE_SHIFT,
                start,
                goal,
                bindingMap,
                resources,
                cpu,
                new MultiByteShiftSpec(dstBinding, dstZp, srcBinding, srcZp, width, count, left, signed));
    }

    public static FragmentGoal multiByteIncDec(
            String dstBinding, boolean dstZp,
            String srcBinding, boolean srcZp,
            int width,
            boolean increment,
            ResourceSet resources, Cpu65xx cpu) {

        MachineState start = MachineState.empty();
        MachineState goal = MachineState.empty();
        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();

        for (int i = 0; i < width; i++) {
            MemKey.BindingOff srcKey = new MemKey.BindingOff(srcBinding, i);
            MemKey.BindingOff dstKey = new MemKey.BindingOff(dstBinding, i);
            start = start.withMem(srcKey, new ValueSlot.Binding(srcKey.slotName()));
            goal = goal.withMem(dstKey, wideGoalPlaceholder("mbincdec", dstBinding, i));
            bindingMap.put(srcKey, srcZp);
            bindingMap.put(dstKey, dstZp);
        }

        return new FragmentGoal(
                Kind.MULTI_BYTE_INC_DEC,
                start,
                goal,
                bindingMap,
                resources,
                cpu,
                new MultiByteIncDecSpec(dstBinding, dstZp, srcBinding, srcZp, width, increment));
    }

    // ------------------------------------------------------------------
    // Factory: multi-byte compare/branch
    // ------------------------------------------------------------------

    /**
     * Creates a multi-byte compare/branch goal.
     *
     * <p>The goal seeds both operands as wide bindings in the start state and places
     * a {@link ValueSlot.BranchTaken} in register A of the goal state. The actual
     * compare/branch micro-op sequence is emitted by the specialized edge provider
     * using the attached {@link MultiByteCompareBranchSpec}.
     *
     * @param leftBinding  binding name for the left operand (e.g. "z1")
     * @param leftZp       true if left operand is in zero page
     * @param rightBinding binding name for the right operand (e.g. "z2")
     * @param rightZp      true if right operand is in zero page
     * @param rightConst   true if right operand is a constant
     * @param width        byte width (2, 3, or 4)
     * @param compareOp    comparison operation name (EQ, NEQ, LT, GE)
     * @param signed       true for signed comparison
     * @param cond         the branch condition to take when the comparison is true
     * @param resources    active resource set
     * @param cpu          target CPU
     */
    public static FragmentGoal multiByteCompareBranch(
            String leftBinding, boolean leftZp,
            String rightBinding, boolean rightZp, boolean rightConst,
            int width, String compareOp, boolean signed,
            dk.camelot64.kickc.fragment.microop.BranchCond cond,
            ResourceSet resources, Cpu65xx cpu) {

        MachineState start = MachineState.empty();
        MachineState goal = MachineState.empty();
        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();

        for (int i = 0; i < width; i++) {
            MemKey.BindingOff leftKey = new MemKey.BindingOff(leftBinding, i);
            MemKey.BindingOff rightKey = new MemKey.BindingOff(rightBinding, i);
            start = start.withMem(leftKey, new ValueSlot.Binding(leftKey.slotName()));
            start = start.withMem(rightKey, new ValueSlot.Binding(rightKey.slotName()));
            bindingMap.put(leftKey, leftZp);
            bindingMap.put(rightKey, rightConst ? false : rightZp);
        }

        goal = goal.withRegister(ResourceNode.A, new ValueSlot.BranchTaken(cond));

        return new FragmentGoal(
                Kind.MULTI_BYTE_COMPARE_BRANCH,
                start,
                goal,
                bindingMap,
                resources,
                cpu,
                new MultiByteCompareBranchSpec(leftBinding, leftZp, rightBinding, rightZp, rightConst, width, compareOp, signed));
    }

    // ------------------------------------------------------------------
    // Factory: byte indexed/nested load  dst = goalValue (IndexedLoad / Shifted / ...)
    // ------------------------------------------------------------------

    /**
     * Creates a goal for any value expressible as a {@link ValueSlot} expression tree —
     * covering simple indexed loads ({@link ValueSlot.IndexedLoad}), nested derefs, shifted
     * loads ({@link ValueSlot.Shifted} wrapping an {@link ValueSlot.IndexedLoad}), etc.
     *
     * <p>This is the universal factory for complex signature goals.  The caller constructs the
     * goal {@link ValueSlot} expression (mirroring the parsed signature AST) and passes in the
     * set of bindings needed to seed the start state.
     *
     * <p>Example — {@code vbuaa = pbuc1_derefidx_(pbuz1_derefidx_vbuyy)_rol_6}:
     * <pre>{@code
     * ValueSlot inner = new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Binding("yval"));
     * ValueSlot outer = new ValueSlot.IndexedLoad(new ValueSlot.Binding("c1"), inner);
     * ValueSlot goal  = new ValueSlot.Shifted(ShiftOp.ROL, 6, outer);
     * Map<MemKey,Boolean> bindings = Map.of(new MemKey.Binding("z1"), true, new MemKey.Binding("c1"), false);
     * FragmentGoal g = FragmentGoal.byteIndexedLoad(goal, bindings, true, false,
     *                      ResourceNode.A, null, resources, cpu);
     * }</pre>
     *
     * @param goalValue   the target {@link ValueSlot} expression that must land in {@code dstNode}
     * @param bindingMap  all memory/constant bindings referenced in the goal, mapped to their ZP flag
     * @param yIsSource   if {@code true}, seeds Y with {@code Binding("yval")} in the start state
     * @param xIsSource   if {@code true}, seeds X with {@code Binding("xval")} in the start state
     * @param dstNode     destination resource node (usually A)
     * @param dstBinding  destination binding name when {@code dstNode == M}, {@code null} otherwise
     * @param resources   active resource set
     * @param cpu         target CPU
     */
    public static FragmentGoal byteIndexedLoad(
            ValueSlot goalValue,
            Map<MemKey, Boolean> bindingMap,
            boolean yIsSource,
            boolean xIsSource,
            ResourceNode dstNode, String dstBinding,
            ResourceSet resources, Cpu65xx cpu) {

        // Build start state: seed all memory/constant bindings and any index registers
        MachineState start = MachineState.empty();
        for (Map.Entry<MemKey, Boolean> entry : bindingMap.entrySet()) {
            MemKey key = entry.getKey();
            start = start.withMem(key, new ValueSlot.Binding(key.slotName()));
        }
        if (yIsSource) start = start.withRegister(ResourceNode.Y, new ValueSlot.Binding("yval"));
        if (xIsSource) start = start.withRegister(ResourceNode.X, new ValueSlot.Binding("xval"));

        // Build goal state
        MachineState goal = MachineState.empty();
        Map<MemKey, Boolean> allBindings = new LinkedHashMap<>(bindingMap);
        if (dstNode == ResourceNode.M) {
            goal = goal.withMem(new MemKey.Binding(dstBinding), goalValue);
            allBindings.put(new MemKey.Binding(dstBinding), dstBinding.charAt(0) == 'z');
        } else {
            goal = goal.withRegister(dstNode, goalValue);
        }

        return new FragmentGoal(Kind.BYTE_ASSIGN, start, goal, allBindings, resources, cpu, null);
    }

    /**
     * Creates a byte-assign goal from a parsed signature expression.
     *
     * <p>The source expression is mapped recursively to a {@link ValueSlot} tree and all
     * leaf bindings/register sentinels needed to evaluate that tree are seeded in start state.
     */
    public static FragmentGoal byteAssignExpr(
            ResourceNode dstNode,
            String dstBinding,
            AsmFragmentSignatureExpr srcExpr,
            ResourceSet resources,
            Cpu65xx cpu) {
        return byteAssignValue(dstNode, dstBinding, valueSlotFromExpr(srcExpr), resources, cpu);
    }

    /**
     * Creates a byte-assign goal that requires two expression results to be materialized
     * simultaneously in two destinations.
     *
     * <p>Used for hybrid graph-backed fragments where a final fixed instruction sequence
     * (for example {@code txa; sta {c1},y}) needs multiple precomputed registers from one
     * optimal A* solve.
     */
    public static FragmentGoal byteAssignExprPair(
            ResourceNode firstDstNode,
            String firstDstBinding,
            AsmFragmentSignatureExpr firstExpr,
            ResourceNode secondDstNode,
            String secondDstBinding,
            AsmFragmentSignatureExpr secondExpr,
            ResourceSet resources,
            Cpu65xx cpu) {
        return byteAssignValuePair(
                firstDstNode,
                firstDstBinding,
                valueSlotFromExpr(firstExpr),
                secondDstNode,
                secondDstBinding,
                valueSlotFromExpr(secondExpr),
                resources,
                cpu);
    }

    /**
     * Creates a byte-assign goal directly from a structural {@link ValueSlot} source tree.
     */
    public static FragmentGoal byteAssignValue(
            ResourceNode dstNode,
            String dstBinding,
            ValueSlot srcValue,
            ResourceSet resources,
            Cpu65xx cpu) {
        MachineState start = MachineState.empty();
        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();
        start = seedInputsForValue(start, srcValue, bindingMap);

        MachineState goal = MachineState.empty();
        if (dstNode == ResourceNode.M) {
            goal = goal.withMem(new MemKey.Binding(dstBinding), srcValue);
            bindingMap.putIfAbsent(new MemKey.Binding(dstBinding), dstBinding.charAt(0) == 'z');
        } else {
            goal = goal.withRegister(dstNode, srcValue);
        }

        return new FragmentGoal(Kind.BYTE_ASSIGN, start, goal, bindingMap, resources, cpu, null);
    }

    /**
     * Creates a byte-assign goal directly from two structural source trees that must both
     * be satisfied in the final machine state.
     */
    public static FragmentGoal byteAssignValuePair(
            ResourceNode firstDstNode,
            String firstDstBinding,
            ValueSlot firstValue,
            ResourceNode secondDstNode,
            String secondDstBinding,
            ValueSlot secondValue,
            ResourceSet resources,
            Cpu65xx cpu) {
        MachineState start = MachineState.empty();
        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();
        start = seedInputsForValue(start, firstValue, bindingMap);
        start = seedInputsForValue(start, secondValue, bindingMap);

        MachineState goal = MachineState.empty();
        if (firstDstNode == ResourceNode.M) {
            goal = goal.withMem(new MemKey.Binding(firstDstBinding), firstValue);
            bindingMap.putIfAbsent(new MemKey.Binding(firstDstBinding), firstDstBinding.charAt(0) == 'z');
        } else {
            goal = goal.withRegister(firstDstNode, firstValue);
        }
        if (secondDstNode == ResourceNode.M) {
            goal = goal.withMem(new MemKey.Binding(secondDstBinding), secondValue);
            bindingMap.putIfAbsent(new MemKey.Binding(secondDstBinding), secondDstBinding.charAt(0) == 'z');
        } else {
            goal = goal.withRegister(secondDstNode, secondValue);
        }

        if (firstValue instanceof ValueSlot.Binding b && "0".equals(b.name())) {
            bindingMap.put(new MemKey.Binding("0"), false);
            start = start.withMem(new MemKey.Binding("0"), new ValueSlot.Binding("0"));
        }
        if (secondValue instanceof ValueSlot.Binding b && "0".equals(b.name())) {
            bindingMap.put(new MemKey.Binding("0"), false);
            start = start.withMem(new MemKey.Binding("0"), new ValueSlot.Binding("0"));
        }

        return new FragmentGoal(Kind.BYTE_ASSIGN, start, goal, bindingMap, resources, cpu, null);
    }

    /**
     * Creates a byte compare/branch goal represented through a structural compare term and a taken-branch goal.
     *
     * <p>The compare intent is carried in {@link ResourceNode#B} and the control-flow goal is carried
     * in {@link ResourceNode#A}. This keeps conditional-jump synthesis inside the graph vocabulary
     * without reintroducing generator-local string lowering.
     */
    public static FragmentGoal byteCompareBranch(
            ValueSlot leftValue,
            ValueSlot rightValue,
            String compareOp,
            boolean signed,
            dk.camelot64.kickc.fragment.microop.BranchCond cond,
            ResourceSet resources,
            Cpu65xx cpu) {
        MachineState start = MachineState.empty();
        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();
        start = seedInputsForValue(start, leftValue, bindingMap);
        start = seedInputsForValue(start, rightValue, bindingMap);

        ValueSlot.CompareResult compareResult = new ValueSlot.CompareResult(compareOp, leftValue, rightValue, signed);
        MachineState goal = MachineState.empty()
                .withRegister(ResourceNode.B, compareResult)
                .withRegister(ResourceNode.A, new ValueSlot.BranchTaken(cond));

        return new FragmentGoal(Kind.BYTE_COMPARE_BRANCH, start, goal, bindingMap, resources, cpu, null);
    }

    public static FragmentGoal byteCompareBranch(
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentSignatureExpr rightExpr,
            String compareOp,
            boolean signed,
            dk.camelot64.kickc.fragment.microop.BranchCond cond,
            ResourceSet resources,
            Cpu65xx cpu) {
        return byteCompareBranch(valueSlotFromExpr(leftExpr), valueSlotFromExpr(rightExpr), compareOp, signed, cond, resources, cpu);
    }

    /**
     * Creates a byte-store goal whose observable result is a {@code sta (scratchPtr),idxReg}
     * side effect after the scratch pointer has been materialized.
     */
    public static FragmentGoal byteStoreIndirectIndexedViaScratch(
            ScratchSlot scratchPtrSlot,
            String pointerBinding,
            boolean pointerZp,
            RegisterId indexReg,
            AsmFragmentSignatureExpr valueExpr,
            ResourceSet resources,
            Cpu65xx cpu) {
        ValueSlot ptrWord = new ValueSlot.WordValue(
                new ValueSlot.ByteOf(new ValueSlot.Binding(pointerBinding), 0),
                new ValueSlot.ByteOf(new ValueSlot.Binding(pointerBinding), 1));
        ValueSlot idxValue = indexValueForRegister(indexReg);
        return byteStoreIndirectIndexedViaScratch(
                scratchPtrSlot,
                ptrWord,
                idxValue,
                indexReg,
                valueSlotFromExpr(valueExpr),
                resources,
                cpu);
    }

    public static FragmentGoal byteStoreIndirectIndexedViaScratch(
            ScratchSlot scratchPtrSlot,
            ValueSlot pointerValue,
            ValueSlot indexValue,
            RegisterId indexReg,
            AsmFragmentSignatureExpr valueExpr,
            ResourceSet resources,
            Cpu65xx cpu) {
        return byteStoreIndirectIndexedViaScratch(
                scratchPtrSlot,
                pointerValue,
                indexValue,
                indexReg,
                valueSlotFromExpr(valueExpr),
                resources,
                cpu);
    }

    public static FragmentGoal byteStoreIndirectIndexedViaScratch(
            ScratchSlot scratchPtrSlot,
            ValueSlot pointerValue,
            ValueSlot indexValue,
            RegisterId indexReg,
            ValueSlot storedValue,
            ResourceSet resources,
            Cpu65xx cpu) {
        ValueSlot storeEffect = new ValueSlot.StoredIndexed(pointerValue, indexValue, storedValue);

        MachineState start = MachineState.empty();
        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();
        start = seedInputsForValue(start, pointerValue, bindingMap);
        start = seedInputsForValue(start, storeEffect, bindingMap);

        MachineState goal = MachineState.empty()
                .withMem(new MemKey.ScratchPtrIndexed(scratchPtrSlot, indexReg), storeEffect);

        return new FragmentGoal(Kind.BYTE_ASSIGN, start, goal, bindingMap, resources, cpu, null);
    }

    /**
     * Creates a wide store goal whose observable result is a consecutive-byte side effect at
     * {@code (pointerValue),indexValue}. The producer side emits the indivisible pointer/index
     * materialisation plus byte store sequence as typed micro-ops.
     */
    public static FragmentGoal wideStoreIndirectIndexedViaScratch(
            ScratchSlot scratchPtrSlot,
            ValueSlot pointerValue,
            ValueSlot indexValue,
            RegisterId indexReg,
            List<ValueSlot> storedByteValues,
            ResourceSet resources,
            Cpu65xx cpu) {
        ValueSlot storeEffect = new ValueSlot.StoredIndexedWide(pointerValue, indexValue, storedByteValues);

        MachineState start = MachineState.empty();
        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();
        start = seedInputsForValue(start, storeEffect, bindingMap);

        MachineState goal = MachineState.empty()
                .withMem(new MemKey.ScratchPtrIndexed(scratchPtrSlot, indexReg), storeEffect);

        return new FragmentGoal(Kind.BYTE_ASSIGN, start, goal, bindingMap, resources, cpu, null);
    }

    /**
     * Creates a memcpy side-effect goal. The copy is intentionally represented as one semantic
     * side effect because the observable assignment is the complete byte range copy; individual
     * loop instructions only make sense as a unit for this fragment family.
     */
    public static FragmentGoal memcpyIndirectIndexedViaScratch(
            ScratchSlot dstScratchPtrSlot,
            ScratchSlot srcScratchPtrSlot,
            RegisterId indexReg,
            ValueSlot dstPointerValue,
            ValueSlot dstIndexValue,
            ValueSlot srcPointerValue,
            ValueSlot srcIndexValue,
            ValueSlot countValue,
            ResourceSet resources,
            Cpu65xx cpu) {
        ValueSlot copyEffect = new ValueSlot.CopiedMemory(dstPointerValue, dstIndexValue, srcPointerValue, srcIndexValue, countValue);

        MachineState start = MachineState.empty();
        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();
        start = seedInputsForValue(start, copyEffect, bindingMap);

        MachineState goal = MachineState.empty()
                .withMem(new MemKey.ScratchPtrIndexed(dstScratchPtrSlot, indexReg), copyEffect);

        return new FragmentGoal(Kind.BYTE_ASSIGN, start, goal, bindingMap, resources, cpu,
                new MemcpySpec(dstScratchPtrSlot, srcScratchPtrSlot, indexReg));
    }

    /** Spec record carrying memcpy-specific scratch pointer allocation for the edge emitter. */
    public record MemcpySpec(ScratchSlot dstScratchPtr, ScratchSlot srcScratchPtr, RegisterId indexReg) implements GoalSpec {}

    // ------------------------------------------------------------------
    // Factory: byte shift/rotate   dst = src SHIFTOP count
    // ------------------------------------------------------------------

    /**
     * Creates a goal for a byte shift or rotate operation {@code dst ← shiftOp^count(src)}.
     *
     * <p>The A* solver will discover the optimal sequence — e.g. six consecutive {@code rol}
     * instructions for {@code ROL, count=6} — driven purely by the edge provider's
     * shift-accumulating transitions.
     *
     * @param srcNode    source resource node (A, X, Y, M …)
     * @param srcBinding binding name when srcNode is M (e.g. {@code "m1"}), {@code null} for register
     * @param shiftOp    which shift/rotate operation
     * @param count      how many times to apply the operation (≥ 1)
     * @param dstNode    destination resource node
     * @param dstBinding binding name when dstNode is M, {@code null} otherwise
     * @param resources  active resource set
     * @param cpu        target CPU
     */
    public static FragmentGoal byteShift(
            ResourceNode srcNode, String srcBinding,
            ShiftOp shiftOp, int count,
            ResourceNode dstNode, String dstBinding,
            ResourceSet resources, Cpu65xx cpu) {

        ValueSlot srcValue;
        if (srcNode == ResourceNode.M || srcNode == ResourceNode.C) {
            srcValue = new ValueSlot.Binding(srcBinding);
        } else {
            srcValue = new ValueSlot.Binding(srcNode.name().toLowerCase() + "val");
        }

        ValueSlot goalValue = new ValueSlot.Shifted(shiftOp, count, srcValue);

        // Build start state
        MachineState start = MachineState.empty();
        if (srcNode == ResourceNode.M || srcNode == ResourceNode.C) {
            start = start.withMem(new MemKey.Binding(srcBinding), srcValue);
        } else {
            start = start.withRegister(srcNode, srcValue);
        }

        // Build goal state
        MachineState goal = MachineState.empty();
        if (dstNode == ResourceNode.M) {
            goal = goal.withMem(new MemKey.Binding(dstBinding), goalValue);
        } else {
            goal = goal.withRegister(dstNode, goalValue);
        }

        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();
        if (srcBinding != null) bindingMap.put(new MemKey.Binding(srcBinding), srcBinding.charAt(0) == 'z');
        if (dstBinding != null && !dstBinding.equals(srcBinding))
            bindingMap.put(new MemKey.Binding(dstBinding), dstBinding.charAt(0) == 'z');

        return new FragmentGoal(Kind.BYTE_SHIFT, start, goal, bindingMap, resources, cpu, null);
    }

    /**
     * Creates a byte-shift goal from a parsed source expression.
     */
    public static FragmentGoal byteShiftExpr(
            ResourceNode dstNode,
            String dstBinding,
            ShiftOp shiftOp,
            int count,
            AsmFragmentSignatureExpr srcExpr,
            ResourceSet resources,
            Cpu65xx cpu) {
        return byteShiftValue(
                dstNode,
                dstBinding,
                shiftOp,
                count,
                valueSlotFromExpr(srcExpr),
                resources,
                cpu);
    }

    /**
     * Creates a byte-shift goal directly from a structural source value.
     */
    public static FragmentGoal byteShiftValue(
            ResourceNode dstNode,
            String dstBinding,
            ShiftOp shiftOp,
            int count,
            ValueSlot srcValue,
            ResourceSet resources,
            Cpu65xx cpu) {
        ValueSlot goalValue = new ValueSlot.Shifted(shiftOp, count, srcValue);

        MachineState start = MachineState.empty();
        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();
        start = seedInputsForValue(start, srcValue, bindingMap);

        MachineState goal = MachineState.empty();
        if (dstNode == ResourceNode.M) {
            goal = goal.withMem(new MemKey.Binding(dstBinding), goalValue);
            bindingMap.putIfAbsent(new MemKey.Binding(dstBinding), dstBinding.charAt(0) == 'z');
        } else {
            goal = goal.withRegister(dstNode, goalValue);
        }

        return new FragmentGoal(Kind.BYTE_SHIFT, start, goal, bindingMap, resources, cpu, null);
    }

    /**
     * Creates a byte-shift goal whose shift count is provided by a runtime value slot.
     */
    public static FragmentGoal byteShiftByValue(
            ResourceNode dstNode,
            String dstBinding,
            ShiftOp shiftOp,
            ValueSlot countValue,
            ValueSlot srcValue,
            ResourceSet resources,
            Cpu65xx cpu) {
        ValueSlot goalValue = new ValueSlot.ShiftedBy(shiftOp, countValue, srcValue);

        MachineState start = MachineState.empty();
        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();
        start = seedInputsForValue(start, countValue, bindingMap);
        start = seedInputsForValue(start, srcValue, bindingMap);

        MachineState goal = MachineState.empty();
        if (dstNode == ResourceNode.M) {
            goal = goal.withMem(new MemKey.Binding(dstBinding), goalValue);
            bindingMap.putIfAbsent(new MemKey.Binding(dstBinding), dstBinding.charAt(0) == 'z');
        } else {
            goal = goal.withRegister(dstNode, goalValue);
        }

        return new FragmentGoal(Kind.BYTE_SHIFT, start, goal, bindingMap, resources, cpu,
                new ByteShiftBySpec(dstNode, dstBinding, shiftOp, countValue, srcValue));
    }

    /**
     * Creates a byte-shift goal from a parsed runtime-count expression.
     */
    public static FragmentGoal byteShiftByExpr(
            ResourceNode dstNode,
            String dstBinding,
            ShiftOp shiftOp,
            AsmFragmentSignatureExpr countExpr,
            AsmFragmentSignatureExpr srcExpr,
            ResourceSet resources,
            Cpu65xx cpu) {
        return byteShiftByValue(
                dstNode,
                dstBinding,
                shiftOp,
                valueSlotFromExpr(countExpr),
                valueSlotFromExpr(srcExpr),
                resources,
                cpu);
    }

    // ------------------------------------------------------------------
    // Factory: byte ALU   dst = left OP right
    // ------------------------------------------------------------------

    /**
     * Creates a goal for a byte ALU operation {@code dst ← left OP right}.
     *
     * <p>The accumulator is both the implicit left operand and destination for the 6502 ALU.
     * Typically {@code leftNode = A} and {@code dstNode = A} (or a memory location).
     *
     * @param dstNode      destination node (usually A or M)
     * @param dstBinding   destination binding when dstNode is M
     * @param aluOp        the ALU operation
     * @param leftNode     left-operand node (usually A)
     * @param leftBinding  left-operand binding when leftNode is M/C, else {@code null}
     * @param rightNode    right-operand node
     * @param rightBinding right-operand binding when rightNode is M/C, else {@code null}
     * @param resources    active resource set
     * @param cpu          target CPU
     */
    public static FragmentGoal byteAlu(
            ResourceNode dstNode,   String dstBinding,
            AluOp aluOp,
            ResourceNode leftNode,  String leftBinding,
            ResourceNode rightNode, String rightBinding,
            ResourceSet resources, Cpu65xx cpu) {

        ValueSlot leftValue  = slotFor(leftNode,  leftBinding);
        ValueSlot rightValue = slotFor(rightNode, rightBinding);
        ValueSlot resultValue = normalizeResult(aluOp, leftValue, rightValue);

        // Start state: encode what resources hold the source values
        MachineState start = MachineState.empty();
        start = applySourceSlot(start, leftNode,  leftBinding,  leftValue);
        start = applySourceSlot(start, rightNode, rightBinding, rightValue);

        // Goal state
        MachineState goal = MachineState.empty();
        if (dstNode == ResourceNode.M) {
            goal = goal.withMem(new MemKey.Binding(dstBinding), resultValue);
        } else {
            goal = goal.withRegister(dstNode, resultValue);
        }

        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();
        if (leftBinding  != null) bindingMap.put(new MemKey.Binding(leftBinding),  leftBinding.charAt(0)  == 'z');
        if (rightBinding != null) bindingMap.put(new MemKey.Binding(rightBinding), rightBinding.charAt(0) == 'z');
        if (dstBinding   != null && !bindingMap.containsKey(new MemKey.Binding(dstBinding)))
            bindingMap.put(new MemKey.Binding(dstBinding), dstBinding.charAt(0) == 'z');
        // Self-op normalization may produce a "0" goal binding (MINUS/XOR self-op → lda #0)
        if (resultValue instanceof ValueSlot.Binding && ((ValueSlot.Binding) resultValue).name().equals("0")) {
            bindingMap.put(new MemKey.Binding("0"), false);
            start = start.withMem(new MemKey.Binding("0"), new ValueSlot.Binding("0"));
        }

        return new FragmentGoal(Kind.BYTE_ALU, start, goal, bindingMap, resources, cpu, null);
    }

    /**
     * Creates a byte ALU goal from parsed signature expressions.
     */
    public static FragmentGoal byteAluExpr(
            ResourceNode dstNode,
            String dstBinding,
            AluOp aluOp,
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentSignatureExpr rightExpr,
            ResourceSet resources,
            Cpu65xx cpu) {
        return byteAluValue(
                dstNode,
                dstBinding,
                aluOp,
                valueSlotFromExpr(leftExpr),
                valueSlotFromExpr(rightExpr),
                resources,
                cpu);
    }

    /**
     * Creates a byte ALU goal directly from structural {@link ValueSlot} operands.
     */
    public static FragmentGoal byteAluValue(
            ResourceNode dstNode,
            String dstBinding,
            AluOp aluOp,
            ValueSlot leftValue,
            ValueSlot rightValue,
            ResourceSet resources,
            Cpu65xx cpu) {
        ValueSlot resultValue = normalizeResult(aluOp, leftValue, rightValue);

        MachineState start = MachineState.empty();
        Map<MemKey, Boolean> bindingMap = new LinkedHashMap<>();
        start = seedInputsForValue(start, leftValue, bindingMap);
        start = seedInputsForValue(start, rightValue, bindingMap);

        MachineState goal = MachineState.empty();
        if (dstNode == ResourceNode.M) {
            goal = goal.withMem(new MemKey.Binding(dstBinding), resultValue);
            bindingMap.putIfAbsent(new MemKey.Binding(dstBinding), dstBinding.charAt(0) == 'z');
        } else {
            goal = goal.withRegister(dstNode, resultValue);
        }

        if (resultValue instanceof ValueSlot.Binding b && "0".equals(b.name())) {
            bindingMap.put(new MemKey.Binding("0"), false);
            start = start.withMem(new MemKey.Binding("0"), new ValueSlot.Binding("0"));
        }

        return new FragmentGoal(Kind.BYTE_ALU, start, goal, bindingMap, resources, cpu, null);
    }

    // ------------------------------------------------------------------
    // Recursive signature -> ValueSlot mapping
    // ------------------------------------------------------------------

    private static final Pattern BINDING_SUFFIX = Pattern.compile(".*([mzc]\\d+)$");

    /**
     * Converts a parsed signature expression into a structural {@link ValueSlot} tree.
     *
     * <p>This is used by graph-goal construction to avoid hand-written per-pattern encoding.
     */
    public static ValueSlot valueSlotFromExpr(AsmFragmentSignatureExpr expr) {
        if (expr == null) return ValueSlot.UNKNOWN;
        return expr.accept(new AsmFragmentSignatureExpr.BaseVisitor<>() {
            @Override
            public ValueSlot visitDerefIdx(AsmFragmentSignatureExpr.DerefIdx e) {
                return new ValueSlot.IndexedLoad(valueSlotFromExpr(e.getPointer()), valueSlotFromExpr(e.getIndex()));
            }

            @Override
            public ValueSlot visitDerefSimple(AsmFragmentSignatureExpr.DerefSimple e) {
                ValueSlot nestedQ = nestedQSimpleDerefValue(e);
                if (nestedQ != null) return nestedQ;
                // Stage 2: simple dereference is normalized to indexed load with constant 0 index.
                return new ValueSlot.IndexedLoad(valueSlotFromExpr(e.getPointer()), new ValueSlot.Const(0));
            }

            @Override
            public ValueSlot visitNumber(AsmFragmentSignatureExpr.Number e) {
                return new ValueSlot.Const(e.getNumber().getInteger().intValue());
            }

            @Override
            public ValueSlot visitVariable(AsmFragmentSignatureExpr.Variable e) {
                String var = e.getName();
                if (var.endsWith("aa")) return new ValueSlot.Binding("aval");
                if (var.endsWith("xx")) return new ValueSlot.Binding("xval");
                if (var.endsWith("yy")) return new ValueSlot.Binding("yval");
                if (var.endsWith("zz")) return new ValueSlot.Binding("zval");
                Matcher m = BINDING_SUFFIX.matcher(var);
                if (m.matches()) return new ValueSlot.Binding(m.group(1));
                return new ValueSlot.Binding(var);
            }

            @Override
            public ValueSlot visitBinary(AsmFragmentSignatureExpr.Binary e) {
                String asmOp = e.getOperator().getAsmOperator();
                AluOp aluOp = switch (asmOp) {
                    case "_plus_" -> AluOp.PLUS;
                    case "_minus_" -> AluOp.MINUS;
                    case "_band_", "_and_" -> AluOp.AND;
                    case "_bor_", "_or_" -> AluOp.OR;
                    case "_bxor_" -> AluOp.XOR;
                    default -> null;
                };
                if (aluOp == null) return ValueSlot.UNKNOWN;
                return normalizeResult(aluOp, valueSlotFromExpr(e.getLeft()), valueSlotFromExpr(e.getRight()));
            }

            @Override
            public ValueSlot visitUnary(AsmFragmentSignatureExpr.Unary e) {
                String asmOp = e.getOperator().getAsmOperator();
                ValueSlot operand = valueSlotFromExpr(e.getOperand());
                if (e.getOperator() == Operators.POS) return operand;
                if (e.getOperator() == Operators.CAST_BYTE || e.getOperator() == Operators.CAST_SBYTE) {
                    return new ValueSlot.ByteOf(operand, 0);
                }
                if (e.getOperator() == Operators.CAST_BOOL) {
                    return new ValueSlot.CompareResult("NEQ", operand, new ValueSlot.Const(0), false);
                }
                if (e.getOperator() instanceof OperatorCastPtr) {
                    return new ValueSlot.WordValue(new ValueSlot.ByteOf(operand, 0), new ValueSlot.ByteOf(operand, 1));
                }
                if (e.getOperator() == Operators.ADDRESS_OF && e.getOperand() instanceof AsmFragmentSignatureExpr.DerefSimple derefSimple) {
                    ValueSlot pointer = pointerWordValueFromExpr(derefSimple.getPointer());
                    return pointer == null ? ValueSlot.UNKNOWN : pointer;
                }
                if (e.getOperator() == Operators.INCREMENT) {
                    return normalizeResult(AluOp.PLUS, operand, new ValueSlot.Const(1));
                }
                if (e.getOperator() == Operators.DECREMENT) {
                    return normalizeResult(AluOp.MINUS, operand, new ValueSlot.Const(1));
                }
                if (e.getOperator() == Operators.BOOL_NOT) {
                    return normalizeResult(AluOp.XOR, operand, new ValueSlot.Const(0xff));
                }
                if (e.getOperator() == Operators.LOGIC_NOT) {
                    return new ValueSlot.CompareResult("EQ", operand, new ValueSlot.Const(0), false);
                }
                if (e.getOperator() == Operators.NEG) {
                    return normalizeResult(AluOp.MINUS, new ValueSlot.Const(0), operand);
                }
                if (asmOp.startsWith("_rol_")) return new ValueSlot.Shifted(ShiftOp.ROL, parseCount(asmOp, "_rol_"), operand);
                if (asmOp.startsWith("_ror_")) return new ValueSlot.Shifted(ShiftOp.ROR, parseCount(asmOp, "_ror_"), operand);
                if (asmOp.startsWith("_asl_")) return new ValueSlot.Shifted(ShiftOp.ASL, parseCount(asmOp, "_asl_"), operand);
                if (asmOp.startsWith("_lsr_")) return new ValueSlot.Shifted(ShiftOp.LSR, parseCount(asmOp, "_lsr_"), operand);
                if ("_byte0_".equals(asmOp)) return new ValueSlot.ByteOf(operand, 0);
                if ("_byte1_".equals(asmOp)) return new ValueSlot.ByteOf(operand, 1);
                if ("_byte2_".equals(asmOp)) return new ValueSlot.ByteOf(operand, 2);
                if ("_byte3_".equals(asmOp)) return new ValueSlot.ByteOf(operand, 3);
                return ValueSlot.UNKNOWN;
            }
        });
    }

    private static int parseCount(String asmOp, String prefix) {
        try {
            String tail = asmOp.substring(prefix.length());
            return tail.isEmpty() ? 1 : Integer.parseInt(tail);
        } catch (Exception ignored) {
            return 1;
        }
    }

    private static ValueSlot nestedQSimpleDerefValue(AsmFragmentSignatureExpr.DerefSimple expr) {
        if (!(expr.getPointer() instanceof AsmFragmentSignatureExpr.DerefSimple inner)) return null;
        if (!(inner.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        String ptrName = ptrVar.getName();
        if (ptrName == null || ptrName.isEmpty() || ptrName.charAt(0) != 'q') return null;

        ValueSlot base = valueSlotFromExpr(ptrVar);
        if (base instanceof ValueSlot.Unknown) return null;

        ValueSlot ptrWord = new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)),
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(1)));
        return new ValueSlot.IndexedLoad(ptrWord, new ValueSlot.Const(0));
    }

    /**
     * Converts a parsed signature expression into a structural pointer-word value.
     *
     * <p>This is the shared nested-pointer vocabulary used by indexed/deref goal builders.
     */
    public static ValueSlot pointerWordValueFromExpr(AsmFragmentSignatureExpr expr) {
        if (expr instanceof AsmFragmentSignatureExpr.Variable variable) {
            ValueSlot base = valueSlotFromExpr(expr);
            if (base instanceof ValueSlot.Unknown) return null;
            String name = variable.getName();
            if (name != null && name.startsWith("q")) {
                return new ValueSlot.WordValue(
                        new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)),
                        new ValueSlot.IndexedLoad(base, new ValueSlot.Const(1)));
            }
            return new ValueSlot.WordValue(new ValueSlot.ByteOf(base, 0), new ValueSlot.ByteOf(base, 1));
        }
        if (expr instanceof AsmFragmentSignatureExpr.DerefSimple derefSimple) {
            ValueSlot basePointer = pointerWordValueFromExpr(derefSimple.getPointer());
            if (basePointer == null) return null;
            return new ValueSlot.WordValue(
                    new ValueSlot.IndexedLoad(basePointer, new ValueSlot.Const(0)),
                    new ValueSlot.IndexedLoad(basePointer, new ValueSlot.Const(1)));
        }
        if (expr instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx) {
            ValueSlot basePointer = pointerWordValueFromExpr(derefIdx.getPointer());
            ValueSlot indexValue = valueSlotFromExpr(derefIdx.getIndex());
            if (basePointer == null || indexValue instanceof ValueSlot.Unknown) return null;
            return new ValueSlot.WordValue(
                    new ValueSlot.IndexedLoad(basePointer, indexValue),
                    new ValueSlot.IndexedLoad(basePointer, plusOne(indexValue)));
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    /**
     * Algebraically normalizes a self-operation result so A* can solve it without
     * needing to understand semantic equivalence at goal-match time.
     * <ul>
     *   <li>PLUS(v, v)  → Shifted(ASL, 1, v) — equivalent to {@code asl} (multiply by 2).</li>
     *   <li>BAND(v, v)  → v                    — idempotent; start state already satisfies goal.</li>
     *   <li>BOR(v, v)   → v                    — idempotent; start state already satisfies goal.</li>
     *   <li>MINUS(v, v) → Binding("0")         — always zero; solved by {@code lda #0}.</li>
     *   <li>XOR(v, v)   → Binding("0")         — always zero; solved by {@code lda #0}.</li>
     * </ul>
     */
    private static ValueSlot normalizeResult(AluOp op, ValueSlot left, ValueSlot right) {
        if (left.equals(right)) {
            switch (op) {
                case AND: return left;           // A & A == A  (no-op)
                case OR:  return left;           // A | A == A  (no-op)
                case MINUS: return new ValueSlot.Binding("0"); // A - A == 0
                case XOR:   return new ValueSlot.Binding("0"); // A ^ A == 0
                case PLUS:  return new ValueSlot.Shifted(ShiftOp.ASL, 1, left); // A + A == asl A
                default: break;
            }
        }
        return ValueSlotAlgebra.canonicalResult(op, left, right);
    }

    private static ValueSlot plusOne(ValueSlot value) {
        if (value instanceof ValueSlot.Const c) return new ValueSlot.Const(c.value() + 1);
        return normalizeResult(AluOp.PLUS, value, new ValueSlot.Const(1));
    }

    private static ValueSlot indexValueForRegister(RegisterId indexReg) {
        return switch (indexReg) {
            case X -> new ValueSlot.Binding("xval");
            case Y -> new ValueSlot.Binding("yval");
            default -> throw new IllegalArgumentException("Indirect indexed store requires X or Y index register");
        };
    }

    private static ValueSlot slotFor(ResourceNode node, String binding) {
        if (node == ResourceNode.M || node == ResourceNode.C) {
            return new ValueSlot.Binding(binding);
        }
        return new ValueSlot.Binding(node.name().toLowerCase() + "val");
    }

    private static MachineState applySourceSlot(MachineState state, ResourceNode node, String binding, ValueSlot value) {
        if (node == ResourceNode.M || node == ResourceNode.C) {
            return state.withMem(new MemKey.Binding(binding), value);
        }
        return state.withRegister(node, value);
    }

    private static MachineState seedInputsForValue(
            MachineState state,
            ValueSlot value,
            Map<MemKey, Boolean> bindingMap) {
        if (value instanceof ValueSlot.ByteOf bo && bo.operand() instanceof ValueSlot.Binding b) {
            String name = b.name();
            if (!"aval".equals(name) && !"xval".equals(name) && !"yval".equals(name)) {
                bindingMap.putIfAbsent(new MemKey.Binding(name), name.charAt(0) == 'z');
                state = state.withMem(new MemKey.Binding(name), b);
                MemKey.BindingOff key = new MemKey.BindingOff(name, bo.byteIndex());
                bindingMap.putIfAbsent(key, name.charAt(0) == 'z');
                return state.withMem(key, value);
            }
        }
        if (value instanceof ValueSlot.Binding b) {
            String name = b.name();
            if ("aval".equals(name)) return state.withRegister(ResourceNode.A, b);
            if ("xval".equals(name)) return state.withRegister(ResourceNode.X, b);
            if ("yval".equals(name)) return state.withRegister(ResourceNode.Y, b);
            if ("zval".equals(name)) return state.withRegister(ResourceNode.Z, b);
            bindingMap.putIfAbsent(new MemKey.Binding(name), name.charAt(0) == 'z');
            return state.withMem(new MemKey.Binding(name), b);
        }
        if (value instanceof ValueSlot.Result r) {
            state = seedInputsForValue(state, r.left(), bindingMap);
            return seedInputsForValue(state, r.right(), bindingMap);
        }
        if (value instanceof ValueSlot.IndexedLoad il) {
            state = seedInputsForValue(state, il.ptr(), bindingMap);
            return seedInputsForValue(state, il.idx(), bindingMap);
        }
        if (value instanceof ValueSlot.WordValue w) {
            state = seedInputsForValue(state, w.lo(), bindingMap);
            return seedInputsForValue(state, w.hi(), bindingMap);
        }
        if (value instanceof ValueSlot.SignExtend sx) {
            return seedInputsForValue(state, sx.operand(), bindingMap);
        }
        if (value instanceof ValueSlot.CompareResult c) {
            state = seedInputsForValue(state, c.left(), bindingMap);
            return seedInputsForValue(state, c.right(), bindingMap);
        }
        if (value instanceof ValueSlot.Shifted sh) {
            return seedInputsForValue(state, sh.operand(), bindingMap);
        }
        if (value instanceof ValueSlot.ShiftedBy sh) {
            state = seedInputsForValue(state, sh.count(), bindingMap);
            return seedInputsForValue(state, sh.operand(), bindingMap);
        }
        if (value instanceof ValueSlot.ByteOf bo) {
            return seedInputsForValue(state, bo.operand(), bindingMap);
        }
        if (value instanceof ValueSlot.StoredIndexed si) {
            state = seedInputsForValue(state, si.ptr(), bindingMap);
            state = seedInputsForValue(state, si.idx(), bindingMap);
            return seedInputsForValue(state, si.value(), bindingMap);
        }
        if (value instanceof ValueSlot.StoredIndexedWide si) {
            state = seedInputsForValue(state, si.ptr(), bindingMap);
            state = seedInputsForValue(state, si.idx(), bindingMap);
            for (ValueSlot byteValue : si.values()) state = seedInputsForValue(state, byteValue, bindingMap);
            return state;
        }
        if (value instanceof ValueSlot.CopiedMemory cm) {
            state = seedInputsForValue(state, cm.dstPtr(), bindingMap);
            state = seedInputsForValue(state, cm.dstIdx(), bindingMap);
            state = seedInputsForValue(state, cm.srcPtr(), bindingMap);
            state = seedInputsForValue(state, cm.srcIdx(), bindingMap);
            return seedInputsForValue(state, cm.count(), bindingMap);
        }
        return state;
    }

    // ------------------------------------------------------------------
    // Object
    // ------------------------------------------------------------------

    @Override
    public String toString() {
        return "FragmentGoal{kind=" + kind + ", start=" + startState + ", goal=" + goalState + ", bindings=" + bindings + "}";
    }
}
