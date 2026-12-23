package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentGeneratorLocation;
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
        MULTI_BYTE_COMPOSE,
        MULTI_BYTE_SHIFT,
        MULTI_BYTE_INC_DEC,
        MULTI_BYTE_COMPARE_BRANCH
    }

    public sealed interface GoalSpec permits MultiByteComposeSpec, MultiByteAluSpec, MultiByteShiftSpec, MultiByteIncDecSpec, MultiByteCompareBranchSpec, MemcpySpec {
    }

    /** Parts in low-to-high order. A nonnegative offset replaces a slice of the first input. */
    public record MultiByteComposeSpec(WideOperand dst, List<WideOperand> sources, int offset, int width) implements GoalSpec {
        public MultiByteComposeSpec {
            sources = List.copyOf(sources);
            if (width < 1 || offset < -1 || sources.isEmpty() || (offset < 0
                    ? width * sources.size() > dst.width()
                    : sources.size() != 2 || offset + width > dst.width()))
                throw new IllegalArgumentException("Invalid composition width");
        }
    }

    public record MultiByteAluSpec(WideOperand dst, WideOperand left, WideOperand right,
                                   AluOp aluOp) implements GoalSpec {}

    public record MultiByteShiftSpec(WideOperand dst, WideOperand source, ValueSlot count,
                                     ShiftOp shift) implements GoalSpec {}

    public record MultiByteIncDecSpec(WideOperand dst, WideOperand source, boolean increment) implements GoalSpec {}

    public record MultiByteCompareBranchSpec(WideOperand left, WideOperand right, String compareOp)
            implements GoalSpec {
        public boolean signed() { return left.signed() && right.signed(); }
        public int width() { return Math.max(left.width(), right.width()); }
    }

    private final Kind kind;
    private final MachineState startState;
    private final MachineState goalState;
    /** binding-key → true if zero-page, false if absolute/constant */
    private final Map<MemKey, Boolean> bindings;
    private final ResourceSet resources;
    private final Cpu65xx cpu;
    private final GoalSpec goalSpec;
    private final FragmentAddresses addresses;
    private final ConsumerRequirement.Use consumer;
    private final ProducerRegistry.Index producerIndex;

    ProducerRegistry.Index producerIndex() { return producerIndex; }

    private FragmentGoal(Kind kind, MachineState startState, MachineState goalState,
                         Map<MemKey, Boolean> bindings, ResourceSet resources, Cpu65xx cpu,
                         GoalSpec goalSpec) {
        this(kind, startState, goalState, bindings, resources, cpu, goalSpec, FragmentAddresses.UNKNOWN, null);
    }

    private FragmentGoal(Kind kind, MachineState startState, MachineState goalState,
                         Map<MemKey, Boolean> bindings, ResourceSet resources, Cpu65xx cpu,
                         GoalSpec goalSpec, FragmentAddresses addresses, ConsumerRequirement.Use consumer) {
        this.consumer = consumer;
        this.addresses = addresses;
        this.kind = kind;
        this.startState = startState;
        this.goalState  = goalState;
        this.bindings   = Collections.unmodifiableMap(new LinkedHashMap<>(bindings));
        this.resources  = resources;
        this.cpu        = cpu;
        this.goalSpec   = goalSpec;
        this.producerIndex = new ProducerRegistry.Index(goalState);
    }

    // ------------------------------------------------------------------
    // Accessors
    // ------------------------------------------------------------------

    /** Continue from proven status facts or require specific flag outputs. */
    public FragmentGoal withFlags(FlagState input, FlagState output) {
        return new FragmentGoal(kind, startState.withFlags(input), goalState.withFlags(output),
                bindings, resources, cpu, goalSpec, addresses, consumer);
    }

    public FragmentGoal withAddresses(FragmentAddresses locations) {
        if (addresses.equals(locations)) return this;
        return new FragmentGoal(kind, startState, goalState, bindings, resources, cpu, goalSpec, locations, consumer);
    }

    /** A preference must never change the input or output contract of the fragment. */
    public FragmentGoal withConsumer(ConsumerRequirement preference) {
        var use = preference == null ? null : preference.bind(this);
        if (use == consumer) return this;
        return new FragmentGoal(kind, startState, goalState, bindings, resources, cpu, goalSpec, addresses, use);
    }

    ConsumerRequirement.Use consumer() { return consumer; }

    FragmentAddresses addresses() { return addresses; }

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
        return byteAssignValue(dstNode, dstBinding, slotFor(srcNode, srcBinding), resources, cpu);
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
        Inputs inputs = new Inputs();
        MachineState target = MachineState.empty();
        int[] priorities = new int[dstByteValues.size()];
        for (int i = 0; i < priorities.length; i++)
            priorities[i] = inputs.bytePriority(dstByteValues.get(i), dstBinding);
        // Keep byte order stable within each priority.
        for (int priority = 0; priority <= 2; priority++) {
            for (int i = 0; i < priorities.length; i++) {
                if (priorities[i] != priority) continue;
                MemKey.BindingOff key = new MemKey.BindingOff(dstBinding, i);
                target = target.withMem(key, dstByteValues.get(i));
                inputs.bindings.put(key, dstZp);
            }
        }
        return new FragmentGoal(Kind.MULTI_BYTE_ASSIGN, inputs.start, target, inputs.bindings, resources, cpu, null);
    }

    public static FragmentGoal multiByteAlu(
            String dstBinding, boolean dstZp,
            String leftBinding, boolean leftZp,
            String rightBinding, boolean rightZp, boolean rightConst,
            int width, AluOp aluOp,
            ResourceSet resources, Cpu65xx cpu) {

        return multiByteAlu(WideOperand.named(dstBinding, dstZp, false, width, false),
                WideOperand.named(leftBinding, leftZp, BindingRules.isConstantBinding(leftBinding), width, false),
                WideOperand.named(rightBinding, rightZp, rightConst, width, false),
                aluOp, resources, cpu);
    }

    public static FragmentGoal multiByteAlu(WideOperand dst, WideOperand left, WideOperand right,
                                             AluOp op, ResourceSet resources, Cpu65xx cpu) {
        Inputs inputs = new Inputs();
        inputs.wide(left);
        inputs.wide(right);
        return wideResult(Kind.MULTI_BYTE_ALU, dst, inputs, new MultiByteAluSpec(dst, left, right, op),
                resources, cpu);
    }

    public static FragmentGoal multiByteShift(
            String dstBinding, boolean dstZp,
            String srcBinding, boolean srcZp,
            int width, int count,
            boolean left, boolean signed,
            ResourceSet resources, Cpu65xx cpu) {

        return multiByteShift(WideOperand.named(dstBinding, dstZp, false, width, false),
                WideOperand.named(srcBinding, srcZp, false, width, signed), new ValueSlot.Const(count),
                left ? ShiftOp.ASL : signed ? ShiftOp.ASR : ShiftOp.LSR, resources, cpu);
    }

    public static FragmentGoal multiByteShift(WideOperand dst, WideOperand source, ValueSlot count,
                                               ShiftOp shift, ResourceSet resources, Cpu65xx cpu) {
        Inputs inputs = new Inputs(count);
        inputs.wide(source);
        return wideResult(Kind.MULTI_BYTE_SHIFT, dst, inputs, new MultiByteShiftSpec(dst, source, count, shift),
                resources, cpu);
    }

    public static FragmentGoal multiByteCompose(WideOperand dst, List<WideOperand> sources, int offset,
                                                int width, ResourceSet resources, Cpu65xx cpu) {
        Inputs inputs = new Inputs();
        sources.forEach(inputs::wide);
        return wideResult(Kind.MULTI_BYTE_COMPOSE, dst, inputs,
                new MultiByteComposeSpec(dst, sources, offset, width), resources, cpu);
    }

    private static FragmentGoal wideResult(Kind kind, WideOperand dst, Inputs inputs, GoalSpec spec,
                                           ResourceSet resources, Cpu65xx cpu) {
        if (dst.indexed()) inputs.wide(dst);
        MachineState target = MachineState.empty();
        for (int i = 0; i < dst.width(); i++) {
            MemKey key = dst.value() instanceof ValueSlot.IndexedLoad load
                    ? new MemKey.Indirect(load, i) : new MemKey.BindingOff(dst.binding(), i);
            if (!dst.indexed()) inputs.bindings.put(key, dst.zp());
            target = target.withMem(key, wideGoalPlaceholder(kind.name(), key.slotName(), i));
        }
        return new FragmentGoal(kind, inputs.start, target, inputs.bindings, resources, cpu, spec);
    }

    public static FragmentGoal multiByteIncDec(
            String dstBinding, boolean dstZp,
            String srcBinding, boolean srcZp,
            int width,
            boolean increment,
            ResourceSet resources, Cpu65xx cpu) {

        return multiByteIncDec(WideOperand.named(dstBinding, dstZp, false, width, false),
                WideOperand.named(srcBinding, srcZp, false, width, false), increment, resources, cpu);
    }

    public static FragmentGoal multiByteIncDec(WideOperand dst, WideOperand src, boolean increment,
                                              ResourceSet resources, Cpu65xx cpu) {
        Inputs inputs = new Inputs();
        inputs.wide(src);
        return wideResult(Kind.MULTI_BYTE_INC_DEC, dst, inputs, new MultiByteIncDecSpec(dst, src, increment),
                resources, cpu);
    }

    public static FragmentGoal multiByteCompareBranch(
            String leftBinding, boolean leftZp,
            String rightBinding, boolean rightZp, boolean rightConst,
            int width, String compareOp, boolean signed,
            dk.camelot64.kickc.fragment.microop.BranchCond cond,
            ResourceSet resources, Cpu65xx cpu) {
        return multiByteCompareBranch(leftBinding, leftZp, rightBinding, rightZp, rightConst, width,
                compareOp, signed, signed, cond, resources, cpu);
    }

    public static FragmentGoal multiByteCompareBranch(
            String leftBinding, boolean leftZp, String rightBinding, boolean rightZp, boolean rightConst,
            int width, String compareOp, boolean leftSigned, boolean rightSigned,
            dk.camelot64.kickc.fragment.microop.BranchCond cond, ResourceSet resources, Cpu65xx cpu) {
        return multiByteCompareBranch(
                WideOperand.named(leftBinding, leftZp, BindingRules.isConstantBinding(leftBinding), width, leftSigned),
                WideOperand.named(rightBinding, rightZp, rightConst, width, rightSigned), compareOp, cond, resources, cpu);
    }

    public static FragmentGoal multiByteCompareBranch(WideOperand left, WideOperand right, String compareOp,
            dk.camelot64.kickc.fragment.microop.BranchCond cond, ResourceSet resources, Cpu65xx cpu) {
        Inputs inputs = new Inputs();
        inputs.wide(left);
        inputs.wide(right);
        MachineState target = MachineState.empty().withRegister(ResourceNode.A, new ValueSlot.BranchTaken(cond));
        return new FragmentGoal(Kind.MULTI_BYTE_COMPARE_BRANCH, inputs.start, target, inputs.bindings,
                resources, cpu, new MultiByteCompareBranchSpec(left, right, compareOp));
    }

    /** A scalar Boolean result with the same per-operand width and signedness as a wide branch. */
    public static FragmentGoal multiByteCompareValue(ResourceNode dst, String binding, WideOperand left,
            WideOperand right, String compareOp, ResourceSet resources, Cpu65xx cpu) {
        Inputs inputs = new Inputs();
        inputs.wide(left);
        inputs.wide(right);
        var spec = new MultiByteCompareBranchSpec(left, right, compareOp);
        var value = new ValueSlot.CompareResult(compareOp, left.value(), right.value(), spec.signed());
        var target = setDestination(MachineState.empty(), inputs.bindings, dst, binding, value);
        return new FragmentGoal(Kind.BYTE_ASSIGN, inputs.start, target, inputs.bindings, resources, cpu, spec);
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
     * Creates a byte-assign goal directly from a structural {@link ValueSlot} source tree.
     */
    public static FragmentGoal byteAssignValue(
            ResourceNode dstNode,
            String dstBinding,
            ValueSlot srcValue,
            ResourceSet resources,
            Cpu65xx cpu) {
        return scalar(Kind.BYTE_ASSIGN, dstNode, dstBinding, srcValue, resources, cpu, null, srcValue);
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
        Inputs inputs = new Inputs(firstValue, secondValue);
        MachineState target = setDestination(MachineState.empty(), inputs.bindings, firstDstNode, firstDstBinding, firstValue);
        target = setDestination(target, inputs.bindings, secondDstNode, secondDstBinding, secondValue);
        return new FragmentGoal(Kind.BYTE_ASSIGN, inputs.start, target, inputs.bindings, resources, cpu, null);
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
        ValueSlot.CompareResult compareResult = new ValueSlot.CompareResult(compareOp, leftValue, rightValue, signed);
        Inputs inputs = new Inputs(compareResult);
        MachineState goal = MachineState.empty()
                .withRegister(ResourceNode.B, compareResult)
                .withRegister(ResourceNode.A, new ValueSlot.BranchTaken(cond));
        return new FragmentGoal(Kind.BYTE_COMPARE_BRANCH, inputs.start, goal, inputs.bindings, resources, cpu, null);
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
            ValueSlot pointerValue,
            ValueSlot indexValue,
            RegisterId indexReg,
            ValueSlot storedValue,
            ResourceSet resources,
            Cpu65xx cpu) {
        return memoryEffect(scratchPtrSlot, indexReg, new ValueSlot.StoredIndexed(pointerValue, indexValue, storedValue),
                resources, cpu, null);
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
        ValueSlot copy = new ValueSlot.CopiedMemory(dstPointerValue, dstIndexValue, srcPointerValue, srcIndexValue, countValue);
        return memoryEffect(dstScratchPtrSlot, indexReg, copy, resources, cpu,
                new MemcpySpec(dstScratchPtrSlot, srcScratchPtrSlot, indexReg));
    }

    /** Spec record carrying memcpy-specific scratch pointer allocation for the edge emitter. */
    public record MemcpySpec(ScratchSlot dstScratchPtr, ScratchSlot srcScratchPtr, RegisterId indexReg) implements GoalSpec {}

    /** The destination key carries the only scratch pointer needed for a zero fill. */
    public static FragmentGoal memsetIndirectIndexedViaScratch(ScratchSlot dst, RegisterId index,
            ValueSlot pointer, ValueSlot offset, ValueSlot count, ResourceSet resources, Cpu65xx cpu) {
        return memoryEffect(dst, index, new ValueSlot.FilledMemory(pointer, offset, count), resources, cpu, null);
    }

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
        return byteShiftValue(dstNode, dstBinding, shiftOp, count, slotFor(srcNode, srcBinding), resources, cpu);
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
        if (count < 0 || unresolved(srcValue)) return null;
        if (count == 0) return byteAssignValue(dstNode, dstBinding, srcValue, resources, cpu);
        ValueSlot shift = new ValueSlot.Shifted(shiftOp, count, srcValue);
        return scalar(Kind.BYTE_SHIFT, dstNode, dstBinding, shift, resources, cpu, null, srcValue);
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
        if (unresolved(srcValue) || unresolved(countValue)) return null;
        ValueSlot shift = new ValueSlot.ShiftedBy(shiftOp, countValue, srcValue);
        return scalar(Kind.BYTE_SHIFT, dstNode, dstBinding, shift, resources, cpu, null, countValue, srcValue);
    }

    /** Unknown matches an unconstrained machine slot. It can never supply an input to a shift. */
    private static boolean unresolved(ValueSlot input) {
        return input == null || ValueSlot.isSubterm(ValueSlot.UNKNOWN, input);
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
        return byteAluValue(dstNode, dstBinding, aluOp, slotFor(leftNode, leftBinding), slotFor(rightNode, rightBinding),
                resources, cpu);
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
        return scalar(Kind.BYTE_ALU, dstNode, dstBinding, aluOp.goal(leftValue, rightValue),
                resources, cpu, null, leftValue, rightValue);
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
        return expr == null ? ValueSlot.UNKNOWN : expr.accept(VALUE_READER);
    }

    private static final AsmFragmentSignatureExpr.Visitor<ValueSlot> VALUE_READER =
        new AsmFragmentSignatureExpr.BaseVisitor<>() {
            @Override
            protected ValueSlot defaultVisit(AsmFragmentSignatureExpr unsupported) {
                // Memory effects and unsupported expressions are not scalar operands.
                return ValueSlot.UNKNOWN;
            }

            @Override
            public ValueSlot visitDerefIdx(AsmFragmentSignatureExpr.DerefIdx e) {
                return indexedRead(e.getPointer(), valueSlotFromExpr(e.getIndex()));
            }

            @Override
            public ValueSlot visitDerefSimple(AsmFragmentSignatureExpr.DerefSimple e) {
                // Stage 2: simple dereference is normalized to indexed load with constant 0 index.
                return indexedRead(e.getPointer(), new ValueSlot.Const(0));
            }

            @Override
            public ValueSlot visitNumber(AsmFragmentSignatureExpr.Number e) {
                return new ValueSlot.Const(e.getNumber().getInteger().intValue());
            }

            @Override
            public ValueSlot visitVariable(AsmFragmentSignatureExpr.Variable e) {
                String var = e.getName();
                var location = AsmFragmentGeneratorLocation.fromSignatureVar(var);
                if (location != null && location.isRegister()) return slotFor(location.destination(), null);
                Matcher m = BINDING_SUFFIX.matcher(var);
                if (m.matches()) return new ValueSlot.Binding(m.group(1));
                return new ValueSlot.Binding(var);
            }

            @Override
            public ValueSlot visitBinary(AsmFragmentSignatureExpr.Binary e) {
                AluOp aluOp = AluOp.fromOperator(e.getOperator());
                if (aluOp == null) return ValueSlot.UNKNOWN;
                return aluOp.goal(valueSlotFromExpr(e.getLeft()), valueSlotFromExpr(e.getRight()));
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
                if (e.getOperator() == Operators.ADDRESS_OF && AsmFragmentSignatureExpr.unwrapPar(e.getOperand()) instanceof AsmFragmentSignatureExpr.DerefSimple derefSimple) {
                    ValueSlot pointer = addressWord(derefSimple.getPointer());
                    return pointer == null ? ValueSlot.UNKNOWN : pointer;
                }
                if (e.getOperator() == Operators.INCREMENT) {
                    return AluOp.PLUS.goal(operand, new ValueSlot.Const(1));
                }
                if (e.getOperator() == Operators.DECREMENT) {
                    return AluOp.MINUS.goal(operand, new ValueSlot.Const(1));
                }
                if (e.getOperator() == Operators.BOOL_NOT) {
                    return AluOp.XOR.goal(operand, new ValueSlot.Const(0xff));
                }
                if (e.getOperator() == Operators.LOGIC_NOT) {
                    return new ValueSlot.CompareResult("EQ", operand, new ValueSlot.Const(0), false);
                }
                if (e.getOperator() == Operators.NEG) {
                    return AluOp.MINUS.goal(new ValueSlot.Const(0), operand);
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
        };

    /** A pointer variable already denotes its address. Each explicit * reads through it once. */
    private static ValueSlot indexedRead(AsmFragmentSignatureExpr pointer, ValueSlot index) {
        ValueSlot address = readAddress(pointer);
        if (address instanceof ValueSlot.Unknown || index instanceof ValueSlot.Unknown) return ValueSlot.UNKNOWN;
        return new ValueSlot.IndexedLoad(address, index);
    }

    /** Store/copy goals represent the address as a word. Read through only explicit dereferences. */
    public static ValueSlot addressWord(AsmFragmentSignatureExpr expr) {
        ValueSlot address = readAddress(expr);
        if (address instanceof ValueSlot.Binding)
            return new ValueSlot.WordValue(new ValueSlot.ByteOf(address, 0), new ValueSlot.ByteOf(address, 1));
        return address instanceof ValueSlot.WordValue ? address : null;
    }

    private static ValueSlot readAddress(AsmFragmentSignatureExpr expr) {
        expr = AsmFragmentSignatureExpr.unwrapPar(expr);
        if (expr instanceof AsmFragmentSignatureExpr.Variable) return valueSlotFromExpr(expr);
        if (expr instanceof AsmFragmentSignatureExpr.DerefSimple deref)
            return readWord(readAddress(deref.getPointer()), new ValueSlot.Const(0));
        if (expr instanceof AsmFragmentSignatureExpr.DerefIdx deref)
            return readWord(readAddress(deref.getPointer()), valueSlotFromExpr(deref.getIndex()));
        return ValueSlot.UNKNOWN;
    }

    private static ValueSlot readWord(ValueSlot base, ValueSlot offset) {
        if (base instanceof ValueSlot.Unknown || offset instanceof ValueSlot.Unknown) return ValueSlot.UNKNOWN;
        return new ValueSlot.WordValue(new ValueSlot.IndexedLoad(base, offset),
                new ValueSlot.IndexedLoad(base, ValueSlotAlgebra.applyDelta(offset, 1)));
    }

    private static int parseCount(String asmOp, String prefix) {
        try {
            String tail = asmOp.substring(prefix.length());
            return tail.isEmpty() ? 1 : Integer.parseInt(tail);
        } catch (Exception ignored) {
            return 1;
        }
    }


    /**
     * Converts a parsed signature expression into a structural pointer-word value.
     *
     * <p>This is the shared nested-pointer vocabulary used by indexed/deref goal builders.
     */
    public static ValueSlot pointerWordValueFromExpr(AsmFragmentSignatureExpr expr) {
        expr = AsmFragmentSignatureExpr.unwrapPar(expr);
        if (expr instanceof AsmFragmentSignatureExpr.Variable variable) {
            ValueSlot base = valueSlotFromExpr(expr);
            if (base instanceof ValueSlot.Unknown) return null;
            String name = variable.getName();
            if (name != null && name.startsWith("q")) {
                // q-prefix = pointer-to-pointer: bytes are loaded via indexed dereference
                return new ValueSlot.WordValue(
                        new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)),
                        new ValueSlot.IndexedLoad(base, new ValueSlot.Const(1)));
            }
            return new ValueSlot.WordValue(new ValueSlot.ByteOf(base, 0), new ValueSlot.ByteOf(base, 1));
        }
        if (expr instanceof AsmFragmentSignatureExpr.DerefSimple derefSimple) {
            ValueSlot base = pointerWordValueFromExpr(derefSimple.getPointer());
            return base == null ? null : readWord(base, new ValueSlot.Const(0));
        }
        if (expr instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx) {
            ValueSlot basePointer = pointerWordValueFromExpr(derefIdx.getPointer());
            ValueSlot indexValue = valueSlotFromExpr(derefIdx.getIndex());
            if (basePointer == null || indexValue instanceof ValueSlot.Unknown) return null;
            return readWord(basePointer, indexValue);
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static ValueSlot slotFor(ResourceNode node, String binding) {
        if (node == ResourceNode.M || node == ResourceNode.C) {
            return new ValueSlot.Binding(binding);
        }
        return new ValueSlot.Binding(node.inputBinding());
    }

    private static MachineState setDestination(MachineState target, Map<MemKey, Boolean> bindings,
                                               ResourceNode dst, String name, ValueSlot value) {
        if (dst != ResourceNode.M) return target.withRegister(dst, value);
        MemKey.Binding key = new MemKey.Binding(name);
        bindings.putIfAbsent(key, name.charAt(0) == 'z');
        return target.withMem(key, value);
    }

    private static FragmentGoal scalar(Kind kind, ResourceNode dst, String name, ValueSlot result,
                                       ResourceSet resources, Cpu65xx cpu, GoalSpec spec, ValueSlot... sources) {
        Inputs inputs = new Inputs(sources);
        MachineState target = setDestination(MachineState.empty(), inputs.bindings, dst, name, result);
        // Normalizing a self-subtraction or self-XOR introduces an extra zero binding.
        if (kind == Kind.BYTE_ALU && result instanceof ValueSlot.Binding b && b.name().equals("0"))
            inputs.walk(b, null);
        return new FragmentGoal(kind, inputs.start, target, inputs.bindings, resources, cpu, spec);
    }

    public static FragmentGoal stackTransfer(ValueSlot.StackTransfer transfer, Cpu65xx cpu) {
        Inputs inputs = new Inputs(transfer);
        MachineState target = MachineState.empty().withMem(MemKey.StackFrame.INSTANCE, transfer);
        return new FragmentGoal(Kind.BYTE_ASSIGN, inputs.start, target, inputs.bindings,
                ResourceSetFactory.from(cpu), cpu, null);
    }

    private static FragmentGoal memoryEffect(ScratchSlot pointer, RegisterId index, ValueSlot effect,
                                             ResourceSet resources, Cpu65xx cpu, GoalSpec spec) {
        Inputs inputs = new Inputs(effect);
        MachineState target = MachineState.empty().withMem(new MemKey.ScratchPtrIndexed(pointer, index), effect);
        return new FragmentGoal(Kind.BYTE_ASSIGN, inputs.start, target, inputs.bindings, resources, cpu, spec);
    }

    /** Seed each distinct register, binding and byte alias once, in expression order. */
    private static final class Inputs implements ValueSlot.Visitor<String> {
        private MachineState start = MachineState.empty();
        private final Map<MemKey, Boolean> bindings = new LinkedHashMap<>();
        private boolean readsDestination;

        Inputs(ValueSlot... sources) {
            for (ValueSlot source : sources) walk(source, null);
        }

        @Override public Step enter(ValueSlot value, String destination) {
            ValueSlot.ByteOf part = value instanceof ValueSlot.ByteOf byteOf ? byteOf : null;
            if (!((part == null ? value : part.operand()) instanceof ValueSlot.Binding source)) return Step.DESCEND;
            String name = source.name();
            if (destination != null && (name.equals(destination) || name.startsWith(destination + "+")))
                readsDestination = true;
            ResourceNode register = registerFor(name);
            if (register != null) {
                if (start.get(register) instanceof ValueSlot.Unknown) start = start.withRegister(register, source);
            } else {
                boolean zp = name.charAt(0) == 'z';
                seed(new MemKey.Binding(name), source, zp);
                if (part != null) seed(new MemKey.BindingOff(name, part.byteIndex()), part, zp);
            }
            return Step.SKIP;
        }

        /** Seed only the bytes read before promotion. An indexed source needs a pointer and its index. */
        private void wide(WideOperand operand) {
            if (operand.value() instanceof ValueSlot.IndexedLoad read) {
                walk(read.idx(), null);
                if (read.ptr() instanceof ValueSlot.WordValue pair && pair.lo() instanceof ValueSlot.IndexedLoad inner)
                    wide(new WideOperand(inner, 2, false, 0));
                else wide(new WideOperand(read.ptr(), 2, false, 0));
            } else if (operand.register() != null) {
                walk(operand.value(), null);
            } else {
                seed(new MemKey.Binding(operand.binding()), operand.value(), operand.zp());
                for (int i = operand.offset(); i < operand.offset() + operand.width(); i++)
                    seed(new MemKey.BindingOff(operand.binding(), i), new ValueSlot.ByteOf(operand.value(), i), operand.zp());
            }
        }

        private void seed(MemKey key, ValueSlot value, boolean zp) {
            if (bindings.putIfAbsent(key, zp) == null) start = start.withMem(key, value);
        }

        private static ResourceNode registerFor(String name) {
            RegisterId reg = ProducerRegistry.INPUT_REGISTERS.get(name);
            return reg == null ? null : FragmentTransitions.node(reg);
        }

        /** Use A first, then other registers and reads of the destination before overwriting it. */
        int bytePriority(ValueSlot value, String destination) {
            readsDestination = false;
            walk(value, destination);
            if (value instanceof ValueSlot.Binding b) {
                ResourceNode register = registerFor(b.name());
                if (register == ResourceNode.A) return 0;
                return register == null ? 2 : 1;
            }
            return readsDestination ? 1 : 2;
        }
    }

    // ------------------------------------------------------------------
    // Object
    // ------------------------------------------------------------------

    @Override
    public String toString() {
        return "FragmentGoal{kind=" + kind + ", start=" + startState + ", goal=" + goalState + ", bindings=" + bindings + "}";
    }
}
