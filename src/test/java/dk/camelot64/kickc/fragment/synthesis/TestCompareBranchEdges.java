package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentEdgeProvider;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

public class TestCompareBranchEdges {

    @Test
    public void outgoingContainsIndirectIndexedCompareEdge() {
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbuaa", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.DerefSimple(
                new AsmFragmentSignatureExpr.Variable("pbuz1", null));
        FragmentGoal goal = builder.buildByteCompareJumpGoal(false, left, AsmFragmentGeneratorCompareBranch.EQ, right);
        assertFalse(new FragmentEdgeProvider().outgoing(goal.startState(), goal, new ScratchAllocator()).isEmpty());
    }
}







