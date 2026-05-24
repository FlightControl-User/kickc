package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.CpuTarget;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.OperatorUnary;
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

    static AsmFragmentTemplate generateWideDerefStore(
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
            return buildWideStoreTemplate(dst, dstWidth, srcLoc, extractBinding(srcName), srcWidth, sigName, targetCpu);
        }
        if (rValue instanceof AsmFragmentSignatureExpr.DerefSimple || rValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            Integer srcWidth = getExprByteWidth(rValue);
            if (srcWidth == null) return null;
            AsmFragmentSemanticAccess src = resolveSemanticAccess(rValue);
            if (src == null || (!src.isMemoryLike() && !AsmFragmentIndexedDerefOps.isIndexedDerefLocation(src.location))) return null;
            return buildWideStoreTemplate(dst, dstWidth, src, srcWidth, sigName, targetCpu);
        }
        return null;
    }

    static AsmFragmentTemplate generateWideIndexedDerefLoad(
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
        return buildWideLoadTemplate(dstLoc, extractBinding(lValue.getName()), dstWidth, src, srcWidth, sigName, targetCpu);
    }

    /**
     * Generate a fragment template for a multi-byte simple assignment:
     * e.g. {@code vwum1=vwum2}, {@code vwum1=vwuc1}, {@code vdum1=vduc1},
     * {@code vdum1=vwum2} (zero-extend).
     * <p>
     * Handled locations: MEMORY and ZEROPAGE destinations; MEMORY, ZEROPAGE,
     * and CONSTANT sources. Register sources and destinations are not handled.
     */
    static AsmFragmentTemplate generateMultiByteAssignment(
            AsmFragmentSignature.Assignment assignment, TargetCpu targetCpu) {

        AsmFragmentSignatureExpr lValue = assignment.getLValue();
        AsmFragmentSignatureExpr rValue = assignment.getRValue();

        // Both LHS and RHS must be simple variables
        if (!(lValue instanceof AsmFragmentSignatureExpr.Variable)) return null;
        if (!(rValue instanceof AsmFragmentSignatureExpr.Variable)) return null;

        String dstName = ((AsmFragmentSignatureExpr.Variable) lValue).getName();
        String srcName = ((AsmFragmentSignatureExpr.Variable) rValue).getName();

        // Both must be recognized multi-byte types (word / tword / dword)
        AsmFragmentGeneratorMultiByteType dstType = AsmFragmentGeneratorMultiByteType.fromVarName(dstName);
        AsmFragmentGeneratorMultiByteType srcType = AsmFragmentGeneratorMultiByteType.fromVarName(srcName);
        if (dstType == null || srcType == null) return null;

        int dstWidth = dstType.getByteWidth();
        int srcWidth = srcType.getByteWidth();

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

        // Stage M2 Phase 5a: micro-op path — wdc65c02 uses STZ for zero-extend tails
        String body = generateMultiByteAssignBodyViaOps(
                dstLoc, dstBinding, dstWidth, srcLoc, srcBinding, srcWidth,
                CpuTargetRegistry.of(targetCpu));
        if (body == null) return null;

        return AsmFragmentSolutionLowerer.template(assignment.getName(), body, targetCpu);
    }

    /**
     * Generate a multi-byte ALU fragment: {@code dst = left OP right} where all
     * operands are word / tword / dword (2, 3, or 4 bytes).
     */
    static AsmFragmentTemplate generateMultiByteAluAssignment(
            AsmFragmentSignatureExpr.Variable dstVar,
            AsmFragmentSignatureExpr.Binary binaryExpr,
            String sigName, TargetCpu targetCpu) {

        AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(binaryExpr.getOperator());
        if (aluOp == null) return null;

        // Left operand must be a simple variable
        if (!(binaryExpr.getLeft() instanceof AsmFragmentSignatureExpr.Variable)) return null;

        String dstName = dstVar.getName();
        String leftName = ((AsmFragmentSignatureExpr.Variable) binaryExpr.getLeft()).getName();

        AsmFragmentGeneratorMultiByteType dstType = AsmFragmentGeneratorMultiByteType.fromVarName(dstName);
        AsmFragmentGeneratorMultiByteType leftType = AsmFragmentGeneratorMultiByteType.fromVarName(leftName);
        if (dstType == null || leftType == null) return null;
        if (dstType.getByteWidth() != leftType.getByteWidth()) return null;

        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        AsmFragmentGeneratorLocation leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
        if (dstLoc == null || leftLoc == null) return null;
        if (dstLoc != AsmFragmentGeneratorLocation.MEMORY && dstLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (leftLoc != AsmFragmentGeneratorLocation.MEMORY && leftLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        // Right operand
        AsmFragmentSignatureExpr rightExpr = binaryExpr.getRight();
        if (!(rightExpr instanceof AsmFragmentSignatureExpr.Variable)) return null;
        String rightName = ((AsmFragmentSignatureExpr.Variable) rightExpr).getName();
        AsmFragmentGeneratorMultiByteType rightType = AsmFragmentGeneratorMultiByteType.fromVarName(rightName);
        if (rightType == null) return null;
        if (rightType.getByteWidth() != dstType.getByteWidth()) return null;
        AsmFragmentGeneratorLocation rightLoc = AsmFragmentGeneratorLocation.fromSignatureVar(rightName);
        if (rightLoc == null) return null;
        if (rightLoc != AsmFragmentGeneratorLocation.MEMORY
                && rightLoc != AsmFragmentGeneratorLocation.ZEROPAGE
                && rightLoc != AsmFragmentGeneratorLocation.CONSTANT) return null;

        String dstBinding = extractBinding(dstName);
        String leftBinding = extractBinding(leftName);
        String rightBinding = extractBinding(rightName);
        int width = dstType.getByteWidth();

        String body = generateMultiByteAluBodyViaOps(aluOp,
                dstLoc, dstBinding, leftLoc, leftBinding, rightLoc, rightBinding,
                width, CpuTargetRegistry.of(targetCpu));
        if (body == null) return null;
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    /** Generate the ASM body for a multi-byte ALU operation via the micro-op IR. */
    static String generateMultiByteAluBodyViaOps(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation leftLoc, String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width, CpuTarget cpuTarget) {

        MicroOps.Builder b = MicroOps.builder();

        for (int i = 0; i < width; i++) {
            // Load left byte i into A
            MicroOp load = buildMultiByteLoadOp(leftLoc, leftBinding, i);
            if (load == null) return null;
            b.add(load);

            // Carry setup before byte 0 for carry-chain operations (PLUS / MINUS)
            if (i == 0 && aluOp.usesCarryChain()) {
                b.add(aluOp == AsmFragmentGeneratorAluOp.PLUS
                        ? new MicroOp.Clc()
                        : new MicroOp.Sec());
            }

            // ALU operation on right byte i
            Addr rightAddr = buildMultiByteRightAddr(rightLoc, rightBinding, i);
            if (rightAddr == null) return null;
            MicroOp aluMicroOp = aluDataOp(aluOp, rightAddr);
            if (aluMicroOp == null) return null;
            b.add(aluMicroOp);

            // Store A to dst byte i
            MicroOp store = buildMultiByteStoreOp(dstLoc, dstBinding, i);
            if (store == null) return null;
            b.add(store);
        }

        return cpuTarget.lowerAll(b.build()).toAsmBody();
    }

    private static Addr buildMultiByteRightAddr(
            AsmFragmentGeneratorLocation rightLoc, String rightBinding, int byteIndex) {
        switch (rightLoc) {
            case MEMORY:   return Addr.absOff(rightBinding, byteIndex);
            case ZEROPAGE: return Addr.zpOff(rightBinding, byteIndex);
            case CONSTANT: return Addr.imm(constByteImm(rightBinding, byteIndex));
            default:       return null;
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

    /**
     * Generate a multi-byte shift fragment: {@code dst = dst_rol_1} or {@code dst = dst_ror_1}.
     */
    static AsmFragmentTemplate generateMultiByteShiftAssignment(
            AsmFragmentSignatureExpr.Variable dstVar,
            AsmFragmentSignatureExpr.Binary binaryExpr,
            String sigName, TargetCpu targetCpu) {

        String dstName = dstVar.getName();
        AsmFragmentGeneratorMultiByteType dstType = AsmFragmentGeneratorMultiByteType.fromVarName(dstName);
        if (dstType == null) return null;

        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        if (dstLoc == null) return null;
        if (dstLoc != AsmFragmentGeneratorLocation.MEMORY && dstLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        // Left must be a variable using the same slot as dst (in-place shift)
        if (!(binaryExpr.getLeft() instanceof AsmFragmentSignatureExpr.Variable)) return null;
        String leftName = ((AsmFragmentSignatureExpr.Variable) binaryExpr.getLeft()).getName();
        String dstBinding = extractBinding(dstName);
        if (!dstBinding.equals(extractBinding(leftName))) return null;

        // Right must be number 1 (only shift-by-1 supported in Phase 5c)
        if (!(binaryExpr.getRight() instanceof AsmFragmentSignatureExpr.Number)) return null;
        String numStr = ((AsmFragmentSignatureExpr.Number) binaryExpr.getRight()).getName();
        if (!"1".equals(numStr)) return null;

        boolean isLeft = binaryExpr.getOperator() == Operators.SHIFT_LEFT;
        MicroOp op = isLeft
                ? new MicroOp.ShlWide(dstBinding, dstType.getByteWidth())
                : new MicroOp.ShrWide(dstBinding, dstType.getByteWidth(), dstType.isSigned());
        String body = CpuTargetRegistry.of(targetCpu).lower(op).toAsmBody();
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    /**
     * Generate a multi-byte inc/dec fragment: {@code dst = _inc_dst} or {@code dst = _dec_dst}.
     */
    static AsmFragmentTemplate generateMultiByteIncDecAssignment(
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
        AsmFragmentGeneratorMultiByteType dstType = AsmFragmentGeneratorMultiByteType.fromVarName(dstName);
        if (dstType == null) return null;

        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        if (dstLoc == null) return null;
        if (dstLoc != AsmFragmentGeneratorLocation.MEMORY && dstLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        // Operand must be a variable using the same slot as dst (in-place)
        if (!(unaryExpr.getOperand() instanceof AsmFragmentSignatureExpr.Variable)) return null;
        String operandName = ((AsmFragmentSignatureExpr.Variable) unaryExpr.getOperand()).getName();
        String dstBinding = extractBinding(dstName);
        if (!dstBinding.equals(extractBinding(operandName))) return null;

        MicroOp wideOp = isIncrement
                ? new MicroOp.IncWide(dstBinding, dstType.getByteWidth())
                : new MicroOp.DecWide(dstBinding, dstType.getByteWidth());
        String body = CpuTargetRegistry.of(targetCpu).lower(wideOp).toAsmBody();
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    /**
     * Multi-byte widening casts and word-extraction from dword.
     */
    static AsmFragmentTemplate generateMultiByteWidenCast(
            AsmFragmentSignatureExpr.Variable dstVar,
            AsmFragmentSignatureExpr.Unary unaryExpr,
            String sigName,
            TargetCpu targetCpu) {

        String dstName = dstVar.getName();
        AsmFragmentGeneratorMultiByteType dstType = AsmFragmentGeneratorMultiByteType.fromVarName(dstName);
        if (dstType == null) return null;

        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        if (dstLoc != AsmFragmentGeneratorLocation.MEMORY && dstLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        OperatorUnary op = unaryExpr.getOperator();
        AsmFragmentSignatureExpr operandExpr = unaryExpr.getOperand();

        String dstBinding = extractBinding(dstName);
        int dstWidth = dstType.getByteWidth();

        if (!(operandExpr instanceof AsmFragmentSignatureExpr.Variable)) {
            return generateMultiByteWidenCastFromByteExpr(dstLoc, dstBinding, dstWidth, op, operandExpr, sigName, targetCpu);
        }

        String srcName = ((AsmFragmentSignatureExpr.Variable) operandExpr).getName();

        // WORD0 / WORD1: extract 2-byte word from dword
        if (op == Operators.WORD0 || op == Operators.WORD1) {
            if (dstWidth != 2) return null;
            AsmFragmentGeneratorMultiByteType srcType = AsmFragmentGeneratorMultiByteType.fromVarName(srcName);
            if (srcType == null || srcType.getByteWidth() < 4) return null;
            AsmFragmentGeneratorLocation srcLoc = AsmFragmentGeneratorLocation.fromSignatureVar(srcName);
            if (srcLoc != AsmFragmentGeneratorLocation.MEMORY && srcLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
            String srcBinding = extractBinding(srcName);
            int srcOffset = (op == Operators.WORD1) ? 2 : 0;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 2; i++) {
                if (i > 0) sb.append("\n");
                sb.append("lda ").append(memRef(srcBinding, srcOffset + i)).append("\n");
                sb.append("sta ").append(memRef(dstBinding, i));
            }
            return AsmFragmentSolutionLowerer.template(sigName, sb.toString(), targetCpu);
        }

        // Widening casts: CAST_WORD / CAST_SWORD / CAST_DWORD / CAST_SDWORD
        boolean isSigned = (op == Operators.CAST_SWORD || op == Operators.CAST_SDWORD);
        if (op != Operators.CAST_WORD && op != Operators.CAST_SWORD
                && op != Operators.CAST_DWORD && op != Operators.CAST_SDWORD) {
            return null;
        }

        StringBuilder sb = new StringBuilder();
        AsmFragmentGeneratorMultiByteType srcMultiType = AsmFragmentGeneratorMultiByteType.fromVarName(srcName);

        if (srcMultiType != null) {
            AsmFragmentGeneratorLocation srcLoc = AsmFragmentGeneratorLocation.fromSignatureVar(srcName);
            if (srcLoc != AsmFragmentGeneratorLocation.MEMORY && srcLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
            String srcBinding = extractBinding(srcName);
            int srcWidth = srcMultiType.getByteWidth();
            int copyWidth = Math.min(srcWidth, dstWidth);

            for (int i = 0; i < copyWidth; i++) {
                if (i > 0) sb.append("\n");
                sb.append("lda ").append(memRef(srcBinding, i)).append("\n");
                sb.append("sta ").append(memRef(dstBinding, i));
            }
            if (dstWidth > srcWidth) {
                if (isSigned || srcMultiType.isSigned()) {
                    sb.append("\nora #$7f\nbmi !+\nlda #0\n!:");
                } else {
                    sb.append("\nlda #0");
                }
                for (int i = srcWidth; i < dstWidth; i++) {
                    sb.append("\nsta ").append(memRef(dstBinding, i));
                }
            }
        } else {
            AsmFragmentGeneratorLocation srcLoc = AsmFragmentGeneratorLocation.fromSignatureVar(srcName);
            if (srcLoc == null) return null;
            if (srcLoc == AsmFragmentGeneratorLocation.REG_A) {
                sb.append("sta ").append(memRef(dstBinding, 0));
            } else if (srcLoc == AsmFragmentGeneratorLocation.MEMORY
                    || srcLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
                String srcBinding = extractBinding(srcName);
                sb.append("lda {").append(srcBinding).append("}\n");
                sb.append("sta ").append(memRef(dstBinding, 0));
            } else {
                return null;
            }
            if (isSigned) {
                sb.append("\nora #$7f\nbmi !+\nlda #0\n!:");
            } else {
                sb.append("\nlda #0");
            }
            for (int i = 1; i < dstWidth; i++) {
                sb.append("\nsta ").append(memRef(dstBinding, i));
            }
        }
        return AsmFragmentSolutionLowerer.template(sigName, sb.toString(), targetCpu);
    }

    private static AsmFragmentTemplate generateMultiByteWidenCastFromByteExpr(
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
        AsmFragmentSemanticAccess src = resolveSemanticAccess(operandExpr);
        if (src == null || (!src.isMemoryLike() && !AsmFragmentIndexedDerefOps.isIndexedDerefLocation(src.location))) return null;

        MicroOps loadOps = AsmFragmentIndexedDerefOps.buildLoadToAOps(src);
        if (loadOps == null) return null;
        MicroOp lowStore = buildMultiByteStoreOp(dstLoc, dstBinding, 0);
        if (lowStore == null) return null;

        MicroOps.Builder ops = MicroOps.builder();
        ops.addAll(loadOps)
                .add(lowStore);

        if (dstWidth > 1) {
            if (signedCast) {
                ops.add(new MicroOp.Ora(Addr.imm("#$7f")))
                        .add(new MicroOp.Branch(dk.camelot64.kickc.fragment.microop.BranchCond.MINUS, "!+"))
                        .add(new MicroOp.LoadImm(RegisterId.A, "#0"))
                        .add(new MicroOp.Label("!:"));
            } else {
                ops.add(new MicroOp.LoadImm(RegisterId.A, "#0"));
            }
            for (int i = 1; i < dstWidth; i++) {
                MicroOp store = buildMultiByteStoreOp(dstLoc, dstBinding, i);
                if (store == null) return null;
                ops.add(store);
            }
        }

        return AsmFragmentSolutionLowerer.lower(sigName, ops.build(), targetCpu);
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
        switch (srcLoc) {
            case MEMORY:   return new MicroOp.Load(RegisterId.A, Addr.absOff(srcBinding, byteIndex));
            case ZEROPAGE: return new MicroOp.Load(RegisterId.A, Addr.zpOff(srcBinding, byteIndex));
            case CONSTANT: return new MicroOp.LoadImm(RegisterId.A, constByteImm(srcBinding, byteIndex));
            default:       return null;
        }
    }

    private static MicroOp buildMultiByteStoreOp(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding, int byteIndex) {
        switch (dstLoc) {
            case MEMORY:   return new MicroOp.Store(RegisterId.A, Addr.absOff(dstBinding, byteIndex));
            case ZEROPAGE: return new MicroOp.Store(RegisterId.A, Addr.zpOff(dstBinding, byteIndex));
            default:       return null;
        }
    }

    private static AsmFragmentTemplate buildWideLoadTemplate(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding, int dstWidth,
            AsmFragmentSemanticAccess src, int srcWidth,
            String sigName, TargetCpu targetCpu) {
        int copyWidth = Math.min(dstWidth, srcWidth);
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
            ops.add(new MicroOp.LoadImm(RegisterId.A, "#0")).add(storeOp);
        }
        return AsmFragmentSolutionLowerer.lower(sigName, ops.build(), targetCpu);
    }

    private static AsmFragmentTemplate buildWideStoreTemplate(
            AsmFragmentSemanticAccess dst, int dstWidth,
            AsmFragmentGeneratorLocation srcLoc, String srcBinding, int srcWidth,
            String sigName, TargetCpu targetCpu) {
        int copyWidth = Math.min(dstWidth, srcWidth);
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
            ops.add(new MicroOp.LoadImm(RegisterId.A, "#0")).addAll(storeOps);
        }
        return AsmFragmentSolutionLowerer.lower(sigName, ops.build(), targetCpu);
    }

    private static AsmFragmentTemplate buildWideStoreTemplate(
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
            ops.add(new MicroOp.LoadImm(RegisterId.A, "#0")).addAll(storeOps);
        }
        return AsmFragmentSolutionLowerer.lower(sigName, ops.build(), targetCpu);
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

