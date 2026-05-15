package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.CpuTarget;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOpSequence;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.OperatorUnary;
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
        AsmFragmentTemplate compareBool = generateCompareBoolAssignment(lValue, binaryExpr, sigName, targetCpu);
        if (compareBool != null) return compareBool;
        if (operator == Operators.SHIFT_LEFT || operator == Operators.SHIFT_RIGHT) {
            return generateByteShiftAssignment(lValue, binaryExpr, sigName, targetCpu);
        }
        return generateByteAluAssignment(lValue, binaryExpr, sigName, targetCpu);
    }

    private static AsmFragmentTemplate generateCompareBoolAssignment(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr,
            String sigName,
            TargetCpu targetCpu) {

        String dstName = dst.getName();
        if (!"vboaa".equals(dstName)) return null;

        AsmFragmentGeneratorCompareBranch cmpBranch =
                AsmFragmentGeneratorCompareBranch.fromOperator(binaryExpr.getOperator());
        if (cmpBranch == null) return null;

        AsmFragmentSignatureExpr leftExpr = binaryExpr.getLeft();
        AsmFragmentSignatureExpr rightExpr = binaryExpr.getRight();
        if (!(leftExpr instanceof AsmFragmentSignatureExpr.Variable leftVar)) return null;

        String leftName = leftVar.getName();
        AsmFragmentGeneratorLocation leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
        if (leftLoc == null) return null;

        AsmFragmentSemanticAccess rightOp = resolveSemanticAccess(rightExpr);
        if (rightOp == null) return null;

        boolean signedLeft = leftName.startsWith("vbs");
        String body = signedLeft
                ? generateSignedCompareBool(leftLoc, leftName, cmpBranch, rightOp)
                : generateUnsignedCompareBool(leftLoc, leftName, cmpBranch, rightOp, targetCpu);
        return body == null ? null : new AsmFragmentTemplate(sigName, body, targetCpu);
    }

    private static String generateUnsignedCompareBool(
            AsmFragmentGeneratorLocation leftLoc,
            String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSemanticAccess rightOp,
            TargetCpu targetCpu) {

        String leftBinding = extractBinding(leftName);
        String rightOperand = formatCompareOperand(rightOp);

        if (leftLoc == AsmFragmentGeneratorLocation.REG_A) {
            if ((cmpBranch == AsmFragmentGeneratorCompareBranch.EQ || cmpBranch == AsmFragmentGeneratorCompareBranch.NEQ)
                    && rightOperand != null) {
                StringBuilder sb = new StringBuilder("eor ").append(rightOperand).append("\nbeq !+\nlda #1\n!:");
                if (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ) sb.append("\neor #1");
                return sb.toString();
            }
            if (rightOperand == null) return null;
            return switch (cmpBranch) {
                case LT -> "cmp " + rightOperand + "\nlda #0\nrol\neor #1";
                case GT -> "cmp " + rightOperand + "\nlda #0\nrol";
                case GE -> "cmp " + rightOperand + "\nbcs !+\nlda #0\n"
                        + (targetCpu == TargetCpu.WDC65C02 ? "bra !e+" : "jmp !e+")
                        + "\n!:\nlda #1\n!e:";
                default -> null;
            };
        }

        if ((leftLoc == AsmFragmentGeneratorLocation.MEMORY || leftLoc == AsmFragmentGeneratorLocation.ZEROPAGE)
                && rightOp.location == AsmFragmentGeneratorLocation.REG_A
                && leftBinding != null
                && (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ || cmpBranch == AsmFragmentGeneratorCompareBranch.NEQ)) {
            String memOperand = "{" + leftBinding + "}";
            StringBuilder sb = new StringBuilder("eor ").append(memOperand).append("\nbeq !+\nlda #1\n!:");
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ) sb.append("\neor #1");
            return sb.toString();
        }

        if ((leftLoc == AsmFragmentGeneratorLocation.REG_X || leftLoc == AsmFragmentGeneratorLocation.REG_Y)
                && rightOperand != null) {
            String cmpMnemonic = leftLoc == AsmFragmentGeneratorLocation.REG_X ? "cpx" : "cpy";
            return switch (cmpBranch) {
                case EQ -> "lda #1\n" + cmpMnemonic + " " + rightOperand + "\nbeq !+\nlda #0\n!:";
                case NEQ -> "lda #0\n" + cmpMnemonic + " " + rightOperand + "\nbeq !+\nlda #1\n!:";
                case LT -> cmpMnemonic + " " + rightOperand + "\nlda #0\nrol\neor #1";
                default -> null;
            };
        }

        return null;
    }

    private static String generateSignedCompareBool(
            AsmFragmentGeneratorLocation leftLoc,
            String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSemanticAccess rightOp) {

        if (leftLoc != AsmFragmentGeneratorLocation.REG_A) return null;

        String rightOperand = formatCompareOperand(rightOp);
        if (rightOperand == null) return null;

        if (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ || cmpBranch == AsmFragmentGeneratorCompareBranch.NEQ) {
            StringBuilder sb = new StringBuilder("eor ").append(rightOperand).append("\nbeq !+\nlda #1\n!:");
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ) sb.append("\neor #1");
            return sb.toString();
        }

        if (cmpBranch == AsmFragmentGeneratorCompareBranch.LT) {
            return "sec\nsbc " + rightOperand + "\nbvc !+\neor #$80\n!:\nasl\nlda #0\nrol";
        }

        if (cmpBranch == AsmFragmentGeneratorCompareBranch.GT) {
            return "sec\nsbc " + rightOperand + "\nbeq !a+\nbvs !+\neor #$80\n!:\nasl\nlda #0\nrol\n!a:";
        }

        return null;
    }

    private static String formatCompareOperand(AsmFragmentSemanticAccess operand) {
        return operand == null ? null : operand.formatAsmOperand();
    }

    static AsmFragmentTemplate generateUnary(
            AsmFragmentSignatureExpr.Variable lValue,
            AsmFragmentSignatureExpr.Unary unaryExpr,
            String sigName,
            TargetCpu targetCpu) {

        return generateByteUnaryAssignment(lValue, unaryExpr, sigName, targetCpu);
    }

    /**
     * Generate a fragment for: dst = unaryOP(src) (byte-size).
     * Handles _inc_, _dec_, _bnot_, _neg_.
     */
    static AsmFragmentTemplate generateByteUnaryAssignment(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Unary unaryExpr,
            String sigName, TargetCpu targetCpu) {

        OperatorUnary operator = unaryExpr.getOperator();
        AsmFragmentSignatureExpr operandExpr = unaryExpr.getOperand();

        // Strip transparent same-width byte casts from the operand.
        if (operandExpr instanceof AsmFragmentSignatureExpr.Unary) {
            AsmFragmentSignatureExpr.Unary innerUnary = (AsmFragmentSignatureExpr.Unary) operandExpr;
            OperatorUnary innerOp = innerUnary.getOperator();
            if ((innerOp == Operators.CAST_BYTE || innerOp == Operators.CAST_SBYTE)
                    && innerUnary.getOperand() instanceof AsmFragmentSignatureExpr.Variable) {
                String innerName = ((AsmFragmentSignatureExpr.Variable) innerUnary.getOperand()).getName();
                if (isByteVar(innerName)) {
                    operandExpr = innerUnary.getOperand();
                }
            }
        }

        String dstName = dst.getName();
        if (!isByteVar(dstName)) return null;
        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        String dstBinding = extractBinding(dstName);
        if (dstLoc == null) return null;
        CpuTarget cpuTarget = CpuTargetRegistry.of(targetCpu);

        // If operand is not a simple variable (Phase-7 DerefIdx/DerefSimple),
        // compute the unary result in A via the general path, then store to dst.
        if (!(operandExpr instanceof AsmFragmentSignatureExpr.Variable)) {
            String unaryBody = computeUnaryExprInA(unaryExpr, cpuTarget, targetCpu);
            if (unaryBody == null) return null;
            String trimmedUnary = unaryBody.trim();
            if (dstLoc == AsmFragmentGeneratorLocation.REG_A) {
                return new AsmFragmentTemplate(sigName, trimmedUnary, targetCpu);
            }
            String storeStr = buildStoreFromAString(dstLoc, dstBinding, cpuTarget);
            if (storeStr == null) return null;
            String body2 = trimmedUnary.isEmpty() ? storeStr : trimmedUnary + "\n" + storeStr;
            return new AsmFragmentTemplate(sigName, body2, targetCpu);
        }

        String operandName = ((AsmFragmentSignatureExpr.Variable) operandExpr).getName();
        AsmFragmentGeneratorLocation operandLoc = AsmFragmentGeneratorLocation.fromSignatureVar(operandName);
        String operandBinding = extractBinding(operandName);

        if (!isByteVar(operandName)) {
            // Phase 6: Byte extraction from multi-byte (BYTE0-BYTE3)
            return AsmFragmentMultiByteAssignmentGenerator.generateByteExtractionFromMultiByte(
                    dstLoc, dstBinding, operator, operandName, sigName, targetCpu);
        }

        if (operandLoc == null) return null;

        String body = null;

        if (operator == Operators.INCREMENT) {
            body = generateByteIncDecBodyViaOps(dstLoc, dstBinding, operandLoc, operandBinding,
                    true, cpuTarget);
        } else if (operator == Operators.DECREMENT) {
            body = generateByteIncDecBodyViaOps(dstLoc, dstBinding, operandLoc, operandBinding,
                    false, cpuTarget);
        } else if (operator == Operators.BOOL_NOT) {
            body = generateByteBnot(dstLoc, dstBinding, operandLoc, operandBinding, cpuTarget);
        } else if (operator == Operators.NEG) {
            body = generateByteNeg(dstLoc, dstBinding, operandLoc, operandBinding, cpuTarget);
        } else if (operator == Operators.POS
                || operator == Operators.CAST_BYTE || operator == Operators.CAST_SBYTE) {
            // Identity / transparent cast: copy operand to dst
            body = generateByteAssignBodyViaGraph(dstLoc, dstBinding, operandExpr,
                    targetCpu, cpuTarget);
        }

        if (body == null) return null;
        return new AsmFragmentTemplate(sigName, body, targetCpu);
    }

    static String generateByteIncDecBodyViaOps(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation operandLoc, String operandBinding,
            boolean isIncrement,
            CpuTarget cpuTarget) {

        // Self inc/dec on accumulator: emit via micro-op IR so wdc65c02 can emit "inc"/"dec"
        // instead of the 6502 "clc; adc #1" / "sec; sbc #1".
        if (dstLoc == AsmFragmentGeneratorLocation.REG_A
                && operandLoc == AsmFragmentGeneratorLocation.REG_A) {
            MicroOp op = isIncrement
                    ? new MicroOp.Inc(Addr.acc())
                    : new MicroOp.Dec(Addr.acc());
            return cpuTarget.lower(op).toAsmBody();
        }

        // All other patterns: delegate to the legacy string generator.
        return generateByteIncDec(dstLoc, dstBinding, operandLoc, operandBinding, isIncrement);
    }

    private static String generateByteIncDec(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation operandLoc, String operandBinding,
            boolean isIncrement) {

        String incInstr = isIncrement ? "inc" : "dec";

        // Self inc/dec: dst == operand
        if (dstLoc == operandLoc && java.util.Objects.equals(dstBinding, operandBinding)) {
            if (dstLoc == AsmFragmentGeneratorLocation.REG_X) return isIncrement ? "inx" : "dex";
            if (dstLoc == AsmFragmentGeneratorLocation.REG_Y) return isIncrement ? "iny" : "dey";
            if (dstLoc == AsmFragmentGeneratorLocation.MEMORY || dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
                return incInstr + " {" + dstBinding + "}";
            }
            if (dstLoc == AsmFragmentGeneratorLocation.REG_A) {
                if (isIncrement) return "clc\nadc #1";
                else return "sec\nsbc #1";
            }
        }

        // Cross-location: vbum1=_inc_vbuxx -> store operand to dst, then inc/dec in place
        if (dstLoc == AsmFragmentGeneratorLocation.MEMORY || dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
            String storePrefix = null;
            if (operandLoc == AsmFragmentGeneratorLocation.REG_X) {
                storePrefix = "stx {" + dstBinding + "}";
            } else if (operandLoc == AsmFragmentGeneratorLocation.REG_Y) {
                storePrefix = "sty {" + dstBinding + "}";
            } else if (operandLoc == AsmFragmentGeneratorLocation.REG_A) {
                storePrefix = "sta {" + dstBinding + "}";
            }
            if (storePrefix != null) {
                return storePrefix + "\n" + incInstr + " {" + dstBinding + "}";
            }
        }

        // General cross-location fallback: compute operand +/- 1 in A, then store/transfer to dst.
        java.util.List<String> lines = new java.util.ArrayList<>();
        if (operandLoc != AsmFragmentGeneratorLocation.REG_A) {
            String loadStr = operandLoc.formatLoadToA(operandBinding);
            if (loadStr == null) return null;
            lines.add(loadStr);
        }
        lines.add(isIncrement ? "clc" : "sec");
        lines.add(isIncrement ? "adc #1" : "sbc #1");
        if (dstLoc == AsmFragmentGeneratorLocation.REG_X) {
            lines.add("tax");
        } else if (dstLoc == AsmFragmentGeneratorLocation.REG_Y) {
            lines.add("tay");
        } else if (dstLoc == AsmFragmentGeneratorLocation.MEMORY || dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
            String storeStr = formatStoreFromA(dstLoc, dstBinding);
            if (storeStr == null) return null;
            lines.add(storeStr);
        } else if (dstLoc != AsmFragmentGeneratorLocation.REG_A) {
            return null;
        }

        return String.join("\n", lines);

    }

    private static String formatStoreFromA(AsmFragmentGeneratorLocation loc, String binding) {
        String tmpl = loc.getStoreFromA();
        if (tmpl == null) return null;
        return tmpl.replace("{v}", "{" + binding + "}");
    }

    private static String generateByteBnot(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation operandLoc, String operandBinding,
            CpuTarget cpuTarget) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        if (operandLoc != AsmFragmentGeneratorLocation.REG_A) {
            String loadStr = operandLoc.formatLoadToA(operandBinding);
            if (loadStr == null) return null;
            lines.add(loadStr);
        }
        lines.add("eor #$ff");
        if (dstLoc != AsmFragmentGeneratorLocation.REG_A) {
            if (dstLoc == AsmFragmentGeneratorLocation.REG_X) { lines.add("tax"); }
            else if (dstLoc == AsmFragmentGeneratorLocation.REG_Y) { lines.add("tay"); }
            else {
                String storeStr = formatStoreFromA(dstLoc, dstBinding);
                if (storeStr == null) return null;
                lines.add(storeStr);
            }
        }
        return String.join("\n", lines);
    }

    private static String generateByteNeg(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation operandLoc, String operandBinding,
            CpuTarget cpuTarget) {
        // Special-case compact forms for A<->X/Y
        if (dstLoc == AsmFragmentGeneratorLocation.REG_A && operandLoc == AsmFragmentGeneratorLocation.REG_X)
            return "dex\ntxa\neor #$ff";
        if (dstLoc == AsmFragmentGeneratorLocation.REG_A && operandLoc == AsmFragmentGeneratorLocation.REG_Y)
            return "dey\ntya\neor #$ff";
        if (dstLoc == AsmFragmentGeneratorLocation.REG_X && operandLoc == AsmFragmentGeneratorLocation.REG_A)
            return "eor #$ff\ntax\ninx";
        if (dstLoc == AsmFragmentGeneratorLocation.REG_Y && operandLoc == AsmFragmentGeneratorLocation.REG_A)
            return "eor #$ff\ntay\niny";
        java.util.List<String> lines = new java.util.ArrayList<>();
        if (operandLoc != AsmFragmentGeneratorLocation.REG_A) {
            String loadStr = operandLoc.formatLoadToA(operandBinding);
            if (loadStr == null) return null;
            lines.add(loadStr);
        }
        lines.add("eor #$ff");
        lines.add("clc");
        lines.add("adc #$01");
        if (dstLoc != AsmFragmentGeneratorLocation.REG_A) {
            if (dstLoc == AsmFragmentGeneratorLocation.REG_X) { lines.add("tax"); }
            else if (dstLoc == AsmFragmentGeneratorLocation.REG_Y) { lines.add("tay"); }
            else {
                String storeStr = formatStoreFromA(dstLoc, dstBinding);
                if (storeStr == null) return null;
                lines.add(storeStr);
            }
        }
        return String.join("\n", lines);
    }

    /**
     * Generate a fragment for: dst = left SHIFT right (byte-size shifts).
     */
    static AsmFragmentTemplate generateByteShiftAssignment(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr,
            String sigName, TargetCpu targetCpu) {

        OperatorBinary operator = binaryExpr.getOperator();
        boolean isLeft = (operator == Operators.SHIFT_LEFT);

        AsmFragmentSignatureExpr leftExpr = binaryExpr.getLeft();
        AsmFragmentSignatureExpr rightExpr = binaryExpr.getRight();

        // Phase 4 extension: handle DerefIdx / DerefSimple as the shift source.
        // Pattern: vbuaa = <indexed-byte-source> SHIFT N
        if (!(leftExpr instanceof AsmFragmentSignatureExpr.Variable)) {
            String dstName2 = dst.getName();
            if (!isByteVar(dstName2)) return null;
            AsmFragmentGeneratorLocation dstLoc2 = AsmFragmentGeneratorLocation.fromSignatureVar(dstName2);
            // Only support dst=REG_A (shift always ends in accumulator)
            if (dstLoc2 != AsmFragmentGeneratorLocation.REG_A) return null;
            // Only constant shift count supported here
            if (!(rightExpr instanceof AsmFragmentSignatureExpr.Number)) return null;
            // Only handle DerefIdx with a BYTE pointer (pb prefix).
            if (leftExpr instanceof AsmFragmentSignatureExpr.DerefIdx) {
                AsmFragmentSignatureExpr ptrExpr = ((AsmFragmentSignatureExpr.DerefIdx) leftExpr).getPointer();
                if (!(ptrExpr instanceof AsmFragmentSignatureExpr.Variable)) return null;
                String ptrVarName = ((AsmFragmentSignatureExpr.Variable) ptrExpr).getName();
                if (!ptrVarName.startsWith("pb")) return null;
            }
            AsmFragmentSemanticAccess srcOp = resolveSemanticAccess(leftExpr);
            if (srcOp == null) return null;
            MicroOpSequence loadOps = AsmFragmentIndexedDerefOps.buildLoadToAOps(srcOp);
            if (loadOps == null) return null;
            String loadStr = CpuTargetRegistry.of(targetCpu).lowerAll(loadOps).toAsmBody();
            if (loadStr == null) return null;
            String numStr2 = ((AsmFragmentSignatureExpr.Number) rightExpr).getName();
            int shiftCount2;
            try {
                shiftCount2 = Integer.parseInt(numStr2);
            } catch (NumberFormatException e) {
                return null;
            }
            boolean isLeftShift2 = (operator == Operators.SHIFT_LEFT);
            if (shiftCount2 == 0) return new AsmFragmentTemplate(sigName, loadStr, targetCpu);
            String shiftBody2 = generateNaiveAccumulatorShift(isLeftShift2, shiftCount2);
            if (shiftBody2 == null) return null;
            return new AsmFragmentTemplate(sigName, loadStr + "\n" + shiftBody2, targetCpu);
        }

        // Left operand (the value being shifted) must be a variable
        String dstName = dst.getName();
        String leftName = ((AsmFragmentSignatureExpr.Variable) leftExpr).getName();

        if (!isByteVar(dstName) || !isByteVar(leftName)) return null;

        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        AsmFragmentGeneratorLocation leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
        if (dstLoc == null || leftLoc == null) return null;

        boolean isSigned = leftName.startsWith("vbs");
        boolean isSignedRightShift = isSigned && !isLeft;

        // Right operand: constant (Number) or variable shift count
        if (rightExpr instanceof AsmFragmentSignatureExpr.Number) {
            String numStr = ((AsmFragmentSignatureExpr.Number) rightExpr).getName();
            int shiftCount;
            try {
                shiftCount = Integer.parseInt(numStr);
            } catch (NumberFormatException e) {
                return null;
            }
            String body = generateByteConstantShift(dstLoc, extractBinding(dstName), leftLoc, leftName, isLeft, isSignedRightShift, shiftCount);
            if (body == null) return null;
            return new AsmFragmentTemplate(sigName, body, targetCpu);
        }

        if (rightExpr instanceof AsmFragmentSignatureExpr.Variable) {
            String rightName = ((AsmFragmentSignatureExpr.Variable) rightExpr).getName();
            AsmFragmentGeneratorLocation rightLoc = AsmFragmentGeneratorLocation.fromSignatureVar(rightName);
            if (rightLoc == null) return null;
            String body = generateByteVariableShift(dstLoc, leftLoc, leftName, rightLoc, isLeft, isSignedRightShift);
            if (body == null) return null;
            return new AsmFragmentTemplate(sigName, body, targetCpu);
        }

        return null;
    }

    private static String generateByteConstantShift(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            boolean isLeft, boolean isSignedRightShift, int shiftCount) {

        if (shiftCount == 0) {
            if (dstLoc == leftLoc) return "";
            return null;
        }

        // Shift by 8+: always 0 for byte values
        if (shiftCount >= 8) {
            if (dstLoc == AsmFragmentGeneratorLocation.REG_A && leftLoc == dstLoc) {
                return "lda #0";
            }
            if (dstLoc == AsmFragmentGeneratorLocation.MEMORY || dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
                return "lda #0\nsta {" + dstBinding + "}";
            }
            return null;
        }

        // dst == left == A: shift in accumulator
        if (dstLoc == AsmFragmentGeneratorLocation.REG_A && leftLoc == AsmFragmentGeneratorLocation.REG_A) {
            return generateAccumulatorShift(isLeft, isSignedRightShift, shiftCount);
        }

        // dst == left == memory: shift in place (only count 1)
        if ((dstLoc == AsmFragmentGeneratorLocation.MEMORY || dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE)
                && dstLoc == leftLoc && java.util.Objects.equals(dstBinding, extractBinding(leftName))) {
            if (shiftCount == 1 && !isSignedRightShift) {
                return (isLeft ? "asl" : "lsr") + " {" + dstBinding + "}";
            }
            return null;
        }

        return null;
    }

    /**
     * Generate repeated shift instructions for value in A - naive version (no carry-trick optimization).
     */
    private static String generateNaiveAccumulatorShift(boolean isLeft, int count) {
        if (count <= 0 || count >= 8) return null;
        String instr = isLeft ? "asl" : "lsr";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) sb.append("\n");
            sb.append(instr);
        }
        return sb.toString();
    }

    /**
     * Generate repeated shift instructions for value in A.
     */
    private static String generateAccumulatorShift(boolean isLeft, boolean isSignedRightShift, int count) {
        if (isSignedRightShift) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < count; i++) {
                if (i > 0) sb.append("\n");
                sb.append("cmp #$80\nror");
            }
            return sb.toString();
        }

        String instr = isLeft ? "asl" : "lsr";

        // Shift-by-5: optimized reverse pattern
        if (count == 5) {
            String reverseInstr = isLeft ? "ror" : "rol";
            String mask = isLeft ? "#$e0" : "#$07";
            return reverseInstr + "\n" + reverseInstr + "\n" + reverseInstr + "\nand " + mask;
        }

        // Shift-by-6: optimized reverse pattern
        if (count == 6) {
            String reverseInstr = isLeft ? "ror" : "rol";
            String mask = isLeft ? "#$c0" : "#$03";
            return reverseInstr + "\n" + reverseInstr + "\n" + reverseInstr + "\nand " + mask;
        }

        // Shift-by-7: optimized reverse pattern
        if (count == 7) {
            String reverseInstr = isLeft ? "ror" : "rol";
            String mask = isLeft ? "#$80" : "#$01";
            return reverseInstr + "\n" + reverseInstr + "\nand " + mask;
        }

        // Default: repeat the shift instruction N times
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) sb.append("\n");
            sb.append(instr);
        }
        return sb.toString();
    }

    private static String generateByteVariableShift(
            AsmFragmentGeneratorLocation dstLoc,
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorLocation shiftCountLoc,
            boolean isLeft, boolean isSignedRightShift) {

        // Destination must be A for variable shifts
        if (dstLoc != AsmFragmentGeneratorLocation.REG_A) return null;

        // Shift count in A with constant left
        if (shiftCountLoc == AsmFragmentGeneratorLocation.REG_A && leftLoc == AsmFragmentGeneratorLocation.CONSTANT) {
            String leftBinding = extractBinding(leftName);
            String shiftInstr;
            String loopLabel, loopBackRef;
            if (isSignedRightShift) {
                shiftInstr = "cmp #$80\nror";
                loopLabel = "!l:";
                loopBackRef = "!l-";
            } else {
                shiftInstr = isLeft ? "asl" : "lsr";
                loopLabel = "!:";
                loopBackRef = "!-";
            }
            return "tax\nlda #{" + leftBinding + "}\ncpx #0\nbeq !e+\n" + loopLabel + "\n" + shiftInstr + "\ndex\nbne " + loopBackRef + "\n!e:";
        }

        // Shift count must be in X or Y
        if (shiftCountLoc != AsmFragmentGeneratorLocation.REG_X
                && shiftCountLoc != AsmFragmentGeneratorLocation.REG_Y) return null;

        String countCheck, countDec;
        if (shiftCountLoc == AsmFragmentGeneratorLocation.REG_X) {
            countCheck = "cpx #0\nbeq !e+";
            countDec = "dex";
        } else {
            countCheck = "cpy #0\nbeq !e+";
            countDec = "dey";
        }

        String shiftInstr;
        String loopLabel, loopBackRef;
        if (isSignedRightShift) {
            shiftInstr = "cmp #$80\nror";
            loopLabel = "!l:";
            loopBackRef = "!l-";
        } else {
            shiftInstr = isLeft ? "asl" : "lsr";
            loopLabel = "!:";
            loopBackRef = "!-";
        }

        // Left already in A
        if (leftLoc == AsmFragmentGeneratorLocation.REG_A) {
            return countCheck + "\n" + loopLabel + "\n" + shiftInstr + "\n" + countDec + "\nbne " + loopBackRef + "\n!e:";
        }

        // Left in same register as count
        if (leftLoc == AsmFragmentGeneratorLocation.REG_X && shiftCountLoc == AsmFragmentGeneratorLocation.REG_X) {
            return "txa\n" + countCheck + "\n" + loopLabel + "\n" + shiftInstr + "\n" + countDec + "\nbne " + loopBackRef + "\n!e:";
        }
        if (leftLoc == AsmFragmentGeneratorLocation.REG_Y && shiftCountLoc == AsmFragmentGeneratorLocation.REG_Y) {
            return "tya\n" + countCheck + "\n" + loopLabel + "\n" + shiftInstr + "\n" + countDec + "\nbne " + loopBackRef + "\n!e:";
        }

        // Left is a constant with count in X/Y
        if (leftLoc == AsmFragmentGeneratorLocation.CONSTANT) {
            String leftBinding = extractBinding(leftName);
            return "lda #{" + leftBinding + "}\n" + countCheck + "\n" + loopLabel + "\n" + shiftInstr + "\n" + countDec + "\nbne " + loopBackRef + "\n!e:";
        }

        return null;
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

