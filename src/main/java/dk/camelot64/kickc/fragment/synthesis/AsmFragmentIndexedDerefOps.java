package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOpSequence;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.OperatorUnary;
import dk.camelot64.kickc.model.operators.Operators;

import java.util.List;

/**
 * Indexed/indirect dereference operations.
 * <p>
 * This class owns the micro-op driven indexed/indirect dereference generation paths.
 */
final class AsmFragmentIndexedDerefOps {

    private AsmFragmentIndexedDerefOps() {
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
            case IDX_CONST_X, IDX_CONST_Y, IDX_ZP_X, IDX_ZP_Y, DEREF_ZP, DEREF_MEM, DEREF_MEM_Y -> true;
            default -> false;
        };
    }

    static List<MicroOp> buildLoadToAOps(AsmFragmentGeneratorLocation srcLoc, String srcBinding) {
        java.util.List<MicroOp> ops = new java.util.ArrayList<>();
        switch (srcLoc) {
            case REG_A:
                return ops;
            case REG_X:
                ops.add(new MicroOp.Transfer(RegisterId.X, RegisterId.A)); return ops;
            case REG_Y:
                ops.add(new MicroOp.Transfer(RegisterId.Y, RegisterId.A)); return ops;
            case CONSTANT:
                ops.add(new MicroOp.LoadImm(RegisterId.A, "#" + AsmFragmentTableGenerator.formatBinding(srcBinding))); return ops;
            default:
                java.util.Map.Entry<java.util.List<MicroOp>, Addr> pa =
                        buildIndexedDerefPreambleAndAddr(srcLoc, srcBinding);
                if (pa == null) return null;
                ops.addAll(pa.getKey());
                ops.add(new MicroOp.Load(RegisterId.A, pa.getValue()));
                return ops;
        }
    }

    static List<MicroOp> buildStoreFromAOps(AsmFragmentGeneratorLocation dstLoc, String dstBinding) {
        java.util.List<MicroOp> ops = new java.util.ArrayList<>();
        if (dstLoc == AsmFragmentGeneratorLocation.DEREF_MEM_Y) {
            ops.add(new MicroOp.RawAsm("sty $fd"));
            ops.add(new MicroOp.BuildZpPtrFromMem(dstBinding, RegisterId.Y));
            ops.add(new MicroOp.RawAsm("ldy $fd"));
            ops.add(new MicroOp.Store(RegisterId.A, new Addr.ZpIndYLit("$fe")));
            return ops;
        }
        java.util.Map.Entry<java.util.List<MicroOp>, Addr> pa =
                buildIndexedDerefPreambleAndAddr(dstLoc, dstBinding);
        if (pa == null) return null;
        ops.addAll(pa.getKey());
        ops.add(new MicroOp.Store(RegisterId.A, pa.getValue()));
        return ops;
    }

    static AsmFragmentTemplate emitIndexedDeref(List<MicroOp> ops, String sigName, TargetCpu targetCpu) {
        MicroOpSequence.Builder b = MicroOpSequence.builder();
        for (MicroOp op : ops) b.add(op);
        String body = CpuTargetRegistry.of(targetCpu).lowerAll(b.build()).toAsmBody();
        return new AsmFragmentTemplate(sigName, body, targetCpu);
    }

    static java.util.Map.Entry<java.util.List<MicroOp>, Addr> buildIndexedDerefPreambleAndAddr(
            AsmFragmentGeneratorLocation loc, String binding) {
        java.util.List<MicroOp> pre = new java.util.ArrayList<>();
        Addr addr;
        switch (loc) {
            case MEMORY:      addr = Addr.abs(binding); break;
            case ZEROPAGE:    addr = Addr.zp(binding); break;
            case IDX_CONST_X: addr = new Addr.AbsIdxX(binding); break;
            case IDX_CONST_Y: addr = new Addr.AbsIdxY(binding); break;
            case IDX_ZP_Y:    addr = new Addr.ZpIndY(binding); break;
            case IDX_ZP_X:
                pre.add(new MicroOp.RawAsm("stx $ff"));
                pre.add(new MicroOp.RawAsm("ldy $ff"));
                addr = new Addr.ZpIndY(binding); break;
            case DEREF_ZP:
                pre.add(new MicroOp.LoadImm(RegisterId.Y, "#0"));
                addr = new Addr.ZpIndY(binding); break;
            case DEREF_MEM:
                pre.add(new MicroOp.BuildZpPtrFromMem(binding, RegisterId.Y));
                pre.add(new MicroOp.LoadImm(RegisterId.Y, "#0"));
                addr = new Addr.ZpIndYLit("$fe"); break;
            case DEREF_MEM_Y:
                pre.add(new MicroOp.BuildZpPtrFromMem(binding, RegisterId.A));
                addr = new Addr.ZpIndYLit("$fe"); break;
            default:
                return null;
        }
        return new java.util.AbstractMap.SimpleEntry<>(pre, addr);
    }

    static AsmFragmentTemplate tryGenerateMemPtrConstIdxStore(
            AsmFragmentSignatureExpr lValue, AsmFragmentSignatureExpr rValue,
            String sigName, TargetCpu targetCpu) {
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefIdx)) return null;
        AsmFragmentSignatureExpr.DerefIdx lDi = (AsmFragmentSignatureExpr.DerefIdx) lValue;
        if (!(lDi.getPointer() instanceof AsmFragmentSignatureExpr.Variable)) return null;
        if (!(lDi.getIndex() instanceof AsmFragmentSignatureExpr.Variable)) return null;
        String lPtrName = ((AsmFragmentSignatureExpr.Variable) lDi.getPointer()).getName();
        String lIdxName = ((AsmFragmentSignatureExpr.Variable) lDi.getIndex()).getName();
        if (AsmFragmentGeneratorLocation.fromSignatureVar(lPtrName)
                != AsmFragmentGeneratorLocation.MEMORY) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(lIdxName)
                != AsmFragmentGeneratorLocation.CONSTANT) return null;
        String mBinding = AsmFragmentTableGenerator.extractBinding(lPtrName);
        String cBinding = AsmFragmentTableGenerator.extractBinding(lIdxName);

        if (rValue instanceof AsmFragmentSignatureExpr.Variable) {
            String rhsName = ((AsmFragmentSignatureExpr.Variable) rValue).getName();
            if (AsmFragmentGeneratorLocation.fromSignatureVar(rhsName)
                    != AsmFragmentGeneratorLocation.REG_A) return null;
            java.util.List<MicroOp> out = new java.util.ArrayList<>();
            out.add(new MicroOp.BuildZpPtrFromMem(mBinding, RegisterId.Y));
            out.add(new MicroOp.LoadImm(RegisterId.Y, "#{" + cBinding + "}"));
            out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpIndYLit("$fe")));
            return emitIndexedDeref(out, sigName, targetCpu);
        }

        if (rValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            AsmFragmentSignatureExpr.DerefIdx rDi = (AsmFragmentSignatureExpr.DerefIdx) rValue;
            if (!(rDi.getPointer() instanceof AsmFragmentSignatureExpr.Variable)) return null;
            if (!(rDi.getIndex() instanceof AsmFragmentSignatureExpr.Variable)) return null;
            String rPtrName = ((AsmFragmentSignatureExpr.Variable) rDi.getPointer()).getName();
            String rIdxName = ((AsmFragmentSignatureExpr.Variable) rDi.getIndex()).getName();
            if (AsmFragmentGeneratorLocation.fromSignatureVar(rPtrName)
                    != AsmFragmentGeneratorLocation.MEMORY) return null;
            if (!mBinding.equals(AsmFragmentTableGenerator.extractBinding(rPtrName))) return null;
            if (AsmFragmentGeneratorLocation.fromSignatureVar(rIdxName)
                    != AsmFragmentGeneratorLocation.REG_Y) return null;
            java.util.List<MicroOp> out = new java.util.ArrayList<>();
            out.add(new MicroOp.BuildZpPtrFromMem(mBinding, RegisterId.A));
            out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndYLit("$fe")));
            out.add(new MicroOp.LoadImm(RegisterId.Y, "#{" + cBinding + "}"));
            out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpIndYLit("$fe")));
            return emitIndexedDeref(out, sigName, targetCpu);
        }
        return null;
    }

    static AsmFragmentTemplate tryGenerateCrossMemMemY(
            AsmFragmentSignatureExpr lValue, AsmFragmentSignatureExpr rValue,
            String sigName, TargetCpu targetCpu) {
        String dstBinding = matchMemDerefIdxY(lValue);
        if (dstBinding == null) return null;

        if (rValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            String srcBinding = matchMemDerefIdxY(rValue);
            if (srcBinding == null || srcBinding.equals(dstBinding)) return null;
            java.util.List<MicroOp> out = new java.util.ArrayList<>();
            out.add(new MicroOp.BuildZpPtrAt(dstBinding, RegisterId.A, "$fc", "$fd"));
            out.add(new MicroOp.BuildZpPtrAt(srcBinding, RegisterId.A, "$fe", "$ff"));
            out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndYLit("$fe")));
            out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpIndYLit("$fc")));
            return emitIndexedDeref(out, sigName, targetCpu);
        }

        if (rValue instanceof AsmFragmentSignatureExpr.Binary) {
            AsmFragmentSignatureExpr.Binary bin = (AsmFragmentSignatureExpr.Binary) rValue;
            AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(bin.getOperator());
            if (aluOp == null) return null;
            String srcBinding = matchMemDerefIdxY(bin.getLeft());
            if (srcBinding == null || srcBinding.equals(dstBinding)) return null;
            if (!(bin.getRight() instanceof AsmFragmentSignatureExpr.Variable)) return null;
            String rhsName = ((AsmFragmentSignatureExpr.Variable) bin.getRight()).getName();
            if (AsmFragmentGeneratorLocation.fromSignatureVar(rhsName)
                    != AsmFragmentGeneratorLocation.CONSTANT) return null;
            String cBinding = AsmFragmentTableGenerator.extractBinding(rhsName);
            java.util.List<MicroOp> out = new java.util.ArrayList<>();
            out.add(new MicroOp.BuildZpPtrAt(dstBinding, RegisterId.A, "$fe", "$ff"));
            out.add(new MicroOp.BuildZpPtrAt(srcBinding, RegisterId.A, "$fc", "$fd"));
            out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndYLit("$fc")));
            if (aluOp.getCarrySetup() != null) out.add(aluCarrySetupOpIndexedDeref(aluOp));
            out.add(aluDataOp(aluOp, Addr.imm("#{" + cBinding + "}")));
            out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpIndYLit("$fe")));
            return emitIndexedDeref(out, sigName, targetCpu);
        }
        return null;
    }

    static AsmFragmentTemplate tryGenerateComputedIdxStore(
            AsmFragmentSignatureExpr.DerefIdx outerDI,
            AsmFragmentSignatureExpr rhsExpr,
            String sigName, TargetCpu targetCpu) {
        if (!(outerDI.getPointer() instanceof AsmFragmentSignatureExpr.Variable)) return null;
        String outerPtrName = ((AsmFragmentSignatureExpr.Variable) outerDI.getPointer()).getName();
        AsmFragmentGeneratorLocation outerPtrLoc = AsmFragmentGeneratorLocation.fromSignatureVar(outerPtrName);
        if (outerPtrLoc != AsmFragmentGeneratorLocation.CONSTANT) return null;
        String outerPtrBinding = AsmFragmentTableGenerator.extractBinding(outerPtrName);
        if (!(outerDI.getIndex() instanceof AsmFragmentSignatureExpr.DerefIdx)) return null;
        AsmFragmentSignatureExpr.DerefIdx innerDI = (AsmFragmentSignatureExpr.DerefIdx) outerDI.getIndex();
        if (!(innerDI.getPointer() instanceof AsmFragmentSignatureExpr.Variable)) return null;
        if (!(innerDI.getIndex() instanceof AsmFragmentSignatureExpr.Variable)) return null;
        String innerPtrName = ((AsmFragmentSignatureExpr.Variable) innerDI.getPointer()).getName();
        String innerIdxName = ((AsmFragmentSignatureExpr.Variable) innerDI.getIndex()).getName();
        AsmFragmentGeneratorLocation innerPtrLoc = AsmFragmentGeneratorLocation.fromSignatureVar(innerPtrName);
        AsmFragmentGeneratorLocation innerIdxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(innerIdxName);
        if (innerPtrLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (innerIdxLoc != AsmFragmentGeneratorLocation.CONSTANT) return null;
        String innerPtrBinding = AsmFragmentTableGenerator.extractBinding(innerPtrName);
        String innerIdxBinding = AsmFragmentTableGenerator.extractBinding(innerIdxName);
        AsmFragmentTableGenerator.ResolvedOperand rhsOp = AsmFragmentTableGenerator.resolveOperand(rhsExpr);
        if (rhsOp == null) return null;
        if (rhsOp.location == AsmFragmentGeneratorLocation.REG_X) return null;
        java.util.List<MicroOp> rhsLoadOps = buildLoadToAOps(rhsOp.location, rhsOp.binding);
        if (rhsLoadOps == null) return null;
        java.util.List<MicroOp> out = new java.util.ArrayList<>();
        out.addAll(rhsOp.preamble);
        out.addAll(rhsLoadOps);
        out.add(new MicroOp.Transfer(RegisterId.A, RegisterId.X));
        MicroOp ldyInner = buildLoadYFromLoc(innerIdxLoc, innerIdxBinding);
        if (ldyInner == null) return null;
        out.add(ldyInner);
        out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(innerPtrBinding)));
        out.add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y));
        out.add(new MicroOp.Transfer(RegisterId.X, RegisterId.A));
        out.add(new MicroOp.Store(RegisterId.A, new Addr.AbsIdxY(outerPtrBinding)));
        return emitIndexedDeref(out, sigName, targetCpu);
    }

    static AsmFragmentTemplate emitIndexedDerefInPlaceIncDec(
            AsmFragmentTableGenerator.ResolvedOperand dst,
            boolean isInc,
            String sigName,
            TargetCpu targetCpu) {
        java.util.List<MicroOp> out = new java.util.ArrayList<>();
        if (dst.location == AsmFragmentGeneratorLocation.IDX_CONST_X) {
            Addr a = new Addr.AbsIdxX(dst.binding);
            out.add(isInc ? new MicroOp.Inc(a) : new MicroOp.Dec(a));
            return emitIndexedDeref(out, sigName, targetCpu);
        }
        java.util.Map.Entry<java.util.List<MicroOp>, Addr> pa =
                buildIndexedDerefPreambleAndAddr(dst.location, dst.binding);
        if (pa == null) return null;
        out.addAll(pa.getKey());
        out.add(new MicroOp.Load(RegisterId.A, pa.getValue()));
        if (isInc) {
            out.add(new MicroOp.Clc());
            out.add(new MicroOp.Adc(Addr.imm("#1")));
        } else {
            out.add(new MicroOp.Sec());
            out.add(new MicroOp.Sbc(Addr.imm("#1")));
        }
        out.add(new MicroOp.Store(RegisterId.A, pa.getValue()));
        return emitIndexedDeref(out, sigName, targetCpu);
    }

    static AsmFragmentTemplate emitIndexedDerefUnary(
            AsmFragmentTableGenerator.ResolvedOperand dst,
            AsmFragmentSignatureExpr.Unary unary,
            String sigName,
            TargetCpu targetCpu) {
        AsmFragmentTableGenerator.ResolvedOperand operand = AsmFragmentTableGenerator.resolveOperand(unary.getOperand());
        if (operand == null) return null;
        if (!AsmFragmentTableGenerator.isByteAssignLocation(operand.location) && !isIndexedDerefLocation(operand.location)) return null;

        boolean saveIncomingA = preambleTransfersAToY(operand.preamble)
                || preambleTransfersAToY(dst.preamble);
        java.util.List<MicroOp> loadOps = buildLoadToAOps(operand.location, operand.binding);
        if (loadOps == null) return null;
        java.util.List<MicroOp> storeOps = buildStoreFromAOps(dst.location, dst.binding);
        if (storeOps == null) return null;

        java.util.List<MicroOp> out = new java.util.ArrayList<>();
        if (saveIncomingA) out.add(new MicroOp.RawAsm("sta $fb"));
        out.addAll(operand.preamble);
        out.addAll(loadOps);
        if (!addUnaryAOps(out, unary.getOperator())) return null;
        if (preambleTransfersAToY(dst.preamble)) {
            out.add(new MicroOp.RawAsm("sta $fa"));
            out.add(new MicroOp.RawAsm("lda $fb"));
            out.add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y));
            out.add(new MicroOp.RawAsm("lda $fa"));
        } else {
            out.addAll(dst.preamble);
        }
        out.addAll(storeOps);
        return emitIndexedDeref(out, sigName, targetCpu);
    }

    static AsmFragmentTemplate emitIndexedDerefRmw(
            AsmFragmentTableGenerator.ResolvedOperand dst,
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentSignatureExpr rhsExpr,
            String sigName,
            TargetCpu targetCpu) {
        AsmFragmentTableGenerator.ResolvedOperand rhs = AsmFragmentTableGenerator.resolveOperand(rhsExpr);
        if (rhs == null) return null;
        if (!isAluOperandLocation(rhs.location)) return null;

        if (rhs.location == AsmFragmentGeneratorLocation.REG_A
                && aluOp.isCommutative()
                && dst.location != AsmFragmentGeneratorLocation.DEREF_MEM_Y
                && !preambleTransfersAToY(dst.preamble)) {
            java.util.Map.Entry<java.util.List<MicroOp>, Addr> pa =
                    buildIndexedDerefPreambleAndAddr(dst.location, dst.binding);
            if (pa == null) return null;
            java.util.List<MicroOp> direct = new java.util.ArrayList<>(dst.preamble);
            direct.addAll(pa.getKey());
            MicroOp carrySetup = aluCarrySetupOpIndexedDeref(aluOp);
            if (carrySetup != null) direct.add(carrySetup);
            direct.add(aluDataOp(aluOp, pa.getValue()));
            direct.add(new MicroOp.Store(RegisterId.A, pa.getValue()));
            return emitIndexedDeref(direct, sigName, targetCpu);
        }

        boolean saveIncomingA = rhs.location == AsmFragmentGeneratorLocation.REG_A
                || preambleTransfersAToY(rhs.preamble)
                || preambleTransfersAToY(dst.preamble);
        java.util.List<MicroOp> loadOps = buildLoadToAOps(dst.location, dst.binding);
        if (loadOps == null) return null;
        MicroOpSequence aluSeq = rhs.location == AsmFragmentGeneratorLocation.REG_A
                ? null
                : AsmFragmentTableGenerator.buildByteAluSequence(aluOp, rhs.location, rhs.binding, rhs.immediateValue);
        if (rhs.location != AsmFragmentGeneratorLocation.REG_A && aluSeq == null) return null;
        java.util.List<MicroOp> storeOps = buildStoreFromAOps(dst.location, dst.binding);
        if (storeOps == null) return null;

        java.util.List<MicroOp> out = new java.util.ArrayList<>();
        if (saveIncomingA) out.add(new MicroOp.RawAsm("sta $fb"));
        out.addAll(dst.preamble);
        out.addAll(loadOps);
        if (rhs.location == AsmFragmentGeneratorLocation.REG_A) {
            out.add(rawAluWithSavedA(aluOp));
        } else if (preambleTransfersAToY(rhs.preamble)) {
            out.add(new MicroOp.RawAsm("sta $fa"));
            out.add(new MicroOp.RawAsm("lda $fb"));
            out.add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y));
            out.add(new MicroOp.RawAsm("lda $fa"));
            out.addAll(aluSeq.getOps());
        } else {
            out.addAll(rhs.preamble);
            out.addAll(aluSeq.getOps());
        }
        if (preambleTransfersAToY(dst.preamble)) {
            out.add(new MicroOp.RawAsm("sta $fa"));
            out.add(new MicroOp.RawAsm("lda $fb"));
            out.add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y));
            out.add(new MicroOp.RawAsm("lda $fa"));
        } else {
            out.addAll(dst.preamble);
        }
        out.addAll(storeOps);
        return emitIndexedDeref(out, sigName, targetCpu);
    }

    static AsmFragmentTemplate emitIndexedDerefBinaryNonRmw(
            AsmFragmentTableGenerator.ResolvedOperand dst,
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentSignatureExpr rightExpr,
            String sigName,
            TargetCpu targetCpu) {
        AsmFragmentTableGenerator.ResolvedOperand leftOp = AsmFragmentTableGenerator.resolveOperand(leftExpr);
        if (leftOp == null) return null;
        AsmFragmentTableGenerator.ResolvedOperand rightOp = AsmFragmentTableGenerator.resolveOperand(rightExpr);
        if (rightOp == null) return null;
        if (!isAluOperandLocation(rightOp.location)) return null;

        boolean saveIncomingA = rightOp.location == AsmFragmentGeneratorLocation.REG_A
                || preambleTransfersAToY(rightOp.preamble)
                || preambleTransfersAToY(dst.preamble);
        java.util.List<MicroOp> leftLoadOps = buildLoadToAOps(leftOp.location, leftOp.binding);
        if (leftLoadOps == null) return null;
        MicroOpSequence aluSeq = rightOp.location == AsmFragmentGeneratorLocation.REG_A
                ? null
                : AsmFragmentTableGenerator.buildByteAluSequence(aluOp, rightOp.location, rightOp.binding, rightOp.immediateValue);
        if (rightOp.location != AsmFragmentGeneratorLocation.REG_A && aluSeq == null) return null;
        java.util.List<MicroOp> storeOps = buildStoreFromAOps(dst.location, dst.binding);
        if (storeOps == null) return null;

        java.util.List<MicroOp> out = new java.util.ArrayList<>();
        if (saveIncomingA) out.add(new MicroOp.RawAsm("sta $fb"));
        out.addAll(leftOp.preamble);
        out.addAll(leftLoadOps);
        if (rightOp.location == AsmFragmentGeneratorLocation.REG_A) {
            out.add(rawAluWithSavedA(aluOp));
        } else if (preambleTransfersAToY(rightOp.preamble)) {
            out.add(new MicroOp.RawAsm("sta $fa"));
            out.add(new MicroOp.RawAsm("lda $fb"));
            out.add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y));
            out.add(new MicroOp.RawAsm("lda $fa"));
            out.addAll(aluSeq.getOps());
        } else {
            out.addAll(rightOp.preamble);
            out.addAll(aluSeq.getOps());
        }
        if (preambleTransfersAToY(dst.preamble)) {
            out.add(new MicroOp.RawAsm("sta $fa"));
            out.add(new MicroOp.RawAsm("lda $fb"));
            out.add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y));
            out.add(new MicroOp.RawAsm("lda $fa"));
        } else {
            out.addAll(dst.preamble);
        }
        out.addAll(storeOps);
        return emitIndexedDeref(out, sigName, targetCpu);
    }

    static AsmFragmentTemplate tryGenerateByteExtractFromIndexedDeref(
            AsmFragmentSignatureExpr.Variable dstVar,
            AsmFragmentSignatureExpr.Unary unaryExpr,
            String sigName,
            TargetCpu targetCpu) {
        int off = byteExtractOffsetForIndexedDeref(unaryExpr.getOperator());
        if (off < 0) return null;
        AsmFragmentSignatureExpr inner = unaryExpr.getOperand();
        if (!(inner instanceof AsmFragmentSignatureExpr.DerefIdx)
                && !(inner instanceof AsmFragmentSignatureExpr.DerefSimple)) return null;
        AsmFragmentGeneratorLocation dstLoc =
                AsmFragmentGeneratorLocation.fromSignatureVar(dstVar.getName());
        if (dstLoc != AsmFragmentGeneratorLocation.REG_A) return null;

        java.util.List<MicroOp> out = new java.util.ArrayList<>();

        if (inner instanceof AsmFragmentSignatureExpr.DerefIdx) {
            AsmFragmentSignatureExpr.DerefIdx di = (AsmFragmentSignatureExpr.DerefIdx) inner;
            if (di.getPointer() instanceof AsmFragmentSignatureExpr.Variable
                    && di.getIndex() instanceof AsmFragmentSignatureExpr.Variable) {
                String ptrName = ((AsmFragmentSignatureExpr.Variable) di.getPointer()).getName();
                String idxName = ((AsmFragmentSignatureExpr.Variable) di.getIndex()).getName();
                AsmFragmentGeneratorLocation ptrLoc = AsmFragmentGeneratorLocation.fromSignatureVar(ptrName);
                AsmFragmentGeneratorLocation idxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(idxName);
                if (ptrLoc == AsmFragmentGeneratorLocation.ZEROPAGE
                        && idxLoc == AsmFragmentGeneratorLocation.CONSTANT) {
                    String ptrBinding = AsmFragmentTableGenerator.extractBinding(ptrName);
                    String idxBinding = AsmFragmentTableGenerator.extractBinding(idxName);
                    String imm = "#{" + idxBinding + "}" + (off > 0 ? "+" + off : "");
                    out.add(new MicroOp.LoadImm(RegisterId.Y, imm));
                    out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(ptrBinding)));
                    return emitIndexedDeref(out, sigName, targetCpu);
                }
            }
        }

        AsmFragmentTableGenerator.ResolvedOperand src = AsmFragmentTableGenerator.resolveOperand(inner);
        if (src == null) return null;
        java.util.List<MicroOp> loadOps = buildLoadToAOpsWithByteOffset(
                src.location, src.binding, off);
        if (loadOps == null) return null;
        out.addAll(loadOps);
        return emitIndexedDeref(out, sigName, targetCpu);
    }

    static String matchMemDerefIdxY(AsmFragmentSignatureExpr expr) {
        if (!(expr instanceof AsmFragmentSignatureExpr.DerefIdx)) return null;
        AsmFragmentSignatureExpr.DerefIdx di = (AsmFragmentSignatureExpr.DerefIdx) expr;
        if (!(di.getPointer() instanceof AsmFragmentSignatureExpr.Variable)) return null;
        if (!(di.getIndex() instanceof AsmFragmentSignatureExpr.Variable)) return null;
        String ptrName = ((AsmFragmentSignatureExpr.Variable) di.getPointer()).getName();
        String idxName = ((AsmFragmentSignatureExpr.Variable) di.getIndex()).getName();
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrName)
                != AsmFragmentGeneratorLocation.MEMORY) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(idxName)
                != AsmFragmentGeneratorLocation.REG_Y) return null;
        return AsmFragmentTableGenerator.extractBinding(ptrName);
    }

    static AsmFragmentTemplate tryGenerateCrossMemMemYCondJump(
            AsmFragmentSignatureExpr leftExpr, AsmFragmentSignatureExpr rightExpr,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            String sigName, TargetCpu targetCpu) {
        String leftBinding = matchMemDerefIdxY(leftExpr);
        if (leftBinding == null) return null;
        String rightBinding = matchMemDerefIdxY(rightExpr);
        if (rightBinding == null || rightBinding.equals(leftBinding)) return null;
        BranchCond bc;
        switch (cmpBranch) {
            case EQ:  bc = BranchCond.EQ;  break;
            case NEQ: bc = BranchCond.NEQ; break;
            default:  return null;
        }
        java.util.List<MicroOp> out = new java.util.ArrayList<>();
        out.add(new MicroOp.BuildZpPtrAt(leftBinding,  RegisterId.A, "$fc", "$fd"));
        out.add(new MicroOp.BuildZpPtrAt(rightBinding, RegisterId.A, "$fe", "$ff"));
        out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndYLit("$fc")));
        out.add(new MicroOp.Cmp(RegisterId.A, new Addr.ZpIndYLit("$fe")));
        out.add(new MicroOp.Branch(bc, "{la1}"));
        return emitIndexedDeref(out, sigName, targetCpu);
    }

    private static boolean isAluOperandLocation(AsmFragmentGeneratorLocation loc) {
        switch (loc) {
            case REG_A:
            case REG_X:
            case REG_Y:
            case ZEROPAGE:
            case MEMORY:
            case CONSTANT:
            case IDX_CONST_X:
            case IDX_CONST_Y:
            case IDX_ZP_X:
            case IDX_ZP_Y:
            case DEREF_ZP:
            case DEREF_MEM:
            case DEREF_MEM_Y:
                return true;
            default:
                return false;
        }
    }

    private static boolean preambleTransfersAToY(java.util.List<MicroOp> preamble) {
        for (MicroOp op : preamble) {
            if (op instanceof MicroOp.Transfer
                    && ((MicroOp.Transfer) op).src() == RegisterId.A
                    && ((MicroOp.Transfer) op).dst() == RegisterId.Y) return true;
        }
        return false;
    }

    private static MicroOp rawAluWithSavedA(AsmFragmentGeneratorAluOp aluOp) {
        StringBuilder asm = new StringBuilder();
        if (aluOp.getCarrySetup() != null) asm.append(aluOp.getCarrySetup()).append('\n');
        asm.append(aluOp.getInstruction()).append(" $fb");
        return new MicroOp.RawAsm(asm.toString());
    }

    private static boolean addUnaryAOps(java.util.List<MicroOp> out, OperatorUnary operator) {
        if (operator == Operators.POS
                || operator == Operators.CAST_BYTE
                || operator == Operators.CAST_SBYTE) {
            return true;
        }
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
        switch (aluOp) {
            case PLUS:  return new MicroOp.Clc();
            case MINUS: return new MicroOp.Sec();
            default:    return null;
        }
    }

    private static MicroOp aluDataOp(AsmFragmentGeneratorAluOp aluOp, Addr addr) {
        switch (aluOp) {
            case PLUS:  return new MicroOp.Adc(addr);
            case MINUS: return new MicroOp.Sbc(addr);
            case BAND:  return new MicroOp.And(addr);
            case BOR:   return new MicroOp.Ora(addr);
            case BXOR:  return new MicroOp.Eor(addr);
            default:    return null;
        }
    }

    private static int byteExtractOffsetForIndexedDeref(OperatorUnary op) {
        if (op == Operators.CAST_BYTE || op == Operators.BYTE0) return 0;
        if (op == Operators.BYTE1) return 1;
        if (op == Operators.BYTE2) return 2;
        if (op == Operators.BYTE3) return 3;
        return -1;
    }

    private static java.util.List<MicroOp> buildLoadToAOpsWithByteOffset(
            AsmFragmentGeneratorLocation loc, String binding, int byteOffset) {
        if (byteOffset == 0) return buildLoadToAOps(loc, binding);
        java.util.List<MicroOp> ops = new java.util.ArrayList<>();
        switch (loc) {
            case IDX_CONST_X:
                ops.add(new MicroOp.Load(RegisterId.A, new Addr.AbsIdxXOff(binding, byteOffset)));
                return ops;
            case IDX_CONST_Y:
                ops.add(new MicroOp.Load(RegisterId.A, new Addr.AbsIdxYOff(binding, byteOffset)));
                return ops;
            case IDX_ZP_Y:
                for (int i = 0; i < byteOffset; i++) ops.add(new MicroOp.RawAsm("iny"));
                ops.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(binding)));
                return ops;
            default:
                return null;
        }
    }
}
