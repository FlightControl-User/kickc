package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceSet;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceSetFactory;
import dk.camelot64.kickc.fragment.synthesis.graph.ShiftOp;
import dk.camelot64.kickc.fragment.synthesis.graph.ValueSlot;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.OperatorUnary;
import dk.camelot64.kickc.model.operators.Operators;

import java.util.Objects;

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

        return null;
    }

    FragmentGoal buildByteShiftGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr) {
        if (dst == null || binaryExpr == null) return null;
        ByteDestination destination = byteDestination(dst);
        if (destination == null) return null;

        OperatorBinary operator = binaryExpr.getOperator();
        ShiftOp shiftOp = operator == Operators.SHIFT_LEFT ? ShiftOp.ASL : operator == Operators.SHIFT_RIGHT ? ShiftOp.LSR : null;
        if (shiftOp == null) return null;
        if (!(binaryExpr.getRight() instanceof AsmFragmentSignatureExpr.Number number)) return null;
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

    FragmentGoal buildCompareBoolAssignmentGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr) {
        if (dst == null || binaryExpr == null) return null;
        ByteDestination destination = byteDestination(dst);
        if (destination == null) return null;

        AsmFragmentGeneratorCompareBranch cmpBranch = AsmFragmentGeneratorCompareBranch.fromOperator(binaryExpr.getOperator());
        if (cmpBranch == null) return null;

        boolean signed = isSignedCompareOperand(binaryExpr.getLeft());
        ValueSlot.CompareResult compareResult = new ValueSlot.CompareResult(
                cmpBranch.name(),
                FragmentGoal.valueSlotFromExpr(binaryExpr.getLeft()),
                FragmentGoal.valueSlotFromExpr(binaryExpr.getRight()),
                signed);
        if (compareResult.left() instanceof ValueSlot.Unknown || compareResult.right() instanceof ValueSlot.Unknown) return null;

        return FragmentGoal.byteAssignValue(
                destination.node(),
                destination.binding(),
                compareResult,
                resources,
                targetCpu.getCpu65xx());
    }

    FragmentGoal buildIndexedDerefLoadGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr srcExpr) {
        if (dst == null || srcExpr == null) return null;
        ByteDestination destination = byteDestination(dst);
        if (destination == null) return null;

        IndexedDerefGoalBuilder goalBuilder = new IndexedDerefGoalBuilder();
        ValueSlot goalValue = goalBuilder.byteValue(srcExpr);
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
        IndexedDerefGoalBuilder goalBuilder = new IndexedDerefGoalBuilder();
        ValueSlot storedValue = goalBuilder.byteValue(rValue);
        if (storedValue == null) return null;

        ValueSlot pointerValue;
        ValueSlot indexValue;
        if (lValue instanceof AsmFragmentSignatureExpr.DerefSimple derefSimple) {
            pointerValue = goalBuilder.pointerWord(derefSimple.getPointer());
            indexValue = new ValueSlot.Const(0);
        } else if (lValue instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx) {
            pointerValue = goalBuilder.pointerWord(derefIdx.getPointer());
            indexValue = goalBuilder.byteValue(derefIdx.getIndex());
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

    FragmentGoal buildWideAssignmentGoal(AsmFragmentSignature.Assignment assignment) {
        if (assignment == null) return null;
        if (!(assignment.getLValue() instanceof AsmFragmentSignatureExpr.Variable dstVar)) return null;

        String dstName = dstVar.getName();
        Integer dstWidth = exprByteWidth(dstVar);
        if (dstWidth == null || dstWidth <= 1) return null;

        AsmFragmentSignatureExpr rValue = assignment.getRValue();
        if (rValue instanceof AsmFragmentSignatureExpr.Variable srcVar) {
            Integer srcWidth = exprByteWidth(srcVar);
            if (srcWidth == null || srcWidth <= 1) return null;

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

    FragmentGoal buildWideUnaryGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Unary unaryExpr) {
        if (dst == null || unaryExpr == null) return null;

        String dstName = dst.getName();
        Integer dstWidth = exprByteWidth(dst);
        if (dstWidth == null || dstWidth <= 1) return null;
        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        if (dstLoc != AsmFragmentGeneratorLocation.MEMORY && dstLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        OperatorUnary operator = unaryExpr.getOperator();
        if (operator == Operators.INCREMENT || operator == Operators.DECREMENT) {
            if (!(unaryExpr.getOperand() instanceof AsmFragmentSignatureExpr.Variable operandVar)) return null;
            String dstBinding = extractBinding(dstName);
            String operandBinding = extractBinding(operandVar.getName());
            if (operandBinding == null || !Objects.equals(dstBinding, operandBinding)) return null;
            boolean increment = operator == Operators.INCREMENT;
            return FragmentGoal.multiByteIncDec(
                    dstBinding,
                    dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                    dstWidth,
                    increment,
                    resources,
                    targetCpu.getCpu65xx());
        }

        if (operator == Operators.CAST_WORD || operator == Operators.CAST_SWORD
                || operator == Operators.CAST_DWORD || operator == Operators.CAST_SDWORD) {
            ValueSlot srcValue = FragmentGoal.valueSlotFromExpr(unaryExpr.getOperand());
            if (srcValue instanceof ValueSlot.Unknown) return null;
            boolean signExtend = operator == Operators.CAST_SWORD || operator == Operators.CAST_SDWORD;
            return FragmentGoal.multiByteWidenAssign(
                    extractBinding(dstName),
                    dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                    dstWidth,
                    srcValue,
                    signExtend,
                    resources,
                    targetCpu.getCpu65xx());
        }

        if (operator == Operators.WORD0 || operator == Operators.WORD1) {
            if (dstWidth != 2 || !(unaryExpr.getOperand() instanceof AsmFragmentSignatureExpr.Variable srcVar)) return null;
            Integer srcWidth = exprByteWidth(srcVar);
            if (srcWidth == null || (operator == Operators.WORD1 ? srcWidth < 4 : srcWidth < 2)) return null;
            AsmFragmentGeneratorLocation srcLoc = AsmFragmentGeneratorLocation.fromSignatureVar(srcVar.getName());
            if (srcLoc != AsmFragmentGeneratorLocation.MEMORY && srcLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
            String srcBinding = extractBinding(srcVar.getName());
            if (srcBinding == null) return null;
            int srcOffset = operator == Operators.WORD1 ? 2 : 0;
            return FragmentGoal.multiByteAssign(
                    extractBinding(dstName),
                    dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                    dstWidth,
                    srcBinding,
                    srcLoc == AsmFragmentGeneratorLocation.ZEROPAGE,
                    false,
                    srcOffset,
                    2,
                    resources,
                    targetCpu.getCpu65xx());
        }

        return null;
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
        if (destination.node() == ResourceNode.M) return null;
        if (destination.node() == ResourceNode.A && binaryExpr.getRight() instanceof AsmFragmentSignatureExpr.Number) return null;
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

    private static boolean isSignedCompareOperand(AsmFragmentSignatureExpr expr) {
        if (expr instanceof AsmFragmentSignatureExpr.Variable var) {
            return var.getName() != null && var.getName().startsWith("vbs");
        }
        return false;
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
            if (unary.getOperator() == Operators.CAST_WORD || unary.getOperator() == Operators.CAST_SWORD) return 2;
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
}


