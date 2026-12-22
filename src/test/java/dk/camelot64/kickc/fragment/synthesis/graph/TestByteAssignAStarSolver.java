package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.cpus.Cpu65CE02;
import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verify the size and register effects of byte moves selected by the unified solver. */
public class TestByteAssignAStarSolver {

    @Test
    public void memoryToAccumulator_usesLoad() {
        FragmentSolution solution = solve(Cpu6502Official.INSTANCE,
                ResourceNode.M, "m1", ResourceNode.A, null);
        assertEquals(3, solution.bytes());
        assertEquals(List.of(new MicroOp.Load(RegisterId.A, Addr.abs("m1"))), solution.sequence().getOps());
    }

    @Test
    public void constantToX_usesImmediateLoad() {
        FragmentSolution solution = solve(Cpu6502Official.INSTANCE,
                ResourceNode.C, "c1", ResourceNode.X, null);
        assertEquals(2, solution.bytes());
        assertEquals(List.of(new MicroOp.LoadImm(RegisterId.X, "#{c1}")), solution.sequence().getOps());
    }

    @Test
    public void memoryToMemory_twoHopPath() {
        FragmentSolution solution = solve(Cpu6502Official.INSTANCE,
                ResourceNode.M, "m2", ResourceNode.M, "m1");
        assertEquals(6, solution.bytes());
        List<MicroOp> ops = solution.sequence().getOps();
        assertEquals(2, ops.size());
        MicroOp.Load load = assertInstanceOf(MicroOp.Load.class, ops.get(0));
        assertEquals(Addr.abs("m2"), load.addr());
        assertEquals(new MicroOp.Store(load.reg(), Addr.abs("m1")), ops.get(1));
    }

    @Test
    public void c65ce02_aToZ_usesTaz() {
        FragmentSolution solution = solve(Cpu65CE02.INSTANCE,
                ResourceNode.A, null, ResourceNode.Z, null);
        assertEquals(1, solution.bytes());
        assertEquals(List.of(new MicroOp.Transfer(RegisterId.A, RegisterId.Z)), solution.sequence().getOps());
    }

    @Test
    public void yToX_unconstrained_choosesCheaperViaAccumulator() {
        FragmentSolution solution = solve(Cpu6502Official.INSTANCE,
                ResourceNode.Y, null, ResourceNode.X, null);
        assertEquals(2, solution.bytes());
        assertTrue(solution.clobber().isRegisterA());
        assertEquals(List.of(new MicroOp.Transfer(RegisterId.Y, RegisterId.A),
                new MicroOp.Transfer(RegisterId.A, RegisterId.X)), solution.sequence().getOps());
    }

    @Test
    public void yToX_withAProtected_choosesTempStorage() {
        FragmentSolution solution = solve(Cpu6502Official.INSTANCE,
                ResourceNode.Y, null, ResourceNode.X, null, ResourceNode.A);
        assertEquals(4, solution.bytes());
        assertFalse(solution.clobber().isRegisterA());
        Addr scratch = new Addr.ZpScratch(new ScratchSlot(0, 1));
        assertEquals(List.of(new MicroOp.Store(RegisterId.Y, scratch),
                new MicroOp.Load(RegisterId.X, scratch)), solution.sequence().getOps());
    }

    private static FragmentSolution solve(Cpu65xx cpu, ResourceNode source, String sourceBinding,
                                          ResourceNode target, String targetBinding, ResourceNode... protectedRegisters) {
        FragmentGoal goal = FragmentGoal.byteAssign(source, sourceBinding, target, targetBinding,
                ResourceSetFactory.from(cpu), cpu);
        FragmentGraphPolicy policy = protectedRegisters.length == 0 ? FragmentGraphPolicy.defaultPolicy()
                : FragmentGraphPolicy.withProtected(protectedRegisters);
        FragmentSolution solution = FragmentAStarSolver.solveGoal(goal, policy);
        assertNotNull(solution);
        return solution;
    }
}


