package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.TargetCpu;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator.*;

/**
 * Assignment generator dispatching on the LHS expression shape.
 * <p>
 * This is the visitor-backed replacement for the top-level LHS instanceof
 * chain used by {@link AsmFragmentTableGenerator} for assignment signatures.
 * RHS/phase ordering is intentionally kept identical to the previous method.
 */
final class AsmFragmentAssignmentGenerator extends AsmFragmentSignatureExpr.BaseVisitor<AsmFragmentTemplate> {
    private final AsmFragmentSignature.Assignment assignment;
    private final AsmFragmentSignatureExpr rValue;
    private final String sigName;
    private final TargetCpu targetCpu;

    AsmFragmentAssignmentGenerator(AsmFragmentSignature.Assignment assignment, TargetCpu targetCpu) {
        this.assignment = assignment;
        this.rValue = assignment.getRValue();
        this.sigName = assignment.getName();
        this.targetCpu = targetCpu;
    }

    @Override
    public AsmFragmentTemplate visitDerefSimple(AsmFragmentSignatureExpr.DerefSimple lValue) {
        return generateDerefLhsAssignment(lValue);
    }

    @Override
    public AsmFragmentTemplate visitDerefIdx(AsmFragmentSignatureExpr.DerefIdx lValue) {
        return generateDerefLhsAssignment(lValue);
    }

    private AsmFragmentTemplate generateDerefLhsAssignment(AsmFragmentSignatureExpr lValue) {
        AsmFragmentTemplate wideDerefStore = AsmFragmentMultiByteAssignmentGenerator.generateWideDerefStore(
                lValue, rValue, sigName, targetCpu);
        if (wideDerefStore != null) return wideDerefStore;

        // LHS is an indexed/indirect dereference expression. Dispatch to the
        // micro-op-driven indexed/deref assignment generator.
        // Pre-check: does lValue resolve to a simple MEMORY/ZEROPAGE?
        // e.g. _deref_pbuc1 -> MEMORY. Route through the simple memory dst path.
        AsmFragmentSemanticAccess dstResolved = resolveSemanticAccess(lValue);
        if (dstResolved != null && dstResolved.isMemoryLike()) {
            return generateAssignmentToMemoryDst(dstResolved, rValue, sigName, targetCpu);
        }
        return AsmFragmentIndexedDerefAssignmentGenerator.generate(lValue, rValue, sigName, targetCpu);
    }

    @Override
    public AsmFragmentTemplate visitVariable(AsmFragmentSignatureExpr.Variable lValue) {
        return rValue.accept(new RhsAssignmentVisitor(lValue));
    }

    /** Visitor for RHS dispatch when LHS is a variable. */
    private final class RhsAssignmentVisitor extends AsmFragmentSignatureExpr.BaseVisitor<AsmFragmentTemplate> {
        private final AsmFragmentSignatureExpr.Variable lValue;

        private RhsAssignmentVisitor(AsmFragmentSignatureExpr.Variable lValue) {
            this.lValue = lValue;
        }

        @Override
        public AsmFragmentTemplate visitBinary(AsmFragmentSignatureExpr.Binary binaryExpr) {
            // Phase 2 + 4 (shifts) + 5b (multi-byte ALU)
            if (AsmFragmentGeneratorMultiByteType.isMultiByteVar(lValue.getName())) {
                return AsmFragmentMultiByteAssignmentGenerator.generateBinary(
                        lValue, binaryExpr, sigName, targetCpu);
            }
            return AsmFragmentByteAssignmentGenerator.generateBinary(lValue, binaryExpr, sigName, targetCpu);
        }

        @Override
        public AsmFragmentTemplate visitUnary(AsmFragmentSignatureExpr.Unary unaryExpr) {
            AsmFragmentTemplate multiByteResult = AsmFragmentMultiByteAssignmentGenerator.generateUnary(
                    lValue, unaryExpr, sigName, targetCpu);
            if (multiByteResult != null
                    || AsmFragmentGeneratorMultiByteType.isMultiByteVar(lValue.getName())) return multiByteResult;
            // Phase 4: byte unary
            AsmFragmentTemplate byteUnaryResult = AsmFragmentByteAssignmentGenerator.generateUnary(lValue, unaryExpr, sigName, targetCpu);
            if (byteUnaryResult != null) return byteUnaryResult;

            var byteExtractResult = AsmFragmentIndexedDerefOps.tryBuildByteExtractFromIndexedDerefPlan(
                    lValue, unaryExpr);
            if (byteExtractResult != null) return AsmFragmentSolutionLowerer.lower(sigName, byteExtractResult, targetCpu);

            return null;
        }

        @Override
        public AsmFragmentTemplate visitDerefSimple(AsmFragmentSignatureExpr.DerefSimple rDeref) {
            AsmFragmentTemplate wideLoad = AsmFragmentMultiByteAssignmentGenerator.generateWideIndexedDerefLoad(
                    lValue, rDeref, sigName, targetCpu);
            if (wideLoad != null) return wideLoad;
            return AsmFragmentIndexedDerefLoadGenerator.generate(lValue, rDeref, sigName, targetCpu);
        }

        @Override
        public AsmFragmentTemplate visitDerefIdx(AsmFragmentSignatureExpr.DerefIdx rDeref) {
            AsmFragmentTemplate wideLoad = AsmFragmentMultiByteAssignmentGenerator.generateWideIndexedDerefLoad(
                    lValue, rDeref, sigName, targetCpu);
            if (wideLoad != null) return wideLoad;
            return AsmFragmentIndexedDerefLoadGenerator.generate(lValue, rDeref, sigName, targetCpu);
        }

        @Override
        public AsmFragmentTemplate visitVariable(AsmFragmentSignatureExpr.Variable src) {
            // Phase 5a: route non-byte shapes through dedicated multi-byte assignment path first.
            AsmFragmentTemplate multiByteResult = AsmFragmentMultiByteAssignmentGenerator.generateSimple(
                    assignment, lValue, src, targetCpu);
            if (multiByteResult != null) return multiByteResult;
            if (!isByteVar(lValue.getName())) return null;

            return AsmFragmentByteAssignmentGenerator.generateSimple(lValue, src, sigName, targetCpu);
        }
    }
}
