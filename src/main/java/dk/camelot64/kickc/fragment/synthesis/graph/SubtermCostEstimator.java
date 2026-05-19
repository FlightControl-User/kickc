package dk.camelot64.kickc.fragment.synthesis.graph;

import java.util.Map;

/**
 * Precomputes admissible h-values for the A* heuristic:
 * {@code h(state) = Σ minCostToProduce(unsatisfied top-level goal constraint)}.
 *
 * <p>Each per-kind cost is a strict lower bound on the bytes required to satisfy a single
 * unsatisfied goal slot:
 * <ul>
 *   <li>Register transfer (e.g. {@code tax}):  1 byte</li>
 *   <li>ZP / immediate load ({@code lda zp}, {@code lda #imm}): 2 bytes</li>
 *   <li>ABS load ({@code lda abs}):  3 bytes</li>
 *   <li>Each accumulator shift ({@code asl a}): 1 byte</li>
 *   <li>Indexed load ({@code lda (zp),y}): 2 bytes</li>
 * </ul>
 *
 * <p>The heuristic is <b>admissible</b> — it never overestimates the real remaining cost —
 * because every MOS65xx instruction is at least 1 byte, loads/stores are at least 2 bytes, and
 * the cost estimates below are all ≤ the cheapest real instruction that would produce the slot.
 *
 * <p>An instance is constructed once per {@link FragmentAStarSolver#solve} call from the goal,
 * then {@link #h(MachineState)} is called for each successor state during the search.
 */
final class SubtermCostEstimator {

    private static final ResourceNode[] RESOURCE_NODES = ResourceNode.values();

    private final MachineState goalState;
    /**
     * All fragment bindings with their ZP flag ({@code true} = zero-page).
     * Used to pick ZP (2-byte) vs ABS (3-byte) cost for {@link ValueSlot.Binding}.
     */
    private final Map<MemKey, Boolean> bindings;

    SubtermCostEstimator(FragmentGoal goal) {
        this.goalState = goal.goalState();
        this.bindings  = goal.bindings();
    }

    /**
     * Returns h(state): the sum of {@link #minCostForSlot} over every top-level goal constraint
     * not yet satisfied by {@code state}.  Always ≤ real remaining cost (admissible).
     */
    int h(MachineState state) {
        int total = 0;
        for (ResourceNode reg : RESOURCE_NODES) {
            ValueSlot goalVal = goalState.get(reg);
            if (goalVal instanceof ValueSlot.Unknown) continue;
            if (!state.get(reg).matches(goalVal)) {
                total += minCostForSlot(goalVal, /*inRegister=*/true);
            }
        }
        for (MemKey key : goalState.memKeys()) {
            ValueSlot goalVal = goalState.getMem(key);
            if (goalVal instanceof ValueSlot.Unknown) continue;
            if (!state.getMem(key).matches(goalVal)) {
                total += minCostForSlot(goalVal, /*inRegister=*/false);
            }
        }
        return total;
    }

    /**
     * Returns the admissible lower-bound byte cost to produce {@code slot} in the target location.
     *
     * @param inRegister {@code true} when the target location is a CPU register
     *                   (register transfers cost only 1 byte).
     */
    private int minCostForSlot(ValueSlot slot, boolean inRegister) {
        if (slot instanceof ValueSlot.Unknown) return 0;

        // Named binding — cheapest load:
        //   register target: could be a 1-byte transfer (TAX, TAY, …)
        //   memory target:   at minimum a 2-byte ZP store
        if (slot instanceof ValueSlot.Binding b) {
            if (inRegister) return 1;        // register transfer is 1 byte
            Boolean zp = bindings.get(new MemKey.Binding(b.name()));
            return (zp != null && zp) ? 2 : 3; // sta zp=2, sta abs=3
        }

        // Constant: ldy #k = 2 bytes
        if (slot instanceof ValueSlot.Const) return 2;

        // ALU result: cheapest = 2-byte immediate ALU op (e.g. adc #imm)
        if (slot instanceof ValueSlot.Result) return 2;

        // Shift: k × 1 byte (accumulator form)
        if (slot instanceof ValueSlot.Shifted sh) return Math.max(1, sh.count());

        // Indexed load: lda (zp),y = 2 bytes minimum
        if (slot instanceof ValueSlot.IndexedLoad) return 2;

        // Word value: at minimum 2 byte-loads = 2 × 2 = 4 bytes
        if (slot instanceof ValueSlot.WordValue) return 4;

        // Byte extraction: similar to a load, ≥ 2 bytes
        if (slot instanceof ValueSlot.ByteOf) return 2;

        // Compare result: cmp = 2 bytes minimum
        if (slot instanceof ValueSlot.CompareResult) return 2;

        // Branch taken: b** = 2 bytes
        if (slot instanceof ValueSlot.BranchTaken) return 2;

        return 1; // fallback — conservative / admissible
    }
}



