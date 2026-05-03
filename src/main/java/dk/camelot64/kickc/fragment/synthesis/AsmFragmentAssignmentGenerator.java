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
        // LHS is an indexed/indirect dereference expression. Dispatch to the
        // micro-op-driven indexed/deref assignment generator.
        // Pre-check: does lValue resolve to a simple MEMORY/ZEROPAGE?
        // e.g. _deref_pbuc1 -> MEMORY. Route through the simple memory dst path.
        ResolvedOperand dstResolved = resolveOperand(lValue);
        if (dstResolved != null
                && (dstResolved.location == AsmFragmentGeneratorLocation.MEMORY
                 || dstResolved.location == AsmFragmentGeneratorLocation.ZEROPAGE)) {
            return generateAssignmentToMemoryDst(dstResolved, rValue, sigName, targetCpu);
        }
        return AsmFragmentIndexedDerefAssignmentGenerator.generate(lValue, rValue, sigName, targetCpu);
    }

    @Override
    public AsmFragmentTemplate visitVariable(AsmFragmentSignatureExpr.Variable lValue) {
        // Phase 2 + 4 (shifts) + 5b (multi-byte ALU): RHS is a binary expression
        if (rValue instanceof AsmFragmentSignatureExpr.Binary binaryExpr) {
            if (AsmFragmentGeneratorMultiByteType.isMultiByteVar(lValue.getName())) {
                return AsmFragmentMultiByteAssignmentGenerator.generateBinary(
                        lValue, binaryExpr, sigName, targetCpu);
            }
            return AsmFragmentByteAssignmentGenerator.generateBinary(lValue, binaryExpr, sigName, targetCpu);
        }

        // Phase 4 / 5d: RHS is a unary expression (e.g. _inc_vbuxx, _inc_vwum1)
        if (rValue instanceof AsmFragmentSignatureExpr.Unary unaryExpr) {
            // Byte extraction: _byte / _byte0 / _byte1 wrapping a DerefIdx /
            // DerefSimple (byte-extraction from an array/pointer load). Must run
            // before the multi-byte and byte-unary paths because the inner
            // expression resolves through indexed/indirect addressing those paths cannot handle.
            AsmFragmentTemplate byteExtractResult = AsmFragmentIndexedDerefOps.tryGenerateByteExtractFromIndexedDeref(
                    lValue, unaryExpr, sigName, targetCpu);
            if (byteExtractResult != null) return byteExtractResult;

            AsmFragmentTemplate multiByteResult = AsmFragmentMultiByteAssignmentGenerator.generateUnary(
                    lValue, unaryExpr, sigName, targetCpu);
            if (multiByteResult != null
                    || AsmFragmentGeneratorMultiByteType.isMultiByteVar(lValue.getName())) return multiByteResult;
            // Phase 4: Byte unary
            return AsmFragmentByteAssignmentGenerator.generateUnary(lValue, unaryExpr, sigName, targetCpu);
        }

        // RHS is an indexed/indirect dereference expression (assign-load form).
        // dst is a simple variable; route through buildByteAssignSequence extended
        // with indexed/indirect source location resolution.
        if (rValue instanceof AsmFragmentSignatureExpr.DerefSimple
                || rValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            return AsmFragmentIndexedDerefLoadGenerator.generate(lValue, rValue, sigName, targetCpu);
        }

        // Phase 1: RHS is a simple variable
        if (!(rValue instanceof AsmFragmentSignatureExpr.Variable src)) return null;

        // Phase 5a: Multi-byte assignment - route to dedicated handler if either side is not byte-size
        AsmFragmentTemplate multiByteResult = AsmFragmentMultiByteAssignmentGenerator.generateSimple(
                assignment, lValue, src, targetCpu);
        if (multiByteResult != null || !isByteVar(lValue.getName()) || !isByteVar(src.getName())) return multiByteResult;

        return AsmFragmentByteAssignmentGenerator.generateSimple(lValue, src, sigName, targetCpu);
    }
}
