package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.CpuTarget;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchLayout;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentEdge;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceSetFactory;
import dk.camelot64.kickc.fragment.synthesis.graph.ShiftOp;
import dk.camelot64.kickc.fragment.synthesis.graph.ValueSlot;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.values.ConstantInteger;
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
        AsmFragmentTemplate hybridAlu = tryGenerateNestedIndexedByteAluAssignment(lValue, binaryExpr, sigName, targetCpu);
        if (hybridAlu != null) return hybridAlu;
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
        return body == null ? null : AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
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
        int byteExtractOffset = getByteExtractOffset(operator);

        // Strip transparent same-width byte casts from the operand.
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

        // If operand is not a simple variable (Phase-7 DerefIdx/DerefSimple),
        // compute the unary result in A via the general path, then store to dst.
        if (!(operandExpr instanceof AsmFragmentSignatureExpr.Variable)) {
            if (operator == Operators.POS
                    || operator == Operators.CAST_BYTE
                    || operator == Operators.CAST_SBYTE
                    || byteExtractOffset == 0) {
                String graphBody = generateByteAssignBodyViaGraph(dstLoc, dstBinding, operandExpr, targetCpu, cpuTarget);
                return graphBody == null ? null : AsmFragmentSolutionLowerer.template(sigName, graphBody, targetCpu);
            } else if (byteExtractOffset > 0) {
                String graphBody = generateByteAssignBodyViaGraph(dstLoc, dstBinding, unaryExpr, targetCpu, cpuTarget);
                return graphBody == null ? null : AsmFragmentSolutionLowerer.template(sigName, graphBody, targetCpu);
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
                return graphBody == null ? null : AsmFragmentSolutionLowerer.template(sigName, graphBody, targetCpu);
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
                return graphBody == null ? null : AsmFragmentSolutionLowerer.template(sigName, graphBody, targetCpu);
            }
            String unaryBody = computeUnaryExprInA(unaryExpr, cpuTarget, targetCpu);
            if (unaryBody == null) return null;
            String trimmedUnary = unaryBody.trim();
            if (dstLoc == AsmFragmentGeneratorLocation.REG_A) {
                return AsmFragmentSolutionLowerer.template(sigName, trimmedUnary, targetCpu);
            }
            String storeStr = buildStoreFromAString(dstLoc, dstBinding, cpuTarget);
            if (storeStr == null) return null;
            String body2 = trimmedUnary.isEmpty() ? storeStr : trimmedUnary + "\n" + storeStr;
            return AsmFragmentSolutionLowerer.template(sigName, body2, targetCpu);
        }

        String operandName = ((AsmFragmentSignatureExpr.Variable) operandExpr).getName();
        AsmFragmentGeneratorLocation operandLoc = AsmFragmentGeneratorLocation.fromSignatureVar(operandName);
        String operandBinding = extractBinding(operandName);

        if (!isByteVar(operandName)) {
            if (byteExtractOffset >= 0) {
                String body = generateByteAssignBodyViaGraph(dstLoc, dstBinding, unaryExpr, targetCpu, cpuTarget);
                if (body != null) {
                    return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
                }
                body = tryGenerateDirectMultiByteByteExtract(dstLoc, dstBinding, operandName, byteExtractOffset, cpuTarget);
                if (body != null) {
                    return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
                }
            }
            if (operator == Operators.CAST_BYTE || operator == Operators.CAST_SBYTE) {
                AsmFragmentSignatureExpr lowByteExpr = new AsmFragmentSignatureExpr.Unary(Operators.BYTE0, operandExpr);
                String body = generateByteAssignBodyViaGraph(dstLoc, dstBinding, lowByteExpr, targetCpu, cpuTarget);
                if (body != null) {
                    return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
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
                body = generateByteNeg(dstLoc, dstBinding, operandLoc, operandBinding, cpuTarget);
            }
        } else if (byteExtractOffset == 0
                || operator == Operators.POS
                || operator == Operators.CAST_BYTE || operator == Operators.CAST_SBYTE) {
            // Identity / transparent cast / BYTE0(byte): copy operand to dst
            body = generateByteAssignBodyViaGraph(dstLoc, dstBinding, operandExpr,
                    targetCpu, cpuTarget);
        }

        if (body == null) return null;
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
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

        // Expand ASTAR destination set to include MEMORY/ZEROPAGE so the graph solver
        // can discover optimal in-place patterns (inc {m1}, stx {m1}; inc {m1}, etc.)
        // via the new addIncDecMem edges in FragmentEdgeProvider.
        boolean safeGraphDestination = dstLoc == AsmFragmentGeneratorLocation.REG_A
                || dstLoc == AsmFragmentGeneratorLocation.REG_X
                || dstLoc == AsmFragmentGeneratorLocation.REG_Y
                || dstLoc == AsmFragmentGeneratorLocation.MEMORY
                || dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE;
        if (safeGraphDestination && operandExpr != null) {
            String graphBody = generateByteIncDecBodyViaGraph(dstLoc, dstBinding, operandExpr, isIncrement, targetCpu, cpuTarget);
            if (graphBody != null) return graphBody;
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
            String numStr2 = ((AsmFragmentSignatureExpr.Number) rightExpr).getName();
            int shiftCount2;
            try {
                shiftCount2 = Integer.parseInt(numStr2);
            } catch (NumberFormatException e) {
                return null;
            }
            boolean isLeftShift2 = (operator == Operators.SHIFT_LEFT);
            boolean isSignedRightShift2 = dstName2.startsWith("vbs") && !isLeftShift2;
            if (!isSignedRightShift2 && shiftCount2 > 0 && shiftCount2 <= 7) {
                ShiftOp shiftOp = isLeftShift2 ? ShiftOp.ASL : ShiftOp.LSR;
                String graphBody = generateByteShiftBodyViaGraphForDst(
                        leftExpr,
                        shiftOp,
                        shiftCount2,
                        dstLoc2,
                        extractBinding(dstName2),
                        targetCpu);
                if (graphBody != null) {
                    return AsmFragmentSolutionLowerer.template(sigName, graphBody, targetCpu);
                }
            }
            // Only handle DerefIdx with a BYTE pointer (pb prefix).
            if (leftExpr instanceof AsmFragmentSignatureExpr.DerefIdx) {
                AsmFragmentSignatureExpr ptrExpr = ((AsmFragmentSignatureExpr.DerefIdx) leftExpr).getPointer();
                if (!(ptrExpr instanceof AsmFragmentSignatureExpr.Variable)) return null;
                String ptrVarName = ((AsmFragmentSignatureExpr.Variable) ptrExpr).getName();
                if (!ptrVarName.startsWith("pb")) return null;
            }
            AsmFragmentSemanticAccess srcOp = resolveSemanticAccess(leftExpr);
            if (srcOp == null) return null;
            MicroOps loadOps = AsmFragmentIndexedDerefOps.buildLoadToAOps(srcOp);
            if (loadOps == null) return null;
            String loadStr = CpuTargetRegistry.of(targetCpu).lowerAll(loadOps).toAsmBody();
            if (loadStr == null) return null;
            if (shiftCount2 == 0) return AsmFragmentSolutionLowerer.template(sigName, loadStr, targetCpu);
            String shiftBody2 = generateNaiveAccumulatorShift(isLeftShift2, shiftCount2);
            if (shiftBody2 == null) return null;
            return AsmFragmentSolutionLowerer.template(sigName, loadStr + "\n" + shiftBody2, targetCpu);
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

            if (!isSignedRightShift
                    && leftExpr instanceof AsmFragmentSignatureExpr.Variable leftVar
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
                    return AsmFragmentSolutionLowerer.template(sigName, graphBody, targetCpu);
                }
            }

            String body = generateByteConstantShift(dstLoc, extractBinding(dstName), leftLoc, leftName, isLeft, isSignedRightShift, shiftCount);
            if (body == null) return null;
            return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
        }

        if (rightExpr instanceof AsmFragmentSignatureExpr.Variable) {
            String rightName = ((AsmFragmentSignatureExpr.Variable) rightExpr).getName();
            AsmFragmentGeneratorLocation rightLoc = AsmFragmentGeneratorLocation.fromSignatureVar(rightName);
            if (rightLoc == null) return null;
            String body = generateByteVariableShift(dstLoc, leftLoc, leftName, rightLoc, isLeft, isSignedRightShift);
            if (body == null) return null;
            return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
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
                && shiftCount >= 5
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

        if (!isByteVar(srcName)) {
            Integer srcWidth = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(srcName);
            if (srcWidth == null || srcWidth <= 1) return null;
            if (srcLoc != AsmFragmentGeneratorLocation.MEMORY
                    && srcLoc != AsmFragmentGeneratorLocation.ZEROPAGE
                    && srcLoc != AsmFragmentGeneratorLocation.CONSTANT) return null;

            AsmFragmentSignatureExpr lowByteExpr = new AsmFragmentSignatureExpr.Unary(Operators.BYTE0, src);
            String body = generateByteAssignBodyViaGraph(dstLoc, dstBinding, lowByteExpr, targetCpu, cpuTarget);
            if (body == null) return null;
            return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
        }

        // Only handle the basic locations for Phase 1.
        if (!isByteAssignLocation(srcLoc)) return null;

        // Foundation path: graph synthesis for byte-assign (Phase 1).
        String body = generateByteAssignBodyViaGraph(
                dstLoc, dstBinding, srcLoc, srcBinding,
                targetCpu,
                cpuTarget);
        if (body == null) return null;

        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateNestedIndexedByteAluAssignment(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr,
            String sigName,
            TargetCpu targetCpu) {
        if (AsmFragmentGeneratorLocation.fromSignatureVar(dst.getName()) != AsmFragmentGeneratorLocation.REG_A) return null;

        AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(binaryExpr.getOperator());
        if (aluOp == null) return null;

        CpuTarget cpuTarget = CpuTargetRegistry.of(targetCpu);
        AsmFragmentSignatureExpr leftExpr = binaryExpr.getLeft();
        AsmFragmentSignatureExpr rightExpr = binaryExpr.getRight();

        if (aluOp == AsmFragmentGeneratorAluOp.BOR) {
            ComputedIndexedLoad leftLoad = matchComputedIndexedLoad(leftExpr);
            ComputedIndexedLoad rightLoad = matchComputedIndexedLoad(rightExpr);
            if (leftLoad != null && rightLoad != null
                    && leftLoad.outerLoc == AsmFragmentGeneratorLocation.CONSTANT
                    && rightLoad.outerLoc == AsmFragmentGeneratorLocation.CONSTANT) {
                String prepBody = solveTrivialRegisterPrep(ResourceNode.A, "aval", targetCpu, cpuTarget);
                if (prepBody == null) return null;
                MicroOps tailOps = MicroOps.builder(targetCpu.getCpu65xx())
                        .addAll(buildComputedIndexedLoadOps(leftLoad))
                        .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_0)))
                        .addAll(buildComputedIndexedLoadOps(rightLoad))
                        .add(new MicroOp.Ora(new Addr.ZpScratch(LegacyScratchSlots.TMP_0)))
                        .build();
                return toHybridTemplate(sigName, prepBody, tailOps, targetCpu, cpuTarget);
            }

            if (isRegisterA(leftExpr) && rightLoad != null && rightLoad.outerLoc == AsmFragmentGeneratorLocation.CONSTANT) {
                String prepBody = solveTrivialRegisterPrep(ResourceNode.A, "aval", targetCpu, cpuTarget);
                if (prepBody == null) return null;
                MicroOps tailOps = MicroOps.builder(targetCpu.getCpu65xx())
                        .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_0)))
                        .addAll(buildComputedIndexedLoadOps(rightLoad))
                        .add(new MicroOp.Ora(new Addr.ZpScratch(LegacyScratchSlots.TMP_0)))
                        .build();
                return toHybridTemplate(sigName, prepBody, tailOps, targetCpu, cpuTarget);
            }

            if (leftExpr instanceof AsmFragmentSignatureExpr.Variable leftVar
                    && rightLoad != null
                    && rightLoad.outerLoc == AsmFragmentGeneratorLocation.CONSTANT) {
                AsmFragmentGeneratorLocation leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftVar.getName());
                String leftBinding = extractBinding(leftVar.getName());
                if (leftLoc == AsmFragmentGeneratorLocation.ZEROPAGE && leftBinding != null) {
                    String prepBody = solveTrivialRegisterPrep(ResourceNode.Y, "yval", targetCpu, cpuTarget);
                    if (prepBody == null) return null;
                    MicroOps tailOps = MicroOps.builder(targetCpu.getCpu65xx())
                            .addAll(buildComputedIndexedLoadOps(rightLoad))
                            .add(new MicroOp.Ora(new Addr.Zp(leftBinding)))
                            .build();
                    return toHybridTemplate(sigName, prepBody, tailOps, targetCpu, cpuTarget);
                }
            }
        }

        if (aluOp == AsmFragmentGeneratorAluOp.BAND) {
            ComputedIndexedLoad leftLoad = matchComputedIndexedLoad(leftExpr);
            if (leftLoad != null && rightExpr instanceof AsmFragmentSignatureExpr.Variable rightVar) {
                String rightName = rightVar.getName();
                if (AsmFragmentGeneratorLocation.fromSignatureVar(rightName) == AsmFragmentGeneratorLocation.CONSTANT) {
                    String immBinding = extractBinding(rightName);
                    if (immBinding == null) return null;
                    String prepBody = solveTrivialRegisterPrep(
                            leftLoad.innerIndexLoc == AsmFragmentGeneratorLocation.REG_Y ? ResourceNode.Y : ResourceNode.A,
                            leftLoad.innerIndexLoc == AsmFragmentGeneratorLocation.REG_Y ? "yval" : "aval",
                            targetCpu,
                            cpuTarget);
                    if (prepBody == null) return null;
                    MicroOps tailOps = MicroOps.builder(targetCpu.getCpu65xx())
                            .addAll(buildComputedIndexedLoadOps(leftLoad))
                            .add(new MicroOp.And(Addr.imm("#{" + immBinding + "}")))
                            .build();
                    return toHybridTemplate(sigName, prepBody, tailOps, targetCpu, cpuTarget);
                }
            }

            if (isRegisterA(leftExpr)) {
                NestedQDerefConst nestedQDeref = matchNestedQDerefConst(rightExpr);
                if (nestedQDeref != null) {
                    String prepBody = solveTrivialRegisterPrep(ResourceNode.A, "aval", targetCpu, cpuTarget);
                    if (prepBody == null) return null;
                    MicroOps tailOps = MicroOps.builder(targetCpu.getCpu65xx())
                            .addAll(buildNestedQDerefConstPointerOps(nestedQDeref))
                            .add(new MicroOp.And(new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                            .build();
                    return toHybridTemplate(sigName, prepBody, tailOps, targetCpu, cpuTarget);
                }
            }
        }

        if (aluOp == AsmFragmentGeneratorAluOp.BXOR) {
            NestedQDerefConst nestedQDeref = matchNestedQDerefConst(leftExpr);
            if (nestedQDeref != null && rightExpr instanceof AsmFragmentSignatureExpr.Variable rightVar) {
                String rightName = rightVar.getName();
                if (AsmFragmentGeneratorLocation.fromSignatureVar(rightName) == AsmFragmentGeneratorLocation.CONSTANT) {
                    String immBinding = extractBinding(rightName);
                    if (immBinding == null) return null;
                    String prepBody = solveTrivialRegisterPrep(ResourceNode.A, "aval", targetCpu, cpuTarget);
                    if (prepBody == null) return null;
                    MicroOps tailOps = MicroOps.builder(targetCpu.getCpu65xx())
                            .addAll(buildNestedQDerefConstLoadOps(nestedQDeref))
                            .add(new MicroOp.Eor(Addr.imm("#{" + immBinding + "}")))
                            .build();
                    return toHybridTemplate(sigName, prepBody, tailOps, targetCpu, cpuTarget);
                }
            }
        }

        if (aluOp == AsmFragmentGeneratorAluOp.PLUS) {
            ComputedIndexedLoad leftLoad = matchComputedIndexedLoad(leftExpr);
            ComputedIndexedLoad rightLoad = matchComputedIndexedLoad(rightExpr);

            if (leftLoad != null && rightLoad != null
                    && leftLoad.outerLoc == AsmFragmentGeneratorLocation.ZEROPAGE
                    && rightLoad.outerLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
                String prepBody = solveTrivialRegisterPrep(ResourceNode.Y, "yval", targetCpu, cpuTarget);
                if (prepBody == null) return null;
                MicroOps tailOps = MicroOps.builder(targetCpu.getCpu65xx())
                        .addAll(buildOuterIndexValueOps(rightLoad))
                        .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_0)))
                        .addAll(buildOuterIndexValueOps(leftLoad))
                        .add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y))
                        .add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(leftLoad.outerBinding)))
                        .add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_0)))
                        .add(new MicroOp.Clc())
                        .add(new MicroOp.Adc(new Addr.ZpIndY(rightLoad.outerBinding)))
                        .build();
                return toHybridTemplate(sigName, prepBody, tailOps, targetCpu, cpuTarget);
            }

            if (leftExpr instanceof AsmFragmentSignatureExpr.DerefIdx leftDirect
                    && isZpYLoad(leftDirect)
                    && rightLoad != null
                    && rightLoad.outerLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
                String leftBinding = extractBinding(((AsmFragmentSignatureExpr.Variable) leftDirect.getPointer()).getName());
                if (leftBinding == null) return null;
                String prepBody = solveTrivialRegisterPrep(ResourceNode.Y, "yval", targetCpu, cpuTarget);
                if (prepBody == null) return null;
                MicroOps tailOps = MicroOps.builder(targetCpu.getCpu65xx())
                        .add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(leftBinding)))
                        .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_0)))
                        .addAll(buildOuterIndexValueOps(rightLoad))
                        .add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y))
                        .add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(rightLoad.outerBinding)))
                        .add(new MicroOp.Clc())
                        .add(new MicroOp.Adc(new Addr.ZpScratch(LegacyScratchSlots.TMP_0)))
                        .build();
                return toHybridTemplate(sigName, prepBody, tailOps, targetCpu, cpuTarget);
            }
        }

        return null;
    }

    private static AsmFragmentTemplate toHybridTemplate(
            String sigName,
            String prepBody,
            MicroOps tailOps,
            TargetCpu targetCpu,
            CpuTarget cpuTarget) {
        recordChosenTailEdge(targetCpu, tailOps.getOps().toArray(new MicroOp[0]));
        String tailBody = cpuTarget.lowerAll(
                tailOps,
                ScratchLayout.fromSolution(tailOps, AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_TOP)).toAsmBody();
        String body = prepBody == null || prepBody.isEmpty() ? tailBody : prepBody + "\n" + tailBody;
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static String solveTrivialRegisterPrep(
            ResourceNode node,
            String binding,
            TargetCpu targetCpu,
            CpuTarget cpuTarget) {
        FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                node,
                null,
                new ValueSlot.Binding(binding),
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, cpuTarget);
        if (prepBody == null || !prepBody.isEmpty()) return null;
        return prepBody;
    }

    private static MicroOps buildComputedIndexedLoadOps(ComputedIndexedLoad load) {
        MicroOps.Builder ops = MicroOps.builder();
        ops.addAll(buildOuterIndexValueOps(load));
        if (load.outerLoc == AsmFragmentGeneratorLocation.CONSTANT) {
            ops.add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y))
                    .add(new MicroOp.Load(RegisterId.A, new Addr.AbsIdxY(load.outerBinding)));
        } else if (load.outerLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
            ops.add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y))
                    .add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(load.outerBinding)));
        } else {
            return null;
        }
        return ops.build();
    }

    private static MicroOps buildOuterIndexValueOps(ComputedIndexedLoad load) {
        MicroOps.Builder ops = MicroOps.builder();
        if (load.innerIndexLoc == AsmFragmentGeneratorLocation.CONSTANT) {
            ops.add(new MicroOp.LoadImm(RegisterId.Y, "#{" + load.innerIndexBinding + "}"));
        }
        ops.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(load.innerPointerBinding)));
        return ops.build();
    }

    private static MicroOps buildNestedQDerefConstPointerOps(NestedQDerefConst nestedQDeref) {
        return MicroOps.builder()
                .add(new MicroOp.Load(RegisterId.Y, new Addr.Abs(nestedQDeref.binding)))
                .add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.PTR_0)))
                .add(new MicroOp.Load(RegisterId.Y, new Addr.AbsOff(nestedQDeref.binding, 1)))
                .add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratchOff(LegacyScratchSlots.PTR_0, 1)))
                .add(new MicroOp.LoadImm(RegisterId.Y, "#0"))
                .build();
    }

    private static MicroOps buildNestedQDerefConstLoadOps(NestedQDerefConst nestedQDeref) {
        return MicroOps.builder()
                .addAll(buildNestedQDerefConstPointerOps(nestedQDeref))
                .add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                .build();
    }

    private static boolean isRegisterA(AsmFragmentSignatureExpr expr) {
        return expr instanceof AsmFragmentSignatureExpr.Variable var
                && AsmFragmentGeneratorLocation.fromSignatureVar(var.getName()) == AsmFragmentGeneratorLocation.REG_A;
    }

    private static boolean isZpYLoad(AsmFragmentSignatureExpr.DerefIdx expr) {
        return expr.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar
                && expr.getIndex() instanceof AsmFragmentSignatureExpr.Variable idxVar
                && AsmFragmentGeneratorLocation.fromSignatureVar(ptrVar.getName()) == AsmFragmentGeneratorLocation.ZEROPAGE
                && AsmFragmentGeneratorLocation.fromSignatureVar(idxVar.getName()) == AsmFragmentGeneratorLocation.REG_Y;
    }

    private static ComputedIndexedLoad matchComputedIndexedLoad(AsmFragmentSignatureExpr expr) {
        if (!(expr instanceof AsmFragmentSignatureExpr.DerefIdx outer)) return null;
        if (!(outer.getPointer() instanceof AsmFragmentSignatureExpr.Variable outerPtrVar)) return null;
        if (!(outer.getIndex() instanceof AsmFragmentSignatureExpr.DerefIdx inner)) return null;
        if (!(inner.getPointer() instanceof AsmFragmentSignatureExpr.Variable innerPtrVar)) return null;
        if (!(inner.getIndex() instanceof AsmFragmentSignatureExpr.Variable innerIdxVar)) return null;

        AsmFragmentGeneratorLocation outerLoc = AsmFragmentGeneratorLocation.fromSignatureVar(outerPtrVar.getName());
        AsmFragmentGeneratorLocation innerPtrLoc = AsmFragmentGeneratorLocation.fromSignatureVar(innerPtrVar.getName());
        AsmFragmentGeneratorLocation innerIdxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(innerIdxVar.getName());
        if (outerLoc != AsmFragmentGeneratorLocation.CONSTANT && outerLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (innerPtrLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (innerIdxLoc != AsmFragmentGeneratorLocation.CONSTANT && innerIdxLoc != AsmFragmentGeneratorLocation.REG_Y) return null;

        String outerBinding = extractBinding(outerPtrVar.getName());
        String innerPointerBinding = extractBinding(innerPtrVar.getName());
        String innerIndexBinding = extractBinding(innerIdxVar.getName());
        if (outerBinding == null || innerPointerBinding == null) return null;
        if (innerIdxLoc == AsmFragmentGeneratorLocation.CONSTANT && innerIndexBinding == null) return null;

        return new ComputedIndexedLoad(outerLoc, outerBinding, innerPointerBinding, innerIdxLoc, innerIndexBinding);
    }

    private static NestedQDerefConst matchNestedQDerefConst(AsmFragmentSignatureExpr expr) {
        if (!(expr instanceof AsmFragmentSignatureExpr.DerefSimple outer)) return null;
        if (!(outer.getPointer() instanceof AsmFragmentSignatureExpr.DerefSimple inner)) return null;
        if (!(inner.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!ptrVar.getName().startsWith("qb")) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrVar.getName()) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        String binding = extractBinding(ptrVar.getName());
        return binding == null ? null : new NestedQDerefConst(binding);
    }

    private static void recordChosenTailEdge(TargetCpu targetCpu, MicroOp... ops) {
        for (MicroOp op : ops) {
            if (op.info(targetCpu.getCpu65xx()) == null) return;
        }
        MicroOps microOps = MicroOps.of(targetCpu.getCpu65xx(), ops);
        FragmentAStarSolver.recordChosenDiagnosticEdge(new FragmentEdge(
                state -> true,
                state -> state,
                microOps));
    }

    private record ComputedIndexedLoad(
            AsmFragmentGeneratorLocation outerLoc,
            String outerBinding,
            String innerPointerBinding,
            AsmFragmentGeneratorLocation innerIndexLoc,
            String innerIndexBinding) {
    }

    private record NestedQDerefConst(String binding) {
    }
}

