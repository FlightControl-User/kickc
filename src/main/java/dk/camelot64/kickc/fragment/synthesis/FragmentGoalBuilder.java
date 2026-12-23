package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.AluOp;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceSet;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceSetFactory;
import dk.camelot64.kickc.fragment.synthesis.graph.ShiftOp;
import dk.camelot64.kickc.fragment.synthesis.graph.ValueSlot;
import dk.camelot64.kickc.fragment.synthesis.graph.WideOperand;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.AssignmentField;
import dk.camelot64.kickc.model.operators.OperatorCastPtr;
import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.OperatorUnary;
import dk.camelot64.kickc.model.operators.Operators;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator.extractBinding;
import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator.isByteVar;

/**
 * Builds exact fragment goals directly from parsed assignment AST shapes.
 *
 * <p>Stage 8a uses this to let visitors choose the semantic problem class first,
 * then defer to the standard solve/lower path instead of hand-staging instruction
 * choreography inside the visitor itself.
 */
final class FragmentGoalBuilder {

    /** Cast width limits the bytes copied. Widening fills from the sign of the source. */
    private record Cast(int width, boolean signed) {}
    private static final Map<OperatorUnary, Cast> CASTS = Map.of(
            Operators.CAST_BYTE, new Cast(1, false), Operators.CAST_SBYTE, new Cast(1, true),
            Operators.CAST_WORD, new Cast(2, false), Operators.CAST_SWORD, new Cast(2, true),
            Operators.CAST_DWORD, new Cast(4, false), Operators.CAST_SDWORD, new Cast(4, true));

    /** Reuse one carry or bitwise chain for both unary and binary operands. */
    private record UnaryAlu(AluOp op, String constant) {}
    private static final Map<OperatorUnary, UnaryAlu> WIDE_UNARY = Map.of(
            Operators.NEG, new UnaryAlu(AluOp.MINUS, "0"),
            Operators.BOOL_NOT, new UnaryAlu(AluOp.XOR, "-1"));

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
        if (AsmFragmentSignatureExpr.unwrapPar(srcExpr) instanceof AsmFragmentSignatureExpr.Variable source
                && isWideOperand(source) && extractBinding(source.getName()) == null) return null;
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
        AluOp adjust = incrementOp(operator);
        if (adjust != null || operator == Operators.BOOL_NOT || operator == Operators.NEG) {
            var input = AsmFragmentSignatureExpr.unwrapPar(unaryExpr.getOperand());
            // Reinterpreting a byte's sign changes no bits before a modular byte operation.
            if (input instanceof AsmFragmentSignatureExpr.Unary cast
                    && (cast.getOperator() == Operators.CAST_BYTE || cast.getOperator() == Operators.CAST_SBYTE)
                    && operandWidth(cast.getOperand()) == 1) input = cast.getOperand();
            ValueSlot operand = byteValue(input);
            if (operand == null) return null;
            boolean negate = operator == Operators.NEG;
            AluOp op = adjust != null ? adjust : negate ? AluOp.MINUS : AluOp.XOR;
            return FragmentGoal.byteAluValue(destination.node(), destination.binding(), op,
                    negate ? new ValueSlot.Const(0) : operand,
                    negate ? operand : new ValueSlot.Const(adjust != null ? 1 : 255),
                    resources, targetCpu.getCpu65xx());
        }

        if (operator == Operators.BYTE0 || operator == Operators.BYTE1
                || operator == Operators.BYTE2 || operator == Operators.BYTE3) {
            // A ByteOf input seeds a BindingOff so the graph can select an offset load.
            if (!(FragmentGoal.valueSlotFromExpr(unaryExpr) instanceof ValueSlot.ByteOf part)) return null;
            Integer width = exprByteWidth(unaryExpr.getOperand());
            if (width != null && part.byteIndex() >= width) return null;
            // Narrowing a larger operand to a word preserves both low bytes. Do not
            // discard casts that would instead require sign or zero extension.
            if (AsmFragmentSignatureExpr.unwrapPar(unaryExpr.getOperand()) instanceof AsmFragmentSignatureExpr.Unary cast
                    && (cast.getOperator() == Operators.CAST_WORD || cast.getOperator() == Operators.CAST_SWORD)) {
                Integer sourceWidth = exprByteWidth(cast.getOperand());
                if (sourceWidth == null || sourceWidth < 2) return null;
                part = new ValueSlot.ByteOf(FragmentGoal.valueSlotFromExpr(cast.getOperand()), part.byteIndex());
            }
            if (part.operand() instanceof ValueSlot.Unknown) return null;
            // An indexed byte load already reads the low byte of a little-endian word.
            boolean byteLoad = width == null || width == 1 || part.operand() instanceof ValueSlot.IndexedLoad;
            ValueSlot value = part.byteIndex() == 0 && byteLoad ? part.operand() : part;
            return FragmentGoal.byteAssignValue(
                    destination.node(), destination.binding(), value, resources, targetCpu.getCpu65xx());
        }

        if (operator == Operators.POS || operator == Operators.CAST_BYTE || operator == Operators.CAST_SBYTE) {
            return FragmentGoal.byteAssignExpr(
                    destination.node(),
                    destination.binding(),
                    unaryExpr.getOperand(),
                    resources,
                    targetCpu.getCpu65xx());
        }

        if (operator == Operators.CAST_BOOL || operator == Operators.LOGIC_NOT) {
            if (isWideOperand(unaryExpr.getOperand())) {
                var test = operator == Operators.LOGIC_NOT
                        ? AsmFragmentGeneratorCompareBranch.EQ : AsmFragmentGeneratorCompareBranch.NEQ;
                return wideTruth(unaryExpr.getOperand(), test, destination);
            }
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
        if (isWideOperand(binaryExpr.getRight())) return null;
        ByteDestination destination = byteDestination(dst);
        if (destination == null) return null;
        // Truncate only after the shift. Preserve both bytes, including an indexed high byte.
        if (isWideOperand(binaryExpr.getLeft())) {
            if (destination.node() != ResourceNode.A || binaryExpr.getOperator() != Operators.SHIFT_RIGHT
                    || !(AsmFragmentSignatureExpr.unwrapPar(binaryExpr.getRight()) instanceof AsmFragmentSignatureExpr.Number count))
                return null;
            ValueSlot source = wordValue(binaryExpr.getLeft());
            int bits = count.getNumber().getInteger().intValue();
            if (source == null || bits < 1) return null;
            ShiftOp shift = isSignedWideExpr(binaryExpr.getLeft()) ? ShiftOp.ASR : ShiftOp.LSR;
            return FragmentGoal.byteShiftValue(destination.node(), destination.binding(), shift, bits,
                    source, resources, targetCpu.getCpu65xx());
        }

        // KickC spells C shifts _rol_ and _ror_ in signatures. Incoming carry is not an operand.
        ShiftOp shiftOp;
        if (binaryExpr.getOperator() == Operators.SHIFT_LEFT) {
            shiftOp = ShiftOp.ASL;
        } else if (binaryExpr.getOperator() == Operators.SHIFT_RIGHT) {
            shiftOp = isSignedByteExpr(binaryExpr.getLeft()) ? ShiftOp.ASR : ShiftOp.LSR;
        } else {
            return null;
        }
        // Keep nested shifts structural, just as when the result goes to an indexed store.
        ValueSlot source = byteValue(binaryExpr.getLeft());
        if (source == null) return null;
        var countExpr = AsmFragmentSignatureExpr.unwrapPar(binaryExpr.getRight());
        if (countExpr instanceof AsmFragmentSignatureExpr.Number number)
            return FragmentGoal.byteShiftValue(destination.node(), destination.binding(), shiftOp,
                    number.getNumber().getInteger().intValue(), source, resources, targetCpu.getCpu65xx());

        if (operandWidth(countExpr) != 1 || !(countExpr instanceof AsmFragmentSignatureExpr.Variable || validAddress(countExpr)))
            return null;
        ValueSlot count = byteValue(countExpr);
        return FragmentGoal.byteShiftByValue(destination.node(), destination.binding(), shiftOp,
                count, source, resources, targetCpu.getCpu65xx());
    }

    /** Swap only the operands. Signedness is determined from the original expression. */
    private record Comparison(AsmFragmentSignatureExpr left, AsmFragmentGeneratorCompareBranch op,
                              AsmFragmentSignatureExpr right) {
        static Comparison normalize(AsmFragmentSignatureExpr left, AsmFragmentGeneratorCompareBranch op,
                                    AsmFragmentSignatureExpr right) {
            if (left == null || right == null || op == null) return null;
            return switch (op) {
                case GT -> new Comparison(right, AsmFragmentGeneratorCompareBranch.LT, left);
                case LE -> new Comparison(right, AsmFragmentGeneratorCompareBranch.GE, left);
                default -> new Comparison(left, op, right);
            };
        }

        BranchCond branch(boolean signed) {
            if (!signed && op == AsmFragmentGeneratorCompareBranch.GE && isZeroExpr(right)) return BranchCond.JUMP;
            return switch (op) {
                case EQ -> BranchCond.EQ;
                case NEQ -> BranchCond.NEQ;
                case LT -> signed ? BranchCond.MINUS : BranchCond.LT_U;
                case GE -> signed ? BranchCond.PLUS : BranchCond.GE_U;
                default -> throw new IllegalStateException("Unnormalized comparison " + op);
            };
        }
    }

    private static ValueSlot wordValue(AsmFragmentSignatureExpr expr) {
        return operandWidth(expr) == 2 && wideOperand(expr, 2, false) != null ? FragmentGoal.addressWord(expr) : null;
    }

    FragmentGoal buildCompareBoolAssignmentGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr) {
        if (binaryExpr == null) return null;
        ByteDestination destination = byteDestination(dst);
        if (destination == null) return null;
        AsmFragmentSignatureExpr left = binaryExpr.getLeft();
        AsmFragmentSignatureExpr right = binaryExpr.getRight();
        Comparison cmp = Comparison.normalize(left, AsmFragmentGeneratorCompareBranch.fromOperator(binaryExpr.getOperator()), right);
        if (cmp == null) return null;
        if (isWideOperand(left) || isWideOperand(right)) {
            int width = Math.max(operandWidth(left), operandWidth(right));
            boolean signed = isSignedComparison(left, right);
            WideOperand lhs = wideOperand(cmp.left(), width, signed);
            WideOperand rhs = wideOperand(cmp.right(), width, signed);
            if (lhs == null || rhs == null) return null;
            return FragmentGoal.multiByteCompareValue(destination.node(), destination.binding(),
                    lhs, rhs, cmp.op().name(), resources, targetCpu.getCpu65xx());
        }
        ValueSlot lhs = byteValue(cmp.left());
        ValueSlot rhs = byteValue(cmp.right());
        if (lhs == null || rhs == null) return null;
        ValueSlot result = new ValueSlot.CompareResult(cmp.op().name(), lhs, rhs, isSignedComparison(left, right));
        return FragmentGoal.byteAssignValue(destination.node(), destination.binding(), result, resources, targetCpu.getCpu65xx());
    }

    FragmentGoal buildTruthJumpGoal(AsmFragmentSignatureExpr condition) {
        if (isWideOperand(condition)) return wideTruth(condition, AsmFragmentGeneratorCompareBranch.NEQ, null);
        if (operandWidth(condition) != 1) return null;
        ValueSlot value = byteValue(condition);
        return value == null ? null : FragmentGoal.byteCompareBranch(value, new ValueSlot.Const(0),
                AsmFragmentGeneratorCompareBranch.NEQ.name(), false, BranchCond.NEQ, resources, targetCpu.getCpu65xx());
    }

    /** A cast, logical negation and conditional jump test exactly the same bytes. */
    private FragmentGoal wideTruth(AsmFragmentSignatureExpr expr, AsmFragmentGeneratorCompareBranch test,
                                   ByteDestination destination) {
        WideOperand value = wideOperand(expr, operandWidth(expr), false);
        if (value == null) return null;
        WideOperand zero = WideOperand.binding("0", value.width(), value.signed());
        if (destination == null)
            return FragmentGoal.multiByteCompareBranch(value, zero, test.name(), BranchCond.NEQ,
                    resources, targetCpu.getCpu65xx());
        return FragmentGoal.multiByteCompareValue(destination.node(), destination.binding(),
                value, zero, test.name(), resources, targetCpu.getCpu65xx());
    }

    FragmentGoal buildByteCompareJumpGoal(
            boolean isSigned,
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr) {
        Comparison cmp = Comparison.normalize(leftExpr, cmpBranch, rightExpr);
        if (cmp == null) return null;
        return FragmentGoal.byteCompareBranch(cmp.left(), cmp.right(), cmp.op().name(), isSigned,
                cmp.branch(isSigned), resources, targetCpu.getCpu65xx());
    }

    FragmentGoal buildMultiByteCompareJumpGoal(
            boolean isSigned,
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr) {
        Comparison cmp = Comparison.normalize(leftExpr, cmpBranch, rightExpr);
        if (cmp == null) return null;

        int width = Math.max(operandWidth(cmp.left()), operandWidth(cmp.right()));
        if (width < 2) return null;
        WideOperand left = wideOperand(cmp.left(), width, isSigned);
        WideOperand right = wideOperand(cmp.right(), width, isSigned);
        if (left == null || right == null) return null;
        return FragmentGoal.multiByteCompareBranch(left, right, cmp.op().name(),
                cmp.branch(left.signed() && right.signed()), resources, targetCpu.getCpu65xx());
    }

    FragmentGoal buildIndexedDerefLoadGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr srcExpr) {
        if (dst == null || srcExpr == null) return null;
        WideOperand wide = wideDestination(dst);
        if (wide != null) return wideCopy(wide, srcExpr);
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

    FragmentGoal buildIndexedDerefStoreGoal(AsmFragmentSignatureExpr lValue, AsmFragmentSignatureExpr rValue) {
        if (lValue == null || rValue == null) return null;
        IndexedAddress address = indexedAddress(lValue);
        if (address == null) return null;
        Integer elementWidth = exprByteWidth(lValue);
        // An opaque struct address has no intrinsic scalar width. A pointer read supplies
        // both bytes of the value being stored, just as a typed pointer destination would.
        if (elementWidth == null && "ss".equals(dereferencedType(lValue))
                && "ptr".equals(dereferencedType(AsmFragmentSignatureExpr.unwrapPar(rValue))))
            elementWidth = exprByteWidth(rValue);
        int width = elementWidth == null ? 1 : elementWidth;
        if (width > 1) {
            WideOperand dst = wideOperand(lValue, width, false);
            if (dst == null && "ss".equals(dereferencedType(lValue)) && validAddress(lValue)
                    && FragmentGoal.valueSlotFromExpr(lValue) instanceof ValueSlot.IndexedLoad load)
                dst = new WideOperand(load, width, false, 0);
            return dst == null ? null : wideStore(dst, AsmFragmentSignatureExpr.unwrapPar(rValue));
        }
        var src = AsmFragmentSignatureExpr.unwrapPar(rValue);
        ValueSlot value = byteUpdate(lValue, src, address);
        // An ALU expression on a different array needs both addresses at once.
        // Plain table stores use the scalar pointer-fetch rows and keep their index live.
        if (elementWidth != null && value == null && src instanceof AsmFragmentSignatureExpr.Binary binary) {
            WideOperand dst = wideOperand(lValue, 1, false);
            if (dst != null) {
                FragmentGoal staged = wideAlu(dst, binary);
                if (staged != null) return staged;
            }
        }
        if (value == null) value = byteValue(rValue);
        if (value == null) return null;
        return FragmentGoal.byteStoreIndirectIndexedViaScratch(
                AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_PTR_0, address.pointerValue(), address.indexValue(),
                dk.camelot64.kickc.fragment.microop.RegisterId.Y, value, resources, targetCpu.getCpu65xx());
    }

    private FragmentGoal wideStore(WideOperand dst, AsmFragmentSignatureExpr expr) {
        if (expr instanceof AsmFragmentSignatureExpr.Binary binary) {
            FragmentGoal composition = compose(dst, binary);
            if (composition != null) return composition;
            if (binary.getOperator() == Operators.SHIFT_LEFT || binary.getOperator() == Operators.SHIFT_RIGHT) {
                WideOperand source = wideOperand(binary.getLeft(), dst.width(), false);
                return dst.equals(source) ? shift(dst, binary) : null;
            }
            return wideAlu(dst, binary);
        }
        if (expr instanceof AsmFragmentSignatureExpr.Unary unary) {
            AluOp op = incrementOp(unary.getOperator());
            if (op != null) {
                WideOperand src = wideOperand(unary.getOperand(), dst.width(), false);
                return src == null ? null : FragmentGoal.multiByteAlu(dst, src,
                        WideOperand.binding("1", dst.width(), false), op, resources, targetCpu.getCpu65xx());
            }
            Cast cast = cast(unary.getOperator());
            if (cast != null && cast.width() == dst.width())
                return wideCopy(dst, unary.getOperand());
            if (WIDE_UNARY.containsKey(unary.getOperator())) return wideUnary(dst, unary);
        }
        return wideCopy(dst, expr);
    }

    private FragmentGoal wideCopy(WideOperand dst, AsmFragmentSignatureExpr expr) {
        WideOperand src = wideOperand(expr, dst.width(), false);
        return src == null ? null : FragmentGoal.multiByteCompose(dst, List.of(src), -1, dst.width(),
                resources, targetCpu.getCpu65xx());
    }

    /** A scalar read-modify-write uses the original address as the left operand. */
    private static ValueSlot byteUpdate(AsmFragmentSignatureExpr dst, AsmFragmentSignatureExpr expr,
                                        IndexedAddress address) {
        AluOp op;
        ValueSlot rhs;
        if (expr instanceof AsmFragmentSignatureExpr.Unary unary) {
            op = incrementOp(unary.getOperator());
            if (op == null || !sameSignatureExpr(dst, unary.getOperand())) return null;
            rhs = new ValueSlot.Const(1);
        } else if (expr instanceof AsmFragmentSignatureExpr.Binary binary) {
            op = AluOp.fromOperator(binary.getOperator());
            if (op == null) return null;
            if (sameSignatureExpr(dst, binary.getLeft())) rhs = byteValue(binary.getRight());
            else if (op.isCommutative() && sameSignatureExpr(dst, binary.getRight())) rhs = byteValue(binary.getLeft());
            else return null;
            if (rhs == null) return null;
        } else return null;
        return new ValueSlot.Result(op, new ValueSlot.IndexedLoad(address.pointerValue(), address.indexValue()), rhs);
    }

    private static AluOp incrementOp(OperatorUnary operator) {
        if (operator == Operators.INCREMENT) return AluOp.PLUS;
        if (operator == Operators.DECREMENT) return AluOp.MINUS;
        return null;
    }

    private static ValueSlot blockCount(AsmFragmentSignatureExpr size) {
        size = AsmFragmentSignatureExpr.unwrapPar(size);
        if (size instanceof AsmFragmentSignatureExpr.Number number) {
            long count = number.getNumber().getInteger();
            if (count < 0 || count > 0xffff) return null;
            return count < 256 ? new ValueSlot.Const((int) count) : new ValueSlot.WordValue(
                    new ValueSlot.Const((int) count & 0xff), new ValueSlot.Const((int) count >>> 8));
        }
        if (!(size instanceof AsmFragmentSignatureExpr.Variable)) return null;
        if (size.getName().startsWith("vb")) return byteValue(size);
        if (size.getName().startsWith("vw") && extractBinding(size.getName()) != null)
            return FragmentGoal.addressWord(size);
        return null;
    }

    FragmentGoal buildMemsetGoal(AsmFragmentSignatureExpr lValue, AsmFragmentSignatureExpr.Memset fill) {
        if (lValue == null || fill == null || !validAddress(AsmFragmentSignatureExpr.unwrapPar(lValue))) return null;
        IndexedAddress dst = indexedAddress(lValue);
        ValueSlot count = blockCount(fill.getSize());
        if (dst == null || count == null) return null;
        return FragmentGoal.memsetIndirectIndexedViaScratch(AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_PTR_0,
                dk.camelot64.kickc.fragment.microop.RegisterId.Y, dst.pointerValue(), dst.indexValue(),
                count, resources, targetCpu.getCpu65xx());
    }

    FragmentGoal buildMemcpyGoal(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr.Memcpy memcpyExpr) {
        if (lValue == null || memcpyExpr == null || !validAddress(AsmFragmentSignatureExpr.unwrapPar(lValue))
                || !validAddress(AsmFragmentSignatureExpr.unwrapPar(memcpyExpr.getSource()))) return null;
        IndexedAddress dstAddress = indexedAddress(lValue);
        IndexedAddress srcAddress = indexedAddress(memcpyExpr.getSource());
        ValueSlot countValue = blockCount(memcpyExpr.getSize());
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
        if (!(AsmFragmentSignatureExpr.unwrapPar(assignment.getLValue()) instanceof AsmFragmentSignatureExpr.Variable dstVar)) return null;

        WideOperand dst = wideDestination(dstVar);
        if (dst == null) return null;

        AsmFragmentSignatureExpr rValue = AsmFragmentSignatureExpr.unwrapPar(assignment.getRValue());
        if (rValue instanceof AsmFragmentSignatureExpr.Variable)
            return convert(dst, rValue, null);

        if (rValue instanceof AsmFragmentSignatureExpr.Unary unaryExpr) {
            OperatorUnary operator = unaryExpr.getOperator();
            AsmFragmentSignatureExpr unaryOperand = AsmFragmentSignatureExpr.unwrapPar(unaryExpr.getOperand());
            if (AssignmentField.forRead(operator) != null) return wideCopy(dst, unaryExpr);
            if (operator == Operators.ADDRESS_OF && unaryOperand instanceof AsmFragmentSignatureExpr.DerefSimple derefSimple) {
                ValueSlot pointer = FragmentGoal.pointerWordValueFromExpr(derefSimple.getPointer());
                if (pointer == null || pointer instanceof ValueSlot.Unknown) return null;
                return buildWideByteVectorGoal(dstVar, lowBytes(pointer, 2));
            }
            if (WIDE_UNARY.containsKey(operator)) return wideUnary(dst, unaryExpr);
            Cast cast = cast(operator);
            if (cast != null) return convert(dst, unaryOperand, cast);
        }
        return null;
    }

    private static Cast cast(OperatorUnary op) {
        return op instanceof OperatorCastPtr ? new Cast(2, false) : CASTS.get(op);
    }

    private FragmentGoal wideUnary(WideOperand dst, AsmFragmentSignatureExpr.Unary expr) {
        UnaryAlu row = WIDE_UNARY.get(expr.getOperator());
        WideOperand source = wideOperand(expr.getOperand(), dst.width(), false);
        if (row == null || source == null || source.width() != dst.width()) return null;
        return FragmentGoal.multiByteAlu(dst, WideOperand.binding(row.constant(), dst.width(), false),
                source, row.op(), resources, targetCpu.getCpu65xx());
    }

    /** Project source bytes before extending. Preserve truncation even for a wider destination. */
    private FragmentGoal convert(WideOperand dst, AsmFragmentSignatureExpr src, Cast cast) {
        int converted = cast == null ? dst.width() : Math.min(dst.width(), cast.width());
        // A register supplies one byte. Let composition emit the register store
        // and fill the remaining lanes for both implicit and explicit widening.
        // A narrower intermediate cast still needs the two-stage extension below.
        if (converted == dst.width() && (pointerOf(src) != null
                || src instanceof AsmFragmentSignatureExpr.Variable var && extractBinding(var.getName()) == null)) {
            FragmentGoal copy = wideCopy(dst, src);
            if (copy != null) return copy;
        }
        if (src instanceof AsmFragmentSignatureExpr.Number number) {
            int literal = number.getNumber().getInteger().intValue();
            List<ValueSlot> bytes = new ArrayList<>(dst.width());
            for (int i = 0; i < converted; i++) bytes.add(new ValueSlot.Const((literal >>> (8 * i)) & 255));
            if (converted < dst.width()) extend(bytes, dst.width(), cast.signed());
            return FragmentGoal.multiByteAssignValues(dst.binding(), dst.zp(), bytes, resources, targetCpu.getCpu65xx());
        }
        Integer size = exprByteWidth(src);
        if (size == null) return null;
        int copied = Math.min(size, converted);
        ValueSlot input = FragmentGoal.valueSlotFromExpr(src);
        if (input instanceof ValueSlot.Unknown) return null;
        List<ValueSlot> bytes = new ArrayList<>(dst.width());
        for (int i = 0; i < copied; i++) {
            // IndexedLoad already reads byte zero. ByteOf selects subsequent effective addresses.
            bytes.add(i == 0 && (size == 1 || input instanceof ValueSlot.IndexedLoad)
                    ? input : new ValueSlot.ByteOf(input, i));
        }
        boolean signed = isSignedByteExpr(src) || isSignedWideExpr(src);
        extend(bytes, converted, signed);
        if (converted < dst.width()) extend(bytes, dst.width(), cast.signed());
        return FragmentGoal.multiByteAssignValues(dst.binding(), dst.zp(), bytes, resources, targetCpu.getCpu65xx());
    }

    private static void extend(List<ValueSlot> bytes, int width, boolean signed) {
        if (width <= bytes.size()) return;
        ValueSlot fill = signed ? new ValueSlot.SignExtend(bytes.get(bytes.size() - 1)) : new ValueSlot.Binding("0");
        while (bytes.size() < width) bytes.add(fill);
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
        WideOperand output = wideDestination(dst);
        if (output == null || output.width() != 4) return null;
        return parts(output, 1, makelong4Expr.getByte0(), makelong4Expr.getByte1(),
                makelong4Expr.getByte2(), makelong4Expr.getByte3());
    }

    private static final Map<OperatorBinary, Integer> CONCAT = Map.of(Operators.WORD, 1, Operators.DWORD, 2);

    private FragmentGoal parts(WideOperand dst, int width, AsmFragmentSignatureExpr... expressions) {
        if (width * expressions.length > dst.width()) return null;
        List<WideOperand> sources = new ArrayList<>(expressions.length);
        for (var expr : expressions) {
            WideOperand source = wideOperand(expr, width, false);
            if (source == null) return null;
            sources.add(source);
        }
        return FragmentGoal.multiByteCompose(dst, sources, -1, width, resources, targetCpu.getCpu65xx());
    }

    FragmentGoal buildWideBinaryAssignmentGoal(AsmFragmentSignatureExpr.Variable dst,
                                               AsmFragmentSignatureExpr.Binary binaryExpr) {
        if (dst == null || binaryExpr == null) return null;
        WideOperand output = wideDestination(dst);
        return output == null ? null : compose(output, binaryExpr);
    }

    private FragmentGoal compose(WideOperand dst, AsmFragmentSignatureExpr.Binary expr) {
        Integer size = CONCAT.get(expr.getOperator());
        if (size != null) return parts(dst, size, expr.getRight(), expr.getLeft());
        AssignmentField part = AssignmentField.forWrite(expr.getOperator());
        if (part == null || !part.fits(dst.width())) return null;
        WideOperand base = wideOperand(expr.getLeft(), dst.width(), false);
        WideOperand replacement = wideOperand(expr.getRight(), part.width(), false);
        if (base == null || replacement == null) return null;
        return FragmentGoal.multiByteCompose(dst, List.of(base, replacement), part.offset(), part.width(),
                resources, targetCpu.getCpu65xx());
    }

    FragmentGoal buildWideAluGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr) {
        if (dst == null || binaryExpr == null) return null;
        WideOperand destination = wideDestination(dst);
        if (destination == null) return null;

        return wideAlu(destination, binaryExpr);
    }

    /** Discard high source bytes only for operators whose output bits are independent. */
    private static WideOperand bitwiseInput(AsmFragmentSignatureExpr expr, int width, boolean project) {
        int size = project ? Math.max(width, operandWidth(expr)) : width;
        WideOperand source = wideOperand(expr, size, false);
        return source == null || source.width() <= width ? source
                : new WideOperand(source.value(), width, false, source.offset());
    }

    private FragmentGoal wideAlu(WideOperand destination, AsmFragmentSignatureExpr.Binary binaryExpr) {
        AluOp aluOp = AluOp.fromOperator(binaryExpr.getOperator());
        if (aluOp == null) return null;

        OperatorBinary op = binaryExpr.getOperator();
        boolean project = op == Operators.BOOL_AND || op == Operators.BOOL_OR || op == Operators.BOOL_XOR;
        WideOperand left = bitwiseInput(binaryExpr.getLeft(), destination.width(), project);
        WideOperand right = bitwiseInput(binaryExpr.getRight(), destination.width(), project);
        if (left == null || right == null) return null;
        return FragmentGoal.multiByteAlu(destination, left, right, aluOp, resources, targetCpu.getCpu65xx());
    }

    FragmentGoal buildWideBinaryIncDecGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr) {
        if (binaryExpr == null) return null;
        AluOp op = AluOp.fromOperator(binaryExpr.getOperator());
        if (op != AluOp.PLUS && op != AluOp.MINUS) return null;
        if (isLiteralOne(binaryExpr.getRight())) return wideIncDec(dst, binaryExpr.getLeft(), op);
        if (op.isCommutative() && isLiteralOne(binaryExpr.getLeft())) return wideIncDec(dst, binaryExpr.getRight(), op);
        return null;
    }

    FragmentGoal buildWideUnaryIncDecGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Unary unaryExpr) {
        if (unaryExpr == null) return null;
        return wideIncDec(dst, unaryExpr.getOperand(), incrementOp(unaryExpr.getOperator()));
    }

    private FragmentGoal wideIncDec(AsmFragmentSignatureExpr.Variable dst, AsmFragmentSignatureExpr operand, AluOp op) {
        if (op == null) return null;
        WideOperand destination = wideDestination(dst);
        if (destination == null) return null;
        if (!(AsmFragmentSignatureExpr.unwrapPar(operand) instanceof AsmFragmentSignatureExpr.Variable var)) return null;
        WideOperand source = wideDestination(var);
        if (source == null || source.width() != destination.width()) return null;
        return FragmentGoal.multiByteIncDec(destination, source, op == AluOp.PLUS, resources, targetCpu.getCpu65xx());
    }

    FragmentGoal buildWideShiftGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr) {
        if (dst == null || binaryExpr == null) return null;
        WideOperand destination = wideDestination(dst);
        if (destination == null) return null;

        return shift(destination, binaryExpr);
    }

    private FragmentGoal shift(WideOperand destination, AsmFragmentSignatureExpr.Binary expr) {
        if (expr.getOperator() != Operators.SHIFT_LEFT && expr.getOperator() != Operators.SHIFT_RIGHT) return null;
        WideOperand source = wideOperand(expr.getLeft(), destination.width(), false);
        if (source == null) return null;
        AsmFragmentSignatureExpr countExpr = AsmFragmentSignatureExpr.unwrapPar(expr.getRight());
        if (!(countExpr instanceof AsmFragmentSignatureExpr.Number)) {
            if (operandWidth(countExpr) != 1) return null;
            if (!(countExpr instanceof AsmFragmentSignatureExpr.Variable) && !validAddress(countExpr)) return null;
        }
        ValueSlot count = FragmentGoal.valueSlotFromExpr(countExpr);
        if (count instanceof ValueSlot.Unknown || count instanceof ValueSlot.Const c && c.value() < 0) return null;
        ShiftOp op = expr.getOperator() == Operators.SHIFT_LEFT ? ShiftOp.ASL : source.signed() ? ShiftOp.ASR : ShiftOp.LSR;
        return FragmentGoal.multiByteShift(destination, source, count, op, resources, targetCpu.getCpu65xx());
    }

    FragmentGoal buildByteAluGoal(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr) {
        if (binaryExpr == null) return null;
        ByteDestination destination = byteDestination(dst);
        if (destination == null) return null;
        AluOp aluOp = AluOp.fromOperator(binaryExpr.getOperator());
        if (aluOp == null) return null;
        var left = AsmFragmentSignatureExpr.unwrapPar(binaryExpr.getLeft());
        var right = AsmFragmentSignatureExpr.unwrapPar(binaryExpr.getRight());
        // Accumulator operations have a single addressable operand.
        boolean swap = aluOp.isCommutative() && right instanceof AsmFragmentSignatureExpr.Variable var
                && AsmFragmentGeneratorLocation.fromSignatureVar(var.getName()) == AsmFragmentGeneratorLocation.REG_A;
        return FragmentGoal.byteAluExpr(destination.node(), destination.binding(), aluOp,
                swap ? right : left, swap ? left : right, resources, targetCpu.getCpu65xx());
    }

    private static ByteDestination byteDestination(AsmFragmentSignatureExpr.Variable dst) {
        if (dst == null) return null;
        String dstName = dst.getName();
        if (!isByteVar(dstName)) return null;
        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        ResourceNode node = AsmFragmentGraphDirectGoals.toByteAssignTargetNode(dstLoc);
        if (node == null) return null;
        String binding = node == ResourceNode.M ? extractBinding(dstName) : null;
        return new ByteDestination(node, binding);
    }

    private static ValueSlot byteValue(AsmFragmentSignatureExpr expr) {
        if (AsmFragmentSignatureExpr.unwrapPar(expr) instanceof AsmFragmentSignatureExpr.Binary shift
                && (shift.getOperator() == Operators.SHIFT_LEFT || shift.getOperator() == Operators.SHIFT_RIGHT)) {
            if (operandWidth(shift.getLeft()) != 1) return null;
            ValueSlot source = byteValue(shift.getLeft());
            ValueSlot count = byteValue(shift.getRight());
            if (source == null || count == null) return null;
            ShiftOp op = shift.getOperator() == Operators.SHIFT_LEFT ? ShiftOp.ASL
                    : isSignedByteExpr(shift.getLeft()) ? ShiftOp.ASR : ShiftOp.LSR;
            if (count instanceof ValueSlot.Const bits)
                return bits.value() == 0 ? source : new ValueSlot.Shifted(op, bits.value(), source);
            return operandWidth(shift.getRight()) == 1 ? new ValueSlot.ShiftedBy(op, count, source) : null;
        }
        ValueSlot slot = FragmentGoal.valueSlotFromExpr(expr);
        // A byte load at a little-endian address already selects the low byte.
        if (slot instanceof ValueSlot.ByteOf part && part.byteIndex() == 0
                && part.operand() instanceof ValueSlot.IndexedLoad) return part.operand();
        return ValueSlot.isSubterm(ValueSlot.UNKNOWN, slot) ? null : slot;
    }

    private FragmentGoal buildWideByteVectorGoal(
            AsmFragmentSignatureExpr.Variable dst,
            List<ValueSlot> byteValues) {
        if (dst == null || byteValues == null || byteValues.isEmpty()) return null;
        for (ValueSlot byteValue : byteValues) {
            if (byteValue == null || byteValue instanceof ValueSlot.Unknown) return null;
        }
        WideOperand destination = wideDestination(dst);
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

    private static boolean isLiteralOne(AsmFragmentSignatureExpr expr) {
        return AsmFragmentSignatureExpr.unwrapPar(expr) instanceof AsmFragmentSignatureExpr.Number number
                && number.getNumber().getInteger().intValue() == 1;
    }

    private static int operandWidth(AsmFragmentSignatureExpr expr) {
        Integer width = exprByteWidth(expr);
        return width == null ? 0 : width;
    }

    /** Keep source width and sign separate from the requested result width. */
    static WideOperand wideOperand(AsmFragmentSignatureExpr expr, int width, boolean literalSigned) {
        expr = AsmFragmentSignatureExpr.unwrapPar(expr);
        if (expr instanceof AsmFragmentSignatureExpr.Number number)
            return WideOperand.binding(number.getName(), width, literalSigned);
        if (expr instanceof AsmFragmentSignatureExpr.Unary unary) {
            AssignmentField part = AssignmentField.forRead(unary.getOperator());
            if (part == null || part.width() > width) return null;
            var base = AsmFragmentSignatureExpr.unwrapPar(unary.getOperand());
            int available = operandWidth(base);
            if (available == 0) return null;
            if (part.offset() == 0 && available < part.width())
                return wideOperand(base, available, false);
            WideOperand operand = wideOperand(base, available, false);
            if (operand == null) return null;
            if (part.offset() >= available && !isSignedWideExpr(base) && !isSignedByteExpr(base))
                return WideOperand.binding("0", part.width(), false);
            if (!part.fits(available)) return null;
            return new WideOperand(operand.value(), part.width(), false, operand.offset() + part.offset());
        }
        int size = operandWidth(expr);
        if (size == 0 || size > width) return null;
        if (expr instanceof AsmFragmentSignatureExpr.Variable var) {
            var location = AsmFragmentGeneratorLocation.fromSignatureVar(var.getName());
            if (location == null || location.isRegister() && size > 1) return null;
        } else if (!validAddress(expr)) return null;
        ValueSlot value = FragmentGoal.valueSlotFromExpr(expr);
        if (value instanceof ValueSlot.Unknown) return null;
        return new WideOperand(value, size, isSignedByteExpr(expr) || isSignedWideExpr(expr), 0);
    }

    static boolean validAddress(AsmFragmentSignatureExpr expr) {
        AsmFragmentSignatureExpr base = pointerOf(expr);
        if (base == null) return false;
        if (expr instanceof AsmFragmentSignatureExpr.DerefIdx indexed) {
            var idx = AsmFragmentSignatureExpr.unwrapPar(indexed.getIndex());
            if (!(idx instanceof AsmFragmentSignatureExpr.Number)
                    && !(idx instanceof AsmFragmentSignatureExpr.Variable && operandWidth(idx) == 1)) return false;
        }
        if (base instanceof AsmFragmentSignatureExpr.Variable var)
            return extractBinding(var.getName()) != null && (var.getName().startsWith("p") || var.getName().startsWith("q"));
        return validAddress(base);
    }

    private static boolean isSignedWideExpr(AsmFragmentSignatureExpr expr) {
        if (!(AsmFragmentSignatureExpr.unwrapPar(expr) instanceof AsmFragmentSignatureExpr.Variable variable)) {
            String type = dereferencedType(AsmFragmentSignatureExpr.unwrapPar(expr));
            return "ws".equals(type) || "ds".equals(type) || "ts".equals(type);
        }
        AsmFragmentGeneratorMultiByteType type = AsmFragmentGeneratorMultiByteType.fromVarName(variable.getName());
        return type != null && type.isSigned();
    }

    private static boolean isSignedByteExpr(AsmFragmentSignatureExpr expr) {
        expr = AsmFragmentSignatureExpr.unwrapPar(expr);
        if (expr instanceof AsmFragmentSignatureExpr.Binary shift
                && (shift.getOperator() == Operators.SHIFT_LEFT || shift.getOperator() == Operators.SHIFT_RIGHT))
            return isSignedByteExpr(shift.getLeft());
        if (expr instanceof AsmFragmentSignatureExpr.Variable variable)
            return variable.getName() != null && variable.getName().startsWith("vbs");
        if (expr instanceof AsmFragmentSignatureExpr.Unary unary) return unary.getOperator() == Operators.CAST_SBYTE;
        return "bs".equals(dereferencedType(expr));
    }

    private static ValueSlot pointerWord(AsmFragmentSignatureExpr expr) {
        return FragmentGoal.addressWord(expr);
    }

    private static IndexedAddress indexedAddress(AsmFragmentSignatureExpr lValue) {
        ValueSlot pointerValue;
        ValueSlot indexValue;
        AsmFragmentSignatureExpr lValueU = AsmFragmentSignatureExpr.unwrapPar(lValue);
        if (lValueU instanceof AsmFragmentSignatureExpr.DerefSimple derefSimple) {
            pointerValue = pointerWord(derefSimple.getPointer());
            indexValue = new ValueSlot.Const(0);
        } else if (lValueU instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx) {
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

    static boolean isWideOperand(AsmFragmentSignatureExpr expr) {
        Integer width = exprByteWidth(expr);
        return width != null && width > 1;
    }

    static boolean isSignedComparison(AsmFragmentSignatureExpr left, AsmFragmentSignatureExpr right) {
        AsmFragmentSignatureExpr typed = AsmFragmentSignatureExpr.unwrapPar(left)
                instanceof AsmFragmentSignatureExpr.Number ? right : left;
        return isSignedByteExpr(typed) || isSignedWideExpr(typed);
    }

    private static boolean isZeroExpr(AsmFragmentSignatureExpr expr) {
        return AsmFragmentSignatureExpr.unwrapPar(expr) instanceof AsmFragmentSignatureExpr.Number number && "0".equals(number.getName());
    }

    private static Integer exprByteWidth(AsmFragmentSignatureExpr expr) {
        expr = AsmFragmentSignatureExpr.unwrapPar(expr);
        if (expr instanceof AsmFragmentSignatureExpr.Variable var) {
            Integer width = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(var.getName());
            if (width != null) return width;
            return isByteVar(var.getName()) ? 1 : null;
        }
        String element = dereferencedType(expr);
        if (element != null) return switch (element.charAt(0)) {
            case 'b' -> 1;
            case 'w', 'v', 'p' -> 2;
            case 't' -> 3;
            case 'd' -> 4;
            default -> null;
        };
        if (expr instanceof AsmFragmentSignatureExpr.Unary unary) {
            Cast cast = cast(unary.getOperator());
            if (cast != null) return cast.width();
            AssignmentField part = AssignmentField.forRead(unary.getOperator());
            if (part != null) return part.width();
            if (unary.getOperator() == Operators.POS) return 1;
        }
        return null;
    }

    private static AsmFragmentSignatureExpr pointerOf(AsmFragmentSignatureExpr expr) {
        if (expr instanceof AsmFragmentSignatureExpr.DerefSimple d) return AsmFragmentSignatureExpr.unwrapPar(d.getPointer());
        if (expr instanceof AsmFragmentSignatureExpr.DerefIdx d) return AsmFragmentSignatureExpr.unwrapPar(d.getPointer());
        return null;
    }

    /** A single dereference of q yields a pointer. Only the second exposes the element type. */
    static String dereferencedType(AsmFragmentSignatureExpr expr) {
        AsmFragmentSignatureExpr pointer = pointerOf(expr);
        if (pointer == null) return null;
        AsmFragmentSignatureExpr base = pointerOf(pointer);
        if (!((base == null ? pointer : base) instanceof AsmFragmentSignatureExpr.Variable variable)) return null;
        String name = variable.getName();
        if (name == null || name.length() < 3) return null;
        if (base == null && name.startsWith("q")) return "ptr";
        if (base != null && !name.startsWith("q")) return null;
        return name.substring(1, 3);
    }

    private record ByteDestination(ResourceNode node, String binding) {
    }

    private static WideOperand wideDestination(AsmFragmentSignatureExpr.Variable dst) {
        if (dst == null) return null;
        String dstName = dst.getName();
        Integer width = exprByteWidth(dst);
        if (width == null || width <= 1) return null;
        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        if (dstLoc != AsmFragmentGeneratorLocation.MEMORY && dstLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        return WideOperand.binding(extractBinding(dstName), width, isSignedWideExpr(dst));
    }

    private record IndexedAddress(ValueSlot pointerValue, ValueSlot indexValue) {
    }
}


