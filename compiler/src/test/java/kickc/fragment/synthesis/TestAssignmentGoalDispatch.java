package kickc.fragment.synthesis;

import kickc.fragment.signature.AsmFragmentSignature;
import kickc.fragment.signature.AsmFragmentSignatureExpr;
import kickc.fragment.synthesis.graph.FragmentGoal;
import kickc.fragment.synthesis.graph.MemKey;
import kickc.fragment.synthesis.graph.ResourceNode;
import kickc.fragment.synthesis.graph.ValueSlot;
import kickc.model.TargetCpu;
import kickc.model.types.SymbolType;
import kickc.model.values.ConstantInteger;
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
