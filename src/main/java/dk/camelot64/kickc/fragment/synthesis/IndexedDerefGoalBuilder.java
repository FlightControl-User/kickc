package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.ValueSlot;

/**
 * Instance-based builder for indexed/deref ValueSlot structures.
 * <p>
 * This narrows the live use of static structural helper bags while keeping goal
 * construction explicit and AST-driven.
 */
final class IndexedDerefGoalBuilder {

    ValueSlot byteValue(AsmFragmentSignatureExpr expr) {
        return AsmFragmentIndexedGoalExprs.byteValueSlot(expr);
    }

    ValueSlot pointerWord(AsmFragmentSignatureExpr expr) {
        return AsmFragmentIndexedGoalExprs.pointerWordValue(expr);
    }

    ValueSlot qPointerWord(String binding) {
        return AsmFragmentIndexedGoalExprs.qPointerWord(binding);
    }

    ValueSlot memPointerWord(String binding) {
        return AsmFragmentIndexedGoalExprs.memPointerWord(binding);
    }

    ValueSlot nestedQDerefIdxByteLoad(AsmFragmentSignatureExpr expr) {
        return AsmFragmentIndexedGoalExprs.nestedQDerefIdxByteLoad(expr);
    }

    ValueSlot nestedQIndexedPointerLoad(AsmFragmentSignatureExpr expr) {
        return AsmFragmentIndexedGoalExprs.nestedQIndexedPointerLoad(expr);
    }
}

