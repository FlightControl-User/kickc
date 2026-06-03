package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

public class TestFragmentGoalBuilderCompareJump {

    @Test
    public void buildCompareJumpGoalForIndirectDereferenceIsNotNull() {
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);
        AsmFragmentSignatureExpr left = new AsmFragmentSignatureExpr.Variable("vbuaa", null);
        AsmFragmentSignatureExpr right = new AsmFragmentSignatureExpr.DerefSimple(
                new AsmFragmentSignatureExpr.Variable("pbuz1", null));
        assertNotNull(builder.buildByteCompareJumpGoal(false, left, AsmFragmentGeneratorCompareBranch.EQ, right));
    }
}

