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

        // ALU result: use tighter lower bounds for the remaining nested-indexed PLUS macro-edge
        // families, otherwise fall back to the generic immediate-ALU lower bound.
        if (slot instanceof ValueSlot.Result result) {
            int nestedIndexedPlusCost = minNestedIndexedPlusCost(result);
            if (nestedIndexedPlusCost > 0) return nestedIndexedPlusCost;
            int nestedLogicalCost = minNestedLogicalCost(result);
            if (nestedLogicalCost > 0) return nestedLogicalCost;
            int nestedBorCost = minNestedBorCost(result);
            if (nestedBorCost > 0) return nestedBorCost;
            int indirectMemAluCost = minIndirectMemAluCost(result);
            return indirectMemAluCost > 0 ? indirectMemAluCost : 2;
        }

        // Shift: k × 1 byte (accumulator form)
        if (slot instanceof ValueSlot.Shifted sh) return Math.max(1, sh.count());

        // Indexed load: keep special lower bounds for remaining nested-q macro-edge families,
        // otherwise fall back to the generic 2-byte indexed-load minimum.
        if (slot instanceof ValueSlot.IndexedLoad indexedLoad) {
            int nestedQIndexedLoadCost = minNestedQIndexedLoadCost(indexedLoad);
            return nestedQIndexedLoadCost > 0 ? nestedQIndexedLoadCost : 2;
        }

        // Word value: at minimum 2 byte-loads = 2 × 2 = 4 bytes
        if (slot instanceof ValueSlot.WordValue) return 4;

        // Byte extraction: similar to a load, ≥ 2 bytes
        if (slot instanceof ValueSlot.ByteOf) return 2;

        // Sign extension: at least one immediate logical op / branch sequence
        if (slot instanceof ValueSlot.SignExtend) return 2;

        // Compare result: cmp = 2 bytes minimum
        if (slot instanceof ValueSlot.CompareResult) return 2;

        // Branch taken: b** = 2 bytes
        if (slot instanceof ValueSlot.BranchTaken) return 2;

        return 1; // fallback — conservative / admissible
    }

    private int minNestedIndexedPlusCost(ValueSlot.Result result) {
        if (result.op() != AluOp.PLUS) return 0;
        if (isDirectYIndexedLoad(result.left()) && isNestedYIndexedLoad(result.right())) {
            return 10;
        }
        if (isNestedYIndexedLoad(result.left()) && isNestedYIndexedLoad(result.right())) {
            return 12;
        }
        return 0;
    }

    private int minNestedLogicalCost(ValueSlot.Result result) {
        if ((result.op() == AluOp.AND || result.op() == AluOp.XOR)
                && isNestedYIndexedLoad(result.left())
                && isConstBinding(result.right())) {
            return 8;
        }
        if ((result.op() == AluOp.AND || result.op() == AluOp.OR)
                && isAValue(result.left())
                && isNestedQLoad(result.right())) {
            return 14;
        }
        if ((result.op() == AluOp.AND || result.op() == AluOp.XOR)
                && isNestedQLoad(result.left())
                && isConstBinding(result.right())) {
            return 14;
        }
        return 0;
    }

    private int minNestedBorCost(ValueSlot.Result result) {
        if (result.op() != AluOp.OR) return 0;
        if (isAValue(result.left()) && isComputedIndexedConstOuterLoad(result.right())) {
            return 10;
        }
        if (isZpBinding(result.left()) && isComputedIndexedConstOuterLoad(result.right())) {
            return 8;
        }
        if (isComputedIndexedConstOuterLoad(result.left()) && isComputedIndexedConstOuterLoad(result.right())) {
            return 20;
        }
        return 0;
    }

    private int minNestedQIndexedLoadCost(ValueSlot.IndexedLoad indexedLoad) {
        if (indexedLoad.idx() instanceof ValueSlot.Binding idx && "yval".equals(idx.name())) {
            String baseBinding = qPointerWordBinding(indexedLoad.ptr());
            if (baseBinding != null && !baseBinding.isEmpty() && baseBinding.charAt(0) == 'c') {
                return 12;
            }
        }

        String nestedBinding = nestedQIndexedPointerBinding(indexedLoad.ptr());
        if (nestedBinding == null) return 0;
        if (indexedLoad.idx() instanceof ValueSlot.Binding idx) {
            if ("xval".equals(idx.name())) return 15;
            String idxName = idx.name();
            if (idxName != null && !idxName.isEmpty() && idxName.charAt(0) == 'm') return 14;
        }
        return 0;
    }

    private int minIndirectMemAluCost(ValueSlot.Result result) {
        if (!isAValue(result.left())) return 0;
        if (isIndirectMemZeroLoad(result.right())) {
            return switch (result.op()) {
                case PLUS, MINUS -> 15;
                case AND, OR, XOR -> 14;
                default -> 0;
            };
        }
        if (isIndirectMemYLoad(result.right())) {
            return switch (result.op()) {
                case PLUS, MINUS -> 17;
                case AND, OR, XOR -> 16;
                default -> 0;
            };
        }
        return 0;
    }

    private boolean isDirectYIndexedLoad(ValueSlot value) {
        return value instanceof ValueSlot.IndexedLoad indexed
                && indexed.ptr() instanceof ValueSlot.Binding
                && indexed.idx() instanceof ValueSlot.Binding idx
                && "yval".equals(idx.name());
    }

    private boolean isNestedYIndexedLoad(ValueSlot value) {
        return value instanceof ValueSlot.IndexedLoad indexed
                && indexed.ptr() instanceof ValueSlot.Binding
                && indexed.idx() instanceof ValueSlot.IndexedLoad inner
                && inner.ptr() instanceof ValueSlot.Binding
                && inner.idx() instanceof ValueSlot.Binding idx
                && "yval".equals(idx.name());
    }

    private boolean isConstBinding(ValueSlot value) {
        return value instanceof ValueSlot.Binding binding
                && binding.name() != null
                && !binding.name().isEmpty()
                && binding.name().charAt(0) == 'c';
    }

    private boolean isAValue(ValueSlot value) {
        return value instanceof ValueSlot.Binding binding && "aval".equals(binding.name());
    }

    private boolean isNestedQLoad(ValueSlot value) {
        if (!(value instanceof ValueSlot.IndexedLoad outer)) return false;
        if (!(outer.idx() instanceof ValueSlot.Const idx) || idx.value() != 0) return false;
        if (!(outer.ptr() instanceof ValueSlot.WordValue word)) return false;
        return isQPointerByte(word.lo(), 0) && isQPointerByte(word.hi(), 1);
    }

    private boolean isComputedIndexedConstOuterLoad(ValueSlot value) {
        if (!(value instanceof ValueSlot.IndexedLoad outer)) return false;
        if (!(outer.ptr() instanceof ValueSlot.Binding outerBinding) || outerBinding.name().charAt(0) != 'c') return false;
        if (!(outer.idx() instanceof ValueSlot.IndexedLoad inner)) return false;
        if (!(inner.ptr() instanceof ValueSlot.Binding innerPtr) || innerPtr.name().charAt(0) != 'z') return false;
        if (!(inner.idx() instanceof ValueSlot.Binding idxBinding)) return false;
        String idx = idxBinding.name();
        return "yval".equals(idx) || (!idx.isEmpty() && idx.charAt(0) == 'c');
    }

    private boolean isZpBinding(ValueSlot value) {
        return value instanceof ValueSlot.Binding binding
                && binding.name() != null
                && !binding.name().isEmpty()
                && binding.name().charAt(0) == 'z';
    }

    private boolean isIndirectMemZeroLoad(ValueSlot value) {
        return value instanceof ValueSlot.IndexedLoad indexed
                && indexed.ptr() instanceof ValueSlot.Binding ptr
                && ptr.name() != null
                && !ptr.name().isEmpty()
                && ptr.name().charAt(0) == 'm'
                && indexed.idx() instanceof ValueSlot.Const idx
                && idx.value() == 0;
    }

    private boolean isIndirectMemYLoad(ValueSlot value) {
        return value instanceof ValueSlot.IndexedLoad indexed
                && indexed.ptr() instanceof ValueSlot.Binding ptr
                && ptr.name() != null
                && !ptr.name().isEmpty()
                && ptr.name().charAt(0) == 'm'
                && indexed.idx() instanceof ValueSlot.Binding idx
                && "yval".equals(idx.name());
    }

    private boolean isQPointerByte(ValueSlot value, int expectedIndex) {
        return value instanceof ValueSlot.IndexedLoad indexed
                && indexed.ptr() instanceof ValueSlot.Binding
                && indexed.idx() instanceof ValueSlot.Const idx
                && idx.value() == expectedIndex;
    }

    private String qPointerWordBinding(ValueSlot value) {
        if (!(value instanceof ValueSlot.WordValue word)) return null;
        if (!(word.lo() instanceof ValueSlot.IndexedLoad lo)) return null;
        if (!(word.hi() instanceof ValueSlot.IndexedLoad hi)) return null;
        if (!(lo.ptr() instanceof ValueSlot.Binding base)) return null;
        if (!(hi.ptr() instanceof ValueSlot.Binding hiBase) || !hiBase.name().equals(base.name())) return null;
        if (!(lo.idx() instanceof ValueSlot.Const loIdx) || loIdx.value() != 0) return null;
        if (!(hi.idx() instanceof ValueSlot.Const hiIdx) || hiIdx.value() != 1) return null;
        return base.name();
    }

    private String nestedQIndexedPointerBinding(ValueSlot value) {
        if (!(value instanceof ValueSlot.WordValue word)) return null;
        if (!(word.lo() instanceof ValueSlot.IndexedLoad lo)) return null;
        if (!(word.hi() instanceof ValueSlot.IndexedLoad hi)) return null;
        String baseBinding = qPointerWordBinding(lo.ptr());
        if (baseBinding == null || !baseBinding.equals(qPointerWordBinding(hi.ptr()))) return null;
        if (!(lo.idx() instanceof ValueSlot.Binding loIdx) || !"yval".equals(loIdx.name())) return null;
        if (!(hi.idx() instanceof ValueSlot.Result hiIdx) || hiIdx.op() != AluOp.PLUS) return null;
        if (!(hiIdx.left() instanceof ValueSlot.Binding hiLeft) || !"yval".equals(hiLeft.name())) return null;
        if (!(hiIdx.right() instanceof ValueSlot.Const hiRight) || hiRight.value() != 1) return null;
        return baseBinding;
    }
}



