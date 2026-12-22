package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.operators.Operators;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.List;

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
    void referencesKeepExplicitByteOffsetsAndDeclarationOrder() {
        var copy = new ValueSlot.CopiedMemory(new ValueSlot.Binding("z1"), new ValueSlot.Binding("d"),
                new ValueSlot.Binding("z2"), new ValueSlot.Binding("s"),
                new ValueSlot.ShiftedBy(ShiftOp.LSR, new ValueSlot.Binding("count"),
                        new ValueSlot.ByteOf(new ValueSlot.Binding("m1"), 0)));
        var names = new LinkedHashSet<String>();
        ValueSlot.collectBindings(copy, names);
        assertEquals(List.of("z1", "d", "z2", "s", "count", "m1+0"), List.copyOf(names));
        assertTrue(ValueProducerTable.references(new MemKey.BindingOff("m1", 0), false, names));
        assertFalse(ValueProducerTable.references(new MemKey.BindingOff("m1", 1), false, names));
        assertEquals(List.of("z2", "s", "z1", "d", "m1", "count"),
                ValueProducerTable.requestsFor(copy).stream().map(ValueProducerTable.ProducerRequest::term)
                        .filter(ValueSlot.Binding.class::isInstance)
                        .map(value -> ((ValueSlot.Binding) value).name()).toList());
    }

    @Test
    void fetchedWordsOnlyRequestIndependentInputs() {
        var pointer = new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Const(0)),
                new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Const(1)));
        var y = new ValueSlot.Binding("yval");
        var nested = new ValueSlot.WordValue(new ValueSlot.IndexedLoad(pointer, y),
                new ValueSlot.IndexedLoad(pointer, new ValueSlot.Result(AluOp.PLUS, y, new ValueSlot.Const(1))));
        var requests = ValueProducerTable.requestsFor(nested);
        assertEquals(List.of(nested, pointer, y),
                requests.stream().map(ValueProducerTable.ProducerRequest::term).toList());
        assertTrue(ValueProducerTable.referencedBindings(requests).contains("z1"));
        assertTrue(ValueSlot.isSubterm(pointer.hi(), nested));
        var pair = new ValueSlot.WordValue(y, new ValueSlot.Const(3));
        assertEquals(List.of(pair, y, pair.hi()), ValueProducerTable.requestsFor(pair).stream()
                .map(ValueProducerTable.ProducerRequest::term).toList());
    }

    @Test
    void shiftAndIndexQueriesReachRuntimeCountsAndStoredBytes() {
        var read = new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Binding("yval"));
        var count = new ValueSlot.Shifted(ShiftOp.ASL, 2, read);
        var shift = new ValueSlot.ShiftedBy(ShiftOp.LSR, count, new ValueSlot.Binding("aval"));
        var store = new ValueSlot.StoredIndexed(new ValueSlot.Binding("z2"), new ValueSlot.Const(0),
                new ValueSlot.SignExtend(shift));
        var goal = MachineState.empty().withMem(new MemKey.Binding("m1"), store);
        assertTrue(ValueSlot.containsIndexedLoad(store));
        assertTrue(ValueSlot.containsShifted(store));
        assertTrue(goal.containsMatchingShifted(ShiftOp.ASL, read));
        assertFalse(goal.containsMatchingShifted(ShiftOp.LSR, read));
        assertTrue(goal.containsSubterm(read));
        var wildcard = new ValueSlot.IndexedLoad(read.ptr(), ValueSlot.UNKNOWN);
        assertTrue(read.matches(wildcard));
        assertFalse(wildcard.matches(read));
        assertFalse(goal.containsSubterm(wildcard));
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

