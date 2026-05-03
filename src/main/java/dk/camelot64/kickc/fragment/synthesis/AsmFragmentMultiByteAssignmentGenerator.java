package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.Operators;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator.*;

/**
 * Coordinates multi-byte assignment family generation for variable LHS assignments.
 */
final class AsmFragmentMultiByteAssignmentGenerator {

    private AsmFragmentMultiByteAssignmentGenerator() {
    }

    static AsmFragmentTemplate generateBinary(
            AsmFragmentSignatureExpr.Variable lValue,
            AsmFragmentSignatureExpr.Binary binaryExpr,
            String sigName,
            TargetCpu targetCpu) {

        String lValName = lValue.getName();
        if (!AsmFragmentGeneratorMultiByteType.isMultiByteVar(lValName)) return null;

        OperatorBinary operator = binaryExpr.getOperator();
        if (operator == Operators.SHIFT_LEFT || operator == Operators.SHIFT_RIGHT) {
            return generateMultiByteShiftAssignment(lValue, binaryExpr, sigName, targetCpu);
        }
        return generateMultiByteAluAssignment(lValue, binaryExpr, sigName, targetCpu);
    }

    static AsmFragmentTemplate generateUnary(
            AsmFragmentSignatureExpr.Variable lValue,
            AsmFragmentSignatureExpr.Unary unaryExpr,
            String sigName,
            TargetCpu targetCpu) {

        String lValName = lValue.getName();
        if (AsmFragmentGeneratorMultiByteType.isMultiByteVar(lValName)) {
            // Phase 5d: Multi-byte inc/dec (try first).
            AsmFragmentTemplate incDecResult = generateMultiByteIncDecAssignment(
                    lValue, unaryExpr, sigName, targetCpu);
            if (incDecResult != null) return incDecResult;
            // Phase 6: Multi-byte widening casts and word-extraction.
            return generateMultiByteWidenCast(lValue, unaryExpr, sigName, targetCpu);
        }

        // Phase 6 can also produce byte-sized word-extraction results.
        return generateMultiByteWidenCast(lValue, unaryExpr, sigName, targetCpu);
    }

    static AsmFragmentTemplate generateSimple(
            AsmFragmentSignature.Assignment assignment,
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Variable src,
            TargetCpu targetCpu) {

        String dstName = dst.getName();
        String srcName = src.getName();
        if (isByteVar(dstName) && isByteVar(srcName)) return null;
        return generateMultiByteAssignment(assignment, targetCpu);
    }
}

