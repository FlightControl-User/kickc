package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.AluOp;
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

    static ValueSlot qPointerWord(String binding) {
        ValueSlot base = new ValueSlot.Binding(binding);
        return new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)),
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(1)));
    }

    static ValueSlot memPointerWord(String binding) {
        ValueSlot base = new ValueSlot.Binding(binding);
        return new ValueSlot.WordValue(
                new ValueSlot.ByteOf(base, 0),
                new ValueSlot.ByteOf(base, 1));
    }

    static ValueSlot nestedQDerefIdxByteLoad(AsmFragmentSignatureExpr expr) {
        if (!(expr instanceof AsmFragmentSignatureExpr.DerefIdx outer)) return null;
        if (!(outer.getPointer() instanceof AsmFragmentSignatureExpr.DerefSimple inner)) return null;
        if (!(inner.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(outer.getIndex() instanceof AsmFragmentSignatureExpr.Variable idxVar)) return null;

        String ptrName = ptrVar.getName();
        String idxName = idxVar.getName();
        if (!ptrName.startsWith("qb")) return null;
        AsmFragmentGeneratorLocation ptrLoc = AsmFragmentGeneratorLocation.fromSignatureVar(ptrName);
        AsmFragmentGeneratorLocation idxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(idxName);
        if (ptrLoc != AsmFragmentGeneratorLocation.CONSTANT && ptrLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (idxLoc != AsmFragmentGeneratorLocation.REG_Y) return null;

        String ptrBinding = AsmFragmentTableGenerator.extractBinding(ptrName);
        return ptrBinding == null ? null : new ValueSlot.IndexedLoad(qPointerWord(ptrBinding), new ValueSlot.Binding("yval"));
    }

    static ValueSlot nestedQIndexedPointerLoad(AsmFragmentSignatureExpr expr) {
        if (!(expr instanceof AsmFragmentSignatureExpr.DerefIdx outer)) return null;
        if (!(outer.getPointer() instanceof AsmFragmentSignatureExpr.DerefIdx innerPtr)) return null;
        if (!(innerPtr.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(innerPtr.getIndex() instanceof AsmFragmentSignatureExpr.Variable innerIdxVar)) return null;
        if (!(outer.getIndex() instanceof AsmFragmentSignatureExpr.Variable outerIdxVar)) return null;

        String ptrName = ptrVar.getName();
        String innerIdxName = innerIdxVar.getName();
        String outerIdxName = outerIdxVar.getName();
        if (!ptrName.startsWith("qb")) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrName) != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(innerIdxName) != AsmFragmentGeneratorLocation.REG_Y) return null;

        AsmFragmentGeneratorLocation outerIdxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(outerIdxName);
        if (outerIdxLoc != AsmFragmentGeneratorLocation.MEMORY && outerIdxLoc != AsmFragmentGeneratorLocation.REG_X) return null;

        String ptrBinding = AsmFragmentTableGenerator.extractBinding(ptrName);
        String outerIdxBinding = AsmFragmentTableGenerator.extractBinding(outerIdxName);
        if (ptrBinding == null || (outerIdxLoc == AsmFragmentGeneratorLocation.MEMORY && outerIdxBinding == null)) return null;

        ValueSlot ptrWord = new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(qPointerWord(ptrBinding), new ValueSlot.Binding("yval")),
                new ValueSlot.IndexedLoad(
                        qPointerWord(ptrBinding),
                        new ValueSlot.Result(AluOp.PLUS, new ValueSlot.Binding("yval"), new ValueSlot.Const(1))));
        ValueSlot outerIdxValue = outerIdxLoc == AsmFragmentGeneratorLocation.REG_X
                ? new ValueSlot.Binding("xval")
                : new ValueSlot.Binding(outerIdxBinding);
        return new ValueSlot.IndexedLoad(ptrWord, outerIdxValue);
    }
}