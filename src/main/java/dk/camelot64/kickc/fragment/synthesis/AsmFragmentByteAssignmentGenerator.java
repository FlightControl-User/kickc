package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.CpuTarget;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.ShiftOp;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.values.ConstantInteger;
import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.OperatorUnary;
import dk.camelot64.kickc.model.operators.Operators;

import java.util.Objects;
import java.util.function.Supplier;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator.*;

/**
 * Coordinates byte-sized variable LHS assignment generation.
 */
final class AsmFragmentByteAssignmentGenerator {

    private AsmFragmentByteAssignmentGenerator() {
    }

    private static AsmFragmentTemplate template(String sigName, String body, TargetCpu targetCpu) {
        return body == null ? null : AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate goalTemplate(
            String sigName,
            FragmentGoal goal,
            TargetCpu targetCpu,
            Supplier<String> fallbackBodySupplier) {
        AsmFragmentTemplate solved = new FragmentSolveCoordinator(targetCpu).solveToTemplate(sigName, goal);
        String fallbackBody = fallbackBodySupplier == null ? null : fallbackBodySupplier.get();
        if (solved == null) return template(sigName, fallbackBody, targetCpu);
        if (fallbackBody == null) return solved;
        AsmFragmentTemplate fallback = template(sigName, fallbackBody, targetCpu);
        return fallback == null || java.util.Objects.equals(solved.getBody(), fallback.getBody()) ? solved : fallback;
    }

    private static AsmFragmentTemplate goalTemplate(
            String sigName,
            FragmentGoal goal,
            TargetCpu targetCpu,
            String fallbackBody) {
        return goalTemplate(sigName, goal, targetCpu, () -> fallbackBody);
    }

    private static AsmFragmentTemplate goalOrTemplate(
            String sigName,
            FragmentGoal goal,
            String body,
            TargetCpu targetCpu) {
        return goal == null ? template(sigName, body, targetCpu) : goalTemplate(sigName, goal, targetCpu, body);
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

        if (!(leftExpr instanceof AsmFragmentSignatureExpr.Variable leftVar)) {
            if ((cmpBranch == AsmFragmentGeneratorCompareBranch.EQ || cmpBranch == AsmFragmentGeneratorCompareBranch.NEQ)
                    && rightExpr instanceof AsmFragmentSignatureExpr.Variable rightVar
                    && AsmFragmentGeneratorLocation.fromSignatureVar(rightVar.getName()) == AsmFragmentGeneratorLocation.REG_A) {
                AsmFragmentSemanticAccess leftOp = resolveSemanticAccess(leftExpr);
                if (leftOp == null) return null;
                String body = generateUnsignedCompareBool(
                        AsmFragmentGeneratorLocation.REG_A,
                        rightVar.getName(),
                        cmpBranch,
                        leftOp,
                        targetCpu);
                return template(sigName, body, targetCpu);
            }
            return null;
        }

        String leftName = leftVar.getName();
        AsmFragmentGeneratorLocation leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
        if (leftLoc == null) return null;

        AsmFragmentSemanticAccess rightOp = resolveSemanticAccess(rightExpr);
        if (rightOp == null) return null;

        boolean signedLeft = leftName.startsWith("vbs");
        String body = signedLeft
                ? generateSignedCompareBool(leftLoc, cmpBranch, rightOp)
                : generateUnsignedCompareBool(leftLoc, leftName, cmpBranch, rightOp, targetCpu);
        FragmentGoal goal = new FragmentGoalBuilder(targetCpu).buildCompareBoolAssignmentGoal(dst, binaryExpr);
        if (goal != null) {
            return goalTemplate(sigName, goal, targetCpu, () -> body);
        }
        return template(sigName, body, targetCpu);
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

        if ((leftLoc == AsmFragmentGeneratorLocation.REG_X
                || leftLoc == AsmFragmentGeneratorLocation.REG_Y
                || leftLoc == AsmFragmentGeneratorLocation.REG_Z)
                && rightOperand != null) {
            String cmpMnemonic = switch (leftLoc) {
                case REG_X -> "cpx";
                case REG_Y -> "cpy";
                case REG_Z -> "cpz";
                default -> null;
            };
            if (cmpMnemonic == null) return null;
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
        if (operand == null) return null;
        String direct = operand.formatAsmOperand();
        if (direct != null) return direct;
        if (!operand.preamble.getOps().isEmpty()) return null;
        return switch (operand.location) {
            case IDX_CONST_X -> "{" + operand.binding + "},x";
            case IDX_CONST_Y -> "{" + operand.binding + "},y";
            case IDX_ZP_Y -> "({" + operand.binding + "}),y";
            case IDX_ZP_Z -> "({" + operand.binding + "}),z";
            default -> null;
        };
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
        int byteExtractOffset = getByteExtractOffset(operator);

        if (operandExpr instanceof AsmFragmentSignatureExpr.Unary innerUnary) {
            OperatorUnary innerOp = innerUnary.getOperator();
            if (innerOp == Operators.CAST_BYTE || innerOp == Operators.CAST_SBYTE) {
                AsmFragmentSignatureExpr castOperand = innerUnary.getOperand();
                if (castOperand instanceof AsmFragmentSignatureExpr.Variable innerVar) {
                    if (isByteVar(innerVar.getName())) {
                        operandExpr = castOperand;
                    }
                } else if (castOperand instanceof AsmFragmentSignatureExpr.Unary nestedUnary
                        && getByteExtractOffset(nestedUnary.getOperator()) >= 0) {
                    operandExpr = castOperand;
                }
            }
        }

        String dstName = dst.getName();
        if (!isByteVar(dstName)) return null;
        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        String dstBinding = extractBinding(dstName);
        if (dstLoc == null) return null;
        CpuTarget cpuTarget = CpuTargetRegistry.of(targetCpu);
        FragmentGoal goal = new FragmentGoalBuilder(targetCpu).buildByteUnaryGoal(dst, unaryExpr);

        if (!(operandExpr instanceof AsmFragmentSignatureExpr.Variable operandVar)) {
            if (operator == Operators.POS
                    || operator == Operators.CAST_BYTE
                    || operator == Operators.CAST_SBYTE
                    || byteExtractOffset == 0) {
                String graphBody = generateByteAssignBodyViaGraph(dstLoc, dstBinding, operandExpr, targetCpu, cpuTarget);
                return goalOrTemplate(sigName, goal, graphBody, targetCpu);
            } else if (byteExtractOffset > 0) {
                String graphBody = generateByteAssignBodyViaGraph(dstLoc, dstBinding, unaryExpr, targetCpu, cpuTarget);
                return goalOrTemplate(sigName, goal, graphBody, targetCpu);
            } else if (operator == Operators.BOOL_NOT) {
                AsmFragmentSignatureExpr.Number constFF = new AsmFragmentSignatureExpr.Number(
                        new ConstantInteger(0xffL, SymbolType.BYTE));
                String graphBody = generateByteAluBodyViaGraphForDst(
                        AsmFragmentGeneratorAluOp.BXOR,
                        operandExpr,
                        constFF,
                        dstLoc,
                        dstBinding,
                        cpuTarget,
                        targetCpu);
                return goalOrTemplate(sigName, goal, graphBody, targetCpu);
            } else if (operator == Operators.NEG && dstLoc == AsmFragmentGeneratorLocation.REG_A) {
                AsmFragmentSignatureExpr.Number zero = new AsmFragmentSignatureExpr.Number(
                        new ConstantInteger(0L, SymbolType.BYTE));
                String graphBody = generateByteAluBodyViaGraphForDst(
                        AsmFragmentGeneratorAluOp.MINUS,
                        zero,
                        operandExpr,
                        dstLoc,
                        dstBinding,
                        cpuTarget,
                        targetCpu);
                return goalOrTemplate(sigName, goal, graphBody, targetCpu);
            }
            String unaryBody = computeUnaryExprInA(unaryExpr, cpuTarget, targetCpu);
            if (unaryBody == null) return null;
            String trimmedUnary = unaryBody.trim();
            if (dstLoc == AsmFragmentGeneratorLocation.REG_A) {
                return goalOrTemplate(sigName, goal, trimmedUnary, targetCpu);
            }
            String storeStr = buildStoreFromAString(dstLoc, dstBinding, cpuTarget);
            if (storeStr == null) return null;
            String body2 = trimmedUnary.isEmpty() ? storeStr : trimmedUnary + "\n" + storeStr;
            return goalOrTemplate(sigName, goal, body2, targetCpu);
        }

        String operandName = operandVar.getName();
        AsmFragmentGeneratorLocation operandLoc = AsmFragmentGeneratorLocation.fromSignatureVar(operandName);
        String operandBinding = extractBinding(operandName);

        if (!isByteVar(operandName)) {
            if (byteExtractOffset >= 0) {
                String body = generateByteAssignBodyViaGraph(dstLoc, dstBinding, unaryExpr, targetCpu, cpuTarget);
                if (body != null) {
                    return goalOrTemplate(sigName, goal, body, targetCpu);
                }
                body = tryGenerateDirectMultiByteByteExtract(dstLoc, dstBinding, operandName, byteExtractOffset, cpuTarget);
                if (body != null) {
                    return goalOrTemplate(sigName, goal, body, targetCpu);
                }
            }
            if (operator == Operators.CAST_BYTE || operator == Operators.CAST_SBYTE) {
                AsmFragmentSignatureExpr lowByteExpr = new AsmFragmentSignatureExpr.Unary(Operators.BYTE0, operandExpr);
                String body = generateByteAssignBodyViaGraph(dstLoc, dstBinding, lowByteExpr, targetCpu, cpuTarget);
                if (body != null) {
                    return goalOrTemplate(sigName, goal, body, targetCpu);
                }
            }
            return null;
        }

        if (operandLoc == null) return null;

        String body = null;

        if (operator == Operators.INCREMENT) {
            body = generateByteIncDecBodyViaOps(dstLoc, dstBinding, operandLoc, operandBinding,
                    true, operandExpr, targetCpu, cpuTarget);
        } else if (operator == Operators.DECREMENT) {
            body = generateByteIncDecBodyViaOps(dstLoc, dstBinding, operandLoc, operandBinding,
                    false, operandExpr, targetCpu, cpuTarget);
        } else if (operator == Operators.BOOL_NOT) {
            AsmFragmentSignatureExpr.Number constFF = new AsmFragmentSignatureExpr.Number(
                    new ConstantInteger(0xffL, SymbolType.BYTE));
            body = generateByteAluBodyViaGraphForDst(
                    AsmFragmentGeneratorAluOp.BXOR,
                    operandExpr,
                    constFF,
                    dstLoc, dstBinding, cpuTarget, targetCpu);
        } else if (operator == Operators.NEG) {
            if (dstLoc == AsmFragmentGeneratorLocation.REG_A) {
                AsmFragmentSignatureExpr.Number zero = new AsmFragmentSignatureExpr.Number(
                        new ConstantInteger(0L, SymbolType.BYTE));
                body = generateByteAluBodyViaGraphForDst(
                        AsmFragmentGeneratorAluOp.MINUS,
                        zero,
                        operandExpr,
                        dstLoc,
                        dstBinding,
                        cpuTarget,
                        targetCpu);
            } else {
                body = generateByteNeg(dstLoc, dstBinding, operandLoc, operandBinding);
            }
        } else if (byteExtractOffset == 0
                || operator == Operators.POS
                || operator == Operators.CAST_BYTE || operator == Operators.CAST_SBYTE) {
            body = generateByteAssignBodyViaGraph(dstLoc, dstBinding, operandExpr,
                    targetCpu, cpuTarget);
        }

        return goalOrTemplate(sigName, goal, body, targetCpu);
    }

    static String generateByteIncDecBodyViaOps(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation operandLoc, String operandBinding,
            boolean isIncrement,
            CpuTarget cpuTarget) {
        return generateByteIncDecBodyViaOps(
                dstLoc,
                dstBinding,
                operandLoc,
                operandBinding,
                isIncrement,
                null,
                TargetCpu.MOS6502,
                cpuTarget);
    }

    private static String tryGenerateDirectMultiByteByteExtract(
            AsmFragmentGeneratorLocation dstLoc,
            String dstBinding,
            String operandName,
            int byteExtractOffset,
            CpuTarget cpuTarget) {
        if (byteExtractOffset < 0) return null;
        AsmFragmentGeneratorLocation operandLoc = AsmFragmentGeneratorLocation.fromSignatureVar(operandName);
        String operandBinding = extractBinding(operandName);
        if (operandLoc == null || operandBinding == null) return null;

        String operandAsm = switch (operandLoc) {
            case MEMORY, ZEROPAGE -> memRef(operandBinding, byteExtractOffset);
            case CONSTANT -> constByteImm(operandBinding, byteExtractOffset);
            default -> null;
        };
        if (operandAsm == null) return null;

        return switch (dstLoc) {
            case REG_A -> "lda " + operandAsm;
            case REG_X -> "ldx " + operandAsm;
            case REG_Y -> "ldy " + operandAsm;
            case REG_Z -> "ldz " + operandAsm;
            case MEMORY, ZEROPAGE -> {
                String store = buildStoreFromAString(dstLoc, dstBinding, cpuTarget);
                yield store == null ? null : "lda " + operandAsm + "\n" + store;
            }
            default -> null;
        };
    }

    static String generateByteIncDecBodyViaOps(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation operandLoc, String operandBinding,
            boolean isIncrement,
            AsmFragmentSignatureExpr operandExpr,
            TargetCpu targetCpu,
            CpuTarget cpuTarget) {

        // Keep the graph-backed route to register destinations, but preserve the
        // historical memory/zp spellings for cross-location stores.
        boolean safeGraphDestination = dstLoc == AsmFragmentGeneratorLocation.REG_A
                || dstLoc == AsmFragmentGeneratorLocation.REG_X
                || dstLoc == AsmFragmentGeneratorLocation.REG_Y
                || dstLoc == AsmFragmentGeneratorLocation.REG_Z;
        if (operandExpr != null) {
            String graphBody = generateByteIncDecBodyViaGraph(dstLoc, dstBinding, operandExpr, isIncrement, targetCpu, cpuTarget);
            if (safeGraphDestination && graphBody != null) return graphBody;
        }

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

    private static String generateByteIncDecBodyViaGraph(
            AsmFragmentGeneratorLocation dstLoc,
            String dstBinding,
            AsmFragmentSignatureExpr operandExpr,
            boolean isIncrement,
            TargetCpu targetCpu,
            CpuTarget cpuTarget) {
        AsmFragmentSignatureExpr.Number one = new AsmFragmentSignatureExpr.Number(new ConstantInteger(1L, SymbolType.BYTE));
        return generateByteAluBodyViaGraphForDst(
                isIncrement ? AsmFragmentGeneratorAluOp.PLUS : AsmFragmentGeneratorAluOp.MINUS,
                operandExpr,
                one,
                dstLoc,
                dstBinding,
                cpuTarget,
                targetCpu);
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
            if (dstLoc == AsmFragmentGeneratorLocation.REG_Z) return isIncrement ? "inz" : "dez";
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
            } else if (operandLoc == AsmFragmentGeneratorLocation.REG_Z) {
                storePrefix = "stz {" + dstBinding + "}";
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
        } else if (dstLoc == AsmFragmentGeneratorLocation.REG_Z) {
            lines.add("taz");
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


    private static String generateByteNeg(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation operandLoc, String operandBinding) {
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
        FragmentGoal goal = new FragmentGoalBuilder(targetCpu).buildByteShiftGoal(dst, binaryExpr);

        // Phase 4 extension: handle DerefIdx / DerefSimple as the shift source.
        // Pattern: vbuaa = <indexed-byte-source> SHIFT N
        if (!(leftExpr instanceof AsmFragmentSignatureExpr.Variable)) {
            String dstName2 = dst.getName();
            if (!isByteVar(dstName2)) return null;
            AsmFragmentGeneratorLocation dstLoc2 = AsmFragmentGeneratorLocation.fromSignatureVar(dstName2);
            // Only support dst=REG_A (shift always ends in accumulator)
            if (dstLoc2 != AsmFragmentGeneratorLocation.REG_A) return null;
            // Only constant shift count supported here
            if (!(rightExpr instanceof AsmFragmentSignatureExpr.Number rightNumber)) return null;
            String numStr2 = rightNumber.getName();
            int shiftCount2;
            try {
                shiftCount2 = Integer.parseInt(numStr2);
            } catch (NumberFormatException e) {
                return null;
            }
            boolean isLeftShift2 = (operator == Operators.SHIFT_LEFT);
            boolean isSignedRightShift2 = dstName2.startsWith("vbs") && !isLeftShift2;
            String indexedWordRor2Body = tryGenerateIndexedWordRightShiftLowByte(leftExpr, operator, shiftCount2);
            if (indexedWordRor2Body != null) {
                return template(sigName, indexedWordRor2Body, targetCpu);
            }
            if (!isSignedRightShift2 && shiftCount2 > 0 && shiftCount2 <= 7) {
                boolean simpleIndexedByteSource = isSimpleIndexedByteShiftSource(leftExpr);
                String graphLoadBody = generateByteAssignBodyViaGraph(
                        AsmFragmentGeneratorLocation.REG_A,
                        null,
                        leftExpr,
                        targetCpu,
                        CpuTargetRegistry.of(targetCpu));
                if (!simpleIndexedByteSource && graphLoadBody != null) {
                    String shiftBody = generateAccumulatorShift(isLeftShift2, false, shiftCount2);
                    if (shiftBody != null) {
                        return goalOrTemplate(sigName, goal, graphLoadBody + "\n" + shiftBody, targetCpu);
                    }
                }
            }
            // Only handle DerefIdx with a BYTE pointer (pb prefix).
            if (leftExpr instanceof AsmFragmentSignatureExpr.DerefIdx) {
                AsmFragmentSignatureExpr ptrExpr = ((AsmFragmentSignatureExpr.DerefIdx) leftExpr).getPointer();
                if (!(ptrExpr instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
                String ptrVarName = ptrVar.getName();
                if (!ptrVarName.startsWith("pb")) return null;
            }
            AsmFragmentSemanticAccess srcOp = resolveSemanticAccess(leftExpr);
            if (srcOp == null) return null;
            MicroOps loadOps = AsmFragmentIndexedDerefOps.buildLoadToAOps(srcOp);
            if (loadOps == null) return null;
            String loadStr = CpuTargetRegistry.of(targetCpu).lowerAll(loadOps).toAsmBody();
            if (shiftCount2 == 0) return goalOrTemplate(sigName, goal, loadStr, targetCpu);
            String shiftBody2 = generateAccumulatorShift(isLeftShift2, false, shiftCount2);
            if (shiftBody2 == null) return null;
            return goalOrTemplate(sigName, goal, loadStr + "\n" + shiftBody2, targetCpu);
        }

        // Left operand (the value being shifted) must be a variable
        String dstName = dst.getName();
        AsmFragmentSignatureExpr.Variable leftVar = (AsmFragmentSignatureExpr.Variable) leftExpr;
        String leftName = leftVar.getName();

        if (!isByteVar(dstName) || !isByteVar(leftName)) return null;

        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        AsmFragmentGeneratorLocation leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
        if (dstLoc == null || leftLoc == null) return null;

        boolean isSigned = leftName.startsWith("vbs");
        boolean isSignedRightShift = isSigned && !isLeft;

        // Right operand: constant (Number) or variable shift count
        if (rightExpr instanceof AsmFragmentSignatureExpr.Number rightNumber) {
            String numStr = rightNumber.getName();
            int shiftCount;
            try {
                shiftCount = Integer.parseInt(numStr);
            } catch (NumberFormatException e) {
                return null;
            }

            if (!isSignedRightShift
                    && shouldUseGraphUnsignedShift(dstLoc, leftLoc, shiftCount)) {
                ShiftOp shiftOp = isLeft ? ShiftOp.ASL : ShiftOp.LSR;
                String graphBody = generateByteShiftBodyViaGraphForDst(
                        leftVar,
                        shiftOp,
                        shiftCount,
                        dstLoc,
                        extractBinding(dstName),
                        targetCpu);
                if (graphBody != null) {
                    return goalOrTemplate(sigName, goal, graphBody, targetCpu);
                }
            }

            String body = generateByteConstantShift(dstLoc, extractBinding(dstName), leftLoc, leftName, isLeft, isSignedRightShift, shiftCount);
            return goalOrTemplate(sigName, goal, body, targetCpu);
        }

        if (rightExpr instanceof AsmFragmentSignatureExpr.Variable rightVar) {
            String rightName = rightVar.getName();
            AsmFragmentGeneratorLocation rightLoc = AsmFragmentGeneratorLocation.fromSignatureVar(rightName);
            if (rightLoc == null) return null;
            String body = generateByteVariableShift(dstLoc, leftLoc, leftName, rightLoc, isLeft, isSignedRightShift);
            return goalOrTemplate(sigName, goal, body, targetCpu);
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

    private static boolean shouldUseGraphUnsignedShift(
            AsmFragmentGeneratorLocation dstLoc,
            AsmFragmentGeneratorLocation leftLoc,
            int shiftCount) {
        if (shiftCount <= MAX_GRAPH_UNSIGNED_SHIFT_CHAIN) return true;
        return dstLoc == AsmFragmentGeneratorLocation.REG_A
                && leftLoc == AsmFragmentGeneratorLocation.REG_A
                && shiftCount <= 7;
    }


    /**
     * Generate repeated shift instructions for a value that has just been loaded into A.
     *
     * <p>Kept separate from {@link #generateAccumulatorShift(boolean, boolean, int)} because the
     * hand-coded corpus expects the straightforward repeated-ASL/LSR form for indexed-load-based
     * shifts, even for counts where the plain accumulator family uses reverse+mask templates.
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

    private static boolean isSimpleIndexedByteShiftSource(AsmFragmentSignatureExpr leftExpr) {
        if (leftExpr instanceof AsmFragmentSignatureExpr.DerefSimple deref) {
            return deref.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar
                    && ptrVar.getName() != null
                    && ptrVar.getName().startsWith("pb");
        }
        if (leftExpr instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx) {
            if (!(derefIdx.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return false;
            String ptrVarName = ptrVar.getName();
            if (ptrVarName == null || !ptrVarName.startsWith("pb")) return false;
            return derefIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable
                    || derefIdx.getIndex() instanceof AsmFragmentSignatureExpr.Number;
        }
        return false;
    }

    private static String tryGenerateIndexedWordRightShiftLowByte(
            AsmFragmentSignatureExpr leftExpr,
            OperatorBinary operator,
            int shiftCount) {
        if (operator != Operators.SHIFT_RIGHT || shiftCount != 2) return null;
        if (!(leftExpr instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx)) return null;
        if (!(derefIdx.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        String ptrVarName = ptrVar.getName();
        if (ptrVarName == null || !ptrVarName.startsWith("pw")) return null;
        if (!(derefIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable indexVar)) return null;
        String indexName = indexVar.getName();
        String binding = extractBinding(ptrVarName);
        if (binding == null) return null;
        String suffix;
        if ("vbuxx".equals(indexName)) {
            suffix = ",x";
        } else if ("vbuyy".equals(indexName)) {
            suffix = ",y";
        } else {
            return null;
        }
        return "clc\n"
                + "lda {" + binding + "}+1" + suffix + "\n"
                + "ror\n"
                + "sta $ff\n"
                + "lda {" + binding + "}" + suffix + "\n"
                + "ror\n"
                + "sta $fe\n"
                + "clc\n"
                + "ror $ff\n"
                + "lda $fe\n"
                + "ror";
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

        // Cannot store into a constant.
        if (dstLoc == AsmFragmentGeneratorLocation.CONSTANT) return null;
        if (!isByteAssignLocation(dstLoc)) return null;

        String srcBinding = extractBinding(srcName);
        String dstBinding = extractBinding(dstName);

        CpuTarget cpuTarget = CpuTargetRegistry.of(targetCpu);
        FragmentGoalBuilder goalBuilder = new FragmentGoalBuilder(targetCpu);

        if (!isByteVar(srcName)) {
            Integer srcWidth = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(srcName);
            if (srcWidth == null || srcWidth <= 1) return null;
            if (srcLoc != AsmFragmentGeneratorLocation.MEMORY
                    && srcLoc != AsmFragmentGeneratorLocation.ZEROPAGE
                    && srcLoc != AsmFragmentGeneratorLocation.CONSTANT) return null;

            AsmFragmentSignatureExpr lowByteExpr = new AsmFragmentSignatureExpr.Unary(Operators.BYTE0, src);
            FragmentGoal goal = goalBuilder.buildByteAssignGoal(dst, lowByteExpr);
            if (goal != null) {
                return goalTemplate(sigName, goal, targetCpu,
                        () -> generateByteAssignBodyViaGraph(dstLoc, dstBinding, lowByteExpr, targetCpu, cpuTarget));
            }
            String body = generateByteAssignBodyViaGraph(dstLoc, dstBinding, lowByteExpr, targetCpu, cpuTarget);
            return template(sigName, body, targetCpu);
        }

        // Only handle the basic locations for Phase 1.
        if (!isByteAssignLocation(srcLoc)) return null;

        // Foundation path: graph synthesis for byte-assign (Phase 1).
        FragmentGoal goal = goalBuilder.buildByteAssignGoal(dst, src);
        if (goal != null) {
            return goalTemplate(sigName, goal, targetCpu,
                    () -> generateByteAssignBodyViaGraph(
                            dstLoc, dstBinding, srcLoc, srcBinding,
                            targetCpu,
                            cpuTarget));
        }
        String body = generateByteAssignBodyViaGraph(
                dstLoc, dstBinding, srcLoc, srcBinding,
                targetCpu,
                cpuTarget);

        return template(sigName, body, targetCpu);
    }

}

