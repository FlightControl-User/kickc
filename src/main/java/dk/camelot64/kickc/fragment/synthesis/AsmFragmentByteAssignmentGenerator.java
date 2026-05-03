package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.CpuTarget;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.Operators;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator.*;

/**
 * Coordinates byte-sized variable LHS assignment generation.
 */
final class AsmFragmentByteAssignmentGenerator {

    private AsmFragmentByteAssignmentGenerator() {
    }

    static AsmFragmentTemplate generateBinary(
            AsmFragmentSignatureExpr.Variable lValue,
            AsmFragmentSignatureExpr.Binary binaryExpr,
            String sigName,
            TargetCpu targetCpu) {

        OperatorBinary operator = binaryExpr.getOperator();
        if (operator == Operators.SHIFT_LEFT || operator == Operators.SHIFT_RIGHT) {
            return generateByteShiftAssignment(lValue, binaryExpr, sigName, targetCpu);
        }
        return generateByteAluAssignment(lValue, binaryExpr, sigName, targetCpu);
    }

    static AsmFragmentTemplate generateUnary(
            AsmFragmentSignatureExpr.Variable lValue,
            AsmFragmentSignatureExpr.Unary unaryExpr,
            String sigName,
            TargetCpu targetCpu) {

        return generateByteUnaryAssignment(lValue, unaryExpr, sigName, targetCpu);
    }

    static AsmFragmentTemplate generateSimple(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Variable src,
            String sigName,
            TargetCpu targetCpu) {

        String dstName = dst.getName();
        String srcName = src.getName();

        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        AsmFragmentGeneratorLocation srcLoc = AsmFragmentGeneratorLocation.fromSignatureVar(srcName);
        if (dstLoc == null || srcLoc == null) return null;

        // Only handle the basic locations for Phase 1.
        if (!isByteAssignLocation(dstLoc) || !isByteAssignLocation(srcLoc)) return null;

        // Cannot store into a constant.
        if (dstLoc == AsmFragmentGeneratorLocation.CONSTANT) return null;

        String srcBinding = extractBinding(srcName);
        String dstBinding = extractBinding(dstName);

        CpuTarget cpuTarget = CpuTargetRegistry.of(targetCpu);
        // Foundation path: graph synthesis for byte-assign (Phase 1).
        String body = generateByteAssignBodyViaGraph(
                dstLoc, dstBinding, srcLoc, srcBinding,
                targetCpu,
                cpuTarget);
        if (body == null) return null;

        return new AsmFragmentTemplate(sigName, body, targetCpu);
    }
}

