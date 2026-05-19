package dk.camelot64.kickc.fragment.synthesis.graph;

import java.util.OptionalInt;

/**
 * Canonical algebra helpers for flat +/- constant result forms used by graph goals and transitions.
 */
final class ValueSlotAlgebra {

    private ValueSlotAlgebra() {
    }

    static ValueSlot canonicalResult(AluOp op, ValueSlot left, ValueSlot right) {
        if ((op == AluOp.PLUS || op == AluOp.MINUS) && right instanceof ValueSlot.Const c) {
            return applyDelta(left, op == AluOp.PLUS ? c.value() : -c.value());
        }
        return new ValueSlot.Result(op, left, right);
    }

    static ValueSlot applyDelta(ValueSlot current, int signedDelta) {
        DeltaForm form = toDeltaForm(current);
        int totalDelta = form.delta() + signedDelta;
        return fromDelta(form.base(), totalDelta);
    }

    static OptionalInt remainingDeltaTo(ValueSlot current, ValueSlot target) {
        DeltaForm currentForm = toDeltaForm(current);
        DeltaForm targetForm = toDeltaForm(target);
        if (!currentForm.base().equals(targetForm.base())) return OptionalInt.empty();
        return OptionalInt.of(targetForm.delta() - currentForm.delta());
    }

    static ValueSlot applyShift(ShiftOp shiftOp, ValueSlot current) {
        if (current instanceof ValueSlot.Shifted sh && sh.op() == shiftOp) {
            return new ValueSlot.Shifted(shiftOp, sh.count() + 1, sh.operand());
        }
        return new ValueSlot.Shifted(shiftOp, 1, current);
    }

    static ValueSlot applyShift(ShiftOp shiftOp, ValueSlot current, int count) {
        ValueSlot shifted = current;
        for (int i = 0; i < count; i++) {
            shifted = applyShift(shiftOp, shifted);
        }
        return shifted;
    }

    private static DeltaForm toDeltaForm(ValueSlot value) {
        if (value instanceof ValueSlot.Const c) {
            return new DeltaForm(ValueSlot.UNKNOWN, c.value());
        }
        if (value instanceof ValueSlot.Result r && r.right() instanceof ValueSlot.Const c) {
            if (r.op() == AluOp.PLUS || r.op() == AluOp.MINUS) {
                DeltaForm left = toDeltaForm(r.left());
                int signed = r.op() == AluOp.PLUS ? c.value() : -c.value();
                return new DeltaForm(left.base(), left.delta() + signed);
            }
        }
        return new DeltaForm(value, 0);
    }

    private static ValueSlot fromDelta(ValueSlot base, int signedDelta) {
        if (base instanceof ValueSlot.Unknown) {
            return new ValueSlot.Const(signedDelta);
        }
        if (signedDelta == 0) return base;
        if (signedDelta > 0) return new ValueSlot.Result(AluOp.PLUS, base, new ValueSlot.Const(signedDelta));
        return new ValueSlot.Result(AluOp.MINUS, base, new ValueSlot.Const(-signedDelta));
    }

    private record DeltaForm(ValueSlot base, int delta) {
    }
}



