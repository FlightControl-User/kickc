package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOpSequence;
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

    static void addCopyXToYScratch(MicroOpSequence.Builder b) {
        b.add(new MicroOp.RawAsm("stx $ff"));
        b.add(new MicroOp.RawAsm("ldy $ff"));
    }

    static boolean addStoreRegisterToScratch(MicroOpSequence.Builder b, AsmFragmentGeneratorLocation regLoc) {
        return switch (regLoc) {
            case REG_X -> {
                b.add(new MicroOp.RawAsm("stx $ff"));
                yield true;
            }
            case REG_Y -> {
                b.add(new MicroOp.RawAsm("sty $ff"));
                yield true;
            }
            case REG_A -> {
                b.add(new MicroOp.RawAsm("sta $ff"));
                yield true;
            }
            default -> false;
        };
    }

    static boolean addCompareAgainstScratch(MicroOpSequence.Builder b, AsmFragmentGeneratorLocation leftLoc) {
        return switch (leftLoc) {
            case REG_A -> {
                b.add(new MicroOp.RawAsm("cmp $ff"));
                yield true;
            }
            case REG_X -> {
                b.add(new MicroOp.RawAsm("cpx $ff"));
                yield true;
            }
            case REG_Y -> {
                b.add(new MicroOp.RawAsm("cpy $ff"));
                yield true;
            }
            default -> false;
        };
    }

    static MicroOpSequence buildAConflictNonCommutativeSequence(
            MicroOpSequence loadLeftOps,
            AsmFragmentGeneratorAluOp aluOp) {
        if (loadLeftOps == null || aluOp == null) return null;
        MicroOpSequence.Builder b = MicroOpSequence.builder().add(new MicroOp.RawAsm("sta $ff")).addAll(loadLeftOps);
        if (aluOp.getCarrySetup() != null) {
            b.add(new MicroOp.RawAsm(aluOp.getCarrySetup()));
        }
        b.add(new MicroOp.RawAsm(aluOp.getInstruction() + " $ff"));
        return b.build();
    }

    static Addr buildCompareIndexedRightAddr(
            AsmFragmentSemanticAccess right,
            MicroOpSequence.Builder b) {
        return switch (right.location) {
            case IDX_CONST_X -> new Addr.AbsIdxX(right.binding);
            case IDX_CONST_Y -> new Addr.AbsIdxY(right.binding);
            case IDX_ZP_Y -> new Addr.ZpIndY(right.binding);
            case DEREF_ZP -> {
                b.add(new MicroOp.LoadImm(RegisterId.Y, "#0"));
                yield new Addr.ZpIndY(right.binding);
            }
            case DEREF_MEM -> {
                b.add(new MicroOp.BuildZpPtrFromMem(right.binding, RegisterId.Y));
                b.add(new MicroOp.LoadImm(RegisterId.Y, "#0"));
                yield new Addr.ZpIndYLit("$fe");
            }
            case DEREF_MEM_Y -> {
                b.add(new MicroOp.RawAsm("sty $fd"));
                b.add(new MicroOp.BuildZpPtrFromMem(right.binding, RegisterId.Y));
                b.add(new MicroOp.RawAsm("ldy $fd"));
                yield new Addr.ZpIndYLit("$fe");
            }
            default -> null;
        };
    }

}


