package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceSet;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceSetFactory;
import dk.camelot64.kickc.fragment.synthesis.graph.ShiftOp;
import dk.camelot64.kickc.fragment.synthesis.graph.ValueSlot;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.OperatorCastPtr;
import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.OperatorUnary;
import dk.camelot64.kickc.model.operators.Operators;

import java.util.ArrayList;
import java.util.List;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator.extractBinding;
import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator.isByteAssignLocation;
import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator.isByteVar;

/**
 * Builds exact fragment goals directly from parsed assignment AST shapes.
 *
 * <p>Stage 8a uses this to let visitors choose the semantic problem class first,
 * then defer to the standard solve/lower path instead of hand-staging instruction
 * choreography inside the visitor itself.
 */
final class FragmentGoalBuilder {

    private final TargetCpu targetCpu;
    private final ResourceSet resources;

    FragmentGoalBuilder(TargetCpu targetCpu) {
        this.targetCpu = targetCpu;
        this.resources = ResourceSetFactory.from(targetCpu.getCpu65xx());
    }

    FragmentGoal buildByteAssignGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr srcExpr) {
        if (srcExpr == null) return null;
        ByteDestination destination = byteDestination(dst);
        if (destination == null) return null;
        return FragmentGoal.byteAssignExpr(
                destination.node(),
                destination.binding(),
                srcExpr,
                resources,
                targetCpu.getCpu65xx());
    }

    FragmentGoal buildByteLiteralAssignGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Number literalExpr) {
        if (literalExpr == null) return null;
        ByteDestination destination = byteDestination(dst);
        if (destination == null) return null;
        return FragmentGoal.byteAssignValue(
                destination.node(),
                destination.binding(),
                new ValueSlot.Const(literalExpr.getNumber().getInteger().intValue()),
                resources,
                targetCpu.getCpu65xx());
    }

    FragmentGoal buildByteUnaryGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Unary unaryExpr) {
        if (dst == null || unaryExpr == null) return null;
        ByteDestination destination = byteDestination(dst);
        if (destination == null) return null;

        OperatorUnary operator = unaryExpr.getOperator();
        if (operator == Operators.INCREMENT || operator == Operators.DECREMENT || operator == Operators.BOOL_NOT || operator == Operators.NEG) {
            AsmFragmentGeneratorAluOp aluOp = operator == Operators.INCREMENT
                    ? AsmFragmentGeneratorAluOp.PLUS
                    : operator == Operators.DECREMENT
                    ? AsmFragmentGeneratorAluOp.MINUS
                    : operator == Operators.BOOL_NOT
                    ? AsmFragmentGeneratorAluOp.BXOR
                    : AsmFragmentGeneratorAluOp.MINUS;
            AsmFragmentSignatureExpr leftExpr = operator == Operators.NEG
                    ? new AsmFragmentSignatureExpr.Number(new dk.camelot64.kickc.model.values.ConstantInteger(0L, dk.camelot64.kickc.model.types.SymbolType.BYTE))
                    : unaryExpr.getOperand();
            AsmFragmentSignatureExpr rightExpr;
            if (operator == Operators.BOOL_NOT) {
                rightExpr = new AsmFragmentSignatureExpr.Number(new dk.camelot64.kickc.model.values.ConstantInteger(0xffL, dk.camelot64.kickc.model.types.SymbolType.BYTE));
            } else if (operator == Operators.NEG) {
                rightExpr = unaryExpr.getOperand();
            } else {
                rightExpr = new AsmFragmentSignatureExpr.Number(new dk.camelot64.kickc.model.values.ConstantInteger(1L, dk.camelot64.kickc.model.types.SymbolType.BYTE));
            }
            dk.camelot64.kickc.fragment.synthesis.graph.AluOp graphAluOp = AsmFragmentGraphDirectGoals.toGraphAluOp(aluOp);
            if (graphAluOp == null) return null;
            return FragmentGoal.byteAluExpr(
                    destination.node(),
                    destination.binding(),
                    graphAluOp,
                    leftExpr,
                    rightExpr,
                    resources,
                    targetCpu.getCpu65xx());
        }

        if (operator == Operators.POS
                || operator == Operators.CAST_BYTE
                || operator == Operators.CAST_SBYTE
                || operator == Operators.BYTE0
                || operator == Operators.BYTE1
                || operator == Operators.BYTE2
                || operator == Operators.BYTE3) {
            return FragmentGoal.byteAssignExpr(
                    destination.node(),
                    destination.binding(),
                    unaryExpr.getOperand(),
                    resources,
                    targetCpu.getCpu65xx());
        }

        if (operator == Operators.CAST_BOOL || operator == Operators.LOGIC_NOT) {
            ValueSlot operand = FragmentGoal.valueSlotFromExpr(unaryExpr.getOperand());
            if (operand instanceof ValueSlot.Unknown) return null;
            ValueSlot.CompareResult boolValue = new ValueSlot.CompareResult(
                    operator == Operators.LOGIC_NOT ? "EQ" : "NEQ",
                    operand,
                    new ValueSlot.Const(0),
                    false);
            return FragmentGoal.byteAssignValue(
                    destination.node(),
                    destination.binding(),
                    boolValue,
                    resources,
                    targetCpu.getCpu65xx());
        }

        return null;
    }

    FragmentGoal buildByteShiftGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr) {
        if (dst == null || binaryExpr == null) return null;
        ByteDestination destination = byteDestination(dst);
        if (destination == null) return null;

        OperatorBinary operator = binaryExpr.getOperator();
        String asmOp = operator.getAsmOperator();
        ShiftOp shiftOp = switch (asmOp) {
            case "_rol_" -> ShiftOp.ROL;
            case "_ror_" -> ShiftOp.ROR;
            case "_asl_" -> ShiftOp.ASL;
            case "_lsr_" -> ShiftOp.LSR;
            default -> null;
        };
        if (shiftOp == null) return null;
        if (binaryExpr.getRight() instanceof AsmFragmentSignatureExpr.Number number) {
            int count;
            try {
                count = Integer.parseInt(number.getName());
            } catch (NumberFormatException ex) {
                return null;
            }
            if (count < 0) return null;

            return FragmentGoal.byteShiftExpr(
                    destination.node(),
                    destination.binding(),
                    shiftOp,
                    count,
                    binaryExpr.getLeft(),
                    resources,
                    targetCpu.getCpu65xx());
        }

        if (destination.node() != ResourceNode.A) return null;
        if (!(binaryExpr.getRight() instanceof AsmFragmentSignatureExpr.Variable countVar)) return null;
        AsmFragmentGeneratorLocation countLoc = AsmFragmentGeneratorLocation.fromSignatureVar(countVar.getName());
        if (countLoc != AsmFragmentGeneratorLocation.REG_X && countLoc != AsmFragmentGeneratorLocation.REG_Y) return null;

        return FragmentGoal.byteShiftByExpr(
                destination.node(),
                destination.binding(),
                shiftOp,
                countVar,
                binaryExpr.getLeft(),
                resources,
                targetCpu.getCpu65xx());
    }

    FragmentGoal buildCompareBoolAssignmentGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr) {
        if (dst == null || binaryExpr == null) return null;
        ByteDestination destination = byteDestination(dst);
        if (destination == null) return null;

        AsmFragmentSignatureExpr leftExpr = binaryExpr.getLeft();
        AsmFragmentSignatureExpr rightExpr = binaryExpr.getRight();
        AsmFragmentGeneratorCompareBranch cmpBranch = AsmFragmentGeneratorCompareBranch.fromOperator(binaryExpr.getOperator());
        if (cmpBranch == null) return null;
        if (cmpBranch == AsmFragmentGeneratorCompareBranch.GT) {
            cmpBranch = AsmFragmentGeneratorCompareBranch.LT;
            leftExpr = binaryExpr.getRight();
            rightExpr = binaryExpr.getLeft();
        } else if (cmpBranch == AsmFragmentGeneratorCompareBranch.LE) {
            cmpBranch = AsmFragmentGeneratorCompareBranch.GE;
            leftExpr = binaryExpr.getRight();
            rightExpr = binaryExpr.getLeft();
        }

        boolean signed = isSignedCompareOperand(leftExpr);
        ValueSlot.CompareResult compareResult = new ValueSlot.CompareResult(
                cmpBranch.name(),
                FragmentGoal.valueSlotFromExpr(leftExpr),
                FragmentGoal.valueSlotFromExpr(rightExpr),
                signed);
        if (compareResult.left() instanceof ValueSlot.Unknown || compareResult.right() instanceof ValueSlot.Unknown) return null;

        return FragmentGoal.byteAssignValue(
                destination.node(),
                destination.binding(),
                compareResult,
                resources,
                targetCpu.getCpu65xx());
    }

    FragmentGoal buildByteCompareJumpGoal(
            boolean isSigned,
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr) {
        if (rightExpr == null || leftExpr == null || cmpBranch == null) return null;
        if (cmpBranch == AsmFragmentGeneratorCompareBranch.GT) {
            return buildByteCompareJumpGoal(isSigned, rightExpr, AsmFragmentGeneratorCompareBranch.LT, leftExpr);
        }
        if (cmpBranch == AsmFragmentGeneratorCompareBranch.LE) {
            return buildByteCompareJumpGoal(isSigned, rightExpr, AsmFragmentGeneratorCompareBranch.GE, leftExpr);
        }
        BranchCond goalBranchCond = goalBranchCond(isSigned, cmpBranch, rightExpr);
        if (goalBranchCond == null) return null;
        return FragmentGoal.byteCompareBranch(
                leftExpr,
                rightExpr,
                cmpBranch.name(),
                isSigned,
                goalBranchCond,
                resources,
                targetCpu.getCpu65xx());
    }

    /**
     * Creates a multi-byte compare/branch goal for wide operands (word, 3-byte, dword).
     *
     * <p>GT and LE are normalized to LT and GE by swapping operands, matching the
     * byte-level compare normalization in {@link #buildByteCompareJumpGoal}.
     *
     * <p>For EQ/NEQ, signedness does not matter — the same byte-by-byte short-circuit
     * chain works for both signed and unsigned equality.
     */
    FragmentGoal buildMultiByteCompareJumpGoal(
            boolean isSigned,
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr) {
        if (rightExpr == null || leftExpr == null || cmpBranch == null) return null;
        if (cmpBranch == AsmFragmentGeneratorCompareBranch.GT) {
            return buildMultiByteCompareJumpGoal(isSigned, rightExpr, AsmFragmentGeneratorCompareBranch.LT, leftExpr);
        }
        if (cmpBranch == AsmFragmentGeneratorCompareBranch.LE) {
            return buildMultiByteCompareJumpGoal(isSigned, rightExpr, AsmFragmentGeneratorCompareBranch.GE, leftExpr);
        }

        Integer leftWidth = exprByteWidth(leftExpr);
        Integer rightWidth = exprByteWidth(rightExpr);
        if (leftWidth == null || rightWidth == null) return null;
        int width = Math.max(leftWidth, rightWidth);
        if (width < 2) return null;

        WideOperand leftOp = wideOperand(leftExpr, width);
        WideOperand rightOp = wideOperand(rightExpr, width);
        if (leftOp == null || rightOp == null) return null;

        BranchCond goalBranchCond = goalBranchCond(isSigned, cmpBranch, rightExpr);
        if (goalBranchCond == null) return null;

        return FragmentGoal.multiByteCompareBranch(
                leftOp.binding(), leftOp.zp(),
                rightOp.binding(), rightOp.zp(), rightOp.constant(),
                width,
                cmpBranch.name(),
                isSigned,
                goalBranchCond,
                resources,
                targetCpu.getCpu65xx());
    }

    FragmentGoal buildIndexedDerefLoadGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr srcExpr) {
        if (dst == null || srcExpr == null) return null;
        ByteDestination destination = byteDestination(dst);
        if (destination == null) return null;

        ValueSlot goalValue = byteValue(srcExpr);
        if (goalValue == null) return null;

        return FragmentGoal.byteAssignValue(
                destination.node(),
                destination.binding(),
                goalValue,
                resources,
                targetCpu.getCpu65xx());
    }

    FragmentGoal buildIndexedDerefStoreGoal(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue) {
        if (lValue == null || rValue == null) return null;
        ValueSlot storedValue = byteValue(rValue);
        if (storedValue == null) return null;

        ValueSlot pointerValue;
        ValueSlot indexValue;
        if (lValue instanceof AsmFragmentSignatureExpr.DerefSimple derefSimple) {
            pointerValue = pointerWord(derefSimple.getPointer());
            indexValue = new ValueSlot.Const(0);
        } else if (lValue instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx) {
            pointerValue = pointerWord(derefIdx.getPointer());
            indexValue = byteValue(derefIdx.getIndex());
        } else {
            return null;
        }

        if (pointerValue == null || indexValue == null) return null;
        return FragmentGoal.byteStoreIndirectIndexedViaScratch(
                AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_PTR_0,
                pointerValue,
                indexValue,
                dk.camelot64.kickc.fragment.microop.RegisterId.Y,
                storedValue,
                resources,
                targetCpu.getCpu65xx());
    }

    FragmentGoal buildIndexedDerefRmwGoal(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue) {
        if (lValue == null || rValue == null) return null;
        IndexedAddress address = indexedAddress(lValue);
        if (address == null) return null;

        ValueSlot currentValue = new ValueSlot.IndexedLoad(address.pointerValue(), address.indexValue());
        ValueSlot storedValue = null;

        if (rValue instanceof AsmFragmentSignatureExpr.Unary unaryExpr) {
            if (!sameSignatureExpr(lValue, unaryExpr.getOperand())) return null;
            if (unaryExpr.getOperator() == Operators.INCREMENT) {
                storedValue = new ValueSlot.Result(dk.camelot64.kickc.fragment.synthesis.graph.AluOp.PLUS, currentValue, new ValueSlot.Const(1));
            } else if (unaryExpr.getOperator() == Operators.DECREMENT) {
                storedValue = new ValueSlot.Result(dk.camelot64.kickc.fragment.synthesis.graph.AluOp.MINUS, currentValue, new ValueSlot.Const(1));
            }
        } else if (rValue instanceof AsmFragmentSignatureExpr.Binary binaryExpr) {
            AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(binaryExpr.getOperator());
            dk.camelot64.kickc.fragment.synthesis.graph.AluOp graphAluOp = AsmFragmentGraphDirectGoals.toGraphAluOp(aluOp);
            if (graphAluOp == null) return null;

            if (sameSignatureExpr(lValue, binaryExpr.getLeft())) {
                ValueSlot rhsValue = byteValue(binaryExpr.getRight());
                if (rhsValue != null) storedValue = new ValueSlot.Result(graphAluOp, currentValue, rhsValue);
            } else if (isCommutativeRmwOp(graphAluOp) && sameSignatureExpr(lValue, binaryExpr.getRight())) {
                ValueSlot rhsValue = byteValue(binaryExpr.getLeft());
                if (rhsValue != null) storedValue = new ValueSlot.Result(graphAluOp, currentValue, rhsValue);
            }
        }

        if (storedValue == null || storedValue instanceof ValueSlot.Unknown) return null;
        return FragmentGoal.byteStoreIndirectIndexedViaScratch(
                AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_PTR_0,
                address.pointerValue(),
                address.indexValue(),
                dk.camelot64.kickc.fragment.microop.RegisterId.Y,
                storedValue,
                resources,
                targetCpu.getCpu65xx());
    }

    FragmentGoal buildWideIndexedDerefStoreGoal(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue) {
        if (lValue == null || rValue == null) return null;
        IndexedAddress address = indexedAddress(lValue);
        if (address == null) return null;
        Integer width = exprByteWidth(lValue);
        if (width == null || width <= 1) return null;

        List<ValueSlot> storedBytes = wideByteValues(rValue, width);
        if (storedBytes == null) return null;
        return FragmentGoal.wideStoreIndirectIndexedViaScratch(
                AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_PTR_0,
                address.pointerValue(),
                address.indexValue(),
                dk.camelot64.kickc.fragment.microop.RegisterId.Y,
                storedBytes,
                resources,
                targetCpu.getCpu65xx());
    }

    FragmentGoal buildWideIndexedDerefRmwGoal(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue) {
        if (lValue == null || rValue == null) return null;
        IndexedAddress address = indexedAddress(lValue);
        if (address == null) return null;
        Integer width = exprByteWidth(lValue);
        if (width == null || width <= 1) return null;

        List<ValueSlot> storedBytes = null;
        if (rValue instanceof AsmFragmentSignatureExpr.Unary unaryExpr) {
            if (!sameSignatureExpr(lValue, unaryExpr.getOperand())) return null;
            dk.camelot64.kickc.fragment.synthesis.graph.AluOp op;
            if (unaryExpr.getOperator() == Operators.INCREMENT) {
                op = dk.camelot64.kickc.fragment.synthesis.graph.AluOp.PLUS;
            } else if (unaryExpr.getOperator() == Operators.DECREMENT) {
                op = dk.camelot64.kickc.fragment.synthesis.graph.AluOp.MINUS;
            } else {
                return null;
            }
            storedBytes = new ArrayList<>(width);
            for (int i = 0; i < width; i++) {
                storedBytes.add(new ValueSlot.Result(
                        op,
                        new ValueSlot.IndexedLoad(address.pointerValue(), addIndexOffset(address.indexValue(), i)),
                        new ValueSlot.Const(i == 0 ? 1 : 0)));
            }
        } else if (rValue instanceof AsmFragmentSignatureExpr.Binary binaryExpr) {
            AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(binaryExpr.getOperator());
            dk.camelot64.kickc.fragment.synthesis.graph.AluOp graphAluOp = AsmFragmentGraphDirectGoals.toGraphAluOp(aluOp);
            if (graphAluOp == null) return null;

            AsmFragmentSignatureExpr rhsExpr = null;
            if (sameSignatureExpr(lValue, binaryExpr.getLeft())) {
                rhsExpr = binaryExpr.getRight();
            } else if (isCommutativeRmwOp(graphAluOp) && sameSignatureExpr(lValue, binaryExpr.getRight())) {
                rhsExpr = binaryExpr.getLeft();
            }
            if (rhsExpr == null) return null;
            List<ValueSlot> rhsBytes = wideByteValues(rhsExpr, width);
            if (rhsBytes == null) return null;
            storedBytes = new ArrayList<>(width);
            for (int i = 0; i < width; i++) {
                storedBytes.add(new ValueSlot.Result(
                        graphAluOp,
                        new ValueSlot.IndexedLoad(address.pointerValue(), addIndexOffset(address.indexValue(), i)),
                        rhsBytes.get(i)));
            }
        }

        if (storedBytes == null) return null;
        return FragmentGoal.wideStoreIndirectIndexedViaScratch(
                AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_PTR_0,
                address.pointerValue(),
                address.indexValue(),
                dk.camelot64.kickc.fragment.microop.RegisterId.Y,
                storedBytes,
                resources,
                targetCpu.getCpu65xx());
    }

    FragmentGoal buildMemcpyGoal(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr.Memcpy memcpyExpr) {
        if (lValue == null || memcpyExpr == null) return null;
        IndexedAddress dstAddress = indexedAddress(lValue);
        IndexedAddress srcAddress = indexedAddress(memcpyExpr.getSource());
        ValueSlot countValue = byteValue(memcpyExpr.getSize());
        if (dstAddress == null || srcAddress == null || countValue == null) return null;

        return FragmentGoal.memcpyIndirectIndexedViaScratch(
                AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_PTR_0,
                AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_PTR_1,
                dk.camelot64.kickc.fragment.microop.RegisterId.Y,
                dstAddress.pointerValue(),
                dstAddress.indexValue(),
                srcAddress.pointerValue(),
                srcAddress.indexValue(),
                countValue,
                resources,
                targetCpu.getCpu65xx());
    }

    FragmentGoal buildWideAssignmentGoal(AsmFragmentSignature.Assignment assignment) {
        if (assignment == null) return null;
        if (!(assignment.getLValue() instanceof AsmFragmentSignatureExpr.Variable dstVar)) return null;

        String dstName = dstVar.getName();
        Integer dstWidth = exprByteWidth(dstVar);
        if (dstWidth == null || dstWidth <= 1) return null;

        AsmFragmentSignatureExpr rValue = assignment.getRValue();
        if (rValue instanceof AsmFragmentSignatureExpr.Variable srcVar) {
            Integer srcWidth = exprByteWidth(srcVar);
            if (srcWidth == null) return null;
            if (srcWidth == 1) {
                ValueSlot srcValue = FragmentGoal.valueSlotFromExpr(srcVar);
                if (srcValue instanceof ValueSlot.Unknown) return null;
                return FragmentGoal.multiByteWidenAssign(
                        extractBinding(dstName),
                        AsmFragmentGeneratorLocation.fromSignatureVar(dstName) == AsmFragmentGeneratorLocation.ZEROPAGE,
                        dstWidth,
                        srcValue,
                        isSignedByteExpr(srcVar),
                        resources,
                        targetCpu.getCpu65xx());
            }

            AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
            AsmFragmentGeneratorLocation srcLoc = AsmFragmentGeneratorLocation.fromSignatureVar(srcVar.getName());
            if (dstLoc == null || srcLoc == null) return null;
            if (dstLoc != AsmFragmentGeneratorLocation.MEMORY && dstLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
            if (srcLoc != AsmFragmentGeneratorLocation.MEMORY
                    && srcLoc != AsmFragmentGeneratorLocation.ZEROPAGE
                    && srcLoc != AsmFragmentGeneratorLocation.CONSTANT) return null;

            return FragmentGoal.multiByteAssign(
                    extractBinding(dstName),
                    dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                    dstWidth,
                    extractBinding(srcVar.getName()),
                    srcLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                    srcLoc == AsmFragmentGeneratorLocation.CONSTANT,
                    srcWidth,
                    resources,
                    targetCpu.getCpu65xx());
        }

        if (rValue instanceof AsmFragmentSignatureExpr.Unary unaryExpr) {
            OperatorUnary operator = unaryExpr.getOperator();
            if (operator == Operators.WORD0 || operator == Operators.WORD1) {
                int srcOffset = operator == Operators.WORD0 ? 0 : 2;
                ValueSlot srcValue = FragmentGoal.valueSlotFromExpr(unaryExpr.getOperand());
                if (srcValue instanceof ValueSlot.Unknown) return null;
                return buildWideByteVectorGoal(dstVar, List.of(
                        new ValueSlot.ByteOf(srcValue, srcOffset),
                        new ValueSlot.ByteOf(srcValue, srcOffset + 1)));
            }
            if (operator == Operators.ADDRESS_OF && unaryExpr.getOperand() instanceof AsmFragmentSignatureExpr.DerefSimple derefSimple) {
                ValueSlot pointer = FragmentGoal.pointerWordValueFromExpr(derefSimple.getPointer());
                if (pointer == null || pointer instanceof ValueSlot.Unknown) return null;
                return buildWideByteVectorGoal(dstVar, lowBytes(pointer, 2));
            }
            if (operator instanceof OperatorCastPtr) {
                ValueSlot srcValue = FragmentGoal.valueSlotFromExpr(unaryExpr.getOperand());
                if (srcValue instanceof ValueSlot.Unknown) return null;
                return buildWideByteVectorGoal(dstVar, lowBytes(srcValue, 2));
            }
            if (operator == Operators.CAST_WORD || operator == Operators.CAST_SWORD
                    || operator == Operators.CAST_DWORD || operator == Operators.CAST_SDWORD) {
                ValueSlot srcValue = FragmentGoal.valueSlotFromExpr(unaryExpr.getOperand());
                if (srcValue instanceof ValueSlot.Unknown) return null;
                boolean signExtend = operator == Operators.CAST_SWORD || operator == Operators.CAST_SDWORD;
                return FragmentGoal.multiByteWidenAssign(
                        extractBinding(dstName),
                        AsmFragmentGeneratorLocation.fromSignatureVar(dstName) == AsmFragmentGeneratorLocation.ZEROPAGE,
                        dstWidth,
                        srcValue,
                        signExtend,
                        resources,
                        targetCpu.getCpu65xx());
            }
        }

        return null;
    }

    private static List<ValueSlot> lowBytes(ValueSlot value, int count) {
        if (value instanceof ValueSlot.WordValue word && count == 2) {
            return List.of(word.lo(), word.hi());
        }
        List<ValueSlot> bytes = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            bytes.add(new ValueSlot.ByteOf(value, i));
        }
        return bytes;
    }

    FragmentGoal buildWideMakelong4Goal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Makelong4 makelong4Expr) {
        if (dst == null || makelong4Expr == null) return null;
        return buildWideByteVectorGoal(dst, List.of(
                byteValue(makelong4Expr.getByte0()),
                byteValue(makelong4Expr.getByte1()),
                byteValue(makelong4Expr.getByte2()),
                byteValue(makelong4Expr.getByte3())));
    }

    FragmentGoal buildWideBinaryAssignmentGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr) {
        if (dst == null || binaryExpr == null) return null;
        OperatorBinary operator = binaryExpr.getOperator();

        if (operator == Operators.WORD) {
            ValueSlot hi = byteValue(binaryExpr.getLeft());
            ValueSlot lo = byteValue(binaryExpr.getRight());
            return buildWideByteVectorGoal(dst, List.of(lo, hi));
        }

        if (operator == Operators.DWORD) {
            ValueSlot hi = byteValue(binaryExpr.getLeft());
            ValueSlot lo = byteValue(binaryExpr.getRight());
            return buildWideByteVectorGoal(dst, List.of(
                    new ValueSlot.ByteOf(lo, 0),
                    new ValueSlot.ByteOf(lo, 1),
                    new ValueSlot.ByteOf(hi, 0),
                    new ValueSlot.ByteOf(hi, 1)));
        }

        Integer setByte = setByteIndex(operator);
        if (setByte != null) {
            ValueSlot base = FragmentGoal.valueSlotFromExpr(binaryExpr.getLeft());
            ValueSlot replacement = byteValue(binaryExpr.getRight());
            if (base instanceof ValueSlot.Unknown || replacement == null) return null;
            Integer width = exprByteWidth(dst);
            if (width == null || setByte < 0 || setByte >= width) return null;
            List<ValueSlot> bytes = new ArrayList<>(width);
            for (int i = 0; i < width; i++) {
                bytes.add(i == setByte ? replacement : new ValueSlot.ByteOf(base, i));
            }
            return buildWideByteVectorGoal(dst, bytes);
        }

        Integer setWord = setWordIndex(operator);
        if (setWord != null) {
            ValueSlot base = FragmentGoal.valueSlotFromExpr(binaryExpr.getLeft());
            ValueSlot replacement = FragmentGoal.valueSlotFromExpr(binaryExpr.getRight());
            if (base instanceof ValueSlot.Unknown || replacement instanceof ValueSlot.Unknown) return null;
            Integer width = exprByteWidth(dst);
            int firstByte = setWord * 2;
            if (width == null || firstByte < 0 || firstByte + 1 >= width) return null;
            List<ValueSlot> bytes = new ArrayList<>(width);
            for (int i = 0; i < width; i++) {
                if (i == firstByte) {
                    bytes.add(new ValueSlot.ByteOf(replacement, 0));
                } else if (i == firstByte + 1) {
                    bytes.add(new ValueSlot.ByteOf(replacement, 1));
                } else {
                    bytes.add(new ValueSlot.ByteOf(base, i));
                }
            }
            return buildWideByteVectorGoal(dst, bytes);
        }

        return null;
    }

    FragmentGoal buildWideAluGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr) {
        if (dst == null || binaryExpr == null) return null;
        WideDestination destination = wideDestination(dst);
        if (destination == null) return null;

        AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(binaryExpr.getOperator());
        if (aluOp == null) return null;
        dk.camelot64.kickc.fragment.synthesis.graph.AluOp graphAluOp = AsmFragmentGraphDirectGoals.toGraphAluOp(aluOp);
        if (graphAluOp == null) return null;

        WideOperand left = wideOperand(binaryExpr.getLeft(), null);
        WideOperand right = wideOperand(binaryExpr.getRight(), destination.width());
        if (left == null || right == null) return null;
        if (left.constant()) return null;
        if (left.width() != destination.width() || right.width() != destination.width()) return null;

        return FragmentGoal.multiByteAlu(
                destination.binding(),
                destination.zp(),
                left.binding(),
                left.zp(),
                right.binding(),
                right.zp(),
                right.constant(),
                destination.width(),
                graphAluOp,
                resources,
                targetCpu.getCpu65xx());
    }

    FragmentGoal buildWideBinaryIncDecGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr) {
        if (dst == null || binaryExpr == null) return null;
        WideDestination destination = wideDestination(dst);
        if (destination == null) return null;

        boolean increment;
        AsmFragmentSignatureExpr sourceExpr;
        if (binaryExpr.getOperator() == Operators.PLUS && isLiteralOne(binaryExpr.getRight())) {
            increment = true;
            sourceExpr = binaryExpr.getLeft();
        } else if (binaryExpr.getOperator() == Operators.PLUS && isLiteralOne(binaryExpr.getLeft())) {
            increment = true;
            sourceExpr = binaryExpr.getRight();
        } else if (binaryExpr.getOperator() == Operators.MINUS && isLiteralOne(binaryExpr.getRight())) {
            increment = false;
            sourceExpr = binaryExpr.getLeft();
        } else {
            return null;
        }

        WideOperand source = wideOperand(sourceExpr, null);
        if (source == null || source.constant() || source.width() != destination.width()) return null;
        return FragmentGoal.multiByteIncDec(
                destination.binding(),
                destination.zp(),
                source.binding(),
                source.zp(),
                destination.width(),
                increment,
                resources,
                targetCpu.getCpu65xx());
    }

    FragmentGoal buildWideShiftGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr) {
        if (dst == null || binaryExpr == null) return null;
        WideDestination destination = wideDestination(dst);
        if (destination == null) return null;

        boolean shiftLeft;
        if (binaryExpr.getOperator() == Operators.SHIFT_LEFT) {
            shiftLeft = true;
        } else if (binaryExpr.getOperator() == Operators.SHIFT_RIGHT) {
            shiftLeft = false;
        } else {
            return null;
        }

        if (!(binaryExpr.getRight() instanceof AsmFragmentSignatureExpr.Number number)) return null;
        int count = number.getNumber().getInteger().intValue();
        if (count < 0) return null;

        WideOperand source = wideOperand(binaryExpr.getLeft(), null);
        if (source == null || source.constant() || source.width() != destination.width()) return null;

        if (count == 0) {
            return FragmentGoal.multiByteAssign(
                    destination.binding(),
                    destination.zp(),
                    destination.width(),
                    source.binding(),
                    source.zp(),
                    false,
                    source.width(),
                    resources,
                    targetCpu.getCpu65xx());
        }

        return FragmentGoal.multiByteShift(
                destination.binding(),
                destination.zp(),
                source.binding(),
                source.zp(),
                destination.width(),
                count,
                shiftLeft,
                isSignedWideExpr(binaryExpr.getLeft()),
                resources,
                targetCpu.getCpu65xx());
    }

    FragmentGoal buildWideUnaryIncDecGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Unary unaryExpr) {
        if (dst == null || unaryExpr == null) return null;
        WideDestination destination = wideDestination(dst);
        if (destination == null) return null;

        boolean increment;
        if (unaryExpr.getOperator() == Operators.INCREMENT) {
            increment = true;
        } else if (unaryExpr.getOperator() == Operators.DECREMENT) {
            increment = false;
        } else {
            return null;
        }

        WideOperand source = wideOperand(unaryExpr.getOperand(), null);
        if (source == null || source.constant() || source.width() != destination.width()) return null;
        return FragmentGoal.multiByteIncDec(
                destination.binding(),
                destination.zp(),
                source.binding(),
                source.zp(),
                destination.width(),
                increment,
                resources,
                targetCpu.getCpu65xx());
    }

    FragmentGoal buildByteAluGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr) {
        if (binaryExpr == null) return null;
        ByteDestination destination = byteDestination(dst);
        if (destination == null) return null;
        AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(binaryExpr.getOperator());
        if (aluOp == null) return null;
        dk.camelot64.kickc.fragment.synthesis.graph.AluOp graphAluOp = AsmFragmentGraphDirectGoals.toGraphAluOp(aluOp);
        if (graphAluOp == null) return null;
        return FragmentGoal.byteAluExpr(
                destination.node(),
                destination.binding(),
                graphAluOp,
                binaryExpr.getLeft(),
                binaryExpr.getRight(),
                resources,
                targetCpu.getCpu65xx());
    }

    private static ByteDestination byteDestination(AsmFragmentSignatureExpr.Variable dst) {
        if (dst == null) return null;
        String dstName = dst.getName();
        if (!isByteVar(dstName)) return null;
        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        if (dstLoc == null || dstLoc == AsmFragmentGeneratorLocation.CONSTANT || !isByteAssignLocation(dstLoc)) {
            return null;
        }
        ResourceNode node = AsmFragmentGraphDirectGoals.toByteAssignTargetNode(dstLoc);
        if (node == null) return null;
        String binding = node == ResourceNode.M ? extractBinding(dstName) : null;
        return new ByteDestination(node, binding);
    }

    private static ValueSlot byteValue(AsmFragmentSignatureExpr expr) {
        ValueSlot slot = FragmentGoal.valueSlotFromExpr(expr);
        return slot instanceof ValueSlot.Unknown ? null : slot;
    }

    private FragmentGoal buildWideByteVectorGoal(
            AsmFragmentSignatureExpr.Variable dst,
            List<ValueSlot> byteValues) {
        if (dst == null || byteValues == null || byteValues.isEmpty()) return null;
        for (ValueSlot byteValue : byteValues) {
            if (byteValue == null || byteValue instanceof ValueSlot.Unknown) return null;
        }
        WideDestination destination = wideDestination(dst);
        if (destination == null || byteValues.size() > destination.width()) return null;
        List<ValueSlot> padded = new ArrayList<>(byteValues);
        while (padded.size() < destination.width()) {
            padded.add(new ValueSlot.Const(0));
        }
        return FragmentGoal.multiByteAssignValues(
                destination.binding(),
                destination.zp(),
                padded,
                resources,
                targetCpu.getCpu65xx());
    }

    private static Integer setByteIndex(OperatorBinary operator) {
        if (operator == Operators.SET_BYTE0) return 0;
        if (operator == Operators.SET_BYTE1) return 1;
        if (operator == Operators.SET_BYTE2) return 2;
        if (operator == Operators.SET_BYTE3) return 3;
        return null;
    }

    private static Integer setWordIndex(OperatorBinary operator) {
        if (operator == Operators.SET_WORD0) return 0;
        if (operator == Operators.SET_WORD1) return 1;
        return null;
    }

    private static boolean isLiteralOne(AsmFragmentSignatureExpr expr) {
        return expr instanceof AsmFragmentSignatureExpr.Number number
                && number.getNumber().getInteger().intValue() == 1;
    }

    private static List<ValueSlot> wideByteValues(AsmFragmentSignatureExpr expr, int width) {
        if (expr == null || width <= 0) return null;
        if (expr instanceof AsmFragmentSignatureExpr.Number number) {
            int literal = number.getNumber().getInteger().intValue();
            List<ValueSlot> bytes = new ArrayList<>(width);
            for (int i = 0; i < width; i++) bytes.add(new ValueSlot.Const((literal >> (8 * i)) & 0xff));
            return bytes;
        }
        if (expr instanceof AsmFragmentSignatureExpr.Variable variable) {
            Integer srcWidth = exprByteWidth(variable);
            if (srcWidth == null || srcWidth > width) return null;
            String binding = extractBinding(variable.getName());
            ValueSlot base = new ValueSlot.Binding(binding);
            List<ValueSlot> bytes = new ArrayList<>(width);
            for (int i = 0; i < srcWidth; i++) bytes.add(new ValueSlot.ByteOf(base, i));
            while (bytes.size() < width) bytes.add(new ValueSlot.Const(0));
            return bytes;
        }
        IndexedAddress address = indexedAddress(expr);
        if (address != null) {
            Integer srcWidth = exprByteWidth(expr);
            if (srcWidth == null || srcWidth != width) return null;
            List<ValueSlot> bytes = new ArrayList<>(width);
            for (int i = 0; i < width; i++) {
                bytes.add(new ValueSlot.IndexedLoad(address.pointerValue(), addIndexOffset(address.indexValue(), i)));
            }
            return bytes;
        }
        ValueSlot value = FragmentGoal.valueSlotFromExpr(expr);
        if (value instanceof ValueSlot.Unknown) return null;
        List<ValueSlot> bytes = new ArrayList<>(width);
        for (int i = 0; i < width; i++) bytes.add(new ValueSlot.ByteOf(value, i));
        return bytes;
    }

    private static ValueSlot addIndexOffset(ValueSlot index, int offset) {
        if (offset == 0) return index;
        if (index instanceof ValueSlot.Const c) return new ValueSlot.Const(c.value() + offset);
        return new ValueSlot.Result(
                dk.camelot64.kickc.fragment.synthesis.graph.AluOp.PLUS,
                index,
                new ValueSlot.Const(offset));
    }

    private static WideOperand wideOperand(AsmFragmentSignatureExpr expr, Integer literalWidth) {
        if (expr instanceof AsmFragmentSignatureExpr.Number number) {
            if (literalWidth == null || literalWidth <= 1) return null;
            return new WideOperand(number.getName(), false, true, literalWidth);
        }
        if (!(expr instanceof AsmFragmentSignatureExpr.Variable variable)) return null;
        Integer width = exprByteWidth(variable);
        if (width == null || width <= 1) return null;
        AsmFragmentGeneratorLocation loc = AsmFragmentGeneratorLocation.fromSignatureVar(variable.getName());
        if (loc == null) return null;
        if (loc != AsmFragmentGeneratorLocation.MEMORY
                && loc != AsmFragmentGeneratorLocation.ZEROPAGE
                && loc != AsmFragmentGeneratorLocation.CONSTANT) return null;
        return new WideOperand(
                extractBinding(variable.getName()),
                loc == AsmFragmentGeneratorLocation.ZEROPAGE,
                loc == AsmFragmentGeneratorLocation.CONSTANT,
                width);
    }

    private static boolean isSignedWideExpr(AsmFragmentSignatureExpr expr) {
        if (!(expr instanceof AsmFragmentSignatureExpr.Variable variable)) return false;
        AsmFragmentGeneratorMultiByteType type = AsmFragmentGeneratorMultiByteType.fromVarName(variable.getName());
        return type != null && type.isSigned();
    }

    private static boolean isSignedByteExpr(AsmFragmentSignatureExpr expr) {
        return expr instanceof AsmFragmentSignatureExpr.Variable variable
                && variable.getName() != null
                && variable.getName().startsWith("vbs");
    }

    private static ValueSlot pointerWord(AsmFragmentSignatureExpr expr) {
        return FragmentGoal.pointerWordValueFromExpr(expr);
    }

    private static IndexedAddress indexedAddress(AsmFragmentSignatureExpr lValue) {
        ValueSlot pointerValue;
        ValueSlot indexValue;
        if (lValue instanceof AsmFragmentSignatureExpr.DerefSimple derefSimple) {
            pointerValue = pointerWord(derefSimple.getPointer());
            indexValue = new ValueSlot.Const(0);
        } else if (lValue instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx) {
            pointerValue = pointerWord(derefIdx.getPointer());
            indexValue = byteValue(derefIdx.getIndex());
        } else {
            return null;
        }
        if (pointerValue == null || indexValue == null) return null;
        return new IndexedAddress(pointerValue, indexValue);
    }

    private static boolean sameSignatureExpr(AsmFragmentSignatureExpr left, AsmFragmentSignatureExpr right) {
        return left != null && right != null && left.getName().equals(right.getName());
    }

    private static boolean isCommutativeRmwOp(dk.camelot64.kickc.fragment.synthesis.graph.AluOp op) {
        return op == dk.camelot64.kickc.fragment.synthesis.graph.AluOp.PLUS
                || op == dk.camelot64.kickc.fragment.synthesis.graph.AluOp.AND
                || op == dk.camelot64.kickc.fragment.synthesis.graph.AluOp.OR
                || op == dk.camelot64.kickc.fragment.synthesis.graph.AluOp.XOR;
    }

    private static boolean isSignedCompareOperand(AsmFragmentSignatureExpr expr) {
        if (expr instanceof AsmFragmentSignatureExpr.Variable var) {
            return var.getName() != null && var.getName().startsWith("vbs");
        }
        return false;
    }

    private static BranchCond goalBranchCond(
            boolean isSigned,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr) {
        if (!isSigned && cmpBranch == AsmFragmentGeneratorCompareBranch.GE && isZeroExpr(rightExpr)) {
            return BranchCond.JUMP;
        }
        return switch (cmpBranch) {
            case EQ -> BranchCond.EQ;
            case NEQ -> BranchCond.NEQ;
            case LT -> isSigned ? BranchCond.MINUS : BranchCond.LT_U;
            case GE -> isSigned ? BranchCond.PLUS : BranchCond.GE_U;
            default -> null;
        };
    }

    private static boolean isZeroExpr(AsmFragmentSignatureExpr expr) {
        return expr instanceof AsmFragmentSignatureExpr.Number number && "0".equals(number.getName());
    }

    private static Integer exprByteWidth(AsmFragmentSignatureExpr expr) {
        if (expr instanceof AsmFragmentSignatureExpr.Variable var) {
            Integer width = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(var.getName());
            if (width != null) return width;
            return isByteVar(var.getName()) ? 1 : null;
        }
        if (expr instanceof AsmFragmentSignatureExpr.DerefSimple deref) {
            return pointerByteWidth(deref.getPointer());
        }
        if (expr instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx) {
            return pointerByteWidth(derefIdx.getPointer());
        }
        if (expr instanceof AsmFragmentSignatureExpr.Unary unary) {
            if (unary.getOperator() == Operators.CAST_WORD || unary.getOperator() == Operators.CAST_SWORD
                    || unary.getOperator() instanceof OperatorCastPtr) return 2;
            if (unary.getOperator() == Operators.CAST_DWORD || unary.getOperator() == Operators.CAST_SDWORD) return 4;
            if (unary.getOperator() == Operators.BYTE0 || unary.getOperator() == Operators.BYTE1
                    || unary.getOperator() == Operators.BYTE2 || unary.getOperator() == Operators.BYTE3
                    || unary.getOperator() == Operators.CAST_BYTE || unary.getOperator() == Operators.CAST_SBYTE
                    || unary.getOperator() == Operators.POS) return 1;
        }
        return null;
    }

    private static Integer pointerByteWidth(AsmFragmentSignatureExpr pointer) {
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

    private record ByteDestination(ResourceNode node, String binding) {
    }

    private static WideDestination wideDestination(AsmFragmentSignatureExpr.Variable dst) {
        if (dst == null) return null;
        String dstName = dst.getName();
        Integer width = exprByteWidth(dst);
        if (width == null || width <= 1) return null;
        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        if (dstLoc != AsmFragmentGeneratorLocation.MEMORY && dstLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        return new WideDestination(extractBinding(dstName), dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE, width);
    }

    private record WideDestination(String binding, boolean zp, int width) {
    }

    private record WideOperand(String binding, boolean zp, boolean constant, int width) {
    }

    private record IndexedAddress(ValueSlot pointerValue, ValueSlot indexValue) {
    }
}


