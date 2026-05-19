package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;

/**
 * Shared micro-op motifs used across byte assign/ALU/compare generators.
 */
final class AsmFragmentSequencePatterns {

    private AsmFragmentSequencePatterns() {
    }

    static AsmFragmentSignatureExpr exprFromSemanticAccess(AsmFragmentSemanticAccess access) {
        if (access == null) return null;
        return AsmFragmentGraphDirectGoals.exprFromLocation(
                access.location,
                access.binding,
                access.immediateValue);
    }

    static AsmFragmentSignatureExpr exprFromLocation(
            AsmFragmentGeneratorLocation loc,
            String binding,
            String immediateValue) {
        return AsmFragmentGraphDirectGoals.exprFromLocation(loc, binding, immediateValue);
    }

    static AsmFragmentGraphDirectGoals.DirectByteOperand directByteOperand(
            AsmFragmentGeneratorLocation loc,
            String binding) {
        return AsmFragmentGraphDirectGoals.directByteOperand(loc, binding);
    }

    static ResourceNode toByteAssignTargetNode(AsmFragmentGeneratorLocation loc) {
        return AsmFragmentGraphDirectGoals.toByteAssignTargetNode(loc);
    }

    static RegisterId registerIdOf(AsmFragmentGeneratorLocation loc) {
        return switch (loc) {
            case REG_A -> RegisterId.A;
            case REG_X -> RegisterId.X;
            case REG_Y -> RegisterId.Y;
            default -> null;
        };
    }

    static boolean isZeroImmediate(AsmFragmentSemanticAccess op) {
        return op != null && "0".equals(op.immediateValue);
    }

    static void addCopyXToYScratch(MicroOps.Builder b) {
        b.add(new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)));
        b.add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)));
    }

    static boolean addStoreRegisterToScratch(MicroOps.Builder b, AsmFragmentGeneratorLocation regLoc) {
        return switch (regLoc) {
            case REG_X -> {
                b.add(new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)));
                yield true;
            }
            case REG_Y -> {
                b.add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)));
                yield true;
            }
            case REG_A -> {
                b.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)));
                yield true;
            }
            default -> false;
        };
    }

    static boolean addCompareAgainstScratch(MicroOps.Builder b, AsmFragmentGeneratorLocation leftLoc) {
        return switch (leftLoc) {
            case REG_A -> {
                b.add(new MicroOp.Cmp(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)));
                yield true;
            }
            case REG_X -> {
                b.add(new MicroOp.Cmp(RegisterId.X, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)));
                yield true;
            }
            case REG_Y -> {
                b.add(new MicroOp.Cmp(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)));
                yield true;
            }
            default -> false;
        };
    }

    static MicroOps buildAConflictNonCommutativeSequence(
            MicroOps loadLeftOps,
            AsmFragmentGeneratorAluOp aluOp) {
        if (loadLeftOps == null || aluOp == null) return null;
        MicroOps.Builder b = MicroOps.builder()
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)))
                .addAll(loadLeftOps);
        MicroOp carrySetup = carrySetupOp(aluOp);
        if (carrySetup != null) b.add(carrySetup);
        b.add(aluDataOp(aluOp, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)));
        return b.build();
    }

    static Addr buildCompareIndexedRightAddr(
            AsmFragmentSemanticAccess right,
            MicroOps.Builder b) {
        return switch (right.location) {
            case IDX_CONST_X -> new Addr.AbsIdxX(right.binding);
            case IDX_CONST_Y -> new Addr.AbsIdxY(right.binding);
            case IDX_ZP_Y -> new Addr.ZpIndY(right.binding);
            case DEREF_ZP -> {
                b.add(new MicroOp.LoadImm(RegisterId.Y, "#0"));
                yield new Addr.ZpIndY(right.binding);
            }
            case DEREF_MEM -> {
                b.add(new MicroOp.BuildZpPtrFromMem(right.binding, RegisterId.Y, LegacyScratchSlots.PTR_0));
                b.add(new MicroOp.LoadImm(RegisterId.Y, "#0"));
                yield new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y);
            }
            case DEREF_MEM_Y -> {
                b.add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                b.add(new MicroOp.BuildZpPtrFromMem(right.binding, RegisterId.Y, LegacyScratchSlots.PTR_0));
                b.add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                yield new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y);
            }
            default -> null;
        };
    }

    private static MicroOp carrySetupOp(AsmFragmentGeneratorAluOp aluOp) {
        return switch (aluOp) {
            case PLUS -> new MicroOp.Clc();
            case MINUS -> new MicroOp.Sec();
            default -> null;
        };
    }

    private static MicroOp aluDataOp(AsmFragmentGeneratorAluOp aluOp, Addr addr) {
        return switch (aluOp) {
            case PLUS -> new MicroOp.Adc(addr);
            case MINUS -> new MicroOp.Sbc(addr);
            case BAND -> new MicroOp.And(addr);
            case BOR -> new MicroOp.Ora(addr);
            case BXOR -> new MicroOp.Eor(addr);
            default -> throw new IllegalArgumentException("Unsupported scratch ALU op " + aluOp);
        };
    }

}


