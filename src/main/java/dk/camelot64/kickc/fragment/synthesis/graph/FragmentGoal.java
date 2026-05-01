package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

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
        BYTE_ALU,
        MULTI_BYTE_ASSIGN
    }

    private final Kind kind;
    private final MachineState startState;
    private final MachineState goalState;
    /** binding-name → true if zero-page, false if absolute/constant */
    private final Map<String, Boolean> bindings;
    private final ResourceSet resources;
    private final Cpu65xx cpu;

    private FragmentGoal(Kind kind, MachineState startState, MachineState goalState,
                         Map<String, Boolean> bindings, ResourceSet resources, Cpu65xx cpu) {
        this.kind = kind;
        this.startState = startState;
        this.goalState  = goalState;
        this.bindings   = Collections.unmodifiableMap(new LinkedHashMap<>(bindings));
        this.resources  = resources;
        this.cpu        = cpu;
    }

    // ------------------------------------------------------------------
    // Accessors
    // ------------------------------------------------------------------

    public Kind kind()               { return kind; }
    public MachineState startState() { return startState; }
    public MachineState goalState()  { return goalState; }
    /** All named bindings and their ZP flag. Constant bindings start with {@code 'c'}. */
    public Map<String, Boolean> bindings() { return bindings; }
    public ResourceSet resources()  { return resources; }
    public Cpu65xx cpu()            { return cpu; }

    /**
     * Returns all binding names referenced anywhere in start- or goal-state value slots.
     * Used by the edge provider to know which bindings to generate edges for.
     */
    public Set<String> allBindings() {
        Set<String> result = new LinkedHashSet<>(bindings.keySet());
        return Collections.unmodifiableSet(result);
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
            start = start.withMem(srcBinding, srcValue);
        } else if (srcNode == ResourceNode.C) {
            start = start.withMem(srcBinding, srcValue);  // constants also sit in memSlots as read-only
        } else {
            start = start.withRegister(srcNode, srcValue);
        }

        // Build goal state
        MachineState goal = MachineState.empty();
        if (dstNode == ResourceNode.M) {
            goal = goal.withMem(dstBinding, srcValue);
        } else {
            goal = goal.withRegister(dstNode, srcValue);
        }

        // Collect bindings
        Map<String, Boolean> bindingMap = new LinkedHashMap<>();
        if (srcBinding != null) bindingMap.put(srcBinding, srcBinding.charAt(0) == 'z');
        if (dstBinding != null && !dstBinding.equals(srcBinding))
            bindingMap.put(dstBinding, dstBinding.charAt(0) == 'z');

        return new FragmentGoal(Kind.BYTE_ASSIGN, start, goal, bindingMap, resources, cpu);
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

        MachineState start = MachineState.empty();
        MachineState goal = MachineState.empty();
        Map<String, Boolean> bindingMap = new LinkedHashMap<>();

        int copyWidth = Math.min(dstWidth, srcWidth);
        for (int i = 0; i < copyWidth; i++) {
            String srcByteBinding = FragmentEdgeProvider.bindByteOffset(srcBinding, i);
            String dstByteBinding = FragmentEdgeProvider.bindByteOffset(dstBinding, i);
            ValueSlot srcValue = new ValueSlot.Binding(srcByteBinding);

            start = start.withMem(srcByteBinding, srcValue);
            goal = goal.withMem(dstByteBinding, srcValue);

            bindingMap.put(srcByteBinding, srcConst ? false : srcZp);
            bindingMap.put(dstByteBinding, dstZp);
        }

        if (dstWidth > srcWidth) {
            ValueSlot zero = new ValueSlot.Binding("0");
            start = start.withMem("0", zero);
            bindingMap.put("0", false);
            for (int i = copyWidth; i < dstWidth; i++) {
                String dstByteBinding = FragmentEdgeProvider.bindByteOffset(dstBinding, i);
                goal = goal.withMem(dstByteBinding, zero);
                bindingMap.put(dstByteBinding, dstZp);
            }
        }

        return new FragmentGoal(Kind.MULTI_BYTE_ASSIGN, start, goal, bindingMap, resources, cpu);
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
            goal = goal.withMem(dstBinding, resultValue);
        } else {
            goal = goal.withRegister(dstNode, resultValue);
        }

        Map<String, Boolean> bindingMap = new LinkedHashMap<>();
        if (leftBinding  != null) bindingMap.put(leftBinding,  leftBinding.charAt(0)  == 'z');
        if (rightBinding != null) bindingMap.put(rightBinding, rightBinding.charAt(0) == 'z');
        if (dstBinding   != null && !bindingMap.containsKey(dstBinding))
            bindingMap.put(dstBinding, dstBinding.charAt(0) == 'z');
        // Self-op normalization may produce a "0" goal binding (MINUS/XOR self-op → lda #0)
        if (resultValue instanceof ValueSlot.Binding && ((ValueSlot.Binding) resultValue).name().equals("0")) {
            bindingMap.put("0", false);
            // Also seed the start state so getMem("0") returns Binding("0") rather than UNKNOWN.
            // Without this, the load-immediate edge "lda #0" sets A=UNKNOWN and the goal
            // A=Binding("0") can never be reached, causing the A* solver to loop forever.
            start = start.withMem("0", new ValueSlot.Binding("0"));
        }

        return new FragmentGoal(Kind.BYTE_ALU, start, goal, bindingMap, resources, cpu);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    /**
     * Algebraically normalizes a self-operation result so A* can solve it without
     * needing to understand semantic equivalence at goal-match time.
     * <ul>
     *   <li>PLUS(v, v)  → Result(PLUS, v, v)  — kept; solved by the {@code asl acc} edge.</li>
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
                default: break; // PLUS -> keep as Result (solved by asl acc)
            }
        }
        return new ValueSlot.Result(op, left, right);
    }

    private static ValueSlot slotFor(ResourceNode node, String binding) {
        if (node == ResourceNode.M || node == ResourceNode.C) {
            return new ValueSlot.Binding(binding);
        }
        return new ValueSlot.Binding(node.name().toLowerCase() + "val");
    }

    private static MachineState applySourceSlot(MachineState state, ResourceNode node, String binding, ValueSlot value) {
        if (node == ResourceNode.M || node == ResourceNode.C) {
            return state.withMem(binding, value);
        }
        return state.withRegister(node, value);
    }

    // ------------------------------------------------------------------
    // Object
    // ------------------------------------------------------------------

    @Override
    public String toString() {
        return "FragmentGoal{kind=" + kind + ", start=" + startState + ", goal=" + goalState + ", bindings=" + bindings + "}";
    }
}
