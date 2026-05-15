package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.Operators;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator.*;

/**
 * Generates assignments whose LHS is an indexed or indirect dereference.
 */
final class AsmFragmentIndexedDerefAssignmentGenerator {

    private AsmFragmentIndexedDerefAssignmentGenerator() {
    }

    static AsmFragmentTemplate generate(
            AsmFragmentSignatureExpr lValue, AsmFragmentSignatureExpr rValue,
            String sigName, TargetCpu targetCpu) {

        {
            AsmFragmentSequencePlan plan = AsmFragmentIndexedDerefOps.tryBuildNestedQByteStorePlan(lValue, rValue);
            if (plan != null) return plan.toTemplate(sigName, targetCpu);
        }

        {
            AsmFragmentSequencePlan plan = AsmFragmentIndexedDerefOps.tryBuildMixedNestedQByteStorePlan(lValue, rValue);
            if (plan != null) return plan.toTemplate(sigName, targetCpu);
        }

        {
            AsmFragmentSequencePlan plan = AsmFragmentIndexedDerefOps.tryBuildNestedQDerefIdxByteStorePlan(lValue, rValue);
            if (plan != null) return plan.toTemplate(sigName, targetCpu);
        }

        {
            AsmFragmentSequencePlan plan = AsmFragmentIndexedDerefOps.tryBuildNestedQDerefIdxWideStorePlan(lValue, rValue);
            if (plan != null) return plan.toTemplate(sigName, targetCpu);
        }

        {
            AsmFragmentSequencePlan plan = AsmFragmentIndexedDerefOps.tryBuildNestedQDerefIdxByteRmwPlan(lValue, rValue);
            if (plan != null) return plan.toTemplate(sigName, targetCpu);
        }

        {
            AsmFragmentSequencePlan plan = AsmFragmentIndexedDerefOps.tryBuildNestedIndexedPointerByteStorePlan(lValue, rValue);
            if (plan != null) return plan.toTemplate(sigName, targetCpu);
        }

        {
            AsmFragmentSequencePlan plan = AsmFragmentIndexedDerefOps.tryBuildNestedIndexedPointerWideStorePlan(lValue, rValue);
            if (plan != null) return plan.toTemplate(sigName, targetCpu);
        }

        // -------- Special: pbuc1_derefidx_vbuaa = vbuaa  --> tax; sta {c1},x --
        // resolveOperand does not currently model ptr=CONSTANT & idx=REG_A.
        if (lValue instanceof AsmFragmentSignatureExpr.DerefIdx
                && rValue instanceof AsmFragmentSignatureExpr.Variable) {
            AsmFragmentSignatureExpr.DerefIdx di = (AsmFragmentSignatureExpr.DerefIdx) lValue;
            if (di.getPointer() instanceof AsmFragmentSignatureExpr.Variable
                    && di.getIndex() instanceof AsmFragmentSignatureExpr.Variable) {
                String ptrName = ((AsmFragmentSignatureExpr.Variable) di.getPointer()).getName();
                String idxName = ((AsmFragmentSignatureExpr.Variable) di.getIndex()).getName();
                String rhsName = ((AsmFragmentSignatureExpr.Variable) rValue).getName();
                AsmFragmentGeneratorLocation pLoc = AsmFragmentGeneratorLocation.fromSignatureVar(ptrName);
                AsmFragmentGeneratorLocation iLoc = AsmFragmentGeneratorLocation.fromSignatureVar(idxName);
                AsmFragmentGeneratorLocation rLoc = AsmFragmentGeneratorLocation.fromSignatureVar(rhsName);
                if (pLoc == AsmFragmentGeneratorLocation.CONSTANT
                        && iLoc == AsmFragmentGeneratorLocation.REG_A
                        && rLoc == AsmFragmentGeneratorLocation.REG_A) {
                    var seq = dk.camelot64.kickc.fragment.microop.MicroOpSequence.builder()
                            .add(new MicroOp.Transfer(RegisterId.A, RegisterId.X))
                            .add(new MicroOp.Store(RegisterId.A, new Addr.AbsIdxX(extractBinding(ptrName))))
                            .build();
                    return AsmFragmentSequencePlan.of(seq).toTemplate(sigName, targetCpu);
                }
            }
        }

        // Item 1: cross-pointer mem-mem (DEREF_MEM_Y = DEREF_MEM_Y [op c]).
        // Slot policy is per-shape; assign-cross uses dst->$fc/src->$fe;
        // ALU-RMW uses dst->$fe/src->$fc.
        {
            AsmFragmentSequencePlan plan = AsmFragmentIndexedDerefOps.tryBuildCrossMemMemYPlan(lValue, rValue);
            if (plan != null) return plan.toTemplate(sigName, targetCpu);
        }

        // -------- Special: pbuc1_derefidx_(pbuz1_derefidx_vbuc2) = rhs ----
        // Destination outer index is itself a computed dereference.
        // resolveOperand cannot model DerefIdx-inside-DerefIdx for the index,
        // so we handle it here directly.
        if (lValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            AsmFragmentSignatureExpr.DerefIdx outerDi = (AsmFragmentSignatureExpr.DerefIdx) lValue;
            if (outerDi.getIndex() instanceof AsmFragmentSignatureExpr.DerefIdx) {
                AsmFragmentSequencePlan plan = AsmFragmentIndexedDerefOps.tryBuildComputedIdxStorePlan(outerDi, rValue);
                if (plan != null) return plan.toTemplate(sigName, targetCpu);
            }
        }

        AsmFragmentSemanticAccess dst = resolveSemanticAccess(lValue);
        if (dst == null || !AsmFragmentIndexedDerefOps.isIndexedDerefLocation(dst.location) || dst.binding == null) return null;

        // -------- Assign-store: RHS is a simple variable -------------------
        if (rValue instanceof AsmFragmentSignatureExpr.Variable) {
            String rhsName = ((AsmFragmentSignatureExpr.Variable) rValue).getName();
            AsmFragmentGeneratorLocation rLoc = AsmFragmentGeneratorLocation.fromSignatureVar(rhsName);
            if (rLoc == null || !isByteVar(rhsName)) return null;
            String rBinding = extractBinding(rhsName);
            var out = dk.camelot64.kickc.fragment.microop.MicroOpSequence.builder();
            if (rLoc != AsmFragmentGeneratorLocation.REG_A) {
                var loadOps = AsmFragmentIndexedDerefOps.buildLoadToAOps(rLoc, rBinding);
                if (loadOps == null) return null;
                out.addAll(loadOps);
            }
            var storeOps = AsmFragmentIndexedDerefOps.isMemPtrConstIdx(dst)
                    ? AsmFragmentIndexedDerefOps.buildStoreFromAOps(dst)
                    : AsmFragmentIndexedDerefOps.buildStoreFromAOps(dst.location, dst.binding);
            if (storeOps == null) return null;
            if (!AsmFragmentIndexedDerefOps.isMemPtrConstIdx(dst)) out.addAll(dst.preamble);
            out.addAll(storeOps);
            return AsmFragmentSequencePlan.of(out.build()).toTemplate(sigName, targetCpu);
        }

        // -------- Assign-cross-simple: RHS is another indexed/indirect dereference expression ---
        if (rValue instanceof AsmFragmentSignatureExpr.DerefIdx
                || rValue instanceof AsmFragmentSignatureExpr.DerefSimple) {
            return AsmFragmentIndexedDerefCopyGenerator.generate(dst, rValue, sigName, targetCpu);
        }

        // -------- In-place inc/dec --------
        if (rValue instanceof AsmFragmentSignatureExpr.Unary) {
            AsmFragmentSignatureExpr.Unary un = (AsmFragmentSignatureExpr.Unary) rValue;
            boolean isInc = un.getOperator() == Operators.INCREMENT;
            boolean isDec = un.getOperator() == Operators.DECREMENT;
            if ((isInc || isDec) && exprsEqual(un.getOperand(), lValue)) {
                return AsmFragmentIndexedDerefOps.buildIndexedDerefInPlaceIncDecPlan(dst, isInc).toTemplate(sigName, targetCpu);
            }
            AsmFragmentSequencePlan plan = AsmFragmentIndexedDerefOps.buildIndexedDerefUnaryPlan(dst, un);
            if (plan != null) return plan.toTemplate(sigName, targetCpu);
        }

        // -------- RMW: indexed/deref target = same indexed/deref location op RHS -----
        if (rValue instanceof AsmFragmentSignatureExpr.Binary) {
            AsmFragmentSignatureExpr.Binary bin = (AsmFragmentSignatureExpr.Binary) rValue;
            OperatorBinary op = bin.getOperator();
            AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(op);
            if (aluOp != null && exprsEqual(bin.getLeft(), lValue)) {
                // indexed/deref target = same indexed/deref location _plus_1 / _minus_1 -> in-place inc/dec
                if (bin.getRight() instanceof AsmFragmentSignatureExpr.Number) {
                    String n = ((AsmFragmentSignatureExpr.Number) bin.getRight()).getName();
                    if ("1".equals(n) && (aluOp == AsmFragmentGeneratorAluOp.PLUS
                            || aluOp == AsmFragmentGeneratorAluOp.MINUS)) {
                        return AsmFragmentIndexedDerefOps.buildIndexedDerefInPlaceIncDecPlan(dst, aluOp == AsmFragmentGeneratorAluOp.PLUS)
                                .toTemplate(sigName, targetCpu);
                    }
                }
                // General RMW
                return AsmFragmentIndexedDerefOps.buildIndexedDerefRmwPlan(dst, aluOp, bin.getRight())
                        .toTemplate(sigName, targetCpu);
            } else if (aluOp != null) {
                // Non-RMW: indexed/deref dst = left OP right (dst differs from left operand)
                // e.g. pbuc1_derefidx_vbuz1 = pbuz2_derefidx_vbuz1 band pbuz3_derefidx_vbuc2
                AsmFragmentSequencePlan plan = AsmFragmentIndexedDerefOps.buildIndexedDerefBinaryNonRmwPlan(
                        dst, aluOp, bin.getLeft(), bin.getRight());
                if (plan != null) return plan.toTemplate(sigName, targetCpu);
            }
        }

        return null;
    }
}
