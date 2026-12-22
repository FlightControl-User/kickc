package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.graph.*;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static dk.camelot64.kickc.fragment.synthesis.graph.FragmentGraphPolicy.Objective.*;
import static org.junit.jupiter.api.Assertions.*;

class TestFragmentCostSchedules {
    @Test
    void objectiveChangesTheWinningCarryScheduleWithoutRelaxingConstraints() {
        var cpu = Cpu6502Official.INSTANCE;
        var dst = WideOperand.binding("m1", 4, false);
        var goal = FragmentGoal.multiByteAlu(dst, dst, WideOperand.binding("m2", 2, false),
                AluOp.MINUS, ResourceSetFactory.from(cpu), cpu);
        var keepX = FragmentGraphPolicy.withProtected(ResourceNode.X);
        var compact = FragmentAStarSolver.solveGoal(goal, keepX.optimizing(SIZE));
        var fast = FragmentAStarSolver.solveGoal(goal, keepX.optimizing(SPEED));
        assertNotNull(compact);
        assertNotNull(fast);
        assertTrue(compact.bytes() < fast.bytes());
        assertTrue(fast.cycles() < compact.cycles());
        assertFalse(compact.clobber().isRegisterX());
        assertFalse(fast.clobber().isRegisterX());
        assertEquals("wide.alu.carry", compact.edges().get(0).ruleName());
        assertEquals("wide.alu", fast.edges().get(0).ruleName());
        assertNull(FragmentAStarSolver.solveGoal(goal, FragmentGraphPolicy.withProtected(ResourceNode.A)
                .optimizing(SPEED)));
    }

    @Test
    void stackPaddingCanTradeTwoBytesForFourCyclesOn6502X() {
        var cpu = TargetCpu.MOS6502X.getCpu65xx();
        var compact = StackAccess.PULL.padding(cpu, 3, SIZE);
        var fast = StackAccess.PULL.padding(cpu, 3, SPEED);
        assertEquals(3, compact.bytes());
        assertEquals(12.0, compact.cycles());
        assertEquals(5, fast.bytes());
        assertEquals(8.0, fast.cycles());
    }

    @Test
    void equalCostsUseSecondaryMetricIncludingFractionalCycles() {
        assertTrue(SIZE.compare(4, 6.5, 4, 7) < 0);
        assertTrue(SPEED.compare(5, 6.5, 4, 7) < 0);
        assertTrue(SPEED.compare(5, 6.5, 4, 6.5) > 0);
        for (var objective : FragmentGraphPolicy.Objective.values())
            assertEquals(0, objective.compare(3, 5, 3, 5));
    }

    @ParameterizedTest
    @CsvSource({"vbuaa_lt_pbuc1_derefidx_vbuyy_then_la1,5",
            "vbuaa_ge_pbuc1_derefidx_(pbuc2_derefidx_vbuxx)_then_la1,8",
            "vbuaa_lt_pbuc1_derefidx_(pbuc2_derefidx_vbuyy)_then_la1,8",
            "vboaa=pbuz1_derefidx_vbuyy_eq_vbuaa,8",
            "vboaa=vbuaa_neq_vbuc1,6", "vboaa=vbuxx_neq_vbuc1,7",
            "vbuaa_lt_vwum2_then_la1,10", "vwum1_gt_vbuxx_then_la1,10",
            "vboaa=vbuxx_eq_vbuc1,8", "vboaa=vbuyy_eq_vbuc1,8", "vboaa=vbsaa_gt_vbsc1,13",
            "vwum1_gt_0_then_la1,8", "_deref_pwuz1_eq_0_then_la1,11"})
    void comparisonsAvoidSpillingLiveRegisters(String name, int maximum) {
        var template = AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(name), TargetCpu.MOS6502);
        assertNotNull(template, name);
        var solution = FragmentAStarSolver.lastSolution();
        assertTrue(solution.bytes() <= maximum, template.getBody());
        assertFalse(template.getBody().contains("sta $"), template.getBody());
    }

    @Test
    void computedIndexCanStillUseScratchWhenXIsProtected() {
        var signature = AsmFragmentSignature.parse("vbuaa_eq_pbuc1_derefidx_(pbuc2_derefidx_vbuyy)_then_la1");
        assertNotNull(AsmFragmentTableGenerator.generate(signature, TargetCpu.MOS6502));
        var goal = FragmentAStarSolver.lastGoal();
        var compact = FragmentAStarSolver.lastSolution();
        assertTrue(compact.clobber().isRegisterX());
        var preserved = FragmentAStarSolver.solveGoal(goal, FragmentGraphPolicy.withProtected(ResourceNode.X));
        assertNotNull(preserved);
        assertFalse(preserved.clobber().isRegisterX());
        assertTrue(preserved.bytes() > compact.bytes());
    }

    @Test
    void executeNewCompareAndCarryPaths() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "vbuaa_ge_pbuc1_derefidx_(pbuc2_derefidx_vbuxx)_then_la1",
                "vbuaa_lt_pbuc1_derefidx_(pbuc2_derefidx_vbuyy)_then_la1",
                "vboaa=pbuz1_derefidx_vbuyy_eq_vbuaa", "vboaa=vbuxx_neq_vbuc1",
                "vboaa=vbuxx_eq_vbuc1", "vboaa=vbuyy_eq_vbuc1", "vboaa=vbsaa_gt_vbsc1",
                "vboaa=vbsaa_le_vbsc1", "vwsm1_lt_vbum2_then_la1", "vwsm1_ge_vbum2_then_la1",
                "vboaa=vbsaa_eq_vbsc1", "vboaa=vbsaa_neq_vbsc1",
                "vbuaa_lt_vwum2_then_la1", "vwum1_gt_vbuxx_then_la1", "vwum1_gt_0_then_la1",
                "_deref_pwuz1_eq_0_then_la1", "pwsc1_derefidx_vbuyy_lt_0_then_la1",
                "vwsm1_lt_vbuc1_then_la1", "vwum1_gt_vbsc1_then_la1", "vwum1_eq_vbuaa_then_la1",
                "vwsm1_gt_0_then_la1", "vwsm1_le_0_then_la1", "vdum1=vdum1_minus_vwum2"), Path.of("target/fragment-verification/cost-schedules"));
    }
}
