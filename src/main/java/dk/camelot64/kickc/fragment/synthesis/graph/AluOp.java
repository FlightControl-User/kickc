package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.Operators;

import java.util.function.Function;
import java.util.function.UnaryOperator;

/** Scalar accumulator operations in edge generation order. */
public enum AluOp {
    PLUS (true,  CarryState.CLEAR, MicroOp.Adc::new, v -> new ValueSlot.Shifted(ShiftOp.ASL, 1, v), Operators.PLUS),
    MINUS(false, CarryState.SET,   MicroOp.Sbc::new, AluOp::zero, Operators.MINUS),
    AND  (true,  null,             MicroOp.And::new, UnaryOperator.identity(), Operators.BOOL_AND, Operators.LOGIC_AND),
    OR   (true,  null,             MicroOp.Ora::new, UnaryOperator.identity(), Operators.BOOL_OR, Operators.LOGIC_OR),
    XOR  (true,  null,             MicroOp.Eor::new, AluOp::zero, Operators.BOOL_XOR);

    private final boolean commutative;
    private final CarryState requiredCarry;
    private final Function<Addr, MicroOp> operation;
    private final UnaryOperator<ValueSlot> equalOperands;
    private final OperatorBinary[] operators;

    AluOp(boolean commutative, CarryState requiredCarry, Function<Addr, MicroOp> operation,
          UnaryOperator<ValueSlot> equalOperands, OperatorBinary... operators) {
        this.commutative = commutative;
        this.requiredCarry = requiredCarry;
        this.operation = operation;
        this.equalOperands = equalOperands;
        this.operators = operators;
    }

    private static ValueSlot zero(ValueSlot ignored) { return new ValueSlot.Binding("0"); }

    /** Normalize identical operands at goal construction, before selecting any instructions. */
    ValueSlot goal(ValueSlot left, ValueSlot right) {
        return left.equals(right) ? equalOperands.apply(left) : ValueSlotAlgebra.canonicalResult(this, left, right);
    }

    MicroOp carrySetup() {
        if (requiredCarry == null) return null;
        return requiredCarry == CarryState.CLEAR ? new MicroOp.Clc() : new MicroOp.Sec();
    }

    /** Return null for operators without an accumulator instruction. */
    public static AluOp fromOperator(OperatorBinary operator) {
        for (AluOp op : values()) {
            for (OperatorBinary candidate : op.operators) {
                if (candidate == operator) return op;
            }
        }
        return null;
    }

    public boolean isCommutative() {
        return commutative;
    }

    /** Null for operations that do not consume carry. */
    public CarryState requiredCarry() {
        return requiredCarry;
    }

    /** The instruction alone, for example when propagating carry between bytes. */
    public MicroOp toMicroOp(Addr addr) {
        return operation.apply(addr);
    }

    /** Append a scalar operation with its carry setup, leaving the builder unchanged if unsupported. */
    boolean appendTo(MicroOps.Builder builder, Addr addr, Cpu65xx cpu) {
        MicroOp op = toMicroOp(addr);
        if (op.info(cpu) == null) return false;
        MicroOp setup = carrySetup();
        if (setup != null) {
            if (setup.info(cpu) == null) return false;
            builder.add(setup);
        }
        builder.add(op);
        return true;
    }
}
