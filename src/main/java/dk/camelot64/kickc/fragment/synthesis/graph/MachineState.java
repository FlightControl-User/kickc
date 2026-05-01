package dk.camelot64.kickc.fragment.synthesis.graph;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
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
 *   <li>Memory-slot values (named bindings such as {@code "m1"}, {@code "z1"}) — what is
 *       currently stored at each named memory location.</li>
 *   <li>The carry flag as a {@link CarryState}.</li>
 * </ul>
 */
public final class MachineState {

    private final Map<ResourceNode, ValueSlot> registers;
    private final Map<String, ValueSlot> memSlots;
    private final CarryState carry;

    private MachineState(Map<ResourceNode, ValueSlot> registers, Map<String, ValueSlot> memSlots, CarryState carry) {
        EnumMap<ResourceNode, ValueSlot> registerCopy = new EnumMap<>(ResourceNode.class);
        registerCopy.putAll(registers);
        this.registers = Collections.unmodifiableMap(registerCopy);
        this.memSlots  = Collections.unmodifiableMap(new LinkedHashMap<>(memSlots));
        this.carry     = carry;
    }

    // ------------------------------------------------------------------
    // Factory
    // ------------------------------------------------------------------

    /** Creates an empty state: all registers unknown, carry unknown. */
    public static MachineState empty() {
        return new MachineState(new EnumMap<>(ResourceNode.class), new LinkedHashMap<>(), CarryState.UNKNOWN);
    }

    // ------------------------------------------------------------------
    // Accessors
    // ------------------------------------------------------------------

    /** Returns the value slot for a register, or {@link ValueSlot#UNKNOWN} if unset. */
    public ValueSlot get(ResourceNode reg) {
        return registers.getOrDefault(reg, ValueSlot.UNKNOWN);
    }

    /** Returns the value slot for a named memory binding, or {@link ValueSlot#UNKNOWN} if unset. */
    public ValueSlot getMem(String binding) {
        return memSlots.getOrDefault(binding, ValueSlot.UNKNOWN);
    }

    /** Returns the set of memory binding names currently tracked by this state. */
    public java.util.Set<String> memSlotKeys() {
        return Collections.unmodifiableSet(memSlots.keySet());
    }

    /** Returns the carry state. */
    public CarryState carry() {
        return carry;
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

    /** Returns a new state with the given memory binding set to the given slot.
     *  Setting a binding to {@link ValueSlot#UNKNOWN} is equivalent to clearing it
     *  (removes the entry), so semantically-identical states always compare equal. */
    public MachineState withMem(String binding, ValueSlot value) {
        Map<String, ValueSlot> next = new LinkedHashMap<>(memSlots);
        if (value instanceof ValueSlot.Unknown) {
            next.remove(binding);
        } else {
            next.put(binding, value);
        }
        return new MachineState(registers, next, carry);
    }

    /** Returns a new state with a modified carry flag. */
    public MachineState withCarry(CarryState newCarry) {
        return new MachineState(registers, memSlots, newCarry);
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
        for (Map.Entry<String, ValueSlot> entry : goal.memSlots.entrySet()) {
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
        for (Map.Entry<String, ValueSlot> entry : goal.memSlots.entrySet()) {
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


