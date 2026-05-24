package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;

/**
 * Shared micro-op motifs used across byte assign/ALU/compare generators.
 */
final class AsmFragmentSequencePatterns {

    private AsmFragmentSequencePatterns() {
    }


    static RegisterId registerIdOf(AsmFragmentGeneratorLocation loc) {
        return switch (loc) {
            case REG_A -> RegisterId.A;
            case REG_X -> RegisterId.X;
            case REG_Y -> RegisterId.Y;
            case REG_Z -> RegisterId.Z;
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
            case REG_Z -> {
                b.add(new MicroOp.Store(RegisterId.Z, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)));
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
            case REG_Z -> {
                b.add(new MicroOp.Cmp(RegisterId.Z, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)));
                yield true;
            }
            default -> false;
        };
    }

    static Addr buildCompareIndexedRightAddr(
            AsmFragmentSemanticAccess right,
            MicroOps.Builder b) {
        return switch (right.location) {
            case IDX_CONST_X -> new Addr.AbsIdxX(right.binding);
            case IDX_CONST_Y -> new Addr.AbsIdxY(right.binding);
            case IDX_ZP_Y -> new Addr.ZpIndY(right.binding);
            case IDX_ZP_Z -> new Addr.ZpIndIdx(right.binding, RegisterId.Z);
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


}


