package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.ScratchSlot;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable snapshot of CPU state used as nodes in the {@link FragmentAStarSolver} graph.
 *
 * <p>Tracks:
 * <ul>
 *   <li>Register values ({@link ResourceNode#A}, {@link ResourceNode#X}, {@link ResourceNode#Y},
 *       {@link ResourceNode#Z}, {@link ResourceNode#B}) as {@link ValueSlot}s.</li>
 *   <li>Memory-slot values keyed by typed {@link MemKey} values.</li>
 *   <li>The carry flag as a {@link CarryState}.</li>
 * </ul>
 */
public final class MachineState {

    // Canonical 1-byte scratch slots used by legacy String compatibility keys ($s0/$s1/$s2).
    private static final ScratchSlot SCRATCH_SLOT_0 = new ScratchSlot(0, 1);
    private static final ScratchSlot SCRATCH_SLOT_1 = new ScratchSlot(1, 1);
    private static final ScratchSlot SCRATCH_SLOT_2 = new ScratchSlot(2, 1);

    private static final MemKey.Scratch SCRATCH_KEY_0 = new MemKey.Scratch(SCRATCH_SLOT_0);
    private static final MemKey.Scratch SCRATCH_KEY_1 = new MemKey.Scratch(SCRATCH_SLOT_1);
    private static final MemKey.Scratch SCRATCH_KEY_2 = new MemKey.Scratch(SCRATCH_SLOT_2);

    private final Map<ResourceNode, ValueSlot> registers;
    private final Map<MemKey, ValueSlot> memSlots;
    private final CarryState carry;

    private MachineState(Map<ResourceNode, ValueSlot> registers, Map<MemKey, ValueSlot> memSlots, CarryState carry) {
        EnumMap<ResourceNode, ValueSlot> registerCopy = new EnumMap<>(ResourceNode.class);
        registerCopy.putAll(registers);
        this.registers = Collections.unmodifiableMap(registerCopy);
        this.memSlots  = Collections.unmodifiableMap(new LinkedHashMap<>(memSlots));
        this.carry     = carry;
    }

    // ------------------------------------------------------------------
    // Factory
    // ------------------------------------------------------------------

    /** Creates an empty state: all registers unknown, carry unknown, and scratch slots pre-seeded. */
    public static MachineState empty() {
        LinkedHashMap<MemKey, ValueSlot> mem = new LinkedHashMap<>();
        mem.put(SCRATCH_KEY_0, ValueSlot.UNKNOWN);
        mem.put(SCRATCH_KEY_1, ValueSlot.UNKNOWN);
        mem.put(SCRATCH_KEY_2, ValueSlot.UNKNOWN);
        return new MachineState(new EnumMap<>(ResourceNode.class), mem, CarryState.UNKNOWN);
    }

    // ------------------------------------------------------------------
    // Accessors
    // ------------------------------------------------------------------

    /** Returns the value slot for a register, or {@link ValueSlot#UNKNOWN} if unset. */
    public ValueSlot get(ResourceNode reg) {
        return registers.getOrDefault(reg, ValueSlot.UNKNOWN);
    }

    /** Returns the value slot for a typed memory key, or {@link ValueSlot#UNKNOWN} if unset. */
    public ValueSlot getMem(MemKey key) {
        return memSlots.getOrDefault(key, ValueSlot.UNKNOWN);
    }


    /** Returns typed memory keys currently tracked by this state. */
    public java.util.Set<MemKey> memKeys() {
        return Collections.unmodifiableSet(memSlots.keySet());
    }


    /** Returns the carry state. */
    public CarryState carry() {
        return carry;
    }

    /**
     * Returns {@code true} if any value currently tracked in this state (registers or memory slots)
     * contains a {@link ValueSlot.Shifted} node with the given {@code op} and exactly {@code operand}
     * as its inner operand — regardless of the shift count.
     *
     * <p>Used by shift-edge preconditions to enforce a <em>relevance filter</em> analogous to the
     * one on indexed-load edges: a shift edge is only fired when the goal actually needs a
     * {@code Shifted(op, k, operand)} value, preventing A* from exploring unbounded shift chains
     * on operands that can never satisfy the goal.
     */
    public boolean containsMatchingShifted(ShiftOp op, ValueSlot operand) {
        for (ValueSlot v : registers.values()) {
            if (containsMatchingShiftedSubterm(op, operand, v)) return true;
        }
        for (ValueSlot v : memSlots.values()) {
            if (containsMatchingShiftedSubterm(op, operand, v)) return true;
        }
        return false;
    }

    /** Recursive helper for {@link #containsMatchingShifted}. */
    private static boolean containsMatchingShiftedSubterm(ShiftOp op, ValueSlot operand, ValueSlot tree) {
        if (tree instanceof ValueSlot.Shifted s && s.op() == op && s.operand().equals(operand))
            return true;
        if (tree instanceof ValueSlot.Result r)
            return containsMatchingShiftedSubterm(op, operand, r.left())
                    || containsMatchingShiftedSubterm(op, operand, r.right());
        if (tree instanceof ValueSlot.Shifted s)          // different op or different operand — recurse
            return containsMatchingShiftedSubterm(op, operand, s.operand());
        if (tree instanceof ValueSlot.IndexedLoad il)
            return containsMatchingShiftedSubterm(op, operand, il.ptr())
                    || containsMatchingShiftedSubterm(op, operand, il.idx());
        if (tree instanceof ValueSlot.WordValue w)
            return containsMatchingShiftedSubterm(op, operand, w.lo())
                    || containsMatchingShiftedSubterm(op, operand, w.hi());
        if (tree instanceof ValueSlot.CompareResult c)
            return containsMatchingShiftedSubterm(op, operand, c.left())
                    || containsMatchingShiftedSubterm(op, operand, c.right());
        if (tree instanceof ValueSlot.ByteOf bo)
            return containsMatchingShiftedSubterm(op, operand, bo.operand());
        return false;
    }

    /**
     * Returns {@code true} if {@code candidate} appears as a sub-term inside any value currently
     * tracked in this state (registers or memory slots).
     *
     * <p>Used by indexed-load edge preconditions to enforce a <em>relevance filter</em>: an
     * indexed-load edge is only fired when the {@link ValueSlot.IndexedLoad} value it would produce
     * is actually needed somewhere in the goal state — preventing infinite nesting of load values.
     */
    public boolean containsSubterm(ValueSlot candidate) {
        for (ValueSlot v : registers.values()) {
            if (ValueSlot.isSubterm(candidate, v)) return true;
        }
        for (ValueSlot v : memSlots.values()) {
            if (ValueSlot.isSubterm(candidate, v)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Derived states
    // ------------------------------------------------------------------

    /** Returns a new state with the given register set to the given slot.
     *  Setting a register to {@link ValueSlot#UNKNOWN} is equivalent to clearing it
     *  (removes the entry), so semantically-identical states always compare equal. */
    public MachineState withRegister(ResourceNode reg, ValueSlot value) {
        Map<ResourceNode, ValueSlot> next = new EnumMap<>(ResourceNode.class);
        next.putAll(registers);
        if (value instanceof ValueSlot.Unknown) {
            next.remove(reg);
        } else {
            next.put(reg, value);
        }
        return new MachineState(next, memSlots, carry);
    }

    /** Returns a new state with the given memory key set to the given slot. */
    public MachineState withMem(MemKey key, ValueSlot value) {
        Map<MemKey, ValueSlot> next = new LinkedHashMap<>(memSlots);
        if (value instanceof ValueSlot.Unknown) {
            if (isCanonicalScratchKey(key)) {
                next.put(key, ValueSlot.UNKNOWN);
            } else {
                next.remove(key);
            }
        } else {
            next.put(key, value);
        }
        return new MachineState(registers, next, carry);
    }


    /** Returns a new state with a modified carry flag. */
    public MachineState withCarry(CarryState newCarry) {
        return new MachineState(registers, memSlots, newCarry);
    }

    private static boolean isCanonicalScratchKey(MemKey key) {
        return SCRATCH_KEY_0.equals(key) || SCRATCH_KEY_1.equals(key) || SCRATCH_KEY_2.equals(key);
    }

    // ------------------------------------------------------------------
    // Goal checking
    // ------------------------------------------------------------------

    /**
     * Returns {@code true} if this state satisfies every non-{@link ValueSlot.Unknown} constraint in
     * {@code goal}. Carry is checked via {@link CarryState#matches}.
     */
    public boolean satisfies(MachineState goal) {
        for (Map.Entry<ResourceNode, ValueSlot> entry : goal.registers.entrySet()) {
            if (!get(entry.getKey()).matches(entry.getValue())) return false;
        }
        for (Map.Entry<MemKey, ValueSlot> entry : goal.memSlots.entrySet()) {
            if (!getMem(entry.getKey()).matches(entry.getValue())) return false;
        }
        return carry.matches(goal.carry);
    }

    /**
     * Returns the number of goal constraints this state already satisfies.
     * Used as a tiebreaker in A*: states closer to the goal are preferred when
     * byte costs are equal.
     */
    public int goalProgress(MachineState goal) {
        int count = 0;
        for (Map.Entry<ResourceNode, ValueSlot> entry : goal.registers.entrySet()) {
            if (!(entry.getValue() instanceof ValueSlot.Unknown) && get(entry.getKey()).equals(entry.getValue())) count++;
        }
        for (Map.Entry<MemKey, ValueSlot> entry : goal.memSlots.entrySet()) {
            if (!(entry.getValue() instanceof ValueSlot.Unknown) && getMem(entry.getKey()).equals(entry.getValue())) count++;
        }
        return count;
    }

    // ------------------------------------------------------------------
    // Object
    // ------------------------------------------------------------------

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MachineState)) return false;
        MachineState that = (MachineState) o;
        return carry == that.carry
                && registers.equals(that.registers)
                && memSlots.equals(that.memSlots);
    }

    @Override
    public int hashCode() {
        return Objects.hash(registers, memSlots, carry);
    }

    @Override
    public String toString() {
        return "MachineState{regs=" + registers + ", mem=" + memSlots + ", carry=" + carry + "}";
    }
}
