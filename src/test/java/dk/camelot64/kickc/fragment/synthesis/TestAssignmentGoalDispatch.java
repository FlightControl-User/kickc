package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.MemKey;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.fragment.synthesis.graph.ValueSlot;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.values.ConstantInteger;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TestAssignmentGoalDispatch {
    private static FragmentGoal literalAssignment(String destination) {
        var dst = new AsmFragmentSignatureExpr.Variable(destination, null);
        var src = new AsmFragmentSignatureExpr.Number(new ConstantInteger(1L, SymbolType.BYTE));
        var assignment = new AsmFragmentSignature.Assignment(dst, src);
        return dst.accept(new AsmFragmentAssignmentGenerator(assignment, TargetCpu.MOS6502));
    }

    @Test
    void literalsUseTheSameDestinationRulesAsVariableAssignments() {
        var one = new ValueSlot.Const(1);
        var register = literalAssignment("vbuxx");
        assertEquals(one, register.goalState().get(ResourceNode.X));
        assertTrue(register.bindings().isEmpty());
        var memory = literalAssignment("vbuz6");
        var key = new MemKey.Binding("z6");
        assertEquals(one, memory.goalState().getMem(key));
        assertTrue(memory.bindings().get(key));
        assertNull(literalAssignment("vbuc1"));
        assertNull(literalAssignment("vbuz7"));
        assertNull(literalAssignment("vwum1"));
    }
}
