package dk.camelot64.kickc.fragment.synthesis;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.ValueSlot;
/**
 * Structural goal-building helpers for indexed / indirect pointer expressions.
 */
final class AsmFragmentIndexedGoalExprs {
    private AsmFragmentIndexedGoalExprs() {
    }
    static ValueSlot byteValueSlot(AsmFragmentSignatureExpr expr) {
        ValueSlot slot = FragmentGoal.valueSlotFromExpr(expr);
        return slot instanceof ValueSlot.Unknown ? null : slot;
    }
    static ValueSlot pointerWordValue(AsmFragmentSignatureExpr expr) {
        return FragmentGoal.pointerWordValueFromExpr(expr);
    }
}