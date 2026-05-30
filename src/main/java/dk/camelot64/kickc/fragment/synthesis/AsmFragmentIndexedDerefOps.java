package dk.camelot64.kickc.fragment.synthesis;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.operators.OperatorUnary;
import dk.camelot64.kickc.model.operators.Operators;
import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator.*;
/**
 * Indexed/indirect dereference operations.
 */
final class AsmFragmentIndexedDerefOps {
    private AsmFragmentIndexedDerefOps() {
    }
    record AddrPrep(MicroOps preamble, Addr addr) {
    }
    static MicroOp buildLoadYFromLoc(AsmFragmentGeneratorLocation loc, String binding) {
        return switch (loc) {
            case ZEROPAGE -> new MicroOp.Load(RegisterId.Y, Addr.zp(binding));
            case MEMORY -> new MicroOp.Load(RegisterId.Y, Addr.abs(binding));
            case CONSTANT -> new MicroOp.LoadImm(RegisterId.Y, "#{" + binding + "}");
            default -> null;
        };
    }
    static boolean isIndexedDerefLocation(AsmFragmentGeneratorLocation loc) {
        return switch (loc) {
            case IDX_CONST_X, IDX_CONST_Y, IDX_ZP_X, IDX_ZP_Y, IDX_ZP_Z, DEREF_ZP, DEREF_MEM, DEREF_MEM_Y -> true;
            default -> false;
        };
    }
    static boolean isMemPtrConstIdx(AsmFragmentSemanticAccess access) {
        return access instanceof AsmFragmentDerefAccess deref
                && access.location == AsmFragmentGeneratorLocation.DEREF_MEM_Y
                && deref.pointerLocation == AsmFragmentGeneratorLocation.MEMORY
                && deref.indexLocation == AsmFragmentGeneratorLocation.CONSTANT
                && deref.indexBinding != null;
    }
    static MicroOps buildLoadToAOps(AsmFragmentGeneratorLocation srcLoc, String srcBinding) {
        if (srcLoc == AsmFragmentGeneratorLocation.REG_A) return MicroOps.builder().build();
        if (srcLoc == AsmFragmentGeneratorLocation.REG_X)
            return MicroOps.of(new MicroOp.Transfer(RegisterId.X, RegisterId.A));
        if (srcLoc == AsmFragmentGeneratorLocation.REG_Y)
            return MicroOps.of(new MicroOp.Transfer(RegisterId.Y, RegisterId.A));
        if (srcLoc == AsmFragmentGeneratorLocation.CONSTANT)
            return MicroOps.of(new MicroOp.LoadImm(RegisterId.A, "#" + formatBinding(srcBinding)));
        AddrPrep pa = buildIndexedDerefPreambleAndAddr(srcLoc, srcBinding);
        if (pa == null) return null;
        return MicroOps.builder().addAll(pa.preamble()).add(new MicroOp.Load(RegisterId.A, pa.addr())).build();
    }
    static MicroOps buildLoadToAOps(AsmFragmentSemanticAccess src) {
        if (src.immediateValue != null) {
            return MicroOps.of(new MicroOp.LoadImm(RegisterId.A, "#" + src.immediateValue));
        }
        if (isMemPtrConstIdx(src)) {
            AsmFragmentDerefAccess deref = (AsmFragmentDerefAccess) src;
            return MicroOps.builder()
                    .add(new MicroOp.BuildZpPtrFromMem(src.binding, RegisterId.A, LegacyScratchSlots.PTR_0))
                    .add(new MicroOp.LoadImm(RegisterId.Y, "#{" + deref.indexBinding + "}"))
                    .add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                    .build();
        }
        MicroOps tail = buildLoadToAOps(src.location, src.binding);
        if (tail == null) return null;
        return MicroOps.builder().addAll(src.preamble).addAll(tail).build();
    }
    static MicroOps buildStoreFromAOps(AsmFragmentGeneratorLocation dstLoc, String dstBinding) {
        if (dstLoc == AsmFragmentGeneratorLocation.DEREF_MEM_Y) {
            return MicroOps.builder()
                    .add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)))
                    .add(new MicroOp.BuildZpPtrFromMem(dstBinding, RegisterId.Y, LegacyScratchSlots.PTR_0))
                    .add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)))
                    .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                    .build();
        }
        AddrPrep pa = buildIndexedDerefPreambleAndAddr(dstLoc, dstBinding);
        if (pa == null) return null;
        return MicroOps.builder().addAll(pa.preamble()).add(new MicroOp.Store(RegisterId.A, pa.addr())).build();
    }
    static MicroOps buildStoreFromAOps(AsmFragmentSemanticAccess dst) {
        if (dst instanceof AsmFragmentDerefAccess deref && isMemPtrConstIdx(dst)) {
            return MicroOps.builder()
                    .add(new MicroOp.BuildZpPtrFromMem(dst.binding, RegisterId.Y, LegacyScratchSlots.PTR_0))
                    .add(new MicroOp.LoadImm(RegisterId.Y, "#{" + deref.indexBinding + "}"))
                    .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                    .build();
        }
        MicroOps tail = buildStoreFromAOps(dst.location, dst.binding);
        if (tail == null) return null;
        return MicroOps.builder().addAll(dst.preamble).addAll(tail).build();
    }
    static MicroOps buildStoreFromAOpsWithByteOffset(AsmFragmentSemanticAccess dst, int byteOffset) {
        if (byteOffset == 0) return buildStoreFromAOps(dst);
        if (dst instanceof AsmFragmentIndexedAccess indexed
                && dst.location == AsmFragmentGeneratorLocation.IDX_ZP_Y
                && indexed.pointerLocation == AsmFragmentGeneratorLocation.ZEROPAGE
                && indexed.indexLocation == AsmFragmentGeneratorLocation.CONSTANT
                && indexed.indexBinding != null) {
            return MicroOps.builder()
                    .add(new MicroOp.LoadImm(RegisterId.Y, "#{" + indexed.indexBinding + "}+" + byteOffset))
                    .add(new MicroOp.Store(RegisterId.A, new Addr.ZpIndY(dst.binding)))
                    .build();
        }
        if (dst instanceof AsmFragmentDerefAccess deref && isMemPtrConstIdx(dst)) {
            return MicroOps.builder()
                    .add(new MicroOp.BuildZpPtrFromMem(dst.binding, RegisterId.A, LegacyScratchSlots.PTR_0))
                    .add(new MicroOp.LoadImm(RegisterId.Y, "#{" + deref.indexBinding + "}+" + byteOffset))
                    .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                    .build();
        }
        MicroOps tail = buildStoreFromAOpsWithByteOffset(dst.location, dst.binding, byteOffset);
        if (tail == null) return null;
        return MicroOps.builder().addAll(dst.preamble).addAll(tail).build();
    }
    static MicroOps buildStoreFromAOpsWithByteOffset(
            AsmFragmentGeneratorLocation loc, String binding, int byteOffset) {
        if (byteOffset == 0) return buildStoreFromAOps(loc, binding);
        return switch (loc) {
            case MEMORY -> MicroOps.of(new MicroOp.Store(RegisterId.A, Addr.absOff(binding, byteOffset)));
            case ZEROPAGE -> MicroOps.of(new MicroOp.Store(RegisterId.A, Addr.zpOff(binding, byteOffset)));
            case IDX_CONST_X -> MicroOps.of(new MicroOp.Store(RegisterId.A, new Addr.AbsIdxXOff(binding, byteOffset)));
            case IDX_CONST_Y -> MicroOps.of(new MicroOp.Store(RegisterId.A, new Addr.AbsIdxYOff(binding, byteOffset)));
            case IDX_ZP_Y -> {
                MicroOps.Builder ops = MicroOps.builder()
                        .add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)))
                        .add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)));
                for (int i = 0; i < byteOffset; i++) ops.add(new MicroOp.IncReg(RegisterId.Y));
                yield ops.add(new MicroOp.Store(RegisterId.A, new Addr.ZpIndY(binding))).build();
            }
            case DEREF_ZP -> MicroOps.builder()
                    .add(new MicroOp.LoadImm(RegisterId.Y, "#" + byteOffset))
                    .add(new MicroOp.Store(RegisterId.A, new Addr.ZpIndY(binding)))
                    .build();
            case DEREF_MEM -> MicroOps.builder()
                    .add(new MicroOp.BuildZpPtrFromMem(binding, RegisterId.Y, LegacyScratchSlots.PTR_0))
                    .add(new MicroOp.LoadImm(RegisterId.Y, "#" + byteOffset))
                    .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                    .build();
            case DEREF_MEM_Y -> {
                MicroOps.Builder ops = MicroOps.builder()
                        .add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)))
                        .add(new MicroOp.BuildZpPtrFromMem(binding, RegisterId.Y, LegacyScratchSlots.PTR_0))
                        .add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)));
                for (int i = 0; i < byteOffset; i++) ops.add(new MicroOp.IncReg(RegisterId.Y));
                yield ops.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y))).build();
            }
            case IDX_ZP_X, IDX_ZP_Z -> {
                AddrPrep pa = buildIndexedDerefPreambleAndAddr(loc, binding);
                if (pa == null) yield null;
                MicroOps.Builder ops = MicroOps.builder().addAll(pa.preamble());
                for (int i = 0; i < byteOffset; i++) ops.add(new MicroOp.IncReg(RegisterId.Y));
                yield ops.add(new MicroOp.Store(RegisterId.A, pa.addr())).build();
            }
            default -> null;
        };
    }
    static AddrPrep buildIndexedDerefPreambleAndAddr(AsmFragmentGeneratorLocation loc, String binding) {
        MicroOps.Builder pre = MicroOps.builder();
        Addr addr;
        switch (loc) {
            case MEMORY:      addr = Addr.abs(binding); break;
            case ZEROPAGE:    addr = Addr.zp(binding); break;
            case IDX_CONST_X: addr = new Addr.AbsIdxX(binding); break;
            case IDX_CONST_Y: addr = new Addr.AbsIdxY(binding); break;
            case IDX_ZP_Y:    addr = new Addr.ZpIndY(binding); break;
            case IDX_ZP_Z:    addr = new Addr.ZpIndIdx(binding, RegisterId.Z); break;
            case IDX_ZP_X:
                AsmFragmentSequencePatterns.addCopyXToYScratch(pre);
                addr = new Addr.ZpIndY(binding); break;
            case DEREF_ZP:
                pre.add(new MicroOp.LoadImm(RegisterId.Y, "#0"));
                addr = new Addr.ZpIndY(binding); break;
            case DEREF_MEM:
                pre.add(new MicroOp.BuildZpPtrFromMem(binding, RegisterId.Y, LegacyScratchSlots.PTR_0));
                pre.add(new MicroOp.LoadImm(RegisterId.Y, "#0"));
                addr = new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y); break;
            case DEREF_MEM_Y:
                pre.add(new MicroOp.BuildZpPtrFromMem(binding, RegisterId.A, LegacyScratchSlots.PTR_0));
                addr = new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y); break;
            default:
                return null;
        }
        return new AddrPrep(pre.build(), addr);
    }

    static MicroOps buildCmpAOpsWithByteOffset(AsmFragmentSemanticAccess src, int byteOffset) {
        if (src == null) return null;
        if (src.immediateValue != null) {
            return MicroOps.of(new MicroOp.Cmp(RegisterId.A, Addr.imm(immediateByteImm(src.immediateValue, byteOffset))));
        }
        return switch (src.location) {
            case MEMORY -> MicroOps.of(new MicroOp.Cmp(RegisterId.A, Addr.absOff(src.binding, byteOffset)));
            case ZEROPAGE -> MicroOps.of(new MicroOp.Cmp(RegisterId.A, Addr.zpOff(src.binding, byteOffset)));
            case CONSTANT -> MicroOps.of(new MicroOp.Cmp(RegisterId.A, Addr.imm(constByteImm(src.binding, byteOffset))));
            case IDX_CONST_X -> MicroOps.of(new MicroOp.Cmp(RegisterId.A, new Addr.AbsIdxXOff(src.binding, byteOffset)));
            case IDX_CONST_Y -> MicroOps.of(new MicroOp.Cmp(RegisterId.A, new Addr.AbsIdxYOff(src.binding, byteOffset)));
            case IDX_ZP_Z -> byteOffset == 0
                    ? MicroOps.of(new MicroOp.Cmp(RegisterId.A, new Addr.ZpIndIdx(src.binding, RegisterId.Z)))
                    : null;
            case IDX_ZP_X, IDX_ZP_Y, DEREF_ZP, DEREF_MEM, DEREF_MEM_Y -> {
                AddrPrep pa = buildIndexedDerefPreambleAndAddr(src.location, src.binding);
                if (pa == null) yield null;
                MicroOps.Builder ops = MicroOps.builder().addAll(pa.preamble());
                for (int i = 0; i < byteOffset; i++) ops.add(new MicroOp.IncReg(RegisterId.Y));
                yield ops.add(new MicroOp.Cmp(RegisterId.A, pa.addr())).build();
            }
            default -> null;
        };
    }
    static MicroOps buildIndexedDerefInPlaceIncDecPlan(
            AsmFragmentSemanticAccess dst,
            boolean isInc) {
        if (dst.location == AsmFragmentGeneratorLocation.IDX_CONST_X) {
            Addr a = new Addr.AbsIdxX(dst.binding);
            return MicroOps.of(isInc ? new MicroOp.Inc(a) : new MicroOp.Dec(a));
        }
        AddrPrep pa = buildIndexedDerefPreambleAndAddr(dst.location, dst.binding);
        if (pa == null) return null;
        MicroOps.Builder out = MicroOps.builder()
                .addAll(pa.preamble())
                .add(new MicroOp.Load(RegisterId.A, pa.addr()));
        if (isInc) {
            out.add(new MicroOp.Clc()).add(new MicroOp.Adc(Addr.imm("#1")));
        } else {
            out.add(new MicroOp.Sec()).add(new MicroOp.Sbc(Addr.imm("#1")));
        }
        out.add(new MicroOp.Store(RegisterId.A, pa.addr()));
        return out.build();
    }
    static MicroOps buildIndexedDerefUnaryPlan(
            AsmFragmentSemanticAccess dst,
            AsmFragmentSignatureExpr.Unary unary) {
        AsmFragmentSemanticAccess operand = resolveSemanticAccess(unary.getOperand());
        if (operand == null) return null;
        if (!isByteAssignLocation(operand.location) && !isIndexedDerefLocation(operand.location)) return null;
        boolean saveIncomingA = preambleTransfersAToY(operand.preamble) || preambleTransfersAToY(dst.preamble);
        MicroOps loadOps = buildLoadToAOps(operand);
        if (loadOps == null) return null;
        MicroOps storeOps = buildStoreFromAOps(dst);
        if (storeOps == null) return null;
        MicroOps.Builder out = MicroOps.builder();
        if (saveIncomingA) out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_0)));
        out.addAll(loadOps);
        if (!addUnaryAOps(out, unary.getOperator())) return null;
        if (preambleTransfersAToY(dst.preamble)) {
            out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
            out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_0)));
            out.add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y));
            out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
        } else {
            out.addAll(dst.preamble);
        }
        out.addAll(storeOps);
        return out.build();
    }
    static MicroOps buildIndexedDerefRmwPlan(
            AsmFragmentSemanticAccess dst,
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentSignatureExpr rhsExpr) {
        AsmFragmentSemanticAccess rhs = resolveSemanticAccess(rhsExpr);
        if (rhs == null || !isAluOperandLocation(rhs.location)) return null;
        if (rhs.location == AsmFragmentGeneratorLocation.REG_A
                && aluOp.isCommutative()
                && dst.location != AsmFragmentGeneratorLocation.DEREF_MEM_Y
                && !preambleTransfersAToY(dst.preamble)) {
            AddrPrep pa = buildIndexedDerefPreambleAndAddr(dst.location, dst.binding);
            if (pa == null) return null;
            MicroOps.Builder direct = MicroOps.builder()
                    .addAll(dst.preamble)
                    .addAll(pa.preamble());
            MicroOp carrySetup = aluCarrySetupOpIndexedDeref(aluOp);
            if (carrySetup != null) direct.add(carrySetup);
            direct.add(aluDataOp(aluOp, pa.addr()));
            direct.add(new MicroOp.Store(RegisterId.A, pa.addr()));
            return direct.build();
        }
        boolean saveIncomingA = rhs.location == AsmFragmentGeneratorLocation.REG_A
                || preambleTransfersAToY(rhs.preamble)
                || preambleTransfersAToY(dst.preamble);
        MicroOps loadOps = buildLoadToAOps(dst);
        if (loadOps == null) return null;
        MicroOps aluSeq = rhs.location == AsmFragmentGeneratorLocation.REG_A
                ? null
                : buildByteAluSequence(aluOp, rhs.location, rhs.binding, rhs.immediateValue);
        if (rhs.location != AsmFragmentGeneratorLocation.REG_A && aluSeq == null) return null;
        MicroOps storeOps = buildStoreFromAOps(dst);
        if (storeOps == null) return null;
        MicroOps.Builder out = MicroOps.builder();
        if (saveIncomingA) out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_0)));
        out.addAll(loadOps);
        if (rhs.location == AsmFragmentGeneratorLocation.REG_A) {
            addAluWithSavedA(out, aluOp);
        } else if (preambleTransfersAToY(rhs.preamble)) {
            out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
            out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_0)));
            out.add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y));
            out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
            out.addAll(aluSeq);
        } else {
            out.addAll(buildByteAluSequence(aluOp, rhs));
        }
        if (preambleTransfersAToY(dst.preamble)) {
            out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
            out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_0)));
            out.add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y));
            out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
        } else {
            out.addAll(dst.preamble);
        }
        out.addAll(storeOps);
        return out.build();
    }
    static MicroOps buildIndexedDerefBinaryNonRmwPlan(
            AsmFragmentSemanticAccess dst,
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentSignatureExpr rightExpr) {
        AsmFragmentSemanticAccess leftOp = resolveSemanticAccess(leftExpr);
        AsmFragmentSemanticAccess rightOp = resolveSemanticAccess(rightExpr);
        if (leftOp == null || rightOp == null || !isAluOperandLocation(rightOp.location)) return null;
        boolean saveIncomingA = rightOp.location == AsmFragmentGeneratorLocation.REG_A
                || preambleTransfersAToY(rightOp.preamble)
                || preambleTransfersAToY(dst.preamble);
        MicroOps leftLoadOps = buildLoadToAOps(leftOp);
        if (leftLoadOps == null) return null;
        MicroOps aluSeq = rightOp.location == AsmFragmentGeneratorLocation.REG_A
                ? null
                : buildByteAluSequence(aluOp, rightOp.location, rightOp.binding, rightOp.immediateValue);
        if (rightOp.location != AsmFragmentGeneratorLocation.REG_A && aluSeq == null) return null;
        MicroOps storeOps = buildStoreFromAOps(dst);
        if (storeOps == null) return null;
        MicroOps.Builder out = MicroOps.builder();
        if (saveIncomingA) out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_0)));
        out.addAll(leftLoadOps);
        if (rightOp.location == AsmFragmentGeneratorLocation.REG_A) {
            addAluWithSavedA(out, aluOp);
        } else if (preambleTransfersAToY(rightOp.preamble)) {
            out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
            out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_0)));
            out.add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y));
            out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
            out.addAll(aluSeq);
        } else {
            out.addAll(buildByteAluSequence(aluOp, rightOp));
        }
        if (preambleTransfersAToY(dst.preamble)) {
            out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
            out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_0)));
            out.add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y));
            out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
        } else {
            out.addAll(dst.preamble);
        }
        out.addAll(storeOps);
        return out.build();
    }
    static String matchMemDerefIdxY(AsmFragmentSignatureExpr expr) {
        if (!(expr instanceof AsmFragmentSignatureExpr.DerefIdx di)) return null;
        if (!(di.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(di.getIndex() instanceof AsmFragmentSignatureExpr.Variable idxVar)) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrVar.getName()) != AsmFragmentGeneratorLocation.MEMORY) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(idxVar.getName()) != AsmFragmentGeneratorLocation.REG_Y) return null;
        return extractBinding(ptrVar.getName());
    }
    private static boolean isAluOperandLocation(AsmFragmentGeneratorLocation loc) {
        return switch (loc) {
            case REG_A, REG_X, REG_Y, ZEROPAGE, MEMORY, CONSTANT,
                    IDX_CONST_X, IDX_CONST_Y, IDX_ZP_X, IDX_ZP_Y, IDX_ZP_Z,
                    DEREF_ZP, DEREF_MEM, DEREF_MEM_Y -> true;
            default -> false;
        };
    }
    private static boolean preambleTransfersAToY(MicroOps preamble) {
        for (MicroOp op : preamble.getOps()) {
            if (op instanceof MicroOp.Transfer transfer
                    && transfer.src() == RegisterId.A
                    && transfer.dst() == RegisterId.Y) return true;
        }
        return false;
    }
    private static void addAluWithSavedA(MicroOps.Builder out, AsmFragmentGeneratorAluOp aluOp) {
        addAluWithOperand(out, aluOp, new Addr.ZpScratch(LegacyScratchSlots.TMP_0));
    }
    private static void addAluWithOperand(MicroOps.Builder out, AsmFragmentGeneratorAluOp aluOp, Addr addr) {
        MicroOp carrySetup = aluCarrySetupOpIndexedDeref(aluOp);
        if (carrySetup != null) out.add(carrySetup);
        out.add(aluDataOp(aluOp, addr));
    }
    private static boolean addUnaryAOps(MicroOps.Builder out, OperatorUnary operator) {
        if (operator == Operators.POS || operator == Operators.CAST_BYTE || operator == Operators.CAST_SBYTE) return true;
        if (operator == Operators.INCREMENT) {
            out.add(new MicroOp.Clc());
            out.add(new MicroOp.Adc(Addr.imm("#1")));
            return true;
        }
        if (operator == Operators.DECREMENT) {
            out.add(new MicroOp.Sec());
            out.add(new MicroOp.Sbc(Addr.imm("#1")));
            return true;
        }
        if (operator == Operators.BOOL_NOT) {
            out.add(new MicroOp.Eor(Addr.imm("#$ff")));
            return true;
        }
        if (operator == Operators.NEG) {
            out.add(new MicroOp.Eor(Addr.imm("#$ff")));
            out.add(new MicroOp.Clc());
            out.add(new MicroOp.Adc(Addr.imm("#$01")));
            return true;
        }
        return false;
    }
    private static MicroOp aluCarrySetupOpIndexedDeref(AsmFragmentGeneratorAluOp aluOp) {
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
            default -> null;
        };
    }
    static MicroOps buildLoadToAOpsWithByteOffset(AsmFragmentSemanticAccess src, int byteOffset) {
        if (byteOffset == 0) return buildLoadToAOps(src);
        if (src.immediateValue != null) {
            return MicroOps.of(new MicroOp.LoadImm(RegisterId.A, immediateByteImm(src.immediateValue, byteOffset)));
        }
        if (src instanceof AsmFragmentIndexedAccess indexed
                && src.location == AsmFragmentGeneratorLocation.IDX_ZP_Y
                && indexed.pointerLocation == AsmFragmentGeneratorLocation.ZEROPAGE
                && indexed.indexLocation == AsmFragmentGeneratorLocation.CONSTANT
                && indexed.indexBinding != null) {
            return MicroOps.builder()
                    .add(new MicroOp.LoadImm(RegisterId.Y, "#{" + indexed.indexBinding + "}+" + byteOffset))
                    .add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(src.binding)))
                    .build();
        }
        if (src instanceof AsmFragmentDerefAccess deref && isMemPtrConstIdx(src)) {
            return MicroOps.builder()
                    .add(new MicroOp.BuildZpPtrFromMem(src.binding, RegisterId.A, LegacyScratchSlots.PTR_0))
                    .add(new MicroOp.LoadImm(RegisterId.Y, "#{" + deref.indexBinding + "}+" + byteOffset))
                    .add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                    .build();
        }
        MicroOps tail = buildLoadToAOpsWithByteOffset(src.location, src.binding, byteOffset);
        if (tail == null) return null;
        return MicroOps.builder().addAll(src.preamble).addAll(tail).build();
    }
    static MicroOps buildLoadToAOpsWithByteOffset(
            AsmFragmentGeneratorLocation loc, String binding, int byteOffset) {
        if (byteOffset == 0) return buildLoadToAOps(loc, binding);
        switch (loc) {
            case MEMORY:
                return MicroOps.of(new MicroOp.Load(RegisterId.A, Addr.absOff(binding, byteOffset)));
            case ZEROPAGE:
                return MicroOps.of(new MicroOp.Load(RegisterId.A, Addr.zpOff(binding, byteOffset)));
            case CONSTANT:
                return MicroOps.of(new MicroOp.LoadImm(RegisterId.A, constByteImm(binding, byteOffset)));
            case IDX_CONST_X:
                return MicroOps.of(new MicroOp.Load(RegisterId.A, new Addr.AbsIdxXOff(binding, byteOffset)));
            case IDX_CONST_Y:
                return MicroOps.of(new MicroOp.Load(RegisterId.A, new Addr.AbsIdxYOff(binding, byteOffset)));
            case IDX_ZP_Y: {
                MicroOps.Builder ops = MicroOps.builder()
                        .add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)))
                        .add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)));
                for (int i = 0; i < byteOffset; i++) ops.add(new MicroOp.IncReg(RegisterId.Y));
                return ops.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(binding))).build();
            }
            case DEREF_ZP:
                return MicroOps.builder()
                        .add(new MicroOp.LoadImm(RegisterId.Y, "#" + byteOffset))
                        .add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(binding)))
                        .build();
            case DEREF_MEM:
                return MicroOps.builder()
                        .add(new MicroOp.BuildZpPtrFromMem(binding, RegisterId.Y, LegacyScratchSlots.PTR_0))
                        .add(new MicroOp.LoadImm(RegisterId.Y, "#" + byteOffset))
                        .add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                        .build();
            case DEREF_MEM_Y: {
                MicroOps.Builder ops = MicroOps.builder()
                        .add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)))
                        .add(new MicroOp.BuildZpPtrFromMem(binding, RegisterId.Y, LegacyScratchSlots.PTR_0))
                        .add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)));
                for (int i = 0; i < byteOffset; i++) ops.add(new MicroOp.IncReg(RegisterId.Y));
                return ops.add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y))).build();
            }
            case IDX_ZP_X, IDX_ZP_Z: {
                AddrPrep pa = buildIndexedDerefPreambleAndAddr(loc, binding);
                if (pa == null) return null;
                MicroOps.Builder ops = MicroOps.builder().addAll(pa.preamble());
                for (int i = 0; i < byteOffset; i++) ops.add(new MicroOp.IncReg(RegisterId.Y));
                return ops.add(new MicroOp.Load(RegisterId.A, pa.addr())).build();
            }
            default:
                return null;
        }
    }

    private static String immediateByteImm(String immediateValue, int byteOffset) {
        int value = Integer.parseInt(immediateValue);
        return "#" + ((value >>> (byteOffset * 8)) & 0xff);
    }
}
