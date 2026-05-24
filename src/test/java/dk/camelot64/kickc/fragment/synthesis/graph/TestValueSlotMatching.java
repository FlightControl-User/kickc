package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.operators.Operators;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Structural matching tests for the Stage 2 ValueSlot variants.
 */
public class TestValueSlotMatching {

    @Test
    public void constMatches_sameLiteralOnly() {
        ValueSlot current = new ValueSlot.Const(7);

        assertTrue(current.matches(new ValueSlot.Const(7)));
        assertFalse(current.matches(new ValueSlot.Const(8)));
    }

    @Test
    public void wordValueMatches_recursivelyAndHonorsWildcardGoals() {
        ValueSlot current = new ValueSlot.WordValue(
                new ValueSlot.Binding("m1"),
                new ValueSlot.Const(2));

        assertTrue(current.matches(new ValueSlot.WordValue(
                new ValueSlot.Binding("m1"),
                new ValueSlot.Const(2))));
        assertTrue(current.matches(new ValueSlot.WordValue(
                new ValueSlot.Binding("m1"),
                ValueSlot.UNKNOWN)));
        assertFalse(current.matches(new ValueSlot.WordValue(
                new ValueSlot.Binding("m1"),
                new ValueSlot.Const(3))));
    }

    @Test
    public void compareResultMatches_opSignednessAndOperandsStructurally() {
        ValueSlot current = new ValueSlot.CompareResult(
                "lt",
                new ValueSlot.Binding("aval"),
                new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Binding("yval")),
                true);

        assertTrue(current.matches(new ValueSlot.CompareResult(
                "lt",
                new ValueSlot.Binding("aval"),
                new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Binding("yval")),
                true)));
        assertFalse(current.matches(new ValueSlot.CompareResult(
                "lt",
                new ValueSlot.Binding("aval"),
                new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Binding("yval")),
                false)));
        assertFalse(current.matches(new ValueSlot.CompareResult(
                "ge",
                new ValueSlot.Binding("aval"),
                new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Binding("yval")),
                true)));
    }

    @Test
    public void branchTakenMatches_sameConditionOnly() {
        ValueSlot current = new ValueSlot.BranchTaken(BranchCond.EQ);

        assertTrue(current.matches(new ValueSlot.BranchTaken(BranchCond.EQ)));
        assertFalse(current.matches(new ValueSlot.BranchTaken(BranchCond.NEQ)));
    }

    @Test
    public void valueSlotFromExpr_normalizesIndexedGoalUnaryByteShapes() {
        AsmFragmentSignatureExpr.Variable value = new AsmFragmentSignatureExpr.Variable("vbuc1", null);

        assertEquals(new ValueSlot.Binding("c1"),
                FragmentGoal.valueSlotFromExpr(new AsmFragmentSignatureExpr.Unary(Operators.POS, value)));
        assertEquals(new ValueSlot.Result(AluOp.PLUS, new ValueSlot.Binding("c1"), new ValueSlot.Const(1)),
                FragmentGoal.valueSlotFromExpr(new AsmFragmentSignatureExpr.Unary(Operators.INCREMENT, value)));
        assertEquals(new ValueSlot.Result(AluOp.MINUS, new ValueSlot.Binding("c1"), new ValueSlot.Const(1)),
                FragmentGoal.valueSlotFromExpr(new AsmFragmentSignatureExpr.Unary(Operators.DECREMENT, value)));
        assertEquals(new ValueSlot.Result(AluOp.XOR, new ValueSlot.Binding("c1"), new ValueSlot.Const(0xff)),
                FragmentGoal.valueSlotFromExpr(new AsmFragmentSignatureExpr.Unary(Operators.BOOL_NOT, value)));
        assertEquals(new ValueSlot.Result(AluOp.MINUS, new ValueSlot.Const(0), new ValueSlot.Binding("c1")),
                FragmentGoal.valueSlotFromExpr(new AsmFragmentSignatureExpr.Unary(Operators.NEG, value)));
        assertEquals(new ValueSlot.ByteOf(new ValueSlot.Binding("c1"), 0),
                FragmentGoal.valueSlotFromExpr(new AsmFragmentSignatureExpr.Unary(Operators.CAST_BYTE, value)));
    }

    @Test
    public void pointerWordValueFromExpr_modelsNestedQAndIndexedPointerShapes() {
        AsmFragmentSignatureExpr.Variable qPointer = new AsmFragmentSignatureExpr.Variable("qbuz1", null);

        assertEquals(new ValueSlot.WordValue(
                        new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Const(0)),
                        new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Const(1))),
                FragmentGoal.pointerWordValueFromExpr(qPointer));

        AsmFragmentSignatureExpr nestedQ = new AsmFragmentSignatureExpr.DerefSimple(qPointer);
        assertEquals(new ValueSlot.WordValue(
                        new ValueSlot.IndexedLoad(
                                new ValueSlot.WordValue(
                                        new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Const(0)),
                                        new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Const(1))),
                                new ValueSlot.Const(0)),
                        new ValueSlot.IndexedLoad(
                                new ValueSlot.WordValue(
                                        new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Const(0)),
                                        new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Const(1))),
                                new ValueSlot.Const(1))),
                FragmentGoal.pointerWordValueFromExpr(nestedQ));

        AsmFragmentSignatureExpr indexedPointer = new AsmFragmentSignatureExpr.DerefIdx(
                qPointer,
                new AsmFragmentSignatureExpr.Variable("vbuyy", null));
        assertEquals(new ValueSlot.WordValue(
                        new ValueSlot.IndexedLoad(
                                new ValueSlot.WordValue(
                                        new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Const(0)),
                                        new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Const(1))),
                                new ValueSlot.Binding("yval")),
                        new ValueSlot.IndexedLoad(
                                new ValueSlot.WordValue(
                                        new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Const(0)),
                                        new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Const(1))),
                                new ValueSlot.Result(AluOp.PLUS, new ValueSlot.Binding("yval"), new ValueSlot.Const(1)))),
                FragmentGoal.pointerWordValueFromExpr(indexedPointer));
    }
}

