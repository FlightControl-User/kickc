package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Producer-table dispatch and edge emitters for goal sub-terms.
 *
 * <p>All edges carry only typed {@link MicroOp}s — no {@link MicroOp.RawAsm}.
 * Cost metadata is computed by {@link MicroOps.Builder} from each op's
 * {@link MicroOp#info(Cpu65xx)}.
 */
public final class ValueProducerTable {

    /** Stage-3 producer kinds currently migrated behind producer-table demand analysis. */
    public enum ProducerKind {
        BINDING,
        CONST,
        RESULT,
        SHIFTED,
        SIGN_EXTEND,
        /** Unsatisfied sub-term is an {@link ValueSlot.IndexedLoad}. */
        INDEXED_LOAD,
        /** An unsatisfied {@link ValueSlot.IndexedLoad} has a computed (non-{@link ValueSlot.Binding}) index. */
        COMPUTED_INDEX,
        /** Unsatisfied sub-term is a {@link ValueSlot.WordValue}. */
        WORD_VALUE,
        /** Unsatisfied sub-term is a {@link ValueSlot.ByteOf}. */
        BYTE_OF,
        /** Unsatisfied sub-term is a {@link ValueSlot.StoredIndexed}. */
        STORED_INDEXED,
        /** Unsatisfied sub-term is a {@link ValueSlot.StoredIndexedWide}. */
        STORED_INDEXED_WIDE,
        /** Unsatisfied sub-term is a {@link ValueSlot.CopiedMemory}. */
        COPIED_MEMORY
    }

    /** One producer request derived from an unsatisfied sub-term. */
    public record ProducerRequest(ProducerKind kind, ValueSlot term) {
    }

    private ValueProducerTable() {
    }

    /**
     * Stage-4 compare+branch terminator macro-edge.
     *
     * <p>Invariance: the compare flags are only consumed by the immediately following
     * branch, so splitting compare/branch cannot improve any shortest path.
     */
    public static void emitCompareBranchTerminator(
            String rightBinding,
            boolean rightZp,
            BranchCond cond,
            String label,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        Addr rightAddr = rightZp ? Addr.zp(rightBinding) : Addr.abs(rightBinding);
        MicroOp.Cmp cmpOp = new MicroOp.Cmp(RegisterId.A, rightAddr);
        MicroOp.Branch branchOp = new MicroOp.Branch(cond, label);
        if (cmpOp.info(cpu) == null || branchOp.info(cpu) == null) return;

        MemKey.Binding rightKey = new MemKey.Binding(rightBinding);
        out.add(new FragmentEdge(
                s -> !(s.get(ResourceNode.A) instanceof ValueSlot.Unknown)
                        && !(s.getMem(rightKey) instanceof ValueSlot.Unknown),
                s -> s.withRegister(ResourceNode.A, new ValueSlot.BranchTaken(cond))
                        .withCarry(CarryState.UNKNOWN),
                MicroOps.of(cpu, cmpOp, branchOp)));
    }

    /**
     * Stage-4 multi-byte carry-chain ALU macro-edge step.
     *
     * <p>Invariance: once byte-0 carry setup is committed, each subsequent byte-step
     * (`lda; adc/sbc; sta`) is forced by carry-chain integrity.
     */
    public static void emitMultiByteCarryChainStep(
            String dstBinding,
            String rhsBinding,
            int byteIndex,
            AluOp aluOp,
            boolean zp,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        if (byteIndex < 1) return; // byte-0 step is the carry-setup macro-edge, not this chain-step.
        if (aluOp != AluOp.PLUS && aluOp != AluOp.MINUS) return;

        Addr dstAddr = zp ? Addr.zpOff(dstBinding, byteIndex) : Addr.absOff(dstBinding, byteIndex);
        Addr rhsAddr = zp ? Addr.zpOff(rhsBinding, byteIndex) : Addr.absOff(rhsBinding, byteIndex);
        MicroOp.Load ldaOp = new MicroOp.Load(RegisterId.A, dstAddr);
        MicroOp aluMicroOp = aluOp.toMicroOp(rhsAddr);
        MicroOp.Store staOp = new MicroOp.Store(RegisterId.A, dstAddr);
        if (ldaOp.info(cpu) == null || aluMicroOp.info(cpu) == null || staOp.info(cpu) == null) return;

        MemKey.BindingOff dstByte = new MemKey.BindingOff(dstBinding, byteIndex);
        MemKey.BindingOff rhsByte = new MemKey.BindingOff(rhsBinding, byteIndex);

        out.add(new FragmentEdge(
                s -> !(s.getMem(dstByte) instanceof ValueSlot.Unknown)
                        && !(s.getMem(rhsByte) instanceof ValueSlot.Unknown),
                s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.Result(aluOp, s.getMem(dstByte), s.getMem(rhsByte)))
                        .withMem(dstByte, new ValueSlot.Result(aluOp, s.getMem(dstByte), s.getMem(rhsByte)))
                        .withCarry(CarryState.UNKNOWN),
                MicroOps.of(cpu, ldaOp, aluMicroOp, staOp)));
    }

    /**
     * Stage-4 multi-byte equality short-circuit macro-edge.
     *
     * <p>Invariance: every compare beyond byte 0 is dead unless all earlier compares
     * matched, so the compare/branch chain is emitted as one macro-edge.
     */
    public static void emitMultiByteEqShortCircuit(
            String leftBinding,
            String rightBinding,
            int byteWidth,
            String doneLabel,
            boolean zp,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        if (byteWidth < 1) return;

        // Probe addressing-mode support via representative MicroOp instances.
        if (new MicroOp.Load(RegisterId.A, zp ? Addr.zp(leftBinding) : Addr.abs(leftBinding)).info(cpu) == null) return;
        if (new MicroOp.Cmp(RegisterId.A, zp ? Addr.zp(rightBinding) : Addr.abs(rightBinding)).info(cpu) == null) return;
        if (new MicroOp.Branch(BranchCond.NEQ, doneLabel).info(cpu) == null) return;

        MicroOps.Builder b = MicroOps.builder(cpu);
        for (int i = 0; i < byteWidth; i++) {
            Addr leftAddr = zp ? Addr.zpOff(leftBinding, i) : Addr.absOff(leftBinding, i);
            Addr rightAddr = zp ? Addr.zpOff(rightBinding, i) : Addr.absOff(rightBinding, i);
            b.add(new MicroOp.Load(RegisterId.A, leftAddr));
            b.add(new MicroOp.Cmp(RegisterId.A, rightAddr));
            if (i != byteWidth - 1) {
                b.add(new MicroOp.Branch(BranchCond.NEQ, doneLabel));
            }
        }

        out.add(new FragmentEdge(
                s -> {
                    for (int i = 0; i < byteWidth; i++) {
                        if (s.getMem(new MemKey.BindingOff(leftBinding, i)) instanceof ValueSlot.Unknown) return false;
                        if (s.getMem(new MemKey.BindingOff(rightBinding, i)) instanceof ValueSlot.Unknown) return false;
                    }
                    return true;
                },
                s -> s.withRegister(ResourceNode.A, new ValueSlot.BranchTaken(BranchCond.NEQ))
                        .withCarry(CarryState.UNKNOWN),
                b.build()));
    }

    /**
     * First graph-backed byte compare/branch producers.
     *
     * <p>This migrates the simplest conditional-jump shapes behind CompareResult/BranchTaken goals
     * while leaving more complex legacy-only cases to higher-level fallback routes for now.
     */
    public static void emitByteCompareBranchMacroProducers(
            MachineState goalState,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        if (!(goalState.get(ResourceNode.B) instanceof ValueSlot.CompareResult compare)) return;
        if (!(goalState.get(ResourceNode.A) instanceof ValueSlot.BranchTaken branchTaken)) return;

        emitIndirectIndexedCompareBranch(goalState, compare, branchTaken.cond(), cpu, out);
        emitAlwaysTrueUnsignedGeZero(compare, branchTaken.cond(), cpu, out);
        emitUnsignedDirectRegisterCompare(compare, branchTaken.cond(), cpu, out);
        emitUnsignedDirectMemoryZeroCompare(compare, branchTaken.cond(), cpu, out);
        emitSignedZeroRegisterCompare(compare, branchTaken.cond(), cpu, out);
        emitSignedDirectAccumulatorCompare(compare, branchTaken.cond(), cpu, out);
        emitSignedMemoryZeroCompare(compare, branchTaken.cond(), cpu, out);
        emitSignedDirectMemoryCompare(compare, branchTaken.cond(), cpu, out);
    }

    private static void emitIndirectIndexedCompareBranch(
            MachineState goalState,
            ValueSlot.CompareResult compare,
            BranchCond cond,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        IndirectIndexedCompareSpec spec = indirectIndexedCompareSpec(compare);
        if (spec == null) return;
        if (!(compare.op().equals("EQ") || compare.op().equals("NEQ"))) return;

        MicroOp.LoadImm loadYZero = new MicroOp.LoadImm(RegisterId.Y, "#0");
        MicroOp.Cmp cmp = new MicroOp.Cmp(RegisterId.A, new Addr.ZpIndY(spec.pointerBinding()));
        MicroOp.Branch branch = new MicroOp.Branch(compareTrueCond(compare), "{la1}");
        if (loadYZero.info(cpu) == null || cmp.info(cpu) == null || branch.info(cpu) == null) return;

        out.add(new FragmentEdge(
                s -> stateContainsValue(s, compare.left()) && goalState.containsSubterm(compare.right()),
                s -> s.withRegister(ResourceNode.B, compare)
                        .withRegister(ResourceNode.Y, new ValueSlot.Const(0))
                        .withRegister(ResourceNode.A, new ValueSlot.BranchTaken(cond))
                        .withCarry(CarryState.UNKNOWN),
                MicroOps.of(cpu, loadYZero, cmp, branch)));
    }

    private record IndirectIndexedCompareSpec(String pointerBinding) {}

    private static IndirectIndexedCompareSpec indirectIndexedCompareSpec(ValueSlot.CompareResult compare) {
        if (!new ValueSlot.Binding("aval").equals(compare.left())) return null;
        if (!(compare.right() instanceof ValueSlot.IndexedLoad il)) return null;
        if (!(il.ptr() instanceof ValueSlot.Binding ptr)) return null;
        if (!(il.idx() instanceof ValueSlot.Const idx) || idx.value() != 0) return null;
        String pointerBinding = ptr.name();
        if (pointerBinding == null || pointerBinding.isEmpty() || pointerBinding.charAt(0) != 'z') return null;
        return new IndirectIndexedCompareSpec(pointerBinding);
    }

    private static void emitAlwaysTrueUnsignedGeZero(
            ValueSlot.CompareResult compare,
            BranchCond cond,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        if (compare.signed() || !"GE".equals(compare.op()) || !isZeroConst(compare.right())) return;
        MicroOp.Branch branch = new MicroOp.Branch(BranchCond.JUMP, "{la1}");
        if (branch.info(cpu) == null) return;
        out.add(new FragmentEdge(
                s -> stateContainsValue(s, compare.left()),
                s -> s.withRegister(ResourceNode.B, compare)
                        .withRegister(ResourceNode.A, new ValueSlot.BranchTaken(cond))
                        .withCarry(CarryState.UNKNOWN),
                MicroOps.of(cpu, branch)));
    }

    private static void emitUnsignedDirectRegisterCompare(
            ValueSlot.CompareResult compare,
            BranchCond cond,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        if (compare.signed()) return;
        RegisterId leftReg = registerIdForValue(compare.left());
        if (leftReg == null) return;
        Addr rightAddr = directByteCompareAddr(compare.right());
        if (rightAddr == null) return;
        if (!supportsDirectUnsignedBranch(compare.op())) return;

        MicroOps ops = switch (compare.op()) {
            case "EQ" -> compareBranchOps(cpu, new MicroOp.Cmp(leftReg, rightAddr), new MicroOp.Branch(BranchCond.EQ, "{la1}"));
            case "NEQ" -> compareBranchOps(cpu, new MicroOp.Cmp(leftReg, rightAddr), new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
            case "LT" -> compareBranchOps(cpu, new MicroOp.Cmp(leftReg, rightAddr), new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
            case "GE" -> compareBranchOps(cpu, new MicroOp.Cmp(leftReg, rightAddr), new MicroOp.Branch(BranchCond.GE_U, "{la1}"));
            default -> null;
        };
        if (ops == null) return;

        out.add(new FragmentEdge(
                s -> stateContainsValue(s, compare.left()) && stateContainsValue(s, compare.right()),
                s -> s.withRegister(ResourceNode.B, compare)
                        .withRegister(ResourceNode.A, new ValueSlot.BranchTaken(cond))
                        .withCarry(CarryState.UNKNOWN),
                ops));
    }

    private static void emitUnsignedDirectMemoryZeroCompare(
            ValueSlot.CompareResult compare,
            BranchCond cond,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        if (compare.signed() || !isZeroConst(compare.right())) return;
        String leftBinding = directMemoryBinding(compare.left());
        if (leftBinding == null) return;
        Addr leftAddr = leftBinding.charAt(0) == 'z' ? Addr.zp(leftBinding) : Addr.abs(leftBinding);

        MicroOps ops = switch (compare.op()) {
            case "EQ" -> compareBranchOps(cpu, new MicroOp.Load(RegisterId.A, leftAddr), new MicroOp.Branch(BranchCond.EQ, "{la1}"));
            case "NEQ" -> compareBranchOps(cpu, new MicroOp.Load(RegisterId.A, leftAddr), new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
            default -> null;
        };
        if (ops == null) return;

        out.add(new FragmentEdge(
                s -> stateContainsValue(s, compare.left()),
                s -> s.withRegister(ResourceNode.B, compare)
                        .withRegister(ResourceNode.A, new ValueSlot.BranchTaken(cond))
                        .withCarry(CarryState.UNKNOWN),
                ops));
    }

    private static void emitSignedZeroRegisterCompare(
            ValueSlot.CompareResult compare,
            BranchCond cond,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        if (!compare.signed() || !isZeroConst(compare.right())) return;
        RegisterId leftReg = registerIdForValue(compare.left());
        if (leftReg == null) return;

        MicroOps ops = switch (compare.op()) {
            case "EQ" -> compareBranchOps(cpu, new MicroOp.Cmp(leftReg, Addr.imm("#0")), new MicroOp.Branch(BranchCond.EQ, "{la1}"));
            case "NEQ" -> compareBranchOps(cpu, new MicroOp.Cmp(leftReg, Addr.imm("#0")), new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
            case "LT" -> compareBranchOps(cpu, new MicroOp.Cmp(leftReg, Addr.imm("#0")), new MicroOp.Branch(BranchCond.MINUS, "{la1}"));
            case "GE" -> compareBranchOps(cpu, new MicroOp.Cmp(leftReg, Addr.imm("#0")), new MicroOp.Branch(BranchCond.PLUS, "{la1}"));
            default -> null;
        };
        if (ops == null) return;

        out.add(new FragmentEdge(
                s -> stateContainsValue(s, compare.left()),
                s -> s.withRegister(ResourceNode.B, compare)
                        .withRegister(ResourceNode.A, new ValueSlot.BranchTaken(cond))
                        .withCarry(CarryState.UNKNOWN),
                ops));
    }

    private static void emitSignedDirectAccumulatorCompare(
            ValueSlot.CompareResult compare,
            BranchCond cond,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        if (!compare.signed()) return;
        if (!new ValueSlot.Binding("aval").equals(compare.left())) return;
        Addr rightAddr = directByteCompareAddr(compare.right());
        if (rightAddr == null) return;
        if (!("EQ".equals(compare.op()) || "NEQ".equals(compare.op()) || "LT".equals(compare.op()) || "GE".equals(compare.op()))) return;

        MicroOps.Builder b = MicroOps.builder(cpu);
        if ("EQ".equals(compare.op()) || "NEQ".equals(compare.op())) {
            b.add(new MicroOp.Cmp(RegisterId.A, rightAddr));
            b.add(new MicroOp.Branch("EQ".equals(compare.op()) ? BranchCond.EQ : BranchCond.NEQ, "{la1}"));
        } else {
            b.add(new MicroOp.Sec());
            b.add(new MicroOp.Sbc(rightAddr));
            b.add(new MicroOp.Branch(BranchCond.V_CLR, "!+"));
            b.add(new MicroOp.Eor(Addr.imm("#$80")));
            b.add(new MicroOp.Label("!:"));
            b.add(new MicroOp.Branch("LT".equals(compare.op()) ? BranchCond.MINUS : BranchCond.PLUS, "{la1}"));
        }
        MicroOps ops = b.build();

        out.add(new FragmentEdge(
                s -> stateContainsValue(s, compare.left()) && stateContainsValue(s, compare.right()),
                s -> s.withRegister(ResourceNode.B, compare)
                        .withRegister(ResourceNode.A, new ValueSlot.BranchTaken(cond))
                        .withCarry(CarryState.UNKNOWN),
                ops));
    }

    private static void emitSignedMemoryZeroCompare(
            ValueSlot.CompareResult compare,
            BranchCond cond,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        if (!compare.signed() || !isZeroConst(compare.right())) return;
        String leftBinding = directMemoryBinding(compare.left());
        if (leftBinding == null) return;
        Addr leftAddr = leftBinding.charAt(0) == 'z' ? Addr.zp(leftBinding) : Addr.abs(leftBinding);

        // For signed compare against zero:
        // EQ/NEQ: load + beq/bne (zero flag from load)
        // LT: load + bmi (sign bit = negative)
        // GE: load + bpl (sign bit = non-negative)
        MicroOps ops = switch (compare.op()) {
            case "EQ" -> compareBranchOps(cpu, new MicroOp.Load(RegisterId.A, leftAddr), new MicroOp.Branch(BranchCond.EQ, "{la1}"));
            case "NEQ" -> compareBranchOps(cpu, new MicroOp.Load(RegisterId.A, leftAddr), new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
            case "LT" -> compareBranchOps(cpu, new MicroOp.Load(RegisterId.A, leftAddr), new MicroOp.Branch(BranchCond.MINUS, "{la1}"));
            case "GE" -> compareBranchOps(cpu, new MicroOp.Load(RegisterId.A, leftAddr), new MicroOp.Branch(BranchCond.PLUS, "{la1}"));
            default -> null;
        };
        if (ops == null) return;

        out.add(new FragmentEdge(
                s -> stateContainsValue(s, compare.left()),
                s -> s.withRegister(ResourceNode.B, compare)
                        .withRegister(ResourceNode.A, new ValueSlot.BranchTaken(cond))
                        .withCarry(CarryState.UNKNOWN),
                ops));
    }

    /**
     * Signed compare between a memory-resident left operand and a non-zero memory-resident right operand.
     * Loads left into A, then uses sec;sbc;bvc;eor#$80 pattern for signed LT/GE ordering.
     * EQ/NEQ use simple cmp since sign doesn't affect equality.
     */
    private static void emitSignedDirectMemoryCompare(
            ValueSlot.CompareResult compare,
            BranchCond cond,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        if (!compare.signed()) return;
        String leftBinding = directMemoryBinding(compare.left());
        if (leftBinding == null) return;
        Addr rightAddr = directByteCompareAddr(compare.right());
        if (rightAddr == null) return;
        // Skip zero-right — already handled by emitSignedMemoryZeroCompare
        if (isZeroConst(compare.right())) return;

        Addr leftAddr = leftBinding.charAt(0) == 'z' ? Addr.zp(leftBinding) : Addr.abs(leftBinding);

        MicroOps.Builder b = MicroOps.builder(cpu);
        b.add(new MicroOp.Load(RegisterId.A, leftAddr));
        if ("EQ".equals(compare.op()) || "NEQ".equals(compare.op())) {
            b.add(new MicroOp.Cmp(RegisterId.A, rightAddr));
            b.add(new MicroOp.Branch("EQ".equals(compare.op()) ? BranchCond.EQ : BranchCond.NEQ, "{la1}"));
        } else if ("LT".equals(compare.op()) || "GE".equals(compare.op())) {
            b.add(new MicroOp.Sec());
            b.add(new MicroOp.Sbc(rightAddr));
            b.add(new MicroOp.Branch(BranchCond.V_CLR, "!+"));
            b.add(new MicroOp.Eor(Addr.imm("#$80")));
            b.add(new MicroOp.Label("!:"));
            b.add(new MicroOp.Branch("LT".equals(compare.op()) ? BranchCond.MINUS : BranchCond.PLUS, "{la1}"));
        } else {
            return;
        }
        MicroOps ops = b.build();

        out.add(new FragmentEdge(
                s -> stateContainsValue(s, compare.left()) && stateContainsValue(s, compare.right()),
                s -> s.withRegister(ResourceNode.B, compare)
                        .withRegister(ResourceNode.A, new ValueSlot.BranchTaken(cond))
                        .withCarry(CarryState.UNKNOWN),
                ops));
    }

    private static MicroOps compareBranchOps(Cpu65xx cpu, MicroOp first, MicroOp second) {
        return first.info(cpu) == null || second.info(cpu) == null ? null : MicroOps.of(cpu, first, second);
    }

    /**
     * Graph-backed compare-to-bool materialization producers.
     *
     * <p>The compare flags are consumed inside one macro-edge and the final byte value is modelled
     * structurally as the requested {@link ValueSlot.CompareResult}. This keeps boolean assignment
     * routes graph-first without exposing transient flag states to A*.
     */
    public static void emitCompareBoolProducers(
            MachineState goalState,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        for (ResourceNode node : List.of(ResourceNode.A, ResourceNode.X, ResourceNode.Y, ResourceNode.Z)) {
            if (goalState.get(node) instanceof ValueSlot.CompareResult compare) {
                emitCompareBoolProducer(node, null, false, compare, cpu, out);
            }
        }
        for (MemKey key : goalState.memKeys()) {
            if (key instanceof MemKey.Binding binding && goalState.getMem(key) instanceof ValueSlot.CompareResult compare) {
                emitCompareBoolProducer(ResourceNode.M, binding.name(), binding.name().charAt(0) == 'z', compare, cpu, out);
            }
        }
    }

    private static void emitCompareBoolProducer(
            ResourceNode dstNode,
            String dstBinding,
            boolean dstZp,
            ValueSlot.CompareResult compare,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        CompareBoolPlan plan = compareBoolPlan(compare, cpu);
        if (plan == null) return;
        MicroOps ops = compareBoolOps(plan.prefix(), plan.trueCond(), dstNode, dstBinding, dstZp, cpu);
        if (ops == null) return;

        out.add(new FragmentEdge(
                s -> stateContainsValue(s, compare.left()) && stateContainsValue(s, compare.right()),
                s -> applyCompareBoolDestination(s.withRegister(ResourceNode.A, compare), dstNode, dstBinding, compare)
                        .withCarry(CarryState.UNKNOWN),
                ops));
    }

    private static MachineState applyCompareBoolDestination(
            MachineState state,
            ResourceNode dstNode,
            String dstBinding,
            ValueSlot.CompareResult compare) {
        if (dstNode == ResourceNode.M) return state.withMem(new MemKey.Binding(dstBinding), compare);
        return state.withRegister(dstNode, compare);
    }

    private record CompareBoolPlan(List<MicroOp> prefix, BranchCond trueCond) {
    }

    private static CompareBoolPlan compareBoolPlan(ValueSlot.CompareResult compare, Cpu65xx cpu) {
        if (!supportsDirectUnsignedBranch(compare.op())) return null;
        BranchCond trueCond = compareTrueCond(compare);
        if (trueCond == null) return null;

        if (compare.signed() && ("LT".equals(compare.op()) || "GE".equals(compare.op()))) {
            if (isZeroConst(compare.right())) {
                RegisterId leftReg = registerIdForValue(compare.left());
                if (leftReg != null) {
                    MicroOp.Cmp cmp = new MicroOp.Cmp(leftReg, Addr.imm("#0"));
                    return cmp.info(cpu) == null ? null : new CompareBoolPlan(List.of(cmp), trueCond);
                }
                String leftBinding = directMemoryBinding(compare.left());
                if (leftBinding != null) {
                    MicroOp.Load load = new MicroOp.Load(RegisterId.A, leftBinding.charAt(0) == 'z' ? Addr.zp(leftBinding) : Addr.abs(leftBinding));
                    return load.info(cpu) == null ? null : new CompareBoolPlan(List.of(load), trueCond);
                }
            }

            Addr rightAddr = directByteCompareAddr(compare.right());
            if (rightAddr == null) return null;
            MicroOps.Builder b = MicroOps.builder(cpu);
            if (!new ValueSlot.Binding("aval").equals(compare.left())) {
                String leftBinding = directMemoryBinding(compare.left());
                if (leftBinding == null) return null;
                b.add(new MicroOp.Load(RegisterId.A, leftBinding.charAt(0) == 'z' ? Addr.zp(leftBinding) : Addr.abs(leftBinding)));
            }
            b.add(new MicroOp.Sec());
            b.add(new MicroOp.Sbc(rightAddr));
            b.add(new MicroOp.Branch(BranchCond.V_CLR, "!+"));
            b.add(new MicroOp.Eor(Addr.imm("#$80")));
            b.add(new MicroOp.Label("!:"));
            return new CompareBoolPlan(List.copyOf(b.build().getOps()), trueCond);
        }

        Addr rightAddr = directByteCompareAddr(compare.right());
        if (rightAddr == null) return null;
        RegisterId leftReg = registerIdForValue(compare.left());
        if (leftReg != null) {
            MicroOp.Cmp cmp = new MicroOp.Cmp(leftReg, rightAddr);
            return cmp.info(cpu) == null ? null : new CompareBoolPlan(List.of(cmp), trueCond);
        }
        String leftBinding = directMemoryBinding(compare.left());
        if (leftBinding == null) return null;
        MicroOp.Load load = new MicroOp.Load(RegisterId.A, leftBinding.charAt(0) == 'z' ? Addr.zp(leftBinding) : Addr.abs(leftBinding));
        MicroOp.Cmp cmp = new MicroOp.Cmp(RegisterId.A, rightAddr);
        if (load.info(cpu) == null || cmp.info(cpu) == null) return null;
        return new CompareBoolPlan(List.of(load, cmp), trueCond);
    }

    private static BranchCond compareTrueCond(ValueSlot.CompareResult compare) {
        return switch (compare.op()) {
            case "EQ" -> BranchCond.EQ;
            case "NEQ" -> BranchCond.NEQ;
            case "LT" -> compare.signed() ? BranchCond.MINUS : BranchCond.LT_U;
            case "GE" -> compare.signed() ? BranchCond.PLUS : BranchCond.GE_U;
            default -> null;
        };
    }

    private static MicroOps compareBoolOps(
            List<MicroOp> prefix,
            BranchCond trueCond,
            ResourceNode dstNode,
            String dstBinding,
            boolean dstZp,
            Cpu65xx cpu) {
        try {
            MicroOps.Builder b = MicroOps.builder(cpu);
            for (MicroOp op : prefix) b.add(op);
            b.add(new MicroOp.Branch(invertBranch(trueCond), "!+"));
            b.add(new MicroOp.LoadImm(RegisterId.A, "#1"));
            b.add(new MicroOp.Branch(BranchCond.NEQ, "!++"));
            b.add(new MicroOp.Label("!:"));
            b.add(new MicroOp.LoadImm(RegisterId.A, "#0"));
            b.add(new MicroOp.Label("!:"));
            if (dstNode == ResourceNode.M) {
                b.add(new MicroOp.Store(RegisterId.A, dstZp ? Addr.zp(dstBinding) : Addr.abs(dstBinding)));
            } else {
                RegisterId dstReg = registerIdForNode(dstNode);
                if (dstReg == null) return null;
                if (dstReg != RegisterId.A) b.add(new MicroOp.Transfer(RegisterId.A, dstReg));
            }
            return b.build();
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static BranchCond invertBranch(BranchCond cond) {
        return switch (cond) {
            case EQ -> BranchCond.NEQ;
            case NEQ -> BranchCond.EQ;
            case LT_U -> BranchCond.GE_U;
            case GE_U -> BranchCond.LT_U;
            case MINUS, LT_S -> BranchCond.PLUS;
            case PLUS, GE_S -> BranchCond.MINUS;
            default -> throw new IllegalArgumentException("Cannot invert branch condition " + cond);
        };
    }

    private static RegisterId registerIdForNode(ResourceNode node) {
        return switch (node) {
            case A -> RegisterId.A;
            case X -> RegisterId.X;
            case Y -> RegisterId.Y;
            case Z -> RegisterId.Z;
            default -> null;
        };
    }

    private static boolean supportsDirectUnsignedBranch(String op) {
        return "EQ".equals(op) || "NEQ".equals(op) || "LT".equals(op) || "GE".equals(op);
    }

    private static boolean isZeroConst(ValueSlot value) {
        return value instanceof ValueSlot.Const c && c.value() == 0;
    }

    private static RegisterId registerIdForValue(ValueSlot value) {
        if (!(value instanceof ValueSlot.Binding binding)) return null;
        return switch (binding.name()) {
            case "aval" -> RegisterId.A;
            case "xval" -> RegisterId.X;
            case "yval" -> RegisterId.Y;
            case "zval" -> RegisterId.Z;
            default -> null;
        };
    }

    private static String directMemoryBinding(ValueSlot value) {
        if (!(value instanceof ValueSlot.Binding binding)) return null;
        String name = binding.name();
        if (name == null || name.isEmpty()) return null;
        return (name.charAt(0) == 'm' || name.charAt(0) == 'z') ? name : null;
    }

    private static Addr directByteCompareAddr(ValueSlot value) {
        if (value instanceof ValueSlot.Const c) return Addr.imm("#" + c.value());
        if (!(value instanceof ValueSlot.Binding binding)) return null;
        String name = binding.name();
        if (name == null || name.isEmpty()) return null;
        return switch (name.charAt(0)) {
            case 'c' -> Addr.imm("#{" + name + "}");
            case 'm' -> Addr.abs(name);
            case 'z' -> Addr.zp(name);
            default -> null;
        };
    }

    private static boolean stateContainsValue(MachineState state, ValueSlot value) {
        RegisterId reg = registerIdForValue(value);
        if (reg != null) {
            ResourceNode node = switch (reg) {
                case A -> ResourceNode.A;
                case X -> ResourceNode.X;
                case Y -> ResourceNode.Y;
                case Z -> ResourceNode.Z;
                default -> null;
            };
            return node != null && state.get(node).matches(value);
        }
        if (value instanceof ValueSlot.Const) return true;
        if (value instanceof ValueSlot.Binding binding) {
            String name = binding.name();
            if (name == null || name.isEmpty()) return false;
            return state.getMem(new MemKey.Binding(name)).matches(value);
        }
        return false;
    }

    /**
     * Producer-table indexed/deref load emitters for one binding.
     */
    public static void emitIndexedLoadProducers(
            MemKey.Binding bindingKey,
            boolean isConst,
            boolean isZp,
            ResourceSet resources,
            Cpu65xx cpu,
            MachineState goalState,
            ScratchSlot scratchTemp,
            ScratchSlot scratchPtr,
            ScratchSlot scratchSavedY,
            List<FragmentEdge> out) {
        String binding = bindingKey.name();
        emitIndexedLoadByte1Producers(bindingKey, isConst, isZp, resources, cpu, goalState, out);
        if (isConst && resources.contains(ResourceNode.X)) {
            MicroOp ldaAbx = new MicroOp.Load(RegisterId.A, new Addr.AbsIdxX(binding));
            if (ldaAbx.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot idx = s.get(ResourceNode.X);
                            if (idx instanceof ValueSlot.Unknown) return false;
                            ValueSlot val = new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), idx);
                            return goalState.containsSubterm(val);
                        },
                        s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), s.get(ResourceNode.X))),
                        ldaAbx, cpu));
            }

            MicroOp ldyAbx = new MicroOp.Load(RegisterId.Y, new Addr.AbsIdxX(binding));
            if (ldyAbx.info(cpu) != null && resources.contains(ResourceNode.Y)) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot idx = s.get(ResourceNode.X);
                            if (idx instanceof ValueSlot.Unknown) return false;
                            ValueSlot val = new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), idx);
                            return goalState.containsSubterm(val);
                        },
                        s -> s.withRegister(ResourceNode.Y,
                                new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), s.get(ResourceNode.X))),
                        ldyAbx, cpu));
            }
        }

        if (isConst) {
            MicroOp ldaAby = new MicroOp.Load(RegisterId.A, new Addr.AbsIdxY(binding));
            if (ldaAby.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot idx = s.get(ResourceNode.Y);
                            if (idx instanceof ValueSlot.Unknown) return false;
                            ValueSlot val = new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), idx);
                            return goalState.containsSubterm(val);
                        },
                        s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), s.get(ResourceNode.Y))),
                        ldaAby, cpu));
            }

            MicroOp ldxAby = new MicroOp.Load(RegisterId.X, new Addr.AbsIdxY(binding));
            if (ldxAby.info(cpu) != null && resources.contains(ResourceNode.X)) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot idx = s.get(ResourceNode.Y);
                            if (idx instanceof ValueSlot.Unknown) return false;
                            ValueSlot val = new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), idx);
                            return goalState.containsSubterm(val);
                        },
                        s -> s.withRegister(ResourceNode.X,
                                new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), s.get(ResourceNode.Y))),
                        ldxAby, cpu));
            }
        }

        if (isZp && !isConst) {
            MicroOp ldaIzy = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(binding));
            if (ldaIzy.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot base = s.getMem(bindingKey);
                            ValueSlot idx = s.get(ResourceNode.Y);
                            if (base instanceof ValueSlot.Unknown || idx instanceof ValueSlot.Unknown) return false;
                            return goalState.containsSubterm(new ValueSlot.IndexedLoad(base, idx));
                        },
                        s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.IndexedLoad(s.getMem(bindingKey), s.get(ResourceNode.Y))),
                        ldaIzy, cpu));
            }

            if (resources.contains(ResourceNode.X) && resources.contains(ResourceNode.Y)) {
                MicroOp stxZp     = new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(scratchTemp));
                MicroOp ldyZp     = new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(scratchTemp));
                MicroOp ldaIzyX   = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(binding));
                if (stxZp.info(cpu) != null && ldyZp.info(cpu) != null && ldaIzyX.info(cpu) != null) {
                    out.add(new FragmentEdge(
                            s -> {
                                ValueSlot base = s.getMem(bindingKey);
                                ValueSlot idx = s.get(ResourceNode.X);
                                if (base instanceof ValueSlot.Unknown || idx instanceof ValueSlot.Unknown) return false;
                                return goalState.containsSubterm(new ValueSlot.IndexedLoad(base, idx));
                            },
                            s -> s.withRegister(ResourceNode.A,
                                    new ValueSlot.IndexedLoad(s.getMem(bindingKey), s.get(ResourceNode.X))),
                            MicroOps.of(cpu, stxZp, ldyZp, ldaIzyX)));
                }
            }

            MicroOp ldyImm     = new MicroOp.LoadImm(RegisterId.Y, "#0");
            MicroOp ldaIzyConst = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(binding));
            if (ldyImm.info(cpu) != null && ldaIzyConst.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot base = s.getMem(bindingKey);
                            if (base instanceof ValueSlot.Unknown) return false;
                            return goalState.containsSubterm(new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)));
                        },
                        s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.IndexedLoad(s.getMem(bindingKey), new ValueSlot.Const(0))),
                        MicroOps.of(cpu, ldyImm, ldaIzyConst)));
            }
        }

        if (isZp && !isConst && resources.contains(ResourceNode.Z)) {
            MicroOp ldaIzz = new MicroOp.Load(RegisterId.A, new Addr.ZpIndIdx(binding, RegisterId.Z));
            if (ldaIzz.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot base = s.getMem(bindingKey);
                            ValueSlot idx = s.get(ResourceNode.Z);
                            if (base instanceof ValueSlot.Unknown || idx instanceof ValueSlot.Unknown) return false;
                            return goalState.containsSubterm(new ValueSlot.IndexedLoad(base, idx));
                        },
                        s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.IndexedLoad(s.getMem(bindingKey), s.get(ResourceNode.Z))),
                        ldaIzz, cpu));
            }
        }

        if (!isConst && !isZp) {
            MicroOp styZp        = new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(scratchPtr));
            MicroOp ldyAbsLo     = new MicroOp.Load(RegisterId.Y, Addr.abs(binding));
            MicroOp ldyAbsHi     = new MicroOp.Load(RegisterId.Y, Addr.absOff(binding, 1));
            MicroOp styZpHi      = new MicroOp.Store(RegisterId.Y, new Addr.ZpScratchOff(scratchPtr, 1));
            MicroOp ldyImm       = new MicroOp.LoadImm(RegisterId.Y, "#0");
            MicroOp ldaIzyScratch = new MicroOp.Load(RegisterId.A,
                    new Addr.ZpScratchIndIdx(scratchPtr, RegisterId.Y));
            boolean haveCore = styZp.info(cpu) != null && ldyAbsLo.info(cpu) != null
                    && ldyAbsHi.info(cpu) != null && styZpHi.info(cpu) != null
                    && ldaIzyScratch.info(cpu) != null;

            if (haveCore && ldyImm.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot base = s.getMem(bindingKey);
                            if (base instanceof ValueSlot.Unknown) return false;
                            return goalState.containsSubterm(new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)));
                        },
                        s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.IndexedLoad(s.getMem(bindingKey), new ValueSlot.Const(0))),
                        MicroOps.of(cpu, ldyAbsLo, styZp, ldyAbsHi, styZpHi, ldyImm, ldaIzyScratch)));
            }

            MicroOp styScratchSaved = new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(scratchSavedY));
            MicroOp ldyScratchSaved = new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(scratchSavedY));
            if (haveCore && styScratchSaved.info(cpu) != null && ldyScratchSaved.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot base = s.getMem(bindingKey);
                            ValueSlot idx = s.get(ResourceNode.Y);
                            if (base instanceof ValueSlot.Unknown || idx instanceof ValueSlot.Unknown) return false;
                            return goalState.containsSubterm(new ValueSlot.IndexedLoad(base, idx));
                        },
                        s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.IndexedLoad(s.getMem(bindingKey), s.get(ResourceNode.Y))),
                        MicroOps.of(cpu, styScratchSaved, ldyAbsLo, styZp, ldyAbsHi, styZpHi, ldyScratchSaved, ldaIzyScratch)));
            }
        }
    }

    private static void emitIndexedLoadByte1Producers(
            MemKey.Binding bindingKey,
            boolean isConst,
            boolean isZp,
            ResourceSet resources,
            Cpu65xx cpu,
            MachineState goalState,
            List<FragmentEdge> out) {
        String binding = bindingKey.name();
        ValueSlot base = new ValueSlot.Binding(binding);

        if (isConst && resources.contains(ResourceNode.X)) {
            MicroOp loadAbxOff = new MicroOp.Load(RegisterId.A, new Addr.AbsIdxXOff(binding, 1));
            if (loadAbxOff.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot idx = s.get(ResourceNode.X);
                            if (idx instanceof ValueSlot.Unknown) return false;
                            return goalState.containsSubterm(new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, idx), 1));
                        },
                        s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, s.get(ResourceNode.X)), 1)),
                        loadAbxOff, cpu));
            }
        }

        if (isConst && resources.contains(ResourceNode.Y)) {
            MicroOp loadAbyOff = new MicroOp.Load(RegisterId.A, new Addr.AbsIdxYOff(binding, 1));
            if (loadAbyOff.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot idx = s.get(ResourceNode.Y);
                            if (idx instanceof ValueSlot.Unknown) return false;
                            return goalState.containsSubterm(new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, idx), 1));
                        },
                        s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, s.get(ResourceNode.Y)), 1)),
                        loadAbyOff, cpu));
            }
        }

        if (isZp && !isConst && resources.contains(ResourceNode.Y)) {
            MicroOp ldyOne = new MicroOp.LoadImm(RegisterId.Y, "#1");
            MicroOp ldaIzy = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(binding));
            if (ldyOne.info(cpu) != null && ldaIzy.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> !(s.getMem(bindingKey) instanceof ValueSlot.Unknown)
                                && goalState.containsSubterm(new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)), 1)),
                        s -> s.withRegister(ResourceNode.Y, new ValueSlot.Const(1))
                                .withRegister(ResourceNode.A,
                                        new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)), 1)),
                        MicroOps.of(cpu, ldyOne, ldaIzy)));
            }

            MicroOp iny = new MicroOp.IncReg(RegisterId.Y);
            if (iny.info(cpu) != null && ldaIzy.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot idx = s.get(ResourceNode.Y);
                            if (s.getMem(bindingKey) instanceof ValueSlot.Unknown || idx instanceof ValueSlot.Unknown) return false;
                            return goalState.containsSubterm(new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, idx), 1));
                        },
                        s -> s.withRegister(ResourceNode.Y, ValueSlotAlgebra.applyDelta(s.get(ResourceNode.Y), 1))
                                .withRegister(ResourceNode.A,
                                        new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, s.get(ResourceNode.Y)), 1)),
                        MicroOps.of(cpu, iny, ldaIzy)));
            }

            for (String constIndexBinding : collectRequestedIndexedByteExtractConstBindings(goalState, base, 1)) {
                MicroOp ldyConstPlusOne = new MicroOp.LoadImm(RegisterId.Y, "#{" + constIndexBinding + "}+1");
                if (ldyConstPlusOne.info(cpu) == null || ldaIzy.info(cpu) == null) continue;
                ValueSlot idx = new ValueSlot.Binding(constIndexBinding);
                out.add(new FragmentEdge(
                        s -> !(s.getMem(bindingKey) instanceof ValueSlot.Unknown)
                                && goalState.containsSubterm(new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, idx), 1)),
                        s -> s.withRegister(ResourceNode.Y,
                                        new ValueSlot.Result(AluOp.PLUS, idx, new ValueSlot.Const(1)))
                                .withRegister(ResourceNode.A,
                                        new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, idx), 1)),
                        MicroOps.of(cpu, ldyConstPlusOne, ldaIzy)));
            }
        }
    }

    private static Set<String> collectRequestedIndexedByteExtractConstBindings(
            MachineState goalState,
            ValueSlot base,
            int byteOffset) {
        Set<String> out = new LinkedHashSet<>();
        for (ValueSlot term : collectUnsatisfiedSubterms(MachineState.empty(), goalState)) {
            if (!(term instanceof ValueSlot.ByteOf byteOf) || byteOf.byteIndex() != byteOffset) continue;
            if (!(byteOf.operand() instanceof ValueSlot.IndexedLoad indexedLoad)) continue;
            if (!indexedLoad.ptr().equals(base)) continue;
            if (indexedLoad.idx() instanceof ValueSlot.Binding binding && binding.name() != null && !binding.name().isEmpty()) {
                if (binding.name().charAt(0) == 'c') out.add(binding.name());
            }
        }
        return out;
    }

    /**
     * Producer-table indexed/deref ALU emitters for one binding.
     */
    public static void emitIndexedAluProducers(
            MemKey.Binding bindingKey,
            boolean isConst,
            boolean isZp,
            ResourceSet resources,
            Cpu65xx cpu,
            MachineState goalState,
            ScratchSlot scratchTemp,
            ScratchSlot scratchPtr,
            ScratchSlot scratchSavedY,
            List<FragmentEdge> out) {
        String binding = bindingKey.name();
        for (AluOp aluOp : AluOp.values()) {
            CarryState required = aluOp.requiredCarry();
            MicroOp carryOp = null;
            if (required == CarryState.CLEAR) {
                carryOp = new MicroOp.Clc();
                if (carryOp.info(cpu) == null) continue;
            } else if (required == CarryState.SET) {
                carryOp = new MicroOp.Sec();
                if (carryOp.info(cpu) == null) continue;
            }

            if (isConst && resources.contains(ResourceNode.X)) {
                MicroOp aluOpMicro = aluOp.toMicroOp(new Addr.AbsIdxX(binding));
                if (aluOpMicro.info(cpu) != null) {
                    MicroOps.Builder b = MicroOps.builder(cpu);
                    if (carryOp != null) b.add(carryOp);
                    b.add(aluOpMicro);
                    out.add(new FragmentEdge(
                            s -> {
                                ValueSlot idx = s.get(ResourceNode.X);
                                if (idx instanceof ValueSlot.Unknown) return false;
                                ValueSlot right = new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), idx);
                                if (!canApplyAlu(s, right)) return false;
                                return goalState.containsSubterm(new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right));
                            },
                            s -> {
                                ValueSlot right = new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), s.get(ResourceNode.X));
                                return s.withRegister(ResourceNode.A, new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right))
                                        .withCarry(CarryState.UNKNOWN);
                            },
                            b.build()));
                }
            }

            if (isConst) {
                MicroOp aluOpMicro = aluOp.toMicroOp(new Addr.AbsIdxY(binding));
                if (aluOpMicro.info(cpu) != null) {
                    MicroOps.Builder b = MicroOps.builder(cpu);
                    if (carryOp != null) b.add(carryOp);
                    b.add(aluOpMicro);
                    out.add(new FragmentEdge(
                            s -> {
                                ValueSlot idx = s.get(ResourceNode.Y);
                                if (idx instanceof ValueSlot.Unknown) return false;
                                ValueSlot right = new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), idx);
                                if (!canApplyAlu(s, right)) return false;
                                return goalState.containsSubterm(new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right));
                            },
                            s -> {
                                ValueSlot right = new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), s.get(ResourceNode.Y));
                                return s.withRegister(ResourceNode.A, new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right))
                                        .withCarry(CarryState.UNKNOWN);
                            },
                            b.build()));
                }
            }

            if (isZp && !isConst) {
                MicroOp aluOpMicro = aluOp.toMicroOp(new Addr.ZpIndY(binding));
                if (aluOpMicro.info(cpu) != null) {
                    MicroOps.Builder direct = MicroOps.builder(cpu);
                    if (carryOp != null) direct.add(carryOp);
                    direct.add(aluOpMicro);

                    out.add(new FragmentEdge(
                            s -> {
                                ValueSlot base = s.getMem(bindingKey);
                                ValueSlot idx = s.get(ResourceNode.Y);
                                if (base instanceof ValueSlot.Unknown || idx instanceof ValueSlot.Unknown) return false;
                                ValueSlot right = new ValueSlot.IndexedLoad(base, idx);
                                if (!canApplyAlu(s, right)) return false;
                                return goalState.containsSubterm(new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right));
                            },
                            s -> {
                                ValueSlot right = new ValueSlot.IndexedLoad(s.getMem(bindingKey), s.get(ResourceNode.Y));
                                return s.withRegister(ResourceNode.A, new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right))
                                        .withCarry(CarryState.UNKNOWN);
                            },
                            direct.build()));

                    if (resources.contains(ResourceNode.X) && resources.contains(ResourceNode.Y)) {
                        MicroOp stxZp   = new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(scratchTemp));
                        MicroOp ldyZpSc = new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(scratchTemp));
                        if (stxZp.info(cpu) != null && ldyZpSc.info(cpu) != null) {
                            MicroOps.Builder macro = MicroOps.builder(cpu).add(stxZp).add(ldyZpSc);
                            if (carryOp != null) macro.add(carryOp);
                            macro.add(aluOpMicro);
                            out.add(new FragmentEdge(
                                    s -> {
                                        ValueSlot base = s.getMem(bindingKey);
                                        ValueSlot idx = s.get(ResourceNode.X);
                                        if (base instanceof ValueSlot.Unknown || idx instanceof ValueSlot.Unknown) return false;
                                        ValueSlot right = new ValueSlot.IndexedLoad(base, idx);
                                        if (!canApplyAlu(s, right)) return false;
                                        return goalState.containsSubterm(new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right));
                                    },
                                    s -> {
                                        ValueSlot right = new ValueSlot.IndexedLoad(s.getMem(bindingKey), s.get(ResourceNode.X));
                                        return s.withRegister(ResourceNode.A, new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right))
                                                .withCarry(CarryState.UNKNOWN);
                                    },
                                    macro.build()));
                        }
                    }

                    MicroOp ldyImm = new MicroOp.LoadImm(RegisterId.Y, "#0");
                    if (ldyImm.info(cpu) != null) {
                        MicroOps.Builder derefZp = MicroOps.builder(cpu).add(ldyImm);
                        if (carryOp != null) derefZp.add(carryOp);
                        derefZp.add(aluOpMicro);
                        out.add(new FragmentEdge(
                                s -> {
                                    ValueSlot base = s.getMem(bindingKey);
                                    if (base instanceof ValueSlot.Unknown) return false;
                                    ValueSlot right = new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0));
                                    if (!canApplyAlu(s, right)) return false;
                                    return goalState.containsSubterm(new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right));
                                },
                                s -> {
                                    ValueSlot right = new ValueSlot.IndexedLoad(s.getMem(bindingKey), new ValueSlot.Const(0));
                                    return s.withRegister(ResourceNode.A, new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right))
                                            .withCarry(CarryState.UNKNOWN);
                                },
                                derefZp.build()));
                    }
                }
            }

            if (!isConst && !isZp) {
                MicroOp styZp    = new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(scratchPtr));
                MicroOp ldyAbsLo = new MicroOp.Load(RegisterId.Y, Addr.abs(binding));
                MicroOp ldyAbsHi = new MicroOp.Load(RegisterId.Y, Addr.absOff(binding, 1));
                MicroOp styZpHi  = new MicroOp.Store(RegisterId.Y, new Addr.ZpScratchOff(scratchPtr, 1));
                MicroOp ldyImm   = new MicroOp.LoadImm(RegisterId.Y, "#0");
                MicroOp ldyZp    = new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(scratchSavedY));
                MicroOp styScratchSaved = new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(scratchSavedY));
                MicroOp aluOpMicro = aluOp.toMicroOp(new Addr.ZpScratchIndIdx(scratchPtr, RegisterId.Y));
                if (styZp.info(cpu) == null || ldyAbsLo.info(cpu) == null || ldyAbsHi.info(cpu) == null
                        || styZpHi.info(cpu) == null || aluOpMicro.info(cpu) == null) continue;

                List<MicroOp> derefMemOps = List.of(ldyAbsLo, styZp, ldyAbsHi, styZpHi);

                if (ldyImm.info(cpu) != null) {
                    MicroOps.Builder b = MicroOps.builder(cpu).addAll(derefMemOps).add(ldyImm);
                    if (carryOp != null) b.add(carryOp);
                    b.add(aluOpMicro);
                    out.add(new FragmentEdge(
                            s -> {
                                ValueSlot base = s.getMem(bindingKey);
                                if (base instanceof ValueSlot.Unknown) return false;
                                ValueSlot right = new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0));
                                if (!canApplyAlu(s, right)) return false;
                                return goalState.containsSubterm(new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right));
                            },
                            s -> {
                                ValueSlot right = new ValueSlot.IndexedLoad(s.getMem(bindingKey), new ValueSlot.Const(0));
                                return s.withRegister(ResourceNode.A, new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right))
                                        .withCarry(CarryState.UNKNOWN);
                            },
                            b.build()));
                }

                if (ldyZp.info(cpu) != null && styScratchSaved.info(cpu) != null) {
                    MicroOps.Builder b = MicroOps.builder(cpu).add(styScratchSaved).addAll(derefMemOps).add(ldyZp);
                    if (carryOp != null) b.add(carryOp);
                    b.add(aluOpMicro);
                    out.add(new FragmentEdge(
                            s -> {
                                ValueSlot base = s.getMem(bindingKey);
                                ValueSlot idx = s.get(ResourceNode.Y);
                                if (base instanceof ValueSlot.Unknown || idx instanceof ValueSlot.Unknown) return false;
                                ValueSlot right = new ValueSlot.IndexedLoad(base, idx);
                                if (!canApplyAlu(s, right)) return false;
                                return goalState.containsSubterm(new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right));
                            },
                            s -> {
                                ValueSlot right = new ValueSlot.IndexedLoad(s.getMem(bindingKey), s.get(ResourceNode.Y));
                                return s.withRegister(ResourceNode.A, new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right))
                                        .withCarry(CarryState.UNKNOWN);
                            },
                            b.build()));
                }
            }
        }
    }

    /**
     * Producer-table literal-constant emitters used by expression goals with raw numbers.
     *
     * <p>This keeps numeric literals in the graph path (no legacy bypass), while avoiding
     * large detours to synthesize {@link ValueSlot.Const} values indirectly.
     */
    public static void emitLiteralConstProducers(
            Set<ProducerRequest> requests,
            ResourceSet resources,
            Cpu65xx cpu,
            MachineState goalState,
            boolean allowAlu,
            List<FragmentEdge> out) {
        Set<Integer> literals = requestedLiteralConsts(requests);
        if (literals.isEmpty()) return;

        for (Integer literal : literals) {
            emitLiteralLoad(RegisterId.A, ResourceNode.A, literal, cpu, out);
            if (resources.contains(ResourceNode.X)) emitLiteralLoad(RegisterId.X, ResourceNode.X, literal, cpu, out);
            if (resources.contains(ResourceNode.Y)) emitLiteralLoad(RegisterId.Y, ResourceNode.Y, literal, cpu, out);
            if (resources.contains(ResourceNode.Z)) emitLiteralLoad(RegisterId.Z, ResourceNode.Z, literal, cpu, out);

            if (!allowAlu) continue;
            for (AluOp aluOp : AluOp.values()) {
                CarryState required = aluOp.requiredCarry();
                MicroOp carryOp = null;
                if (required == CarryState.CLEAR) {
                    carryOp = new MicroOp.Clc();
                    if (carryOp.info(cpu) == null) continue;
                } else if (required == CarryState.SET) {
                    carryOp = new MicroOp.Sec();
                    if (carryOp.info(cpu) == null) continue;
                }

                ValueSlot right = new ValueSlot.Const(literal);
                // Use ImmInt (hex format: #$NN) so the emitted instruction matches
                // hand-written corpus templates (e.g. "eor #$ff" not "eor #255").
                MicroOp aluOpMicro = aluOp.toMicroOp(Addr.imm(literal));
                if (aluOpMicro.info(cpu) == null) continue;

                MicroOps.Builder b = MicroOps.builder(cpu);
                if (carryOp != null) b.add(carryOp);
                b.add(aluOpMicro);
                out.add(new FragmentEdge(
                        s -> {
                            if (!canApplyAlu(s, right)) return false;
                            return goalState.containsSubterm(new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right));
                        },
                        s -> s.withRegister(ResourceNode.A, new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right))
                                .withCarry(CarryState.UNKNOWN),
                        b.build()));
            }
        }
    }

    /**
     * Producer-table primitive register +/-1 result emitters.
     *
     * <p>These emit only one-step {@code inc/dec} edges. Repeated applications are kept in the
     * graph as primitive transitions, while {@link ValueSlotAlgebra#applyDelta(ValueSlot, int)}
     * canonicalizes the semantic state so the resulting value still matches flat goals like
     * {@code Result(PLUS, x, Const(3))} rather than nesting {@code ((x+1)+1)+1}.
     */
    public static void emitRegisterIncDecPrimitiveProducers(
            Set<ProducerRequest> requests,
            ResourceSet resources,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        if (!needsKind(requests, ProducerKind.RESULT)) return;
        if (!resources.contains(ResourceNode.X) && !resources.contains(ResourceNode.Y)) return;

        List<ValueSlot> resultTerms = requests.stream()
                .filter(req -> req.kind() == ProducerKind.RESULT)
                .map(ProducerRequest::term)
                .toList();
        if (resultTerms.isEmpty()) return;

        if (resources.contains(ResourceNode.X)) {
            emitRegisterIncDecPrimitiveProducer(ResourceNode.X, RegisterId.X, +1, cpu, resultTerms, out);
            emitRegisterIncDecPrimitiveProducer(ResourceNode.X, RegisterId.X, -1, cpu, resultTerms, out);
        }
        if (resources.contains(ResourceNode.Y)) {
            emitRegisterIncDecPrimitiveProducer(ResourceNode.Y, RegisterId.Y, +1, cpu, resultTerms, out);
            emitRegisterIncDecPrimitiveProducer(ResourceNode.Y, RegisterId.Y, -1, cpu, resultTerms, out);
        }
    }

    /**
     * Stage-8d nested-q indexed-load macro-edges.
     *
     * <p>These cover the remaining generator-local nested-q load families by expressing them as
     * direct graph producers for structural {@link ValueSlot.IndexedLoad} goals:
     * <ul>
     *   <li>{@code A = ((_deref_qc))[y]}</li>
     *   <li>{@code A = (qz[y])[m]}</li>
     *   <li>{@code A = (qz[y])[x]}</li>
     * </ul>
     */
    public static void emitNestedIndexedLoadMacroProducers(
            Set<ProducerRequest> requests,
            Cpu65xx cpu,
            MachineState goalState,
            ScratchSlot scratchTemp,
            ScratchSlot scratchPtr,
            List<FragmentEdge> out) {
        if (!needsKind(requests, ProducerKind.INDEXED_LOAD)) return;

        for (String binding : collectNestedQConstIndexedLoadBindings(goalState)) {
            MicroOp loadLo = new MicroOp.Load(RegisterId.A, Addr.abs(binding));
            MicroOp storeLo = new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(scratchPtr));
            MicroOp loadHi = new MicroOp.Load(RegisterId.A, Addr.absOff(binding, 1));
            MicroOp storeHi = new MicroOp.Store(RegisterId.A, new Addr.ZpScratchOff(scratchPtr, 1));
            MicroOp loadFinal = new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(scratchPtr, RegisterId.Y));
            if (loadLo.info(cpu) == null || storeLo.info(cpu) == null || loadHi.info(cpu) == null
                    || storeHi.info(cpu) == null || loadFinal.info(cpu) == null) continue;

            ValueSlot ptrWord = qPointerWord(binding);
            ValueSlot goalValue = new ValueSlot.IndexedLoad(ptrWord, new ValueSlot.Binding("yval"));
            MemKey.Binding ptrKey = new MemKey.Binding(binding);
            out.add(new FragmentEdge(
                    s -> !(s.getMem(ptrKey) instanceof ValueSlot.Unknown)
                            && !(s.get(ResourceNode.Y) instanceof ValueSlot.Unknown)
                            && goalState.containsSubterm(goalValue),
                    s -> s.withMem(new MemKey.ScratchPtr(scratchPtr), ptrWord)
                            .withRegister(ResourceNode.A, goalValue),
                    MicroOps.of(cpu, loadLo, storeLo, loadHi, storeHi, loadFinal)));
        }

        for (NestedQIndexedPointerLoadSpec spec : collectNestedQIndexedPointerLoadSpecs(goalState)) {
            MemKey.Binding ptrKey = new MemKey.Binding(spec.pointerBinding());
            ValueSlot ptrWord = new ValueSlot.WordValue(
                    new ValueSlot.IndexedLoad(qPointerWord(spec.pointerBinding()), new ValueSlot.Binding("yval")),
                    new ValueSlot.IndexedLoad(
                            qPointerWord(spec.pointerBinding()),
                            ValueSlotAlgebra.canonicalResult(AluOp.PLUS, new ValueSlot.Binding("yval"), new ValueSlot.Const(1))));

            MicroOp loadLo = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(spec.pointerBinding()));
            MicroOp storeLo = new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(scratchPtr));
            MicroOp incY = new MicroOp.IncReg(RegisterId.Y);
            MicroOp loadHi = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(spec.pointerBinding()));
            MicroOp storeHi = new MicroOp.Store(RegisterId.A, new Addr.ZpScratchOff(scratchPtr, 1));
            MicroOp loadFinal = new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(scratchPtr, RegisterId.Y));
            if (loadLo.info(cpu) == null || storeLo.info(cpu) == null || incY.info(cpu) == null
                    || loadHi.info(cpu) == null || storeHi.info(cpu) == null || loadFinal.info(cpu) == null) {
                continue;
            }

            ValueSlot outerIdx = spec.outerIndexBinding().equals("xval")
                    ? new ValueSlot.Binding("xval")
                    : new ValueSlot.Binding(spec.outerIndexBinding());
            ValueSlot goalValue = new ValueSlot.IndexedLoad(ptrWord, outerIdx);

            if (spec.outerIndexBinding().equals("xval")) {
                MicroOp saveX = new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(scratchTemp));
                MicroOp restoreY = new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(scratchTemp));
                if (saveX.info(cpu) == null || restoreY.info(cpu) == null) continue;
                out.add(new FragmentEdge(
                        s -> !(s.getMem(ptrKey) instanceof ValueSlot.Unknown)
                                && !(s.get(ResourceNode.Y) instanceof ValueSlot.Unknown)
                                && !(s.get(ResourceNode.X) instanceof ValueSlot.Unknown)
                                && goalState.containsSubterm(goalValue),
                        s -> s.withMem(new MemKey.Scratch(scratchTemp), s.get(ResourceNode.X))
                                .withMem(new MemKey.ScratchPtr(scratchPtr), ptrWord)
                                .withRegister(ResourceNode.Y, s.get(ResourceNode.X))
                                .withRegister(ResourceNode.A, goalValue),
                        MicroOps.of(cpu, saveX, loadLo, storeLo, incY, loadHi, storeHi, restoreY, loadFinal)));
            } else {
                MemKey.Binding outerIdxKey = new MemKey.Binding(spec.outerIndexBinding());
                MicroOp loadOuterIdx = new MicroOp.Load(RegisterId.Y, Addr.abs(spec.outerIndexBinding()));
                if (loadOuterIdx.info(cpu) == null) continue;
                out.add(new FragmentEdge(
                        s -> !(s.getMem(ptrKey) instanceof ValueSlot.Unknown)
                                && !(s.get(ResourceNode.Y) instanceof ValueSlot.Unknown)
                                && !(s.getMem(outerIdxKey) instanceof ValueSlot.Unknown)
                                && goalState.containsSubterm(goalValue),
                        s -> s.withMem(new MemKey.ScratchPtr(scratchPtr), ptrWord)
                                .withRegister(ResourceNode.Y, s.getMem(outerIdxKey))
                                .withRegister(ResourceNode.A, goalValue),
                        MicroOps.of(cpu, loadLo, storeLo, incY, loadHi, storeHi, loadOuterIdx, loadFinal)));
            }
        }
    }

    /**
     * Stage-8 nested indexed PLUS macro-edges.
     *
     * <p>These replace the legacy scripted byte-generator helpers for the two remaining
     * unsigned nested-indexed PLUS families:
     * <ul>
     *   <li>{@code (zp),y + outer[(inner[(zp),y])]}</li>
     *   <li>{@code outerL[(innerL[(zp),y])] + outerR[(innerR[(zp),y])]}</li>
     * </ul>
     * The temporary scratch byte is semantically indivisible from the surrounding loads:
     * once the first loaded operand or computed index is committed to scratch, the remaining
     * instructions are forced by the shape of the expression and splitting the sequence cannot
     * improve the optimal A* path.
     */
    public static void emitNestedIndexedPlusMacroProducers(
            Set<ProducerRequest> requests,
            Cpu65xx cpu,
            MachineState goalState,
            ScratchSlot scratchTemp,
            List<FragmentEdge> out) {
        if (!needsKind(requests, ProducerKind.RESULT)) return;

        for (NestedIndexedPlusRightSpec spec : collectNestedIndexedPlusRightSpecs(goalState)) {
            MemKey.Binding leftKey = new MemKey.Binding(spec.leftBinding());
            MemKey.Binding rightOuterKey = new MemKey.Binding(spec.rightOuterBinding());
            MemKey.Binding rightInnerKey = new MemKey.Binding(spec.rightInnerBinding());

            MicroOp loadLeft = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(spec.leftBinding()));
            MicroOp saveLeft = new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(scratchTemp));
            MicroOp loadRightIndex = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(spec.rightInnerBinding()));
            MicroOp moveRightIndexToY = new MicroOp.Transfer(RegisterId.A, RegisterId.Y);
            MicroOp loadRight = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(spec.rightOuterBinding()));
            MicroOp clc = new MicroOp.Clc();
            MicroOp addLeft = new MicroOp.Adc(new Addr.ZpScratch(scratchTemp));
            if (loadLeft.info(cpu) == null || saveLeft.info(cpu) == null
                    || loadRightIndex.info(cpu) == null || moveRightIndexToY.info(cpu) == null
                    || loadRight.info(cpu) == null || clc.info(cpu) == null || addLeft.info(cpu) == null) {
                continue;
            }

            out.add(new FragmentEdge(
                    s -> {
                        ValueSlot y = s.get(ResourceNode.Y);
                        ValueSlot leftBase = s.getMem(leftKey);
                        ValueSlot rightOuterBase = s.getMem(rightOuterKey);
                        ValueSlot rightInnerBase = s.getMem(rightInnerKey);
                        if (y instanceof ValueSlot.Unknown
                                || leftBase instanceof ValueSlot.Unknown
                                || rightOuterBase instanceof ValueSlot.Unknown
                                || rightInnerBase instanceof ValueSlot.Unknown) {
                            return false;
                        }
                        ValueSlot left = new ValueSlot.IndexedLoad(leftBase, y);
                        ValueSlot rightInner = new ValueSlot.IndexedLoad(rightInnerBase, y);
                        ValueSlot right = new ValueSlot.IndexedLoad(rightOuterBase, rightInner);
                        return goalState.containsSubterm(ValueSlotAlgebra.canonicalResult(AluOp.PLUS, left, right));
                    },
                    s -> {
                        ValueSlot y = s.get(ResourceNode.Y);
                        ValueSlot left = new ValueSlot.IndexedLoad(s.getMem(leftKey), y);
                        ValueSlot rightInner = new ValueSlot.IndexedLoad(s.getMem(rightInnerKey), y);
                        ValueSlot right = new ValueSlot.IndexedLoad(s.getMem(rightOuterKey), rightInner);
                        return s.withRegister(ResourceNode.Y, rightInner)
                                .withRegister(ResourceNode.A, ValueSlotAlgebra.canonicalResult(AluOp.PLUS, left, right))
                                .withCarry(CarryState.UNKNOWN);
                    },
                    MicroOps.of(cpu,
                            loadLeft,
                            saveLeft,
                            loadRightIndex,
                            moveRightIndexToY,
                            loadRight,
                            clc,
                            addLeft)));
        }

        for (DoubleNestedIndexedPlusSpec spec : collectDoubleNestedIndexedPlusSpecs(goalState)) {
            MemKey.Binding leftOuterKey = new MemKey.Binding(spec.leftOuterBinding());
            MemKey.Binding leftInnerKey = new MemKey.Binding(spec.leftInnerBinding());
            MemKey.Binding rightOuterKey = new MemKey.Binding(spec.rightOuterBinding());
            MemKey.Binding rightInnerKey = new MemKey.Binding(spec.rightInnerBinding());

            MicroOp loadRightIndex = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(spec.rightInnerBinding()));
            MicroOp saveRightIndex = new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(scratchTemp));
            MicroOp loadLeftIndex = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(spec.leftInnerBinding()));
            MicroOp moveLeftIndexToY = new MicroOp.Transfer(RegisterId.A, RegisterId.Y);
            MicroOp loadLeft = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(spec.leftOuterBinding()));
            MicroOp restoreRightIndexToY = new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(scratchTemp));
            MicroOp clc = new MicroOp.Clc();
            MicroOp addRight = new MicroOp.Adc(new Addr.ZpIndY(spec.rightOuterBinding()));
            if (loadRightIndex.info(cpu) == null || saveRightIndex.info(cpu) == null
                    || loadLeftIndex.info(cpu) == null || moveLeftIndexToY.info(cpu) == null
                    || loadLeft.info(cpu) == null || restoreRightIndexToY.info(cpu) == null
                    || clc.info(cpu) == null || addRight.info(cpu) == null) {
                continue;
            }

            out.add(new FragmentEdge(
                    s -> {
                        ValueSlot y = s.get(ResourceNode.Y);
                        ValueSlot leftOuterBase = s.getMem(leftOuterKey);
                        ValueSlot leftInnerBase = s.getMem(leftInnerKey);
                        ValueSlot rightOuterBase = s.getMem(rightOuterKey);
                        ValueSlot rightInnerBase = s.getMem(rightInnerKey);
                        if (y instanceof ValueSlot.Unknown
                                || leftOuterBase instanceof ValueSlot.Unknown
                                || leftInnerBase instanceof ValueSlot.Unknown
                                || rightOuterBase instanceof ValueSlot.Unknown
                                || rightInnerBase instanceof ValueSlot.Unknown) {
                            return false;
                        }
                        ValueSlot leftInner = new ValueSlot.IndexedLoad(leftInnerBase, y);
                        ValueSlot left = new ValueSlot.IndexedLoad(leftOuterBase, leftInner);
                        ValueSlot rightInner = new ValueSlot.IndexedLoad(rightInnerBase, y);
                        ValueSlot right = new ValueSlot.IndexedLoad(rightOuterBase, rightInner);
                        return goalState.containsSubterm(ValueSlotAlgebra.canonicalResult(AluOp.PLUS, left, right));
                    },
                    s -> {
                        ValueSlot y = s.get(ResourceNode.Y);
                        ValueSlot leftInner = new ValueSlot.IndexedLoad(s.getMem(leftInnerKey), y);
                        ValueSlot left = new ValueSlot.IndexedLoad(s.getMem(leftOuterKey), leftInner);
                        ValueSlot rightInner = new ValueSlot.IndexedLoad(s.getMem(rightInnerKey), y);
                        ValueSlot right = new ValueSlot.IndexedLoad(s.getMem(rightOuterKey), rightInner);
                        return s.withRegister(ResourceNode.Y, rightInner)
                                .withRegister(ResourceNode.A, ValueSlotAlgebra.canonicalResult(AluOp.PLUS, left, right))
                                .withCarry(CarryState.UNKNOWN);
                    },
                    MicroOps.of(cpu,
                            loadRightIndex,
                            saveRightIndex,
                            loadLeftIndex,
                            moveLeftIndexToY,
                            loadLeft,
                            restoreRightIndexToY,
                            clc,
                            addRight)));
        }
    }

    /**
     * Stage-8 macro-edges for the remaining helper-backed nested ALU shapes.
     */
    public static void emitNestedIndexedAluMacroProducers(
            Set<ProducerRequest> requests,
            Cpu65xx cpu,
            MachineState goalState,
            ScratchSlot scratchTemp,
            ScratchSlot scratchPtr,
            List<FragmentEdge> out) {
        if (!needsKind(requests, ProducerKind.RESULT)) return;

        for (ComputedIndexedImmAluSpec spec : collectComputedIndexedImmAluSpecs(goalState)) {
            MemKey.Binding outerKey = new MemKey.Binding(spec.outerBinding());
            MemKey.Binding innerPtrKey = new MemKey.Binding(spec.innerPointerBinding());
            MemKey.Binding immKey = new MemKey.Binding(spec.immBinding());

            MicroOp loadInnerIdx = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(spec.innerPointerBinding()));
            MicroOp moveIdxToY = new MicroOp.Transfer(RegisterId.A, RegisterId.Y);
            MicroOp loadOuter = new MicroOp.Load(RegisterId.A, new Addr.AbsIdxY(spec.outerBinding()));
            MicroOp aluImm = spec.op() == AluOp.AND
                    ? new MicroOp.And(Addr.imm("#{" + spec.immBinding() + "}"))
                    : spec.op() == AluOp.XOR
                    ? new MicroOp.Eor(Addr.imm("#{" + spec.immBinding() + "}"))
                    : null;
            if (aluImm == null || loadInnerIdx.info(cpu) == null || moveIdxToY.info(cpu) == null
                    || loadOuter.info(cpu) == null || aluImm.info(cpu) == null) continue;

            out.add(new FragmentEdge(
                    s -> !(s.getMem(outerKey) instanceof ValueSlot.Unknown)
                            && !(s.getMem(innerPtrKey) instanceof ValueSlot.Unknown)
                            && !(s.getMem(immKey) instanceof ValueSlot.Unknown)
                            && !(s.get(ResourceNode.Y) instanceof ValueSlot.Unknown)
                            && goalState.containsSubterm(new ValueSlot.Result(
                                    spec.op(),
                                    new ValueSlot.IndexedLoad(
                                            new ValueSlot.Binding(spec.outerBinding()),
                                            new ValueSlot.IndexedLoad(new ValueSlot.Binding(spec.innerPointerBinding()), s.get(ResourceNode.Y))),
                                    new ValueSlot.Binding(spec.immBinding()))),
                    s -> {
                        ValueSlot originalY = s.get(ResourceNode.Y);
                        ValueSlot computedIdx = new ValueSlot.IndexedLoad(s.getMem(innerPtrKey), originalY);
                        ValueSlot left = new ValueSlot.IndexedLoad(s.getMem(outerKey), computedIdx);
                        return s.withRegister(ResourceNode.Y, computedIdx)
                                .withRegister(ResourceNode.A, new ValueSlot.Result(spec.op(), left, s.getMem(immKey)))
                                .withCarry(CarryState.UNKNOWN);
                    },
                    MicroOps.of(cpu, loadInnerIdx, moveIdxToY, loadOuter, aluImm)));
        }

        for (NestedQAccAluSpec spec : collectNestedQAccAluSpecs(goalState)) {
            MemKey.Binding ptrKey = new MemKey.Binding(spec.pointerBinding());

            MicroOp loadLo = new MicroOp.Load(RegisterId.Y, new Addr.Abs(spec.pointerBinding()));
            MicroOp storeLo = new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(scratchPtr));
            MicroOp loadHi = new MicroOp.Load(RegisterId.Y, new Addr.AbsOff(spec.pointerBinding(), 1));
            MicroOp storeHi = new MicroOp.Store(RegisterId.Y, new Addr.ZpScratchOff(scratchPtr, 1));
            MicroOp loadYZero = new MicroOp.LoadImm(RegisterId.Y, "#0");
            MicroOp aluScratch = spec.op() == AluOp.AND
                    ? new MicroOp.And(new Addr.ZpScratchIndIdx(scratchPtr, RegisterId.Y))
                    : spec.op() == AluOp.OR
                    ? new MicroOp.Ora(new Addr.ZpScratchIndIdx(scratchPtr, RegisterId.Y))
                    : null;
            if (aluScratch == null || loadLo.info(cpu) == null || storeLo.info(cpu) == null
                    || loadHi.info(cpu) == null || storeHi.info(cpu) == null
                    || loadYZero.info(cpu) == null || aluScratch.info(cpu) == null) continue;

            ValueSlot ptrWord = qPointerWord(spec.pointerBinding());
            out.add(new FragmentEdge(
                    s -> !(s.get(ResourceNode.A) instanceof ValueSlot.Unknown)
                            && !(s.getMem(ptrKey) instanceof ValueSlot.Unknown)
                            && goalState.containsSubterm(new ValueSlot.Result(
                                    spec.op(),
                                    s.get(ResourceNode.A),
                                    new ValueSlot.IndexedLoad(ptrWord, new ValueSlot.Const(0)))),
                    s -> s.withRegister(ResourceNode.Y, new ValueSlot.Const(0))
                            .withMem(new MemKey.ScratchPtr(scratchPtr), ptrWord)
                            .withRegister(ResourceNode.A, new ValueSlot.Result(
                                    spec.op(),
                                    s.get(ResourceNode.A),
                                    new ValueSlot.IndexedLoad(ptrWord, new ValueSlot.Const(0))))
                            .withCarry(CarryState.UNKNOWN),
                    MicroOps.of(cpu, loadLo, storeLo, loadHi, storeHi, loadYZero, aluScratch)));
        }

        for (NestedQLoadImmAluSpec spec : collectNestedQLoadImmAluSpecs(goalState)) {
            MemKey.Binding ptrKey = new MemKey.Binding(spec.pointerBinding());
            MemKey.Binding immKey = new MemKey.Binding(spec.immBinding());

            MicroOp loadLo = new MicroOp.Load(RegisterId.Y, new Addr.Abs(spec.pointerBinding()));
            MicroOp storeLo = new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(scratchPtr));
            MicroOp loadHi = new MicroOp.Load(RegisterId.Y, new Addr.AbsOff(spec.pointerBinding(), 1));
            MicroOp storeHi = new MicroOp.Store(RegisterId.Y, new Addr.ZpScratchOff(scratchPtr, 1));
            MicroOp loadYZero = new MicroOp.LoadImm(RegisterId.Y, "#0");
            MicroOp loadScratch = new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(scratchPtr, RegisterId.Y));
            MicroOp aluImm = spec.op() == AluOp.XOR
                    ? new MicroOp.Eor(Addr.imm("#{" + spec.immBinding() + "}"))
                    : spec.op() == AluOp.AND
                    ? new MicroOp.And(Addr.imm("#{" + spec.immBinding() + "}"))
                    : null;
            if (aluImm == null || loadLo.info(cpu) == null || storeLo.info(cpu) == null
                    || loadHi.info(cpu) == null || storeHi.info(cpu) == null
                    || loadYZero.info(cpu) == null || loadScratch.info(cpu) == null || aluImm.info(cpu) == null) continue;

            ValueSlot ptrWord = qPointerWord(spec.pointerBinding());
            ValueSlot left = new ValueSlot.IndexedLoad(ptrWord, new ValueSlot.Const(0));
            out.add(new FragmentEdge(
                    s -> !(s.getMem(ptrKey) instanceof ValueSlot.Unknown)
                            && !(s.getMem(immKey) instanceof ValueSlot.Unknown)
                            && goalState.containsSubterm(new ValueSlot.Result(spec.op(), left, new ValueSlot.Binding(spec.immBinding()))),
                    s -> s.withRegister(ResourceNode.Y, new ValueSlot.Const(0))
                            .withMem(new MemKey.ScratchPtr(scratchPtr), ptrWord)
                            .withRegister(ResourceNode.A, new ValueSlot.Result(spec.op(), left, s.getMem(immKey)))
                            .withCarry(CarryState.UNKNOWN),
                    MicroOps.of(cpu, loadLo, storeLo, loadHi, storeHi, loadYZero, loadScratch, aluImm)));
        }

        for (AccComputedBorSpec spec : collectAccComputedBorSpecs(goalState)) {
            MemKey.Binding outerKey = new MemKey.Binding(spec.load().outerBinding());
            MemKey.Binding innerPtrKey = new MemKey.Binding(spec.load().innerPointerBinding());
            MemKey scratchKey = new MemKey.Scratch(scratchTemp);

            MicroOps ops = buildComputedIndexedOrScratchOps(cpu, spec.load(), scratchTemp);
            if (ops == null) continue;

            out.add(new FragmentEdge(
                    s -> {
                        ValueSlot left = s.get(ResourceNode.A);
                        if (left instanceof ValueSlot.Unknown || left instanceof ValueSlot.Result) return false;
                        if (s.getMem(outerKey) instanceof ValueSlot.Unknown || s.getMem(innerPtrKey) instanceof ValueSlot.Unknown) return false;
                        ValueSlot right = computedIndexedValue(s, spec.load());
                        return goalState.containsSubterm(new ValueSlot.Result(AluOp.OR, left, right));
                    },
                    s -> {
                        ValueSlot left = s.get(ResourceNode.A);
                        ValueSlot rightIdx = computedIndexValue(s, spec.load());
                        ValueSlot right = new ValueSlot.IndexedLoad(s.getMem(outerKey), rightIdx);
                        return s.withMem(scratchKey, left)
                                .withRegister(ResourceNode.Y, rightIdx)
                                .withRegister(ResourceNode.A, new ValueSlot.Result(AluOp.OR, left, right))
                                .withCarry(CarryState.UNKNOWN);
                    },
                    ops));
        }

        for (ZpComputedBorSpec spec : collectZpComputedBorSpecs(goalState)) {
            MemKey.Binding leftKey = new MemKey.Binding(spec.leftBinding());
            MemKey.Binding outerKey = new MemKey.Binding(spec.load().outerBinding());
            MemKey.Binding innerPtrKey = new MemKey.Binding(spec.load().innerPointerBinding());

            MicroOps ops = buildComputedIndexedOrZpOps(cpu, spec.load(), spec.leftBinding());
            if (ops == null) continue;

            out.add(new FragmentEdge(
                    s -> {
                        if (s.getMem(leftKey) instanceof ValueSlot.Unknown) return false;
                        if (s.getMem(outerKey) instanceof ValueSlot.Unknown || s.getMem(innerPtrKey) instanceof ValueSlot.Unknown) return false;
                        ValueSlot right = computedIndexedValue(s, spec.load());
                        return goalState.containsSubterm(new ValueSlot.Result(AluOp.OR, s.getMem(leftKey), right));
                    },
                    s -> {
                        ValueSlot left = s.getMem(leftKey);
                        ValueSlot rightIdx = computedIndexValue(s, spec.load());
                        ValueSlot right = new ValueSlot.IndexedLoad(s.getMem(outerKey), rightIdx);
                        return s.withRegister(ResourceNode.Y, rightIdx)
                                .withRegister(ResourceNode.A, new ValueSlot.Result(AluOp.OR, left, right))
                                .withCarry(CarryState.UNKNOWN);
                    },
                    ops));
        }

        for (DoubleComputedBorSpec spec : collectDoubleComputedBorSpecs(goalState)) {
            MemKey.Binding leftOuterKey = new MemKey.Binding(spec.left().outerBinding());
            MemKey.Binding leftInnerPtrKey = new MemKey.Binding(spec.left().innerPointerBinding());
            MemKey.Binding rightOuterKey = new MemKey.Binding(spec.right().outerBinding());
            MemKey.Binding rightInnerPtrKey = new MemKey.Binding(spec.right().innerPointerBinding());
            MemKey scratchKey = new MemKey.Scratch(scratchTemp);

            MicroOps ops = buildDoubleComputedIndexedOrOps(cpu, spec.left(), spec.right(), scratchTemp);
            if (ops == null) continue;

            out.add(new FragmentEdge(
                    s -> {
                        if (s.getMem(leftOuterKey) instanceof ValueSlot.Unknown || s.getMem(leftInnerPtrKey) instanceof ValueSlot.Unknown) return false;
                        if (s.getMem(rightOuterKey) instanceof ValueSlot.Unknown || s.getMem(rightInnerPtrKey) instanceof ValueSlot.Unknown) return false;
                        ValueSlot left = computedIndexedValue(s, spec.left());
                        ValueSlot right = computedIndexedValue(s, spec.right());
                        return goalState.containsSubterm(new ValueSlot.Result(AluOp.OR, left, right));
                    },
                    s -> {
                        ValueSlot left = computedIndexedValue(s, spec.left());
                        ValueSlot rightIdx = computedIndexValue(s, spec.right());
                        ValueSlot right = new ValueSlot.IndexedLoad(s.getMem(rightOuterKey), rightIdx);
                        return s.withMem(scratchKey, left)
                                .withRegister(ResourceNode.Y, rightIdx)
                                .withRegister(ResourceNode.A, new ValueSlot.Result(AluOp.OR, left, right))
                                .withCarry(CarryState.UNKNOWN);
                    },
                    ops));
        }
    }

    private static void emitRegisterIncDecPrimitiveProducer(
            ResourceNode regNode,
            RegisterId regId,
            int signedDelta,
            Cpu65xx cpu,
            List<ValueSlot> resultTerms,
            List<FragmentEdge> out) {
        MicroOp step = signedDelta > 0 ? new MicroOp.IncReg(regId) : new MicroOp.DecReg(regId);
        if (step.info(cpu) == null) return;

        out.add(new FragmentEdge(
                s -> {
                    ValueSlot regVal = s.get(regNode);
                    if (regVal instanceof ValueSlot.Unknown) return false;
                    for (ValueSlot term : resultTerms) {
                        OptionalInt remaining = ValueSlotAlgebra.remainingDeltaTo(regVal, term);
                        if (remaining.isPresent() && Integer.signum(remaining.getAsInt()) == Integer.signum(signedDelta)) {
                            return remaining.getAsInt() != 0;
                        }
                    }
                    return false;
                },
                s -> {
                    ValueSlot regVal = s.get(regNode);
                    ValueSlot next = ValueSlotAlgebra.applyDelta(regVal, signedDelta);
                    return s.withRegister(regNode, next)
                            .withCarry(CarryState.UNKNOWN);
                },
                MicroOps.of(cpu, step)));
    }

    private static Set<Integer> requestedLiteralConsts(Set<ProducerRequest> requests) {
        Set<Integer> out = new LinkedHashSet<>();
        for (ProducerRequest req : requests) {
            if (req.term() instanceof ValueSlot.Const c) {
                out.add(c.value());
            }
            if (req.term() instanceof ValueSlot.Result r && r.right() instanceof ValueSlot.Const c) {
                out.add(c.value());
            }
        }
        return out;
    }

    private static Set<String> collectNestedQConstIndexedLoadBindings(MachineState goalState) {
        Set<String> out = new LinkedHashSet<>();
        for (ValueSlot term : collectUnsatisfiedSubterms(MachineState.empty(), goalState)) {
            if (!(term instanceof ValueSlot.IndexedLoad indexed)) continue;
            if (!(indexed.idx() instanceof ValueSlot.Binding idx) || !"yval".equals(idx.name())) continue;
            String binding = qPointerWordBinding(indexed.ptr());
            if (binding != null && !binding.isEmpty() && binding.charAt(0) == 'c') out.add(binding);
        }
        return out;
    }

    private static Set<NestedQIndexedPointerLoadSpec> collectNestedQIndexedPointerLoadSpecs(MachineState goalState) {
        Set<NestedQIndexedPointerLoadSpec> out = new LinkedHashSet<>();
        for (ValueSlot term : collectUnsatisfiedSubterms(MachineState.empty(), goalState)) {
            if (!(term instanceof ValueSlot.IndexedLoad indexed)) continue;
            String pointerBinding = nestedQIndexedPointerBinding(indexed.ptr());
            if (pointerBinding == null) continue;
            if (indexed.idx() instanceof ValueSlot.Binding idx) {
                String idxName = idx.name();
                if ("xval".equals(idxName)) {
                    out.add(new NestedQIndexedPointerLoadSpec(pointerBinding, idxName));
                } else if (idxName != null && !idxName.isEmpty() && idxName.charAt(0) == 'm') {
                    out.add(new NestedQIndexedPointerLoadSpec(pointerBinding, idxName));
                }
            }
        }
        return out;
    }

    private static void emitLiteralLoad(
            RegisterId reg,
            ResourceNode node,
            int literal,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        MicroOp loadImm = new MicroOp.LoadImm(reg, "#" + literal);
        if (loadImm.info(cpu) == null) return;
        out.add(new FragmentEdge(
                s -> true,
                s -> s.withRegister(node, new ValueSlot.Const(literal)),
                loadImm,
                cpu));
    }

    private static boolean canApplyAlu(MachineState state, ValueSlot right) {
        ValueSlot left = state.get(ResourceNode.A);
        if (left instanceof ValueSlot.Unknown) return false;
        if (right instanceof ValueSlot.Unknown) return false;
        return !(left instanceof ValueSlot.Result);
    }

    /**
     * Collect producer requests derived from unsatisfied goal sub-terms.
     */
    public static Set<ProducerRequest> collectRequests(MachineState state, FragmentGoal goal) {
        Set<ProducerRequest> out = new LinkedHashSet<>();
        for (ValueSlot term : collectUnsatisfiedSubterms(state, goal.goalState())) {
            if (term instanceof ValueSlot.Binding) out.add(new ProducerRequest(ProducerKind.BINDING, term));
            if (term instanceof ValueSlot.Const) out.add(new ProducerRequest(ProducerKind.CONST, term));
            if (term instanceof ValueSlot.Result) out.add(new ProducerRequest(ProducerKind.RESULT, term));
            if (term instanceof ValueSlot.Shifted) out.add(new ProducerRequest(ProducerKind.SHIFTED, term));
            if (term instanceof ValueSlot.SignExtend) out.add(new ProducerRequest(ProducerKind.SIGN_EXTEND, term));
            if (term instanceof ValueSlot.IndexedLoad il) {
                out.add(new ProducerRequest(ProducerKind.INDEXED_LOAD, term));
                if (!(il.idx() instanceof ValueSlot.Binding)) {
                    out.add(new ProducerRequest(ProducerKind.COMPUTED_INDEX, term));
                }
            }
            if (term instanceof ValueSlot.WordValue) out.add(new ProducerRequest(ProducerKind.WORD_VALUE, term));
            if (term instanceof ValueSlot.ByteOf) out.add(new ProducerRequest(ProducerKind.BYTE_OF, term));
            if (term instanceof ValueSlot.StoredIndexed) out.add(new ProducerRequest(ProducerKind.STORED_INDEXED, term));
            if (term instanceof ValueSlot.StoredIndexedWide) out.add(new ProducerRequest(ProducerKind.STORED_INDEXED_WIDE, term));
            if (term instanceof ValueSlot.CopiedMemory) out.add(new ProducerRequest(ProducerKind.COPIED_MEMORY, term));
        }
        return java.util.Collections.unmodifiableSet(out);
    }

    public static boolean needsKind(Set<ProducerRequest> requests, ProducerKind kind) {
        for (ProducerRequest req : requests) {
            if (req.kind() == kind) return true;
        }
        return false;
    }

    public static Set<String> referencedBindings(Set<ProducerRequest> requests) {
        Set<String> out = new LinkedHashSet<>();
        for (ProducerRequest req : requests) {
            ValueSlot.collectBindings(req.term(), out);
        }
        return java.util.Collections.unmodifiableSet(out);
    }

    /** Stage 3 primitive producer dispatch for binding-backed edges. */
    public static boolean shouldEmitBindingProducer(MemKey memKey, boolean writable, Set<ProducerRequest> requests) {
        if (writable) return true;
        Set<String> refs = referencedBindings(requests);
        if (refs.isEmpty()) return true;
        if (memKey instanceof MemKey.Binding binding) {
            return refs.contains(binding.name());
        }
        if (memKey instanceof MemKey.BindingOff off) {
            // slotName() returns "name+offset" (e.g. "m2+0") — the format used as the
            // ValueSlot.Binding name in the multiByteAssign start/goal state.
            return refs.contains(off.name()) || refs.contains(off.slotName());
        }
        return false;
    }


    /** Stage 3 primitive producer dispatch for constant/immediate edges. */
    public static boolean shouldEmitConstProducer(String binding, Set<ProducerRequest> requests) {
        if (needsKind(requests, ProducerKind.CONST)) return true;
        if (needsKind(requests, ProducerKind.RESULT)) return referencedBindings(requests).contains(binding);
        if (needsKind(requests, ProducerKind.BINDING)) return referencedBindings(requests).contains(binding);
        return false;
    }

    /** Stage 3 primitive producer dispatch for result/ALU edges. */
    public static boolean shouldEmitResultProducer(Set<ProducerRequest> requests) {
        return needsKind(requests, ProducerKind.RESULT);
    }

    /** Stage 3 primitive producer dispatch for shift/rotate edges. */
    public static boolean shouldEmitShiftedProducer(Set<ProducerRequest> requests) {
        return needsKind(requests, ProducerKind.SHIFTED);
    }

    /** Stage 8b dispatch: whether sign-extension producers should be emitted. */
    public static boolean shouldEmitSignExtendProducer(Set<ProducerRequest> requests) {
        return needsKind(requests, ProducerKind.SIGN_EXTEND);
    }

    /** Collect all unsatisfied sub-terms in the current goal against current state. */
    public static Set<ValueSlot> collectUnsatisfiedSubterms(MachineState state, MachineState goalState) {
        Set<ValueSlot> out = new LinkedHashSet<>();

        for (ResourceNode reg : ResourceNode.values()) {
            ValueSlot goalVal = goalState.get(reg);
            if (goalVal instanceof ValueSlot.Unknown) continue;
            if (!state.get(reg).matches(goalVal)) collectSubterms(goalVal, out);
        }

        for (MemKey key : goalState.memKeys()) {
            ValueSlot goalVal = goalState.getMem(key);
            if (goalVal instanceof ValueSlot.Unknown) continue;
            if (!state.getMem(key).matches(goalVal)) collectSubterms(goalVal, out);
        }

        return out;
    }

    /** Stage 5 dispatch: whether indexed-load producers should be emitted. */
    public static boolean shouldEmitIndexedLoadProducer(Set<ProducerRequest> requests) {
        return needsKind(requests, ProducerKind.INDEXED_LOAD);
    }

    /** Stage 5 dispatch: whether computed (dynamic) index transfers should be emitted. */
    public static boolean shouldEmitComputedIndexProducers(Set<ProducerRequest> requests) {
        return needsKind(requests, ProducerKind.COMPUTED_INDEX);
    }

    private static void collectSubterms(ValueSlot value, Set<ValueSlot> out) {
        out.add(value);
        if (value instanceof ValueSlot.Result r) {
            collectSubterms(r.left(), out);
            collectSubterms(r.right(), out);
            return;
        }
        if (value instanceof ValueSlot.Shifted s) {
            collectSubterms(s.operand(), out);
            return;
        }
        if (value instanceof ValueSlot.IndexedLoad il) {
            collectSubterms(il.ptr(), out);
            collectSubterms(il.idx(), out);
            return;
        }
        if (value instanceof ValueSlot.WordValue w) {
            collectSubterms(w.lo(), out);
            collectSubterms(w.hi(), out);
            return;
        }
        if (value instanceof ValueSlot.SignExtend sx) {
            collectSubterms(sx.operand(), out);
            return;
        }
        if (value instanceof ValueSlot.CompareResult c) {
            collectSubterms(c.left(), out);
            collectSubterms(c.right(), out);
            return;
        }
        if (value instanceof ValueSlot.ByteOf bo) {
            collectSubterms(bo.operand(), out);
            return;
        }
        if (value instanceof ValueSlot.StoredIndexed si) {
            collectSubterms(si.ptr(), out);
            collectSubterms(si.idx(), out);
            collectSubterms(si.value(), out);
        }
    }

    private static Set<NestedIndexedPlusRightSpec> collectNestedIndexedPlusRightSpecs(MachineState goalState) {
        Set<NestedIndexedPlusRightSpec> out = new LinkedHashSet<>();
        for (ValueSlot term : collectUnsatisfiedSubterms(MachineState.empty(), goalState)) {
            if (!(term instanceof ValueSlot.Result result) || result.op() != AluOp.PLUS) continue;
            if (!(result.left() instanceof ValueSlot.IndexedLoad left)) continue;
            if (!(left.ptr() instanceof ValueSlot.Binding leftBase)) continue;
            if (!(left.idx() instanceof ValueSlot.Binding leftIdx) || !"yval".equals(leftIdx.name())) continue;
            if (!(result.right() instanceof ValueSlot.IndexedLoad right)) continue;
            if (!(right.ptr() instanceof ValueSlot.Binding rightOuterBase)) continue;
            if (!(right.idx() instanceof ValueSlot.IndexedLoad rightInner)) continue;
            if (!(rightInner.ptr() instanceof ValueSlot.Binding rightInnerBase)) continue;
            if (!(rightInner.idx() instanceof ValueSlot.Binding rightInnerIdx) || !"yval".equals(rightInnerIdx.name())) continue;
            out.add(new NestedIndexedPlusRightSpec(leftBase.name(), rightOuterBase.name(), rightInnerBase.name()));
        }
        return out;
    }

    private static Set<DoubleNestedIndexedPlusSpec> collectDoubleNestedIndexedPlusSpecs(MachineState goalState) {
        Set<DoubleNestedIndexedPlusSpec> out = new LinkedHashSet<>();
        for (ValueSlot term : collectUnsatisfiedSubterms(MachineState.empty(), goalState)) {
            if (!(term instanceof ValueSlot.Result result) || result.op() != AluOp.PLUS) continue;
            if (!(result.left() instanceof ValueSlot.IndexedLoad leftOuter)) continue;
            if (!(leftOuter.ptr() instanceof ValueSlot.Binding leftOuterBase)) continue;
            if (!(leftOuter.idx() instanceof ValueSlot.IndexedLoad leftInner)) continue;
            if (!(leftInner.ptr() instanceof ValueSlot.Binding leftInnerBase)) continue;
            if (!(leftInner.idx() instanceof ValueSlot.Binding leftInnerIdx) || !"yval".equals(leftInnerIdx.name())) continue;
            if (!(result.right() instanceof ValueSlot.IndexedLoad rightOuter)) continue;
            if (!(rightOuter.ptr() instanceof ValueSlot.Binding rightOuterBase)) continue;
            if (!(rightOuter.idx() instanceof ValueSlot.IndexedLoad rightInner)) continue;
            if (!(rightInner.ptr() instanceof ValueSlot.Binding rightInnerBase)) continue;
            if (!(rightInner.idx() instanceof ValueSlot.Binding rightInnerIdx) || !"yval".equals(rightInnerIdx.name())) continue;
            out.add(new DoubleNestedIndexedPlusSpec(
                    leftOuterBase.name(),
                    leftInnerBase.name(),
                    rightOuterBase.name(),
                    rightInnerBase.name()));
        }
        return out;
    }

    private static Set<ComputedIndexedImmAluSpec> collectComputedIndexedImmAluSpecs(MachineState goalState) {
        Set<ComputedIndexedImmAluSpec> out = new LinkedHashSet<>();
        for (ValueSlot term : collectUnsatisfiedSubterms(MachineState.empty(), goalState)) {
            if (!(term instanceof ValueSlot.Result result)) continue;
            if (!(result.op() == AluOp.AND || result.op() == AluOp.XOR)) continue;
            if (!(result.left() instanceof ValueSlot.IndexedLoad left)) continue;
            if (!(left.ptr() instanceof ValueSlot.Binding outerBase)) continue;
            if (!(left.idx() instanceof ValueSlot.IndexedLoad inner)) continue;
            if (!(inner.ptr() instanceof ValueSlot.Binding innerBase)) continue;
            if (!(inner.idx() instanceof ValueSlot.Binding innerIdx) || !"yval".equals(innerIdx.name())) continue;
            if (!(result.right() instanceof ValueSlot.Binding imm) || imm.name().charAt(0) != 'c') continue;
            out.add(new ComputedIndexedImmAluSpec(result.op(), outerBase.name(), innerBase.name(), imm.name()));
        }
        return out;
    }

    private static Set<NestedQAccAluSpec> collectNestedQAccAluSpecs(MachineState goalState) {
        Set<NestedQAccAluSpec> out = new LinkedHashSet<>();
        for (ValueSlot term : collectUnsatisfiedSubterms(MachineState.empty(), goalState)) {
            if (!(term instanceof ValueSlot.Result result)) continue;
            if (!(result.op() == AluOp.AND || result.op() == AluOp.OR)) continue;
            if (!(result.left() instanceof ValueSlot.Binding left) || !"aval".equals(left.name())) continue;
            String pointerBinding = nestedQPointerBinding(result.right());
            if (pointerBinding != null) out.add(new NestedQAccAluSpec(result.op(), pointerBinding));
        }
        return out;
    }

    private static Set<NestedQLoadImmAluSpec> collectNestedQLoadImmAluSpecs(MachineState goalState) {
        Set<NestedQLoadImmAluSpec> out = new LinkedHashSet<>();
        for (ValueSlot term : collectUnsatisfiedSubterms(MachineState.empty(), goalState)) {
            if (!(term instanceof ValueSlot.Result result)) continue;
            if (!(result.op() == AluOp.XOR || result.op() == AluOp.AND)) continue;
            String pointerBinding = nestedQPointerBinding(result.left());
            if (pointerBinding == null) continue;
            if (!(result.right() instanceof ValueSlot.Binding imm) || imm.name().charAt(0) != 'c') continue;
            out.add(new NestedQLoadImmAluSpec(result.op(), pointerBinding, imm.name()));
        }
        return out;
    }

    private static String nestedQPointerBinding(ValueSlot value) {
        if (!(value instanceof ValueSlot.IndexedLoad outer)) return null;
        if (!(outer.idx() instanceof ValueSlot.Const idx) || idx.value() != 0) return null;
        if (!(outer.ptr() instanceof ValueSlot.WordValue word)) return null;
        if (!(word.lo() instanceof ValueSlot.IndexedLoad lo)) return null;
        if (!(word.hi() instanceof ValueSlot.IndexedLoad hi)) return null;
        if (!(lo.ptr() instanceof ValueSlot.Binding base)) return null;
        if (!(hi.ptr() instanceof ValueSlot.Binding hiBase) || !hiBase.name().equals(base.name())) return null;
        if (!(lo.idx() instanceof ValueSlot.Const loIdx) || loIdx.value() != 0) return null;
        if (!(hi.idx() instanceof ValueSlot.Const hiIdx) || hiIdx.value() != 1) return null;
        return base.name();
    }

    private static String qPointerWordBinding(ValueSlot value) {
        if (!(value instanceof ValueSlot.WordValue word)) return null;
        if (!(word.lo() instanceof ValueSlot.IndexedLoad lo)) return null;
        if (!(word.hi() instanceof ValueSlot.IndexedLoad hi)) return null;
        if (!(lo.ptr() instanceof ValueSlot.Binding base)) return null;
        if (!(hi.ptr() instanceof ValueSlot.Binding hiBase) || !hiBase.name().equals(base.name())) return null;
        if (!(lo.idx() instanceof ValueSlot.Const loIdx) || loIdx.value() != 0) return null;
        if (!(hi.idx() instanceof ValueSlot.Const hiIdx) || hiIdx.value() != 1) return null;
        return base.name();
    }

    private static String nestedQIndexedPointerBinding(ValueSlot value) {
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

    private static ValueSlot qPointerWord(String binding) {
        return new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), new ValueSlot.Const(0)),
                new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), new ValueSlot.Const(1)));
    }

    private static Set<AccComputedBorSpec> collectAccComputedBorSpecs(MachineState goalState) {
        Set<AccComputedBorSpec> out = new LinkedHashSet<>();
        for (ValueSlot term : collectUnsatisfiedSubterms(MachineState.empty(), goalState)) {
            if (!(term instanceof ValueSlot.Result result) || result.op() != AluOp.OR) continue;
            if (!(result.left() instanceof ValueSlot.Binding left) || !"aval".equals(left.name())) continue;
            ComputedIndexedValueSpec load = computedIndexedValueSpec(result.right());
            if (load != null && load.outerIsConst()) out.add(new AccComputedBorSpec(load));
        }
        return out;
    }

    private static Set<ZpComputedBorSpec> collectZpComputedBorSpecs(MachineState goalState) {
        Set<ZpComputedBorSpec> out = new LinkedHashSet<>();
        for (ValueSlot term : collectUnsatisfiedSubterms(MachineState.empty(), goalState)) {
            if (!(term instanceof ValueSlot.Result result) || result.op() != AluOp.OR) continue;
            if (!(result.left() instanceof ValueSlot.Binding left) || left.name().charAt(0) != 'z') continue;
            ComputedIndexedValueSpec load = computedIndexedValueSpec(result.right());
            if (load != null && load.outerIsConst()) out.add(new ZpComputedBorSpec(left.name(), load));
        }
        return out;
    }

    private static Set<DoubleComputedBorSpec> collectDoubleComputedBorSpecs(MachineState goalState) {
        Set<DoubleComputedBorSpec> out = new LinkedHashSet<>();
        for (ValueSlot term : collectUnsatisfiedSubterms(MachineState.empty(), goalState)) {
            if (!(term instanceof ValueSlot.Result result) || result.op() != AluOp.OR) continue;
            ComputedIndexedValueSpec left = computedIndexedValueSpec(result.left());
            ComputedIndexedValueSpec right = computedIndexedValueSpec(result.right());
            if (left != null && right != null && left.outerIsConst() && right.outerIsConst()) {
                out.add(new DoubleComputedBorSpec(left, right));
            }
        }
        return out;
    }

    private static ComputedIndexedValueSpec computedIndexedValueSpec(ValueSlot value) {
        if (!(value instanceof ValueSlot.IndexedLoad outer)) return null;
        if (!(outer.ptr() instanceof ValueSlot.Binding outerBinding)) return null;
        if (!(outer.idx() instanceof ValueSlot.IndexedLoad inner)) return null;
        if (!(inner.ptr() instanceof ValueSlot.Binding innerPtr)) return null;
        if (!(inner.idx() instanceof ValueSlot.Binding innerIdx)) return null;
        String idxName = innerIdx.name();
        if (!"yval".equals(idxName) && (idxName.isEmpty() || idxName.charAt(0) != 'c')) return null;
        return new ComputedIndexedValueSpec(
                outerBinding.name(),
                outerBinding.name().charAt(0) == 'c',
                innerPtr.name(),
                idxName,
                "yval".equals(idxName));
    }

    private static ValueSlot computedIndexValue(MachineState state, ComputedIndexedValueSpec spec) {
        ValueSlot idx = spec.innerIndexIsY()
                ? state.get(ResourceNode.Y)
                : new ValueSlot.Binding(spec.innerIndexBinding());
        return new ValueSlot.IndexedLoad(new ValueSlot.Binding(spec.innerPointerBinding()), idx);
    }

    private static ValueSlot computedIndexedValue(MachineState state, ComputedIndexedValueSpec spec) {
        return new ValueSlot.IndexedLoad(new ValueSlot.Binding(spec.outerBinding()), computedIndexValue(state, spec));
    }

    private static MicroOps buildComputedIndexedOrScratchOps(Cpu65xx cpu, ComputedIndexedValueSpec load, ScratchSlot scratchTemp) {
        MicroOps.Builder b = MicroOps.builder(cpu);
        b.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(scratchTemp)));
        appendComputedIndexedLoadOps(b, load);
        b.add(new MicroOp.Ora(new Addr.ZpScratch(scratchTemp)));
        return b.build();
    }

    private static MicroOps buildComputedIndexedOrZpOps(Cpu65xx cpu, ComputedIndexedValueSpec load, String leftBinding) {
        MicroOps.Builder b = MicroOps.builder(cpu);
        appendComputedIndexedLoadOps(b, load);
        b.add(new MicroOp.Ora(new Addr.Zp(leftBinding)));
        return b.build();
    }

    private static MicroOps buildDoubleComputedIndexedOrOps(Cpu65xx cpu, ComputedIndexedValueSpec left, ComputedIndexedValueSpec right, ScratchSlot scratchTemp) {
        MicroOps.Builder b = MicroOps.builder(cpu);
        appendComputedIndexedLoadOps(b, left);
        b.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(scratchTemp)));
        appendComputedIndexedLoadOps(b, right);
        b.add(new MicroOp.Ora(new Addr.ZpScratch(scratchTemp)));
        return b.build();
    }

    private static void appendComputedIndexedLoadOps(MicroOps.Builder ops, ComputedIndexedValueSpec load) {
        if (!load.innerIndexIsY()) {
            ops.add(new MicroOp.LoadImm(RegisterId.Y, "#{" + load.innerIndexBinding() + "}"));
        }
        ops.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(load.innerPointerBinding())));
        ops.add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y));
        if (load.outerIsConst()) {
            ops.add(new MicroOp.Load(RegisterId.A, new Addr.AbsIdxY(load.outerBinding())));
        } else {
            ops.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(load.outerBinding())));
        }
    }

    private record NestedIndexedPlusRightSpec(
            String leftBinding,
            String rightOuterBinding,
            String rightInnerBinding) {
    }

    private record DoubleNestedIndexedPlusSpec(
            String leftOuterBinding,
            String leftInnerBinding,
            String rightOuterBinding,
            String rightInnerBinding) {
    }

    private record ComputedIndexedImmAluSpec(
            AluOp op,
            String outerBinding,
            String innerPointerBinding,
            String immBinding) {
    }

    private record NestedQAccAluSpec(
            AluOp op,
            String pointerBinding) {
    }

    private record NestedQLoadImmAluSpec(
            AluOp op,
            String pointerBinding,
            String immBinding) {
    }

    private record NestedQIndexedPointerLoadSpec(
            String pointerBinding,
            String outerIndexBinding) {
    }

    private record ComputedIndexedValueSpec(
            String outerBinding,
            boolean outerIsConst,
            String innerPointerBinding,
            String innerIndexBinding,
            boolean innerIndexIsY) {
    }

    private record AccComputedBorSpec(ComputedIndexedValueSpec load) {
    }

    private record ZpComputedBorSpec(String leftBinding, ComputedIndexedValueSpec load) {
    }

    private record DoubleComputedBorSpec(ComputedIndexedValueSpec left, ComputedIndexedValueSpec right) {
    }
}


