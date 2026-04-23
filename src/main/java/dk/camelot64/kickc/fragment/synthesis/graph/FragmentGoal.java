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
 * </ul>
 */
public final class FragmentGoal {

    private final MachineState startState;
    private final MachineState goalState;
    /** binding-name → true if zero-page, false if absolute/constant */
    private final Map<String, Boolean> bindings;
    private final ResourceSet resources;
    private final Cpu65xx cpu;

    private FragmentGoal(MachineState startState, MachineState goalState,
                         Map<String, Boolean> bindings, ResourceSet resources, Cpu65xx cpu) {
        this.startState = startState;
        this.goalState  = goalState;
        this.bindings   = Collections.unmodifiableMap(new LinkedHashMap<>(bindings));
        this.resources  = resources;
        this.cpu        = cpu;
    }

    // ------------------------------------------------------------------
    // Accessors
    // ------------------------------------------------------------------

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

        return new FragmentGoal(start, goal, bindingMap, resources, cpu);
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
        ValueSlot resultValue = new ValueSlot.Result(aluOp, leftValue, rightValue);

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

        return new FragmentGoal(start, goal, bindingMap, resources, cpu);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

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
        return "FragmentGoal{start=" + startState + ", goal=" + goalState + ", bindings=" + bindings + "}";
    }
}
