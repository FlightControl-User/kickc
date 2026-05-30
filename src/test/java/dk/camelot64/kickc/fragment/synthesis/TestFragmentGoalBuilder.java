package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class TestFragmentGoalBuilder {

    @Test
    void buildsByteAssignGoalForSimpleByteMove() {
        AsmFragmentSignature.Assignment assignment =
                (AsmFragmentSignature.Assignment) AsmFragmentSignature.parse("vbuxx=vbuaa");
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);

        FragmentGoal goal = builder.buildByteAssignGoal(
                (AsmFragmentSignatureExpr.Variable) assignment.getLValue(),
                assignment.getRValue());

        assertNotNull(goal, "Expected a byte-assign goal for vbuxx=vbuaa");
        assertEquals("tax", new FragmentSolveCoordinator(TargetCpu.MOS6502).solveToAsmBody(goal));
    }

    @Test
    void buildsByteAluGoalForDirectByteAluShape() {
        AsmFragmentSignature.Assignment assignment =
                (AsmFragmentSignature.Assignment) AsmFragmentSignature.parse("vbuxx=vbuxx_plus_1");
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);

        FragmentGoal goal = builder.buildByteAluGoal(
                (AsmFragmentSignatureExpr.Variable) assignment.getLValue(),
                (AsmFragmentSignatureExpr.Binary) assignment.getRValue());

        assertNotNull(goal, "Expected a byte-ALU goal for vbuxx=vbuxx_plus_1");
        assertEquals("inx", new FragmentSolveCoordinator(TargetCpu.MOS6502).solveToAsmBody(goal));
    }

    @Test
    void buildsByteUnaryGoalForIncrementShape() {
        AsmFragmentSignature.Assignment assignment =
                (AsmFragmentSignature.Assignment) AsmFragmentSignature.parse("vbuxx=_inc_vbuxx");
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);

        FragmentGoal goal = builder.buildByteUnaryGoal(
                (AsmFragmentSignatureExpr.Variable) assignment.getLValue(),
                (AsmFragmentSignatureExpr.Unary) assignment.getRValue());

        assertNotNull(goal, "Expected a byte-unary goal for vbuxx=_inc_vbuxx");
        assertEquals("inx", new FragmentSolveCoordinator(TargetCpu.MOS6502).solveToAsmBody(goal));
    }

    @Test
    void buildsByteShiftGoalForConstantShiftShape() {
        AsmFragmentSignature.Assignment assignment =
                (AsmFragmentSignature.Assignment) AsmFragmentSignature.parse("vbuaa=vbuaa_rol_1");
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);

        FragmentGoal goal = builder.buildByteShiftGoal(
                (AsmFragmentSignatureExpr.Variable) assignment.getLValue(),
                (AsmFragmentSignatureExpr.Binary) assignment.getRValue());

        assertNotNull(goal, "Expected a byte-shift goal for vbuaa=vbuaa_rol_1");
        assertEquals("asl", new FragmentSolveCoordinator(TargetCpu.MOS6502).solveToAsmBody(goal));
    }

    @Test
    void doesNotBuildByteAluGoalForCompareShape() {
        AsmFragmentSignature.Assignment assignment =
                (AsmFragmentSignature.Assignment) AsmFragmentSignature.parse("vboaa=vbuaa_eq_vbuc1");
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);

        FragmentGoal goal = builder.buildByteAluGoal(
                (AsmFragmentSignatureExpr.Variable) assignment.getLValue(),
                (AsmFragmentSignatureExpr.Binary) assignment.getRValue());

        assertNull(goal, "Compare-to-bool shapes must not be misclassified as byte ALU goals");
    }

    @Test
    void buildsCompareBoolGoalForCompareAssignmentShape() {
        AsmFragmentSignature.Assignment assignment =
                (AsmFragmentSignature.Assignment) AsmFragmentSignature.parse("vboaa=vbuaa_eq_vbuc1");
        FragmentGoalBuilder builder = new FragmentGoalBuilder(TargetCpu.MOS6502);

        FragmentGoal goal = builder.buildCompareBoolAssignmentGoal(
                (AsmFragmentSignatureExpr.Variable) assignment.getLValue(),
                (AsmFragmentSignatureExpr.Binary) assignment.getRValue());

        assertNotNull(goal, "Expected a compare-bool goal for vboaa=vbuaa_eq_vbuc1");
    }
}

