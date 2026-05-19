package dk.camelot64.kickc.fragment.synthesis;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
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
    private record NestedQPointer(String binding) {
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
            case IDX_CONST_X, IDX_CONST_Y, IDX_ZP_X, IDX_ZP_Y, DEREF_ZP, DEREF_MEM, DEREF_MEM_Y -> true;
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
    private static NestedQPointer matchNestedQPointerDeref(AsmFragmentSignatureExpr expr) {
        if (!(expr instanceof AsmFragmentSignatureExpr.DerefSimple outer)) return null;
        if (!(outer.getPointer() instanceof AsmFragmentSignatureExpr.DerefSimple inner)) return null;
        if (!(inner.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        String ptrName = ptrVar.getName();
        if (!ptrName.startsWith("q")) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrName) != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        String binding = extractBinding(ptrName);
        return binding == null ? null : new NestedQPointer(binding);
    }
    private static MicroOps buildNestedQPointerPrep(NestedQPointer nestedQPointer) {
        return MicroOps.builder()
                .add(new MicroOp.LoadImm(RegisterId.Y, "#1"))
                .add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(nestedQPointer.binding())))
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchOff(LegacyScratchSlots.PTR_0, 1)))
                .add(new MicroOp.RawAsm("dey"))
                .add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(nestedQPointer.binding())))
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.PTR_0)))
                .build();
    }
    static AsmFragmentSequencePlan tryBuildNestedQByteStorePlan(
            AsmFragmentSignatureExpr lValue, AsmFragmentSignatureExpr rValue) {
        NestedQPointer nestedQPointer = matchNestedQPointerDeref(lValue);
        if (nestedQPointer == null) return null;
        AsmFragmentSemanticAccess rhs = resolveSemanticAccess(rValue);
        if (rhs == null || !isAluOperandLocation(rhs.location)) return null;
        MicroOps rhsLoadOps = buildLoadToAOps(rhs);
        if (rhsLoadOps == null) return null;
        return AsmFragmentSequencePlan.of(MicroOps.builder()
                .addAll(rhsLoadOps)
                .add(new MicroOp.Push(RegisterId.A))
                .addAll(buildNestedQPointerPrep(nestedQPointer))
                .add(new MicroOp.Pull(RegisterId.A))
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                .build());
    }
    static AsmFragmentSequencePlan tryBuildNestedQByteLoadPlan(
            AsmFragmentSignatureExpr.Variable lValue, AsmFragmentSignatureExpr rValue) {
        if (AsmFragmentGeneratorLocation.fromSignatureVar(lValue.getName()) != AsmFragmentGeneratorLocation.REG_A) return null;
        NestedQPointer nestedQPointer = matchNestedQPointerDeref(rValue);
        if (nestedQPointer == null) return null;
        return AsmFragmentSequencePlan.of(MicroOps.builder()
                .addAll(buildNestedQPointerPrep(nestedQPointer))
                .add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                .build());
    }
    static AsmFragmentSequencePlan tryBuildMixedNestedQByteStorePlan(
            AsmFragmentSignatureExpr lValue, AsmFragmentSignatureExpr rValue) {
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefSimple outerStore)) return null;
        if (!(outerStore.getPointer() instanceof AsmFragmentSignatureExpr.DerefIdx outerPtrIdx)) return null;
        if (!(outerPtrIdx.getPointer() instanceof AsmFragmentSignatureExpr.Variable outerPtrVar)) return null;
        if (!(outerPtrIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable outerIdxVar)) return null;
        String outerPtrName = outerPtrVar.getName();
        String outerIdxName = outerIdxVar.getName();
        if (!outerPtrName.startsWith("q")) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(outerPtrName) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(outerIdxName) != AsmFragmentGeneratorLocation.REG_Y) return null;

        if (!(rValue instanceof AsmFragmentSignatureExpr.DerefIdx srcOuterIdx)) return null;
        if (!(srcOuterIdx.getPointer() instanceof AsmFragmentSignatureExpr.Variable srcOuterPtrVar)) return null;
        if (!(srcOuterIdx.getIndex() instanceof AsmFragmentSignatureExpr.DerefIdx srcInnerIdx)) return null;
        if (!(srcInnerIdx.getPointer() instanceof AsmFragmentSignatureExpr.Variable srcInnerPtrVar)) return null;
        if (!(srcInnerIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable srcInnerIdxVar)) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(srcOuterPtrVar.getName()) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(srcInnerPtrVar.getName()) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(srcInnerIdxVar.getName()) != AsmFragmentGeneratorLocation.REG_X) return null;

        String outerPtrBinding = extractBinding(outerPtrName);
        String srcOuterPtrBinding = extractBinding(srcOuterPtrVar.getName());
        String srcInnerPtrBinding = extractBinding(srcInnerPtrVar.getName());
        if (outerPtrBinding == null || srcOuterPtrBinding == null || srcInnerPtrBinding == null) return null;

        return AsmFragmentSequencePlan.of(MicroOps.builder()
                .add(new MicroOp.Load(RegisterId.A, new Addr.AbsIdxY(outerPtrBinding)))
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.PTR_0)))
                .add(new MicroOp.Load(RegisterId.A, new Addr.AbsIdxYOff(outerPtrBinding, 1)))
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchOff(LegacyScratchSlots.PTR_0, 1)))
                .add(new MicroOp.Load(RegisterId.Y, new Addr.AbsIdxX(srcInnerPtrBinding)))
                .add(new MicroOp.Load(RegisterId.A, new Addr.AbsIdxY(srcOuterPtrBinding)))
                .add(new MicroOp.LoadImm(RegisterId.Y, "#0"))
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                .build());
    }
    static AsmFragmentSequencePlan tryBuildNestedQDerefIdxByteStorePlan(
            AsmFragmentSignatureExpr lValue, AsmFragmentSignatureExpr rValue) {
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx)) return null;
        if (!(derefIdx.getPointer() instanceof AsmFragmentSignatureExpr.DerefSimple ptrDeref)) return null;
        if (!(ptrDeref.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(derefIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable idxVar)) return null;
        String ptrName = ptrVar.getName();
        String idxName = idxVar.getName();
        if (!ptrName.startsWith("qb")) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrName) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(idxName) != AsmFragmentGeneratorLocation.REG_Y) return null;
        AsmFragmentSemanticAccess rhs = resolveSemanticAccess(rValue);
        if (rhs == null || !isAluOperandLocation(rhs.location)) return null;
        MicroOps rhsLoadOps = buildLoadToAOps(rhs);
        if (rhsLoadOps == null) return null;
        String ptrBinding = extractBinding(ptrName);
        if (ptrBinding == null) return null;
        return AsmFragmentSequencePlan.of(MicroOps.builder()
                .addAll(rhsLoadOps)
                .addAll(buildQConstPointerToScratchWithX(ptrBinding))
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                .build());
    }
    static AsmFragmentSequencePlan tryBuildNestedQDerefIdxWideStorePlan(
            AsmFragmentSignatureExpr lValue, AsmFragmentSignatureExpr rValue) {
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx)) return null;
        if (!(derefIdx.getPointer() instanceof AsmFragmentSignatureExpr.DerefSimple ptrDeref)) return null;
        if (!(ptrDeref.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(derefIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable idxVar)) return null;
        String ptrName = ptrVar.getName();
        String idxName = idxVar.getName();
        if (!ptrName.startsWith("qw")) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrName) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(idxName) != AsmFragmentGeneratorLocation.REG_Y) return null;
        if (!(rValue instanceof AsmFragmentSignatureExpr.Variable srcVar)) return null;
        String srcName = srcVar.getName();
        Integer srcWidth = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(srcName);
        if (srcWidth == null || srcWidth != 2) return null;
        AsmFragmentGeneratorLocation srcLoc = AsmFragmentGeneratorLocation.fromSignatureVar(srcName);
        if (srcLoc != AsmFragmentGeneratorLocation.CONSTANT
                && srcLoc != AsmFragmentGeneratorLocation.MEMORY
                && srcLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        String ptrBinding = extractBinding(ptrName);
        String srcBinding = extractBinding(srcName);
        if (ptrBinding == null || srcBinding == null) return null;
        MicroOps lo = buildLoadToAOpsWithByteOffset(srcLoc, srcBinding, 0);
        MicroOps hi = buildLoadToAOpsWithByteOffset(srcLoc, srcBinding, 1);
        if (lo == null || hi == null) return null;
        return AsmFragmentSequencePlan.of(MicroOps.builder()
                .addAll(buildQConstPointerToScratchWithA(ptrBinding))
                .addAll(lo)
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                .add(new MicroOp.RawAsm("iny"))
                .addAll(hi)
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                .build());
    }
    static AsmFragmentSequencePlan tryBuildNestedQDerefIdxByteRmwPlan(
            AsmFragmentSignatureExpr lValue, AsmFragmentSignatureExpr rValue) {
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefIdx dst)) return null;
        if (!(dst.getPointer() instanceof AsmFragmentSignatureExpr.DerefSimple ptrDeref)) return null;
        if (!(ptrDeref.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(dst.getIndex() instanceof AsmFragmentSignatureExpr.Variable dstIdxVar)) return null;
        String ptrName = ptrVar.getName();
        if (!ptrName.startsWith("qb")) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrName) != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (!(rValue instanceof AsmFragmentSignatureExpr.Binary bin)) return null;
        if (!exprsEqual(bin.getLeft(), lValue)) return null;
        AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(bin.getOperator());
        if (aluOp == null) return null;
        if (!(bin.getRight() instanceof AsmFragmentSignatureExpr.DerefIdx rhsDeref)) return null;
        if (!(rhsDeref.getPointer() instanceof AsmFragmentSignatureExpr.Variable rhsPtrVar)) return null;
        if (!(rhsDeref.getIndex() instanceof AsmFragmentSignatureExpr.Variable rhsIdxVar)) return null;
        String rhsPtrName = rhsPtrVar.getName();
        if (AsmFragmentGeneratorLocation.fromSignatureVar(rhsPtrName) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        String ptrBinding = extractBinding(ptrName);
        String rhsPtrBinding = extractBinding(rhsPtrName);
        if (ptrBinding == null || rhsPtrBinding == null) return null;
        AsmFragmentGeneratorLocation dstIdxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstIdxVar.getName());
        AsmFragmentGeneratorLocation rhsIdxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(rhsIdxVar.getName());
        String rhsIdxBinding = extractBinding(rhsIdxVar.getName());
        if (dstIdxLoc == AsmFragmentGeneratorLocation.MEMORY && rhsIdxLoc == AsmFragmentGeneratorLocation.REG_X) {
            MicroOps.Builder out = MicroOps.builder()
                    .addAll(buildQZpPointerToScratch(ptrBinding))
                    .add(new MicroOp.Load(RegisterId.Y, Addr.abs(extractBinding(dstIdxVar.getName()))))
                    .add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)));
            addAluWithOperand(out, aluOp, new Addr.AbsIdxX(rhsPtrBinding));
            out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)));
            return AsmFragmentSequencePlan.of(out.build());
        }
        if (dstIdxLoc == AsmFragmentGeneratorLocation.REG_X && rhsIdxLoc == AsmFragmentGeneratorLocation.MEMORY && rhsIdxBinding != null) {
            MicroOps.Builder out = MicroOps.builder()
                    .addAll(buildQZpPointerToScratch(ptrBinding))
                    .add(new MicroOp.Transfer(RegisterId.X, RegisterId.A))
                    .add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y))
                    .add(new MicroOp.Load(RegisterId.X, Addr.abs(rhsIdxBinding)))
                    .add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)));
            addAluWithOperand(out, aluOp, new Addr.AbsIdxX(rhsPtrBinding));
            out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)));
            return AsmFragmentSequencePlan.of(out.build());
        }
        if (dstIdxLoc == AsmFragmentGeneratorLocation.REG_X && rhsIdxLoc == AsmFragmentGeneratorLocation.REG_Y) {
            MicroOps.Builder out = MicroOps.builder()
                    .add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)))
                    .addAll(buildQZpPointerToScratch(ptrBinding))
                    .add(new MicroOp.Transfer(RegisterId.X, RegisterId.A))
                    .add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y))
                    .add(new MicroOp.Load(RegisterId.X, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)))
                    .add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)));
            addAluWithOperand(out, aluOp, new Addr.AbsIdxX(rhsPtrBinding));
            out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)));
            return AsmFragmentSequencePlan.of(out.build());
        }
        return null;
    }
    static AsmFragmentSequencePlan tryBuildNestedIndexedPointerByteStorePlan(
            AsmFragmentSignatureExpr lValue, AsmFragmentSignatureExpr rValue) {
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefIdx outer)) return null;
        if (!(outer.getPointer() instanceof AsmFragmentSignatureExpr.DerefIdx innerPtr)) return null;
        if (!(innerPtr.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(innerPtr.getIndex() instanceof AsmFragmentSignatureExpr.Variable ptrIdxVar)) return null;
        String ptrName = ptrVar.getName();
        if (!ptrName.startsWith("qb")) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrName) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        MicroOps ptrPrep = buildIndexedPointerToScratch(innerPtr);
        if (ptrPrep == null) return null;
        MicroOps outerIdxOps = buildLoadYExprOps(outer.getIndex(), 0);
        if (outerIdxOps == null) return null;
        AsmFragmentSemanticAccess rhs = resolveSemanticAccess(rValue);
        if (rhs == null || !isAluOperandLocation(rhs.location)) return null;
        MicroOps rhsLoadOps = buildLoadToAOps(rhs);
        if (rhsLoadOps == null) return null;
        return AsmFragmentSequencePlan.of(MicroOps.builder()
                .addAll(ptrPrep)
                .addAll(outerIdxOps)
                .addAll(rhsLoadOps)
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                .build());
    }
    static AsmFragmentSequencePlan tryBuildNestedIndexedPointerWideStorePlan(
            AsmFragmentSignatureExpr lValue, AsmFragmentSignatureExpr rValue) {
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefIdx outer)) return null;
        if (!(outer.getPointer() instanceof AsmFragmentSignatureExpr.DerefIdx innerPtr)) return null;
        if (!(innerPtr.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(innerPtr.getIndex() instanceof AsmFragmentSignatureExpr.Variable ptrIdxVar)) return null;
        if (!(rValue instanceof AsmFragmentSignatureExpr.DerefIdx || rValue instanceof AsmFragmentSignatureExpr.DerefSimple)) return null;
        String ptrName = ptrVar.getName();
        if (!ptrName.startsWith("qw")) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrName) != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        MicroOps ptrPrep = buildIndexedPointerToScratch(innerPtr);
        if (ptrPrep == null) return null;
        AsmFragmentSemanticAccess src = resolveSemanticAccess(rValue);
        if (src == null) return null;
        for (int i = 0; i < 2; i++) {
            if (buildLoadToAOpsWithByteOffset(src, i) == null) return null;
            if (buildLoadYExprOps(outer.getIndex(), i) == null) return null;
        }
        MicroOps.Builder out = MicroOps.builder().addAll(ptrPrep);
        for (int i = 0; i < 2; i++) {
            out.addAll(buildLoadToAOpsWithByteOffset(src, i));
            out.addAll(buildLoadYExprOps(outer.getIndex(), i));
            out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)));
        }
        return AsmFragmentSequencePlan.of(out.build());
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
            case IDX_ZP_X, IDX_ZP_Y, DEREF_ZP, DEREF_MEM, DEREF_MEM_Y -> {
                AddrPrep pa = buildIndexedDerefPreambleAndAddr(loc, binding);
                if (pa == null) yield null;
                MicroOps.Builder ops = MicroOps.builder().addAll(pa.preamble());
                for (int i = 0; i < byteOffset; i++) ops.add(new MicroOp.RawAsm("iny"));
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
    static AsmFragmentSequencePlan tryBuildCrossMemMemYPlan(
            AsmFragmentSignatureExpr lValue, AsmFragmentSignatureExpr rValue) {
        String dstBinding = matchMemDerefIdxY(lValue);
        if (dstBinding == null) return null;
        if (rValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            String srcBinding = matchMemDerefIdxY(rValue);
            if (srcBinding == null || srcBinding.equals(dstBinding)) return null;
            return AsmFragmentSequencePlan.of(MicroOps.builder()
                    .add(new MicroOp.BuildZpPtrFromMem(dstBinding, RegisterId.A, LegacyScratchSlots.PTR_0))
                    .add(new MicroOp.BuildZpPtrFromMem(srcBinding, RegisterId.A, LegacyScratchSlots.PTR_1))
                    .add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_1, RegisterId.Y)))
                    .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                    .build());
        }
        if (rValue instanceof AsmFragmentSignatureExpr.Binary bin) {
            AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(bin.getOperator());
            if (aluOp == null) return null;
            String srcBinding = matchMemDerefIdxY(bin.getLeft());
            if (srcBinding == null || srcBinding.equals(dstBinding)) return null;
            if (!(bin.getRight() instanceof AsmFragmentSignatureExpr.Variable rhsVar)) return null;
            String rhsName = rhsVar.getName();
            if (AsmFragmentGeneratorLocation.fromSignatureVar(rhsName) != AsmFragmentGeneratorLocation.CONSTANT) return null;
            String cBinding = extractBinding(rhsName);
            MicroOps.Builder out = MicroOps.builder()
                    .add(new MicroOp.BuildZpPtrFromMem(dstBinding, RegisterId.A, LegacyScratchSlots.PTR_1))
                    .add(new MicroOp.BuildZpPtrFromMem(srcBinding, RegisterId.A, LegacyScratchSlots.PTR_0))
                    .add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)));
            if (aluOp.getCarrySetup() != null) out.add(aluCarrySetupOpIndexedDeref(aluOp));
            out.add(aluDataOp(aluOp, Addr.imm("#{" + cBinding + "}")))
                    .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_1, RegisterId.Y)));
            return AsmFragmentSequencePlan.of(out.build());
        }
        return null;
    }
    static AsmFragmentSequencePlan tryBuildComputedIdxStorePlan(
            AsmFragmentSignatureExpr.DerefIdx outerDI,
            AsmFragmentSignatureExpr rhsExpr) {
        if (!(outerDI.getPointer() instanceof AsmFragmentSignatureExpr.Variable outerPtrVar)) return null;
        String outerPtrName = outerPtrVar.getName();
        if (AsmFragmentGeneratorLocation.fromSignatureVar(outerPtrName) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        String outerPtrBinding = extractBinding(outerPtrName);
        if (!(outerDI.getIndex() instanceof AsmFragmentSignatureExpr.DerefIdx innerDI)) return null;
        if (!(innerDI.getPointer() instanceof AsmFragmentSignatureExpr.Variable innerPtrVar)) return null;
        if (!(innerDI.getIndex() instanceof AsmFragmentSignatureExpr.Variable innerIdxVar)) return null;
        String innerPtrName = innerPtrVar.getName();
        String innerIdxName = innerIdxVar.getName();
        if (AsmFragmentGeneratorLocation.fromSignatureVar(innerPtrName) != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(innerIdxName) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        String innerPtrBinding = extractBinding(innerPtrName);
        String innerIdxBinding = extractBinding(innerIdxName);
        AsmFragmentSemanticAccess rhs = resolveSemanticAccess(rhsExpr);
        if (rhs == null || rhs.location == AsmFragmentGeneratorLocation.REG_X) return null;
        MicroOps rhsLoadOps = buildLoadToAOps(rhs);
        if (rhsLoadOps == null) return null;
        MicroOp ldyInner = buildLoadYFromLoc(AsmFragmentGeneratorLocation.CONSTANT, innerIdxBinding);
        if (ldyInner == null) return null;
        return AsmFragmentSequencePlan.of(MicroOps.builder()
                .addAll(rhsLoadOps)
                .add(new MicroOp.Transfer(RegisterId.A, RegisterId.X))
                .add(ldyInner)
                .add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(innerPtrBinding)))
                .add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y))
                .add(new MicroOp.Transfer(RegisterId.X, RegisterId.A))
                .add(new MicroOp.Store(RegisterId.A, new Addr.AbsIdxY(outerPtrBinding)))
                .build());
    }
    static AsmFragmentSequencePlan buildIndexedDerefInPlaceIncDecPlan(
            AsmFragmentSemanticAccess dst,
            boolean isInc) {
        if (dst.location == AsmFragmentGeneratorLocation.IDX_CONST_X) {
            Addr a = new Addr.AbsIdxX(dst.binding);
            return AsmFragmentSequencePlan.of(MicroOps.of(isInc ? new MicroOp.Inc(a) : new MicroOp.Dec(a)));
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
        return AsmFragmentSequencePlan.of(out.build());
    }
    static AsmFragmentSequencePlan buildIndexedDerefUnaryPlan(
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
        return AsmFragmentSequencePlan.of(out.build());
    }
    static AsmFragmentSequencePlan buildIndexedDerefRmwPlan(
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
            return AsmFragmentSequencePlan.of(direct.build());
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
        return AsmFragmentSequencePlan.of(out.build());
    }
    static AsmFragmentSequencePlan buildIndexedDerefBinaryNonRmwPlan(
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
        return AsmFragmentSequencePlan.of(out.build());
    }
    static AsmFragmentSequencePlan tryBuildByteExtractFromIndexedDerefPlan(
            AsmFragmentSignatureExpr.Variable dstVar,
            AsmFragmentSignatureExpr.Unary unaryExpr) {
        int off = byteExtractOffsetForIndexedDeref(unaryExpr.getOperator());
        if (off < 0) return null;
        AsmFragmentSignatureExpr inner = unaryExpr.getOperand();
        if (!(inner instanceof AsmFragmentSignatureExpr.DerefIdx) && !(inner instanceof AsmFragmentSignatureExpr.DerefSimple)) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(dstVar.getName()) != AsmFragmentGeneratorLocation.REG_A) return null;
        AsmFragmentSemanticAccess src = resolveSemanticAccess(inner);
        if (src == null) return null;
        MicroOps loadOps = buildLoadToAOpsWithByteOffset(src, off);
        return loadOps == null ? null : AsmFragmentSequencePlan.of(loadOps);
    }
    static String matchMemDerefIdxY(AsmFragmentSignatureExpr expr) {
        if (!(expr instanceof AsmFragmentSignatureExpr.DerefIdx di)) return null;
        if (!(di.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(di.getIndex() instanceof AsmFragmentSignatureExpr.Variable idxVar)) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrVar.getName()) != AsmFragmentGeneratorLocation.MEMORY) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(idxVar.getName()) != AsmFragmentGeneratorLocation.REG_Y) return null;
        return extractBinding(ptrVar.getName());
    }
    static AsmFragmentSequencePlan tryBuildCrossMemMemYCondJumpPlan(
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentSignatureExpr rightExpr,
            AsmFragmentGeneratorCompareBranch cmpBranch) {
        String leftBinding = matchMemDerefIdxY(leftExpr);
        if (leftBinding == null) return null;
        String rightBinding = matchMemDerefIdxY(rightExpr);
        if (rightBinding == null || rightBinding.equals(leftBinding)) return null;
        BranchCond bc = switch (cmpBranch) {
            case EQ -> BranchCond.EQ;
            case NEQ -> BranchCond.NEQ;
            default -> null;
        };
        if (bc == null) return null;
        return AsmFragmentSequencePlan.of(MicroOps.builder()
                .add(new MicroOp.BuildZpPtrFromMem(leftBinding, RegisterId.A, LegacyScratchSlots.PTR_0))
                .add(new MicroOp.BuildZpPtrFromMem(rightBinding, RegisterId.A, LegacyScratchSlots.PTR_1))
                .add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                .add(new MicroOp.Cmp(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_1, RegisterId.Y)))
                .add(new MicroOp.Branch(bc, "{la1}"))
                .build());
    }
    private static boolean isAluOperandLocation(AsmFragmentGeneratorLocation loc) {
        return switch (loc) {
            case REG_A, REG_X, REG_Y, ZEROPAGE, MEMORY, CONSTANT,
                    IDX_CONST_X, IDX_CONST_Y, IDX_ZP_X, IDX_ZP_Y,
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
    private static int byteExtractOffsetForIndexedDeref(OperatorUnary op) {
        if (op == Operators.CAST_BYTE || op == Operators.BYTE0) return 0;
        if (op == Operators.BYTE1) return 1;
        if (op == Operators.BYTE2) return 2;
        if (op == Operators.BYTE3) return 3;
        return -1;
    }
    static MicroOps buildLoadToAOpsWithByteOffset(AsmFragmentSemanticAccess src, int byteOffset) {
        if (byteOffset == 0) return buildLoadToAOps(src);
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
            case IDX_ZP_X, IDX_ZP_Y, DEREF_ZP, DEREF_MEM, DEREF_MEM_Y: {
                AddrPrep pa = buildIndexedDerefPreambleAndAddr(loc, binding);
                if (pa == null) return null;
                MicroOps.Builder ops = MicroOps.builder().addAll(pa.preamble());
                for (int i = 0; i < byteOffset; i++) ops.add(new MicroOp.RawAsm("iny"));
                return ops.add(new MicroOp.Load(RegisterId.A, pa.addr())).build();
            }
            default:
                return null;
        }
    }
    private static MicroOps buildQConstPointerToScratchWithX(String binding) {
        return MicroOps.builder()
                .add(new MicroOp.Load(RegisterId.X, Addr.abs(binding)))
                .add(new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(LegacyScratchSlots.PTR_0)))
                .add(new MicroOp.Load(RegisterId.X, Addr.absOff(binding, 1)))
                .add(new MicroOp.Store(RegisterId.X, new Addr.ZpScratchOff(LegacyScratchSlots.PTR_0, 1)))
                .build();
    }
    private static MicroOps buildQConstPointerToScratchWithA(String binding) {
        return MicroOps.builder()
                .add(new MicroOp.Load(RegisterId.A, Addr.abs(binding)))
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.PTR_0)))
                .add(new MicroOp.Load(RegisterId.A, Addr.absOff(binding, 1)))
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchOff(LegacyScratchSlots.PTR_0, 1)))
                .build();
    }
    private static MicroOps buildQConstIdxXPointerToScratch(String binding) {
        return MicroOps.builder()
                .add(new MicroOp.Load(RegisterId.Y, new Addr.AbsIdxX(binding)))
                .add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.PTR_0)))
                .add(new MicroOp.Load(RegisterId.Y, new Addr.AbsIdxXOff(binding, 1)))
                .add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratchOff(LegacyScratchSlots.PTR_0, 1)))
                .build();
    }
    private static MicroOps buildQConstIdxYPointerToScratch(String binding) {
        return MicroOps.builder()
                .add(new MicroOp.Load(RegisterId.A, new Addr.AbsIdxY(binding)))
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.PTR_0)))
                .add(new MicroOp.Load(RegisterId.A, new Addr.AbsIdxYOff(binding, 1)))
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchOff(LegacyScratchSlots.PTR_0, 1)))
                .build();
    }
    private static MicroOps buildQZpPointerToScratch(String binding) {
        return MicroOps.builder()
                .add(new MicroOp.LoadImm(RegisterId.Y, "#0"))
                .add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(binding)))
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.PTR_0)))
                .add(new MicroOp.RawAsm("iny"))
                .add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(binding)))
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchOff(LegacyScratchSlots.PTR_0, 1)))
                .build();
    }
    private static MicroOps buildQZpIdxYPointerToScratch(String binding) {
        return MicroOps.builder()
                .add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(binding)))
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.PTR_0)))
                .add(new MicroOp.RawAsm("iny"))
                .add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(binding)))
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchOff(LegacyScratchSlots.PTR_0, 1)))
                .build();
    }
    private static MicroOps buildIndexedPointerToScratch(AsmFragmentSignatureExpr.DerefIdx pointerExpr) {
        if (!(pointerExpr.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(pointerExpr.getIndex() instanceof AsmFragmentSignatureExpr.Variable idxVar)) return null;
        String ptrName = ptrVar.getName();
        String idxName = idxVar.getName();
        AsmFragmentGeneratorLocation ptrLoc = AsmFragmentGeneratorLocation.fromSignatureVar(ptrName);
        AsmFragmentGeneratorLocation idxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(idxName);
        String ptrBinding = extractBinding(ptrName);
        if (ptrBinding == null || ptrLoc == null || idxLoc == null) return null;
        if (ptrLoc == AsmFragmentGeneratorLocation.CONSTANT && idxLoc == AsmFragmentGeneratorLocation.REG_X) {
            return buildQConstIdxXPointerToScratch(ptrBinding);
        }
        if (ptrLoc == AsmFragmentGeneratorLocation.CONSTANT && idxLoc == AsmFragmentGeneratorLocation.REG_Y) {
            return buildQConstIdxYPointerToScratch(ptrBinding);
        }
        if (ptrLoc == AsmFragmentGeneratorLocation.ZEROPAGE && idxLoc == AsmFragmentGeneratorLocation.REG_Y) {
            return buildQZpIdxYPointerToScratch(ptrBinding);
        }
        return null;
    }
    private static MicroOps buildLoadYExprOps(AsmFragmentSignatureExpr expr, int byteOffset) {
        if (expr instanceof AsmFragmentSignatureExpr.Variable var) {
            String name = var.getName();
            AsmFragmentGeneratorLocation loc = AsmFragmentGeneratorLocation.fromSignatureVar(name);
            String binding = extractBinding(name);
            if (loc == null) return null;
            return switch (loc) {
                case REG_Y -> byteOffset == 0 ? MicroOps.builder().build() : null;
                case REG_X -> byteOffset == 0
                        ? MicroOps.of(new MicroOp.RawAsm("txa\ntay"))
                        : null;
                case REG_A -> byteOffset == 0
                        ? MicroOps.of(new MicroOp.Transfer(RegisterId.A, RegisterId.Y))
                        : null;
                case CONSTANT -> MicroOps.of(new MicroOp.LoadImm(RegisterId.Y,
                        byteOffset == 0 ? "#{" + binding + "}" : "#{" + binding + "}+" + byteOffset));
                case MEMORY -> MicroOps.of(new MicroOp.Load(RegisterId.Y, Addr.absOff(binding, byteOffset)));
                case ZEROPAGE -> MicroOps.of(new MicroOp.Load(RegisterId.Y, Addr.zpOff(binding, byteOffset)));
                default -> null;
            };
        }
        if (byteOffset == 0 && expr instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx) {
            if (!(derefIdx.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
            if (!(derefIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable idxVar)) return null;
            String ptrName = ptrVar.getName();
            String idxName = idxVar.getName();
            if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrName) == AsmFragmentGeneratorLocation.CONSTANT
                    && AsmFragmentGeneratorLocation.fromSignatureVar(idxName) == AsmFragmentGeneratorLocation.REG_X) {
                String ptrBinding = extractBinding(ptrName);
                if (ptrBinding == null) return null;
                return MicroOps.of(new MicroOp.Load(RegisterId.Y, new Addr.AbsIdxX(ptrBinding)));
            }
        }
        return null;
    }
}
