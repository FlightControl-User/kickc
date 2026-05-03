package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.OperatorBinary;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator.*;

/**
 * Generates table-driven conditional-jump fragments.
 * <p>
 * This extracts the top-level conditional-jump coordinator from
 * {@link AsmFragmentTableGenerator}; lower-level byte/multi-byte compare builders
 * remain shared in the table generator for now.
 */
final class AsmFragmentConditionalJumpGenerator {

    private AsmFragmentConditionalJumpGenerator() {
    }

    static AsmFragmentTemplate generate(AsmFragmentSignature.ConditionalJump condJump, TargetCpu targetCpu) {
        AsmFragmentSignatureExpr condExpr = condJump.getCondition();

        // Condition must be a binary expression (left OP right)
        if (!(condExpr instanceof AsmFragmentSignatureExpr.Binary binary)) return null;
        OperatorBinary operator = binary.getOperator();
        AsmFragmentGeneratorCompareBranch cmpBranch = AsmFragmentGeneratorCompareBranch.fromOperator(operator);
        if (cmpBranch == null) return null;

        AsmFragmentSignatureExpr leftExpr = binary.getLeft();
        AsmFragmentSignatureExpr rightExpr = binary.getRight();

        // Item 4: cross-pointer mem-mem conditional jump (DEREF_MEM_Y vs DEREF_MEM_Y).
        // Left is a DerefIdx (not a Variable), so this must run before the Variable check.
        AsmFragmentTemplate crossMemMem = AsmFragmentIndexedDerefOps.tryGenerateCrossMemMemYCondJump(
                leftExpr, rightExpr, cmpBranch, condJump.getName(), targetCpu);
        if (crossMemMem != null) return crossMemMem;

        // Left must be a simple variable (the test register/memory)
        if (!(leftExpr instanceof AsmFragmentSignatureExpr.Variable leftVar)) return null;
        String leftName = leftVar.getName();

        // Determine if signed
        boolean isSigned = leftName.startsWith("vbs");
        boolean isUnsigned = leftName.startsWith("vbu");

        // Phase 5e: Multi-byte comparison - intercept before byte path
        if (AsmFragmentGeneratorMultiByteType.isMultiByteVar(leftName)) {
            return generateMultiByteCompareJump(condJump, leftName, cmpBranch, rightExpr, targetCpu);
        }

        if (!isSigned && !isUnsigned) return null;

        // Right operand must also be byte-size; multi-byte right (e.g. vwum1) is Phase 5 scope,
        // EXCEPT for byte-vs-word LT/GE patterns which are handled here.
        if (rightExpr instanceof AsmFragmentSignatureExpr.Variable rightVar) {
            String rightName = rightVar.getName();
            if (AsmFragmentGeneratorMultiByteType.isMultiByteVar(rightName)) {
                // Try byte-left vs word-right comparison (LT / GE only, unsigned)
                if (!isSigned) {
                    AsmFragmentGeneratorLocation leftLoc2 = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
                    AsmFragmentGeneratorLocation rightLoc2 = AsmFragmentGeneratorLocation.fromSignatureVar(rightName);
                    String rightBinding2 = extractBinding(rightName);
                    if (leftLoc2 != null && rightLoc2 != null && rightBinding2 != null) {
                        String byteVsWordBody = generateByteVsWordCompare(leftLoc2, leftName, cmpBranch, rightBinding2, rightLoc2);
                        if (byteVsWordBody != null) {
                            return new AsmFragmentTemplate(condJump.getName(), byteVsWordBody, targetCpu);
                        }
                    }
                }
                return null;
            }
        }

        AsmFragmentGeneratorLocation leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
        if (leftLoc == null) return null;

        // Resolve the right operand. The byte-compare builder resolves it again;
        // this preserves the previous early-null guard behavior.
        AsmFragmentTableGenerator.ResolvedOperand rightOperand = resolveOperand(rightExpr);
        if (rightOperand == null) return null;

        // Stage M2 Phase 3: micro-op path.
        // The only CPU-specific delta in this phase is that wdc65c02 emits "bra {la1}"
        // for the unconditional-jump case (GE 0 is always true).
        // See [FRAG-MICROOP-PHASE-REWORK] Phase 3 and [FRAG-MICROOP-CPU-OPTIMS-P3].
        String body = generateByteCompareBodyViaOps(isSigned, leftLoc, leftName,
                cmpBranch, rightExpr, CpuTargetRegistry.of(targetCpu));
        if (body == null) return null;

        return new AsmFragmentTemplate(condJump.getName(), body, targetCpu);
    }
}

