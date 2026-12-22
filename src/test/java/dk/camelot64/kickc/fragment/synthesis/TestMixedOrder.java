package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentEdgeProvider;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestMixedOrder {
    private static List<MicroOp> compare(String left, AsmFragmentGeneratorCompareBranch op, String right) {
        var lhs = new AsmFragmentSignatureExpr.Variable(left, null);
        var rhs = new AsmFragmentSignatureExpr.Variable(right, null);
        var goal = new FragmentGoalBuilder(TargetCpu.MOS6502).buildMultiByteCompareJumpGoal(
                FragmentGoalBuilder.isSignedComparison(lhs, rhs), lhs, op, rhs);
        assertNotNull(goal);
        var start = goal.startState();
        return new FragmentEdgeProvider().outgoing(start, goal, new ScratchAllocator()).stream()
                .filter(e -> e.canTake(start) && e.apply(start).satisfies(goal.goalState()))
                .findFirst().orElseThrow().ops();
    }

    @ParameterizedTest
    @CsvSource({"vwsm1,LT,vwum2,true,LT_U", "vwsm1,GE,vwum2,false,GE_U",
            "vwsm1,GT,vwum2,false,LT_U", "vwsm1,LE,vwum2,true,GE_U",
            "vwum2,LT,vwsm1,false,LT_U", "vwum2,GE,vwsm1,true,GE_U",
            "vwum2,GT,vwsm1,true,LT_U", "vwum2,LE,vwsm1,false,GE_U"})
    void negativeSignedWordIsAlwaysSmaller(String left, AsmFragmentGeneratorCompareBranch op, String right,
                                           boolean taken, BranchCond nonnegativeTest) {
        var ops = compare(left, op, right);
        assertEquals(new MicroOp.Load(RegisterId.A, Addr.absOff("m1", 1)), ops.get(0));
        assertEquals(new MicroOp.Branch(BranchCond.MINUS, taken ? "{la1}" : "!e+"), ops.get(1));
        assertEquals(!taken, ops.contains(new MicroOp.Label("!e:")));
        assertTrue(ops.contains(new MicroOp.Branch(nonnegativeTest, "{la1}")));
        assertFalse(ops.stream().anyMatch(MicroOp.Eor.class::isInstance));
    }

    @ParameterizedTest
    @ValueSource(strings = {"LT", "GT"})
    void signedDwordConstantKeepsItsSignAfterSwapping(AsmFragmentGeneratorCompareBranch op) {
        var ops = compare("vdum1", op, "vdsc1");
        assertEquals(new MicroOp.LoadImm(RegisterId.A, "#>{c1}>>$10"), ops.get(0));
        assertEquals(new MicroOp.Branch(BranchCond.MINUS,
                op == AsmFragmentGeneratorCompareBranch.GT ? "{la1}" : "!e+"), ops.get(1));
    }

    @ParameterizedTest
    @ValueSource(strings = {"EQ", "NEQ"})
    void equalityUsesTheSameBitsRegardlessOfSignedness(AsmFragmentGeneratorCompareBranch op) {
        assertEquals(compare("vdum1", op, "vdum2"), compare("vdum1", op, "vdsm2"));
    }
}
