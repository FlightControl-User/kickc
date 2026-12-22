package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.ScratchSlot;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Immutable snapshot of CPU state used as nodes in the {@link FragmentAStarSolver} graph.
 *
 * <p>Tracks:
 * <ul>
 *   <li>Register values ({@link ResourceNode#A}, {@link ResourceNode#X}, {@link ResourceNode#Y},
 *       {@link ResourceNode#Z}, {@link ResourceNode#B}) as {@link ValueSlot}s.</li>
 *   <li>Memory-slot values keyed by typed {@link MemKey} values.</li>
 *   <li>Symbolic status register facts as a {@link FlagState}.</li>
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
    private static final MachineState EMPTY = createEmpty();

    private final Map<ResourceNode, ValueSlot> registers;
    private final Map<MemKey, ValueSlot> memSlots;
    private final FlagState flags;
    /** Known pushes above an otherwise unknown hardware stack. */
    record Push(ValueSlot value, FlagState status, Push previous) {}
    private final Push stack;
    private int cachedHash;

    /** Both maps must be immutable. Each update freezes just the changed map. */
    private MachineState(Map<ResourceNode, ValueSlot> registers, Map<MemKey, ValueSlot> memSlots, FlagState flags, Push stack) {
        this.registers = registers;
        this.memSlots  = memSlots;
        this.flags     = flags;
        this.stack     = stack;
    }

    // ------------------------------------------------------------------
    // Factory
    // ------------------------------------------------------------------

    /** Creates an empty state: all registers unknown, carry unknown, and scratch slots pre-seeded. */
    public static MachineState empty() {
        return EMPTY;
    }

    private static MachineState createEmpty() {
        LinkedHashMap<MemKey, ValueSlot> mem = new LinkedHashMap<>();
        mem.put(SCRATCH_KEY_0, ValueSlot.UNKNOWN);
        mem.put(SCRATCH_KEY_1, ValueSlot.UNKNOWN);
        mem.put(SCRATCH_KEY_2, ValueSlot.UNKNOWN);
        return new MachineState(Map.of(), Collections.unmodifiableMap(mem), FlagState.EMPTY, null);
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
        return memSlots.keySet();
    }


    /** Returns the carry state. */
    public CarryState carry() {
        return flags.carry();
    }

    /** Match a fixed shift of this operand, regardless of its position or shift count. */
    public boolean containsMatchingShifted(ShiftOp op, ValueSlot operand) {
        ValueSlot.Visitor<ValueSlot> matching = (value, wanted) ->
                value instanceof ValueSlot.Shifted s && s.op() == op && s.operand().equals(wanted)
                        ? ValueSlot.Visitor.Step.STOP : ValueSlot.Visitor.Step.DESCEND;
        for (ValueSlot value : registers.values()) if (matching.walk(value, operand)) return true;
        for (ValueSlot value : memSlots.values()) if (matching.walk(value, operand)) return true;
        return false;
    }

    /** Test for an exact sub-term in any tracked register or memory slot. */
    public boolean containsSubterm(ValueSlot candidate) {
        for (ValueSlot value : registers.values()) if (ValueSlot.isSubterm(candidate, value)) return true;
        for (ValueSlot value : memSlots.values()) if (ValueSlot.isSubterm(candidate, value)) return true;
        return false;
    }

    // ------------------------------------------------------------------
    // Derived states
    // ------------------------------------------------------------------

    /** Returns a new state with the given register set to the given slot.
     *  Setting a register to {@link ValueSlot#UNKNOWN} is equivalent to clearing it
     *  (removes the entry), so semantically-identical states always compare equal. */
    public MachineState withRegister(ResourceNode reg, ValueSlot value) {
        if (value.equals(get(reg))) return this;
        Map<ResourceNode, ValueSlot> next = new EnumMap<>(ResourceNode.class);
        next.putAll(registers);
        if (value instanceof ValueSlot.Unknown) {
            next.remove(reg);
        } else {
            next.put(reg, value);
        }
        return new MachineState(Collections.unmodifiableMap(next), memSlots, flags, stack);
    }

    /** Returns a new state with the given memory key set to the given slot. */
    public MachineState withMem(MemKey key, ValueSlot value) {
        if (value.equals(getMem(key))) return this;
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
        return new MachineState(registers, Collections.unmodifiableMap(next), flags, stack);
    }


    /** Returns a new state with a modified carry flag. */
    public MachineState withCarry(CarryState newCarry) {
        return withFlags(flags.withCarry(switch (newCarry) {
            case UNKNOWN -> FlagState.Bit.UNKNOWN;
            case CLEAR -> FlagState.Bit.CLEAR;
            case SET -> FlagState.Bit.SET;
        }));
    }

    public FlagState flags() { return flags; }

    public MachineState withFlags(FlagState updated) {
        return flags.equals(updated) ? this : new MachineState(registers, memSlots, updated, stack);
    }

    Push stack() { return stack; }

    MachineState withStack(Push top) {
        return top == stack ? this : new MachineState(registers, memSlots, flags, top);
    }

    /** Intersect the facts established on all paths reaching a local label. */
    MachineState join(MachineState other) {
        if (this == other) return this;
        MachineState joined = withFlags(flags.join(other.flags));
        if (!java.util.Objects.equals(stack, other.stack)) joined = joined.withStack(null);
        for (var entry : registers.entrySet())
            if (!entry.getValue().equals(other.get(entry.getKey())))
                joined = joined.withRegister(entry.getKey(), ValueSlot.UNKNOWN);
        for (var entry : memSlots.entrySet())
            if (!entry.getValue().equals(other.getMem(entry.getKey())))
                joined = joined.withMem(entry.getKey(), ValueSlot.UNKNOWN);
        return joined;
    }

    private static boolean isCanonicalScratchKey(MemKey key) {
        return SCRATCH_KEY_0.equals(key) || SCRATCH_KEY_1.equals(key) || SCRATCH_KEY_2.equals(key);
    }

    // ------------------------------------------------------------------
    // Goal checking
    // ------------------------------------------------------------------

    /**
     * Returns {@code true} if this state satisfies every non-{@link ValueSlot.Unknown} constraint in
     * {@code goal}. Status constraints are checked via {@link FlagState#satisfies}.
     */
    public boolean satisfies(MachineState goal) {
        for (Map.Entry<ResourceNode, ValueSlot> entry : goal.registers.entrySet()) {
            if (!get(entry.getKey()).matches(entry.getValue())) return false;
        }
        for (Map.Entry<MemKey, ValueSlot> entry : goal.memSlots.entrySet()) {
            if (!getMem(entry.getKey()).matches(entry.getValue())) return false;
        }
        return flags.satisfies(goal.flags) && (goal.stack == null || goal.stack.equals(stack));
    }


    // ------------------------------------------------------------------
    // Object
    // ------------------------------------------------------------------

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MachineState)) return false;
        MachineState that = (MachineState) o;
        return flags.equals(that.flags) && java.util.Objects.equals(stack, that.stack)
                && registers.equals(that.registers)
                && memSlots.equals(that.memSlots);
    }

    @Override
    public int hashCode() {
        // Intermediate states in a compound transition may never enter the search index.
        int hash = cachedHash;
        if (hash == 0) {
            hash = 31 * (31 * (31 + registers.hashCode()) + memSlots.hashCode()) + flags.hashCode();
            if (stack != null) hash = 31 * hash + stack.hashCode();
            cachedHash = hash;
        }
        return hash;
    }

    @Override
    public String toString() {
        return "MachineState{regs=" + registers + ", mem=" + memSlots + ", flags=" + flags + "}";
    }
}
