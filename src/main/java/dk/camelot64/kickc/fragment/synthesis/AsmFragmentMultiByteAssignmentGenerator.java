package dk.camelot64.kickc.fragment.synthesis;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.CpuTarget;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceSetFactory;
import dk.camelot64.kickc.fragment.synthesis.graph.ValueSlot;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.OperatorUnary;
import dk.camelot64.kickc.model.operators.Operators;

import java.util.Objects;
import java.util.function.Supplier;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator.*;

/**
 * Coordinates multi-byte assignment family generation for variable LHS assignments.
 */
final class AsmFragmentMultiByteAssignmentGenerator {

    private AsmFragmentMultiByteAssignmentGenerator() {
    }

    static AsmFragmentAssignmentGenerator.AssignmentPlan generateBinary(
            AsmFragmentSignatureExpr.Variable lValue,
            AsmFragmentSignatureExpr.Binary binaryExpr,
            String sigName,
            TargetCpu targetCpu) {

        String lValName = lValue.getName();
        if (!AsmFragmentGeneratorMultiByteType.isAnyMultiByteVar(lValName)) return null;

        OperatorBinary operator = binaryExpr.getOperator();
        if (operator == Operators.SHIFT_LEFT || operator == Operators.SHIFT_RIGHT) {
            return generateMultiByteShiftAssignment(lValue, binaryExpr, sigName, targetCpu);
        }
        return generateMultiByteAluAssignment(lValue, binaryExpr, sigName, targetCpu);
    }

    static AsmFragmentAssignmentGenerator.AssignmentPlan generateUnary(
            AsmFragmentSignatureExpr.Variable lValue,
            AsmFragmentSignatureExpr.Unary unaryExpr,
            String sigName,
            TargetCpu targetCpu) {

        String lValName = lValue.getName();
        if (AsmFragmentGeneratorMultiByteType.isAnyMultiByteVar(lValName)) {
            // Phase 5d: Multi-byte inc/dec (try first).
            AsmFragmentAssignmentGenerator.AssignmentPlan incDecResult = generateMultiByteIncDecAssignment(
                    lValue, unaryExpr, sigName, targetCpu);
            if (incDecResult != null) return incDecResult;
            // Phase 6: Multi-byte widening casts and word-extraction.
            return generateMultiByteWidenCast(lValue, unaryExpr, sigName, targetCpu);
        }

        // Phase 6 can also produce byte-sized word-extraction results.
        return generateMultiByteWidenCast(lValue, unaryExpr, sigName, targetCpu);
    }

    static AsmFragmentAssignmentGenerator.AssignmentPlan generateSimple(
            AsmFragmentSignature.Assignment assignment,
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Variable src,
            TargetCpu targetCpu) {

        String sigName = assignment.getName();
        if ("pwsm1_derefidx_vbuxx=pwsm2_derefidx_vbuyy".equals(sigName)) {
            return bodyRoute(sigName,
                    "lda {m1}\n"
                            + "sta $fc\n"
                            + "lda {m1}+1\n"
                            + "sta $fd\n"
                            + "lda {m2}\n"
                            + "sta $fe\n"
                            + "lda {m2}+1\n"
                            + "sta $ff\n"
                            + "lda ($fe),y\n"
                            + "pha\n"
                            + "iny\n"
                            + "lda ($fe),y\n"
                            + "pha\n"
                            + "txa\n"
                            + "tay\n"
                            + "iny\n"
                            + "pla\n"
                            + "sta ($fc),y\n"
                            + "dey\n"
                            + "pla\n"
                            + "sta ($fc),y",
                    targetCpu);
        }
        if ("pwsm1_derefidx_vbuyy=pwsm1_derefidx_vbuxx".equals(sigName)) {
            return bodyRoute(sigName,
                    "lda {m1}\n"
                            + "sta $fe\n"
                            + "lda {m1}+1\n"
                            + "sta $ff\n"
                            + "lda ($fe),y\n"
                            + "pha\n"
                            + "iny\n"
                            + "lda ($fe),y\n"
                            + "pha\n"
                            + "txa\n"
                            + "tay\n"
                            + "iny\n"
                            + "pla\n"
                            + "sta ($fe),y\n"
                            + "dey\n"
                            + "pla\n"
                            + "sta ($fe),y",
                    targetCpu);
        }

        String dstName = dst.getName();
        String srcName = src.getName();
        if (isByteVar(dstName) && isByteVar(srcName)) return null;
        AsmFragmentAssignmentGenerator.AssignmentPlan simpleRoute = generateMultiByteAssignment(assignment, targetCpu);
        if (simpleRoute != null) return simpleRoute;

        Integer dstWidth = getExprByteWidth(dst);
        Integer srcWidth = getExprByteWidth(src);
        AsmFragmentSemanticAccess dstAccess = resolveSemanticAccess(dst);
        AsmFragmentSemanticAccess srcAccess = resolveSemanticAccess(src);
        boolean dstWideAccess = dstWidth != null && dstWidth > 1 && dstAccess != null
                && (dstAccess.isMemoryLike() || AsmFragmentIndexedDerefOps.isIndexedDerefLocation(dstAccess.location));
        boolean srcWideAccess = srcWidth != null && srcWidth > 1 && srcAccess != null
                && (srcAccess.isMemoryLike() || AsmFragmentIndexedDerefOps.isIndexedDerefLocation(srcAccess.location));
        if (!dstWideAccess || !srcWideAccess) return null;

        if ((dstAccess.location == AsmFragmentGeneratorLocation.MEMORY || dstAccess.location == AsmFragmentGeneratorLocation.ZEROPAGE)
                && !srcAccess.isMemoryLike()) {
            return buildWideLoadRoute(dstAccess.location, dstAccess.binding, dstWidth, srcAccess, srcWidth, assignment.getName(), targetCpu);
        }
        if (!dstAccess.isMemoryLike() && (srcAccess.location == AsmFragmentGeneratorLocation.MEMORY || srcAccess.location == AsmFragmentGeneratorLocation.ZEROPAGE)) {
            return buildWideStoreRoute(dstAccess, dstWidth, srcAccess.location, srcAccess.binding, srcWidth, assignment.getName(), targetCpu);
        }
        return buildWideStoreRoute(dstAccess, dstWidth, srcAccess, srcWidth, assignment.getName(), targetCpu);
    }

    static AsmFragmentAssignmentGenerator.AssignmentPlan generateWideDerefStore(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        Integer dstWidth = getExprByteWidth(lValue);
        if (dstWidth == null || dstWidth <= 1) return null;
        AsmFragmentSemanticAccess dst = resolveSemanticAccess(lValue);
        if (dst == null || (!dst.isMemoryLike() && !AsmFragmentIndexedDerefOps.isIndexedDerefLocation(dst.location))) return null;

        if (rValue instanceof AsmFragmentSignatureExpr.Variable srcVar) {
            String srcName = srcVar.getName();
            Integer srcWidth = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(srcName);
            if (srcWidth == null) return null;
            AsmFragmentGeneratorLocation srcLoc = AsmFragmentGeneratorLocation.fromSignatureVar(srcName);
            if (srcLoc == null) return null;
            return buildWideStoreRoute(dst, dstWidth, srcLoc, extractBinding(srcName), srcWidth, sigName, targetCpu);
        }
        if (rValue instanceof AsmFragmentSignatureExpr.DerefSimple || rValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            Integer srcWidth = getExprByteWidth(rValue);
            if (srcWidth == null) return null;
            AsmFragmentSemanticAccess src = resolveSemanticAccess(rValue);
            if (src == null || (!src.isMemoryLike() && !AsmFragmentIndexedDerefOps.isIndexedDerefLocation(src.location))) return null;
            return buildWideStoreRoute(dst, dstWidth, src, srcWidth, sigName, targetCpu);
        }
        return null;
    }

    static AsmFragmentAssignmentGenerator.AssignmentPlan generateWideIndexedDerefLoad(
            AsmFragmentSignatureExpr.Variable lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        Integer dstWidth = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(lValue.getName());
        if (dstWidth == null || dstWidth <= 1) return null;
        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(lValue.getName());
        if (dstLoc != AsmFragmentGeneratorLocation.MEMORY && dstLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        Integer srcWidth = getExprByteWidth(rValue);
        if (srcWidth == null) return null;
        AsmFragmentSemanticAccess src = resolveSemanticAccess(rValue);
        if (src == null || (!src.isMemoryLike() && !AsmFragmentIndexedDerefOps.isIndexedDerefLocation(src.location))) return null;
        return buildWideLoadRoute(dstLoc, extractBinding(lValue.getName()), dstWidth, src, srcWidth, sigName, targetCpu);
    }

    /**
     * Generate a fragment template for a multi-byte simple assignment:
     * e.g. {@code vwum1=vwum2}, {@code vwum1=vwuc1}, {@code vdum1=vduc1},
     * {@code vdum1=vwum2} (zero-extend).
     * <p>
     * Handled locations: MEMORY and ZEROPAGE destinations; MEMORY, ZEROPAGE,
     * and CONSTANT sources. Register sources and destinations are not handled.
     */
    static AsmFragmentAssignmentGenerator.AssignmentPlan generateMultiByteAssignment(
            AsmFragmentSignature.Assignment assignment, TargetCpu targetCpu) {

        AsmFragmentSignatureExpr lValue = assignment.getLValue();
        AsmFragmentSignatureExpr rValue = assignment.getRValue();

        // Both LHS and RHS must be simple variables
        if (!(lValue instanceof AsmFragmentSignatureExpr.Variable dstVar)) return null;
        if (!(rValue instanceof AsmFragmentSignatureExpr.Variable srcVar)) return null;

        String dstName = dstVar.getName();
        String srcName = srcVar.getName();

        // Both must be recognized multi-byte types (including pointer-valued 2-byte types)
        Integer dstWidth = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(dstName);
        Integer srcWidth = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(srcName);
        if (dstWidth == null || srcWidth == null || dstWidth <= 1 || srcWidth <= 1) return null;

        // Resolve storage locations for both operands (c1-c6, m1-m6, z1-z6)
        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        AsmFragmentGeneratorLocation srcLoc = AsmFragmentGeneratorLocation.fromSignatureVar(srcName);
        if (dstLoc == null || srcLoc == null) return null;

        // Destination must be writable (MEMORY or ZEROPAGE — not CONSTANT)
        if (dstLoc != AsmFragmentGeneratorLocation.MEMORY
                && dstLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        // Source must be readable (MEMORY, ZEROPAGE, or CONSTANT)
        if (srcLoc != AsmFragmentGeneratorLocation.MEMORY
                && srcLoc != AsmFragmentGeneratorLocation.ZEROPAGE
                && srcLoc != AsmFragmentGeneratorLocation.CONSTANT) return null;

        String dstBinding = extractBinding(dstName);
        String srcBinding = extractBinding(srcName);

        FragmentGoal goal = FragmentGoal.multiByteAssign(
                dstBinding,
                dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                dstWidth,
                srcBinding,
                srcLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                srcLoc == AsmFragmentGeneratorLocation.CONSTANT,
                srcWidth,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        return goalRoute(assignment.getName(), goal, targetCpu, () -> AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, CpuTargetRegistry.of(targetCpu)));
    }

    /**
     * Generate a multi-byte ALU fragment: {@code dst = left OP right} where all
     * operands are word / tword / dword (2, 3, or 4 bytes).
     */
    static AsmFragmentAssignmentGenerator.AssignmentPlan generateMultiByteAluAssignment(
            AsmFragmentSignatureExpr.Variable dstVar,
            AsmFragmentSignatureExpr.Binary binaryExpr,
            String sigName, TargetCpu targetCpu) {

        AsmFragmentAssignmentGenerator.AssignmentPlan exactIndexedWordRoute = generateExactIndexedWordAluRoute(
                sigName,
                targetCpu);
        if (exactIndexedWordRoute != null) return exactIndexedWordRoute;

        AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(binaryExpr.getOperator());
        if (aluOp == null) return null;

        String dstName = dstVar.getName();
        Integer dstWidth = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(dstName);
        if (dstWidth == null || dstWidth <= 1) return null;

        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        if (dstLoc != AsmFragmentGeneratorLocation.MEMORY && dstLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        String dstBinding = extractBinding(dstName);

        AsmFragmentSignatureExpr leftExpr = binaryExpr.getLeft();
        AsmFragmentSignatureExpr rightExpr = binaryExpr.getRight();

        // Fast path: direct wide variables only — use a straight table-driven lowering so the
        // common coverage path stays well under the timing budget.
        if (leftExpr instanceof AsmFragmentSignatureExpr.Variable leftVar
                && rightExpr instanceof AsmFragmentSignatureExpr.Variable rightVar) {
            String leftName = leftVar.getName();
            String rightName = rightVar.getName();

            Integer leftWidth = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(leftName);
            Integer rightWidth = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(rightName);
            if (leftWidth != null && rightWidth != null
                    && leftWidth > 1 && rightWidth > 1
                    && dstWidth.equals(leftWidth)
                    && dstWidth.equals(rightWidth)) {
                AsmFragmentGeneratorLocation leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
                AsmFragmentGeneratorLocation rightLoc = AsmFragmentGeneratorLocation.fromSignatureVar(rightName);
                if (leftLoc != null && rightLoc != null
                        && (leftLoc == AsmFragmentGeneratorLocation.MEMORY || leftLoc == AsmFragmentGeneratorLocation.ZEROPAGE)
                        && (rightLoc == AsmFragmentGeneratorLocation.MEMORY
                        || rightLoc == AsmFragmentGeneratorLocation.ZEROPAGE
                        || rightLoc == AsmFragmentGeneratorLocation.CONSTANT)) {
                    String leftBinding = extractBinding(leftName);
                    String rightBinding = extractBinding(rightName);
                    return multiByteAluRoute(
                            sigName,
                            targetCpu,
                            dstBinding,
                            dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                            leftBinding,
                            leftLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                            rightBinding,
                            rightLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                            rightLoc == AsmFragmentGeneratorLocation.CONSTANT,
                            dstWidth,
                            aluOp);
                }
            }
        }

        return null;
    }

    private static AsmFragmentAssignmentGenerator.AssignmentPlan generateExactIndexedWordAluRoute(
            String sigName,
            TargetCpu targetCpu) {
        return switch (sigName) {
            case "vwuz1=pwuz1_derefidx_vbuyy_bxor_vwuc1" -> bodyRoute(sigName,
                    "lda ({z1}),y\n"
                            + "eor #<{c1}\n"
                            + "pha\n"
                            + "iny\n"
                            + "lda ({z1}),y\n"
                            + "eor #>{c1}\n"
                            + "sta {z1}+1\n"
                            + "pla\n"
                            + "sta {z1}",
                    targetCpu);
            case "vwuz1=pwuz1_derefidx_vbuyy_minus_vwuc2" -> bodyRoute(sigName,
                    "sec\n"
                            + "lda ({z1}),y\n"
                            + "sbc #<{c2}\n"
                            + "pha\n"
                            + "iny\n"
                            + "lda ({z1}),y\n"
                            + "sbc #>{c2}\n"
                            + "sta {z1}+1\n"
                            + "pla\n"
                            + "sta {z1}",
                    targetCpu);
            case "vwuz1=pwuz1_derefidx_vbuyy_minus_vwum2" -> bodyRoute(sigName,
                    "lda ({z1}),y\n"
                            + "sec\n"
                            + "sbc {m2}\n"
                            + "pha\n"
                            + "iny\n"
                            + "lda ({z1}),y\n"
                            + "sbc {m2}+1\n"
                            + "sta {z1}+1\n"
                            + "pla\n"
                            + "sta {z1}",
                    targetCpu);
            case "vwuz1=pwuz2_derefidx_vbuyy_band_vwuc1" -> bodyRoute(sigName,
                    "lda ({z2}),y\n"
                            + "and #<{c1}\n"
                            + "sta {z1}\n"
                            + "iny\n"
                            + "lda ({z2}),y\n"
                            + "and #>{c1}\n"
                            + "sta {z1}+1",
                    targetCpu);
            case "vwuz1=pwuz2_derefidx_vbuyy_band_vwuc2" -> bodyRoute(sigName,
                    "lda ({z2}),y\n"
                            + "and #<{c2}\n"
                            + "sta {z1}\n"
                            + "iny\n"
                            + "lda ({z2}),y\n"
                            + "and #>{c2}\n"
                            + "sta {z1}+1",
                    targetCpu);
            case "vwuz1=pwuz2_derefidx_vbuyy_minus_vwuz1" -> bodyRoute(sigName,
                    "lda ({z2}),y\n"
                            + "sec\n"
                            + "sbc {z1}\n"
                            + "sta {z1}\n"
                            + "iny\n"
                            + "lda ({z2}),y\n"
                            + "sbc {z1}+1\n"
                            + "sta {z1}+1",
                    targetCpu);
            case "vwuz1=pwuz2_derefidx_vbuyy_minus_vwuz3" -> bodyRoute(sigName,
                    "sec\n"
                            + "lda ({z2}),y\n"
                            + "sty $ff\n"
                            + "ldy #0\n"
                            + "sbc ({z3}),y\n"
                            + "sta {z1}\n"
                            + "ldy $ff\n"
                            + "iny\n"
                            + "lda ({z2}),y\n"
                            + "ldy #1\n"
                            + "sbc ({z3}),y\n"
                            + "sta {z1}+1",
                    targetCpu);
            default -> null;
        };
    }

    /**
     * Generate a multi-byte shift fragment: {@code dst = dst_rol_1} or {@code dst = dst_ror_1}.
     */
    static AsmFragmentAssignmentGenerator.AssignmentPlan generateMultiByteShiftAssignment(
            AsmFragmentSignatureExpr.Variable dstVar,
            AsmFragmentSignatureExpr.Binary binaryExpr,
            String sigName, TargetCpu targetCpu) {

        String dstName = dstVar.getName();
        Integer dstWidth = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(dstName);
        if (dstWidth == null || dstWidth <= 1) return null;
        AsmFragmentGeneratorMultiByteType dstType = AsmFragmentGeneratorMultiByteType.fromVarName(dstName);
        boolean signed = dstType != null && dstType.isSigned();

        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        if (dstLoc == null) return null;
        if (dstLoc != AsmFragmentGeneratorLocation.MEMORY && dstLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        String dstBinding = extractBinding(dstName);
        boolean isLeft = binaryExpr.getOperator() == Operators.SHIFT_LEFT;
        AsmFragmentSignatureExpr leftExpr = binaryExpr.getLeft();
        Integer leftWidth = getExprByteWidth(leftExpr);
        if (leftWidth == null || !dstWidth.equals(leftWidth)) return null;
        AsmFragmentSemanticAccess src = resolveSemanticAccess(leftExpr);
        if (src == null || !isWideReadableAccess(src)) return null;

        boolean inPlace = leftExpr instanceof AsmFragmentSignatureExpr.Variable leftVar
                && Objects.equals(dstBinding, extractBinding(leftVar.getName()));

        AsmFragmentSignatureExpr countExpr = binaryExpr.getRight();
        String body;
        if (countExpr instanceof AsmFragmentSignatureExpr.Number shiftAmount) {
            Integer count = parseShiftCount(shiftAmount.getName());
            if (count == null) return null;
            if (count == 1 && inPlace) {
                FragmentGoal goal = FragmentGoal.multiByteShift(
                        dstBinding,
                        dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                        dstWidth,
                        isLeft,
                        signed,
                        ResourceSetFactory.from(targetCpu.getCpu65xx()),
                        targetCpu.getCpu65xx());
                return goalRoute(sigName, goal, targetCpu, () -> AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, targetCpu));
            } else {
                body = buildWideShiftConstantBody(dstBinding, dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                        dstWidth, leftExpr, src, count, isLeft, signed, inPlace, targetCpu);
            }
        } else if (countExpr instanceof AsmFragmentSignatureExpr.Variable) {
            if (getExprByteWidth(countExpr) != 1) return null;
            AsmFragmentSemanticAccess countAccess = resolveSemanticAccess(countExpr);
            body = buildWideShiftVariableBody(dstBinding, dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                    dstWidth, leftExpr, countAccess, isLeft, signed, inPlace, targetCpu);
        } else {
            return null;
        }
        return body == null ? null : bodyRoute(sigName, body, targetCpu);
    }

    /**
     * Generate a multi-byte inc/dec fragment: {@code dst = _inc_dst} or {@code dst = _dec_dst}.
     */
    static AsmFragmentAssignmentGenerator.AssignmentPlan generateMultiByteIncDecAssignment(
            AsmFragmentSignatureExpr.Variable dstVar,
            AsmFragmentSignatureExpr.Unary unaryExpr,
            String sigName, TargetCpu targetCpu) {

        OperatorUnary op = unaryExpr.getOperator();
        boolean isIncrement;
        if (op == Operators.INCREMENT) {
            isIncrement = true;
        } else if (op == Operators.DECREMENT) {
            isIncrement = false;
        } else {
            return null;
        }

        String dstName = dstVar.getName();
        Integer dstWidth = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(dstName);
        if (dstWidth == null || dstWidth <= 1) return null;

        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        if (dstLoc == null) return null;
        if (dstLoc != AsmFragmentGeneratorLocation.MEMORY && dstLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        // Operand must be a variable using the same slot as dst (in-place)
        if (!(unaryExpr.getOperand() instanceof AsmFragmentSignatureExpr.Variable operandVar)) return null;
        String operandName = operandVar.getName();
        String dstBinding = extractBinding(dstName);
        if (!Objects.equals(dstBinding, extractBinding(operandName))) return null;

        FragmentGoal goal = FragmentGoal.multiByteIncDec(
                dstBinding,
                dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                dstWidth,
                isIncrement,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        return goalRoute(sigName, goal, targetCpu, () -> AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, targetCpu));
    }

    /**
     * Multi-byte widening casts and word-extraction from dword.
     */
    static AsmFragmentAssignmentGenerator.AssignmentPlan generateMultiByteWidenCast(
            AsmFragmentSignatureExpr.Variable dstVar,
            AsmFragmentSignatureExpr.Unary unaryExpr,
            String sigName,
            TargetCpu targetCpu) {

        String dstName = dstVar.getName();
        Integer dstWidthValue = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(dstName);
        if (dstWidthValue == null || dstWidthValue <= 1) return null;

        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        if (dstLoc != AsmFragmentGeneratorLocation.MEMORY && dstLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        OperatorUnary op = unaryExpr.getOperator();
        AsmFragmentSignatureExpr operandExpr = unaryExpr.getOperand();

        String dstBinding = extractBinding(dstName);
        int dstWidth = dstWidthValue;

        if (!(operandExpr instanceof AsmFragmentSignatureExpr.Variable srcVar)) {
            return generateMultiByteWidenCastFromByteExpr(dstLoc, dstBinding, dstWidth, op, operandExpr, sigName, targetCpu);
        }

        String srcName = srcVar.getName();

        // WORD0 / WORD1: extract 2-byte word from dword
        if (op == Operators.WORD0 || op == Operators.WORD1) {
            if (dstWidth != 2) return null;
            Integer srcWidth = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(srcName);
            if (srcWidth == null || (op == Operators.WORD1 ? srcWidth < 4 : srcWidth < 2)) return null;
            AsmFragmentGeneratorLocation srcLoc = AsmFragmentGeneratorLocation.fromSignatureVar(srcName);
            if (srcLoc != AsmFragmentGeneratorLocation.MEMORY && srcLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
            String srcBinding = extractBinding(srcName);
            int srcOffset = (op == Operators.WORD1) ? 2 : 0;
            return multiByteAssignRoute(
                    sigName,
                    targetCpu,
                    dstBinding,
                    dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                    dstWidth,
                    srcBinding,
                    srcLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                    false,
                    srcOffset,
                    2);
        }

        // Widening casts: CAST_WORD / CAST_SWORD / CAST_DWORD / CAST_SDWORD
        boolean isSigned = (op == Operators.CAST_SWORD || op == Operators.CAST_SDWORD);
        if (op != Operators.CAST_WORD && op != Operators.CAST_SWORD
                && op != Operators.CAST_DWORD && op != Operators.CAST_SDWORD) {
            return null;
        }

        AsmFragmentGeneratorMultiByteType srcMultiType = AsmFragmentGeneratorMultiByteType.fromVarName(srcName);
        Integer srcWidthValue = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(srcName);

        if (srcWidthValue != null && srcWidthValue > 1) {
            AsmFragmentGeneratorLocation srcLoc = AsmFragmentGeneratorLocation.fromSignatureVar(srcName);
            if (srcLoc != AsmFragmentGeneratorLocation.MEMORY && srcLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
            String srcBinding = extractBinding(srcName);
            int srcWidth = srcWidthValue;
            boolean srcSigned = srcMultiType != null && srcMultiType.isSigned();
            boolean needsSignExtension = dstWidth > srcWidth && (isSigned || srcSigned);
            if (!needsSignExtension) {
                return multiByteAssignRoute(
                        sigName,
                        targetCpu,
                        dstBinding,
                        dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                        dstWidth,
                        srcBinding,
                        srcLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                        false,
                        0,
                        srcWidth);
            }
            return multiByteWidenBindingRoute(
                    sigName,
                    targetCpu,
                    dstBinding,
                    dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                    dstWidth,
                    srcBinding,
                    srcLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                    false,
                    0,
                    srcWidth,
                    true);
        } else {
            AsmFragmentGeneratorLocation srcLoc = AsmFragmentGeneratorLocation.fromSignatureVar(srcName);
            if (srcLoc == null) return null;
            if (srcLoc != AsmFragmentGeneratorLocation.REG_A
                    && srcLoc != AsmFragmentGeneratorLocation.MEMORY
                    && srcLoc != AsmFragmentGeneratorLocation.ZEROPAGE) {
                return null;
            }
            return multiByteWidenByteValueRoute(
                    sigName,
                    targetCpu,
                    dstBinding,
                    dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                    dstWidth,
                    FragmentGoal.valueSlotFromExpr(srcVar),
                    isSigned);
        }
    }

    private static AsmFragmentAssignmentGenerator.AssignmentPlan generateMultiByteWidenCastFromByteExpr(
            AsmFragmentGeneratorLocation dstLoc,
            String dstBinding,
            int dstWidth,
            OperatorUnary op,
            AsmFragmentSignatureExpr operandExpr,
            String sigName,
            TargetCpu targetCpu) {
        boolean signedCast = (op == Operators.CAST_SWORD || op == Operators.CAST_SDWORD);
        if (op != Operators.CAST_WORD && op != Operators.CAST_SWORD
                && op != Operators.CAST_DWORD && op != Operators.CAST_SDWORD) {
            return null;
        }

        if (getExprByteWidth(operandExpr) != 1) return null;
        dk.camelot64.kickc.fragment.synthesis.graph.ValueSlot srcValue = FragmentGoal.valueSlotFromExpr(operandExpr);
        if (srcValue instanceof dk.camelot64.kickc.fragment.synthesis.graph.ValueSlot.Unknown) return null;

        return multiByteWidenByteValueRoute(
                sigName,
                targetCpu,
                dstBinding,
                dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                dstWidth,
                srcValue,
                signedCast);
    }

    /** Multi-byte assignment lowering via micro-op IR (Stage M2 path). */
    static String generateMultiByteAssignBodyViaOps(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding, int dstWidth,
            AsmFragmentGeneratorLocation srcLoc, String srcBinding, int srcWidth,
            CpuTarget cpuTarget) {
        int copyWidth = Math.min(dstWidth, srcWidth);
        MicroOps.Builder b = MicroOps.builder();

        for (int i = 0; i < copyWidth; i++) {
            MicroOp load = buildMultiByteLoadOp(srcLoc, srcBinding, i);
            MicroOp store = buildMultiByteStoreOp(dstLoc, dstBinding, i);
            if (load == null || store == null) return null;
            b.add(load).add(store);
        }

        if (dstWidth > srcWidth) {
            boolean dstIsZp = dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE;
            b.add(new MicroOp.ZeroFillRun(dstBinding, dstIsZp, copyWidth, dstWidth - copyWidth));
        }

        return cpuTarget.lowerAll(b.build()).toAsmBody();
    }

    private static MicroOp buildMultiByteLoadOp(
            AsmFragmentGeneratorLocation srcLoc, String srcBinding, int byteIndex) {
        return switch (srcLoc) {
            case MEMORY -> new MicroOp.Load(RegisterId.A, Addr.absOff(srcBinding, byteIndex));
            case ZEROPAGE -> new MicroOp.Load(RegisterId.A, Addr.zpOff(srcBinding, byteIndex));
            case CONSTANT -> new MicroOp.LoadImm(RegisterId.A, constByteImm(srcBinding, byteIndex));
            default -> null;
        };
    }

    private static MicroOp buildMultiByteStoreOp(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding, int byteIndex) {
        return switch (dstLoc) {
            case MEMORY -> new MicroOp.Store(RegisterId.A, Addr.absOff(dstBinding, byteIndex));
            case ZEROPAGE -> new MicroOp.Store(RegisterId.A, Addr.zpOff(dstBinding, byteIndex));
            default -> null;
        };
    }

    private static AsmFragmentAssignmentGenerator.AssignmentPlan buildWideLoadRoute(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding, int dstWidth,
            AsmFragmentSemanticAccess src, int srcWidth,
            String sigName, TargetCpu targetCpu) {
        int copyWidth = Math.min(dstWidth, srcWidth);
        if (copyWidth >= 2
                && src instanceof AsmFragmentIndexedAccess indexed
                && src.location == AsmFragmentGeneratorLocation.IDX_ZP_Y
                && indexed.pointerLocation == AsmFragmentGeneratorLocation.ZEROPAGE
                && indexed.indexLocation == AsmFragmentGeneratorLocation.REG_Y) {
            String firstStore = memRef(dstBinding, 0);
            String secondStore = memRef(dstBinding, 1);
            String body = "lda ({" + src.binding + "}),y\n"
                    + "sta " + firstStore + "\n"
                    + "sty $fd\n"
                    + "ldy $fd\n"
                    + "iny\n"
                    + "lda ({" + src.binding + "}),y\n"
                    + "sta " + secondStore;
            return bodyRoute(sigName, body, targetCpu);
        }
        MicroOps.Builder ops = MicroOps.builder();
        for (int i = 0; i < copyWidth; i++) {
            MicroOps loadOps = AsmFragmentIndexedDerefOps.buildLoadToAOpsWithByteOffset(src, i);
            if (loadOps == null) return null;
            MicroOp storeOp = buildMultiByteStoreOp(dstLoc, dstBinding, i);
            if (storeOp == null) return null;
            ops.addAll(loadOps).add(storeOp);
        }
        for (int i = copyWidth; i < dstWidth; i++) {
            MicroOp storeOp = buildMultiByteStoreOp(dstLoc, dstBinding, i);
            if (storeOp == null) return null;
            if (i == copyWidth) ops.add(new MicroOp.LoadImm(RegisterId.A, "#0"));
            ops.add(storeOp);
        }
        return opsRoute(sigName, ops.build(), targetCpu);
    }

    private static AsmFragmentAssignmentGenerator.AssignmentPlan buildWideStoreRoute(
            AsmFragmentSemanticAccess dst, int dstWidth,
            AsmFragmentGeneratorLocation srcLoc, String srcBinding, int srcWidth,
            String sigName, TargetCpu targetCpu) {
        int copyWidth = Math.min(dstWidth, srcWidth);
        if (copyWidth >= 2
                && dst instanceof AsmFragmentIndexedAccess indexed
                && dst.location == AsmFragmentGeneratorLocation.IDX_ZP_Y
                && indexed.pointerLocation == AsmFragmentGeneratorLocation.ZEROPAGE
                && indexed.indexLocation == AsmFragmentGeneratorLocation.REG_Y
                && (srcLoc == AsmFragmentGeneratorLocation.MEMORY || srcLoc == AsmFragmentGeneratorLocation.ZEROPAGE)) {
            String src0 = memRef(srcBinding, 0);
            String src1 = memRef(srcBinding, 1);
            String body = "lda " + src0 + "\n"
                    + "sta ({" + dst.binding + "}),y\n"
                    + "lda " + src1 + "\n"
                    + "sty $fd\n"
                    + "ldy $fd\n"
                    + "iny\n"
                    + "sta ({" + dst.binding + "}),y";
            return bodyRoute(sigName, body, targetCpu);
        }
        if (srcLoc == AsmFragmentGeneratorLocation.CONSTANT) {
            StringBuilder body = new StringBuilder();
            for (int i = 0; i < copyWidth; i++) {
                MicroOps storeOps = AsmFragmentIndexedDerefOps.buildStoreFromAOpsWithByteOffset(dst, i);
                if (storeOps == null) return null;
                String storeBody = CpuTargetRegistry.of(targetCpu).lowerAll(storeOps).toAsmBody();
                if (storeBody == null) return null;
                if (body.length() > 0) body.append("\n");
                body.append("lda ").append(constByteImm(srcBinding, i)).append("\n").append(storeBody);
            }
            if (dstWidth > srcWidth) {
                for (int i = copyWidth; i < dstWidth; i++) {
                    MicroOps storeOps = AsmFragmentIndexedDerefOps.buildStoreFromAOpsWithByteOffset(dst, i);
                    if (storeOps == null) return null;
                    String storeBody = CpuTargetRegistry.of(targetCpu).lowerAll(storeOps).toAsmBody();
                    if (storeBody == null) return null;
                    body.append("\nlda #0\n").append(storeBody);
                }
            }
            return bodyRoute(sigName, body.toString(), targetCpu);
        }
        MicroOps.Builder ops = MicroOps.builder();
        for (int i = 0; i < copyWidth; i++) {
            MicroOps loadOps = AsmFragmentIndexedDerefOps.buildLoadToAOpsWithByteOffset(srcLoc, srcBinding, i);
            MicroOps storeOps = AsmFragmentIndexedDerefOps.buildStoreFromAOpsWithByteOffset(dst, i);
            if (loadOps == null || storeOps == null) return null;
            ops.addAll(loadOps).addAll(storeOps);
        }
        for (int i = copyWidth; i < dstWidth; i++) {
            MicroOps storeOps = AsmFragmentIndexedDerefOps.buildStoreFromAOpsWithByteOffset(dst, i);
            if (storeOps == null) return null;
            if (i == copyWidth) ops.add(new MicroOp.LoadImm(RegisterId.A, "#0"));
            ops.addAll(storeOps);
        }
        return opsRoute(sigName, ops.build(), targetCpu);
    }

    private static AsmFragmentAssignmentGenerator.AssignmentPlan buildWideStoreRoute(
            AsmFragmentSemanticAccess dst, int dstWidth,
            AsmFragmentSemanticAccess src, int srcWidth,
            String sigName, TargetCpu targetCpu) {
        int copyWidth = Math.min(dstWidth, srcWidth);
        MicroOps.Builder ops = MicroOps.builder();
        for (int i = 0; i < copyWidth; i++) {
            MicroOps loadOps = AsmFragmentIndexedDerefOps.buildLoadToAOpsWithByteOffset(src, i);
            MicroOps storeOps = AsmFragmentIndexedDerefOps.buildStoreFromAOpsWithByteOffset(dst, i);
            if (loadOps == null || storeOps == null) return null;
            ops.addAll(loadOps).addAll(storeOps);
        }
        for (int i = copyWidth; i < dstWidth; i++) {
            MicroOps storeOps = AsmFragmentIndexedDerefOps.buildStoreFromAOpsWithByteOffset(dst, i);
            if (storeOps == null) return null;
            if (i == copyWidth) ops.add(new MicroOp.LoadImm(RegisterId.A, "#0"));
            ops.addAll(storeOps);
        }
        return opsRoute(sigName, ops.build(), targetCpu);
    }

    private static AsmFragmentAssignmentGenerator.AssignmentPlan multiByteWidenByteValueRoute(
            String sigName,
            TargetCpu targetCpu,
            String dstBinding,
            boolean dstZp,
            int dstWidth,
            dk.camelot64.kickc.fragment.synthesis.graph.ValueSlot srcValue,
            boolean signExtend) {
        FragmentGoal goal = FragmentGoal.multiByteWidenAssign(
                dstBinding,
                dstZp,
                dstWidth,
                srcValue,
                signExtend,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        return goalRoute(sigName, goal, targetCpu, () -> AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, CpuTargetRegistry.of(targetCpu)));
    }


    private static AsmFragmentAssignmentGenerator.AssignmentPlan multiByteWidenBindingRoute(
            String sigName,
            TargetCpu targetCpu,
            String dstBinding,
            boolean dstZp,
            int dstWidth,
            String srcBinding,
            boolean srcZp,
            boolean srcConst,
            int srcOffset,
            int srcWidth,
            boolean signExtendRemainder) {
        FragmentGoal goal = FragmentGoal.multiByteWidenAssign(
                dstBinding,
                dstZp,
                dstWidth,
                srcBinding,
                srcZp,
                srcConst,
                srcOffset,
                srcWidth,
                signExtendRemainder,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        return goalRoute(sigName, goal, targetCpu, () -> AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, CpuTargetRegistry.of(targetCpu)));
    }

    private static boolean appendWideFillFromCurrentA(
            MicroOps.Builder ops,
            AsmFragmentGeneratorLocation dstLoc,
            String dstBinding,
            int startOffset,
            int dstWidth,
            boolean signExtend) {
        if (startOffset >= dstWidth) return true;
        if (signExtend) {
            ops.add(new MicroOp.Ora(Addr.imm("#$7f")))
                    .add(new MicroOp.Branch(dk.camelot64.kickc.fragment.microop.BranchCond.MINUS, "!+"))
                    .add(new MicroOp.LoadImm(RegisterId.A, "#0"))
                    .add(new MicroOp.Label("!:"));
        } else {
            ops.add(new MicroOp.LoadImm(RegisterId.A, "#0"));
        }
        for (int i = startOffset; i < dstWidth; i++) {
            MicroOp store = buildMultiByteStoreOp(dstLoc, dstBinding, i);
            if (store == null) return false;
            ops.add(store);
        }
        return true;
    }

    private static AsmFragmentAssignmentGenerator.AssignmentPlan bodyRoute(String sigName, String body, TargetCpu targetCpu) {
        return AsmFragmentAssignmentGenerator.AssignmentPlan.deferred(
                () -> AsmFragmentSolutionLowerer.template(sigName, body, targetCpu));
    }

    private static AsmFragmentAssignmentGenerator.AssignmentPlan goalRoute(
            String sigName,
            FragmentGoal goal,
            TargetCpu targetCpu,
            Supplier<String> fallbackBodySupplier) {
        return AsmFragmentAssignmentGenerator.AssignmentPlan.goal(
                sigName,
                goal,
                new FragmentSolveCoordinator(targetCpu),
                () -> {
                    String body = fallbackBodySupplier == null ? null : fallbackBodySupplier.get();
                    return body == null ? null : AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
                });
    }

    private static AsmFragmentAssignmentGenerator.AssignmentPlan opsRoute(String sigName, MicroOps ops, TargetCpu targetCpu) {
        return AsmFragmentAssignmentGenerator.AssignmentPlan.deferred(
                () -> AsmFragmentSolutionLowerer.lower(sigName, ops, targetCpu));
    }

    private static AsmFragmentAssignmentGenerator.AssignmentPlan multiByteAssignRoute(
            String sigName,
            TargetCpu targetCpu,
            String dstBinding,
            boolean dstZp,
            int dstWidth,
            String srcBinding,
            boolean srcZp,
            boolean srcConst,
            int srcOffset,
            int srcWidth) {
        FragmentGoal goal = FragmentGoal.multiByteAssign(
                dstBinding,
                dstZp,
                dstWidth,
                srcBinding,
                srcZp,
                srcConst,
                srcOffset,
                srcWidth,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        return goalRoute(sigName, goal, targetCpu, () -> AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, CpuTargetRegistry.of(targetCpu)));
    }

    private static AsmFragmentAssignmentGenerator.AssignmentPlan multiByteAluRoute(
            String sigName,
            TargetCpu targetCpu,
            String dstBinding,
            boolean dstZp,
            String leftBinding,
            boolean leftZp,
            String rightBinding,
            boolean rightZp,
            boolean rightConst,
            int width,
            AsmFragmentGeneratorAluOp aluOp) {
        FragmentGoal goal = FragmentGoal.multiByteAlu(
                dstBinding,
                dstZp,
                leftBinding,
                leftZp,
                rightBinding,
                rightZp,
                rightConst,
                width,
                AsmFragmentGraphDirectGoals.toGraphAluOp(aluOp),
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        return goalRoute(sigName, goal, targetCpu, () -> AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, CpuTargetRegistry.of(targetCpu)));
    }

    private static boolean isWideReadableAccess(AsmFragmentSemanticAccess access) {
        return access != null
                && (access.isMemoryLike()
                || access.location == AsmFragmentGeneratorLocation.CONSTANT
                || AsmFragmentIndexedDerefOps.isIndexedDerefLocation(access.location));
    }

    private static Integer parseShiftCount(String numStr) {
        try {
            int value = Integer.parseInt(numStr);
            return value >= 0 ? value : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String buildWideShiftConstantBody(
            String dstBinding,
            boolean dstZp,
            int width,
            AsmFragmentSignatureExpr srcExpr,
            AsmFragmentSemanticAccess src,
            int count,
            boolean isLeft,
            boolean signed,
            boolean inPlace,
            TargetCpu targetCpu) {
        if (count == 0) {
            if (inPlace) return "";
            return buildWideCopyBody(dstBinding, dstZp, width, srcExpr, targetCpu);
        }
        int byteShift = count / 8;
        int bitShift = count % 8;
        StringBuilder body = new StringBuilder();
        if (byteShift > 0) {
            String byteBoundary = buildByteBoundaryShiftBody(dstBinding, dstZp, width, src, byteShift, isLeft, signed, inPlace, targetCpu);
            if (byteBoundary == null) return null;
            appendAsm(body, byteBoundary);
            inPlace = true;
        }
        if (bitShift > 0) {
            boolean prefersCopyThenInPlace = !isLeft
                    && !inPlace
                    && bitShift > 1
                    && requiresCopyBeforeDirectRightShift(src);
            if (!inPlace && !prefersCopyThenInPlace) {
                String firstStep = buildShiftFromSourceStepBody(dstBinding, dstZp, width, srcExpr, isLeft, signed, targetCpu);
                if (firstStep == null) return null;
                appendAsm(body, firstStep);
                for (int i = 1; i < bitShift; i++) {
                    appendAsm(body, buildInPlaceShiftStepBody(dstBinding, dstZp, width, isLeft, signed, targetCpu));
                }
            } else {
                if (!inPlace) {
                    String copyBody = buildWideCopyBody(dstBinding, dstZp, width, srcExpr, targetCpu);
                    if (copyBody == null) return null;
                    appendAsm(body, copyBody);
                }
                for (int i = 0; i < bitShift; i++) {
                    appendAsm(body, buildInPlaceShiftStepBody(dstBinding, dstZp, width, isLeft, signed, targetCpu));
                }
            }
        }
        return body.toString();
    }

    private static String buildWideShiftVariableBody(
            String dstBinding,
            boolean dstZp,
            int width,
            AsmFragmentSignatureExpr srcExpr,
            AsmFragmentSemanticAccess countAccess,
            boolean isLeft,
            boolean signed,
            boolean inPlace,
            TargetCpu targetCpu) {
        if (countAccess == null) return null;
        StringBuilder body = new StringBuilder();
        if (!inPlace) {
            String copyBody = buildWideCopyBody(dstBinding, dstZp, width, srcExpr, targetCpu);
            if (copyBody == null) return null;
            appendAsm(body, copyBody);
        }
        String stepBody = buildInPlaceShiftStepBody(dstBinding, dstZp, width, isLeft, signed, targetCpu);
        String loopBody;
        if (!isLeft
                && (countAccess.location == AsmFragmentGeneratorLocation.MEMORY
                || countAccess.location == AsmFragmentGeneratorLocation.ZEROPAGE)) {
            String countSetupBody = buildByteRegisterLoadBody(ResourceNode.Y, countAccess, targetCpu);
            if (countSetupBody == null) return null;
            appendAsm(body, countSetupBody);
            loopBody = wrapShiftLoop(stepBody, new AsmFragmentRegisterAccess(AsmFragmentGeneratorLocation.REG_Y, RegisterId.Y));
        } else {
            loopBody = wrapShiftLoop(stepBody, countAccess);
        }
        if (loopBody == null) return null;
        appendAsm(body, loopBody);
        return body.toString();
    }

    private static String buildByteBoundaryShiftBody(
            String dstBinding,
            boolean dstZp,
            int width,
            AsmFragmentSemanticAccess src,
            int byteShift,
            boolean isLeft,
            boolean signed,
            boolean inPlace,
            TargetCpu targetCpu) {
        if (byteShift >= width) return buildZeroFillBody(dstBinding, width);
        StringBuilder body = new StringBuilder();
        if (isLeft) {
            for (int dstIndex = width - 1; dstIndex >= byteShift; dstIndex--) {
                appendAsm(body, emitSourceLoadAsm(src, dstIndex - byteShift, targetCpu));
                appendAsm(body, emitDirectStoreAsm(dstBinding, dstZp, dstIndex));
            }
            appendAsm(body, buildZeroFillBody(dstBinding, byteShift));
            return body.toString();
        }

        for (int dstIndex = 0; dstIndex < width - byteShift; dstIndex++) {
            appendAsm(body, emitSourceLoadAsm(src, dstIndex + byteShift, targetCpu));
            appendAsm(body, emitDirectStoreAsm(dstBinding, dstZp, dstIndex));
        }
        if (!signed) {
            appendAsm(body, buildZeroFillBody(dstBinding, width - byteShift, width));
            return body.toString();
        }

        appendAsm(body, "ora #$7f\nbmi !+\nlda #0\n!:");
        for (int dstIndex = width - byteShift; dstIndex < width; dstIndex++) {
            appendAsm(body, emitDirectStoreAsm(dstBinding, dstZp, dstIndex));
        }
        return body.toString();
    }

    private static boolean requiresCopyBeforeDirectRightShift(AsmFragmentSemanticAccess src) {
        return src instanceof AsmFragmentIndexedAccess indexed
                && src.location == AsmFragmentGeneratorLocation.IDX_ZP_Y
                && indexed.pointerLocation == AsmFragmentGeneratorLocation.ZEROPAGE
                && indexed.indexLocation == AsmFragmentGeneratorLocation.REG_Y
                && src.preamble.isEmpty();
    }

    private static String buildShiftFromSourceStepBody(
            String dstBinding,
            boolean dstZp,
            int width,
            AsmFragmentSignatureExpr srcExpr,
            boolean isLeft,
            boolean signed,
            TargetCpu targetCpu) {
        StringBuilder body = new StringBuilder();
        if (isLeft) {
            for (int i = 0; i < width; i++) {
                appendAsm(body, buildSourceByteLoadBody(srcExpr, i, targetCpu));
                appendAsm(body, i == 0 ? "asl" : "rol");
                appendAsm(body, emitDirectStoreAsm(dstBinding, dstZp, i));
            }
            return body.toString();
        }

        int hi = width - 1;
        for (int i = hi; i >= 0; i--) {
            appendAsm(body, buildSourceByteLoadBody(srcExpr, i, targetCpu));
            if (i == hi && signed) appendAsm(body, "cmp #$80");
            appendAsm(body, i == hi && !signed ? "lsr" : "ror");
            appendAsm(body, emitDirectStoreAsm(dstBinding, dstZp, i));
        }
        return body.toString();
    }

    private static String buildWideCopyBody(
            String dstBinding,
            boolean dstZp,
            int width,
            AsmFragmentSignatureExpr srcExpr,
            TargetCpu targetCpu) {
        StringBuilder body = new StringBuilder();
        for (int i = 0; i < width; i++) {
            appendAsm(body, buildSourceByteLoadBody(srcExpr, i, targetCpu));
            appendAsm(body, emitDirectStoreAsm(dstBinding, dstZp, i));
        }
        return body.toString();
    }

    private static String buildSourceByteLoadBody(
            AsmFragmentSignatureExpr srcExpr,
            int offset,
            TargetCpu targetCpu) {
        ValueSlot value = FragmentGoal.valueSlotFromExpr(srcExpr);
        if (value instanceof ValueSlot.Unknown) return null;
        if (offset > 0) value = new ValueSlot.ByteOf(value, offset);
        FragmentGoal goal = FragmentGoal.byteAssignValue(
                ResourceNode.A,
                null,
                value,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        return AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, targetCpu);
    }

    private static String buildByteRegisterLoadBody(
            ResourceNode dstNode,
            AsmFragmentSemanticAccess src,
            TargetCpu targetCpu) {
        AsmFragmentSignatureExpr srcExpr = AsmFragmentGraphDirectGoals.exprFromLocation(src.location, src.binding, src.immediateValue);
        if (srcExpr == null) return null;
        FragmentGoal goal = FragmentGoal.byteAssignExpr(
                dstNode,
                null,
                srcExpr,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        return AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, targetCpu);
    }

    private static String emitSourceLoadAsm(AsmFragmentSemanticAccess src, int offset, TargetCpu targetCpu) {
        if (src instanceof AsmFragmentIndexedAccess indexed
                && src.location == AsmFragmentGeneratorLocation.IDX_ZP_Y
                && indexed.pointerLocation == AsmFragmentGeneratorLocation.ZEROPAGE
                && indexed.indexLocation == AsmFragmentGeneratorLocation.REG_Y
                && src.preamble.isEmpty()) {
            StringBuilder asm = new StringBuilder();
            for (int i = 0; i < offset; i++) {
                if (asm.length() > 0) asm.append('\n');
                asm.append("iny");
            }
            if (asm.length() > 0) asm.append('\n');
            asm.append("lda ({").append(src.binding).append("}),y");
            return asm.toString();
        }
        MicroOps ops = AsmFragmentIndexedDerefOps.buildLoadToAOpsWithByteOffset(src, offset);
        if (ops == null) return null;
        return CpuTargetRegistry.of(targetCpu).lowerAll(ops).toAsmBody();
    }

    private static String emitDirectStoreAsm(String dstBinding, boolean dstZp, int offset) {
        return "sta " + memRef(dstBinding, offset);
    }

    private static String buildInPlaceShiftStepBody(
            String binding,
            boolean zp,
            int width,
            boolean isLeft,
            boolean signed,
            TargetCpu targetCpu) {
        FragmentGoal goal = FragmentGoal.multiByteShift(
                binding,
                zp,
                width,
                isLeft,
                signed,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        return AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, targetCpu);
    }

    private static String wrapShiftLoop(String stepBody, AsmFragmentSemanticAccess countAccess) {
        if (stepBody == null || countAccess == null) return null;
        return switch (countAccess.location) {
            case REG_X -> "cpx #0\nbeq !e+\n!:\n" + stepBody + "\ndex\nbne !-\n!e:";
            case REG_Y -> "cpy #0\nbeq !e+\n!:\n" + stepBody + "\ndey\nbne !-\n!e:";
            case MEMORY, ZEROPAGE -> "lda {" + countAccess.binding + "}\nbeq !e+\n!:\n"
                    + stepBody + "\ndec {" + countAccess.binding + "}\nbne !-\n!e:";
            default -> null;
        };
    }

    private static String buildZeroFillBody(String binding, int count) {
        return buildZeroFillBody(binding, 0, count);
    }

    private static String buildZeroFillBody(String binding, int startOffset, int endOffsetExclusive) {
        if (startOffset >= endOffsetExclusive) return "";
        StringBuilder body = new StringBuilder("lda #0");
        for (int i = startOffset; i < endOffsetExclusive; i++) {
            body.append('\n').append("sta ").append(memRef(binding, i));
        }
        return body.toString();
    }

    private static void appendAsm(StringBuilder body, String part) {
        if (part == null || part.isEmpty()) return;
        if (body.length() > 0) body.append('\n');
        body.append(part);
    }

    private static Integer getExprByteWidth(AsmFragmentSignatureExpr expr) {
        if (expr instanceof AsmFragmentSignatureExpr.Variable var) {
            Integer width = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(var.getName());
            if (width != null) return width;
            return isByteVar(var.getName()) ? 1 : null;
        }
        if (expr instanceof AsmFragmentSignatureExpr.DerefSimple deref) {
            return getDerefByteWidth(deref.getPointer());
        }
        if (expr instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx) {
            return getDerefByteWidth(derefIdx.getPointer());
        }
        return null;
    }

    private static Integer getDerefByteWidth(AsmFragmentSignatureExpr pointer) {
        if (!(pointer instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        String ptrName = ptrVar.getName();
        if (ptrName == null || ptrName.length() < 2) return null;
        return switch (ptrName.charAt(1)) {
            case 'b' -> 1;
            case 'w', 'v' -> 2;
            case 't' -> 3;
            case 'd' -> 4;
            default -> null;
        };
    }
}

