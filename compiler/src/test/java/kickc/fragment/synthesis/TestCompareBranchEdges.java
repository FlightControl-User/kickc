package kickc.fragment.synthesis;

import kickc.fragment.signature.AsmFragmentSignatureExpr;
import kickc.fragment.synthesis.graph.FragmentEdgeProvider;
import kickc.fragment.synthesis.graph.FragmentGoal;
import kickc.fragment.microop.ScratchAllocator;
import kickc.model.TargetCpu;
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







