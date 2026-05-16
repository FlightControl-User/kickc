package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.cpus.Cpu65CE02;
import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TestByteAssignAStarSolver {

    private final ByteAssignAStarSolver solver = new ByteAssignAStarSolver();

    @Test
    public void memoryToAccumulator_usesLoad() {
        ByteAssignGraphSolution solution = solve(Cpu6502Official.INSTANCE,
                ResourceNode.M, "m1", ResourceNode.A, null);
        assertOnlyOps(solution, new MicroOp.Load(RegisterId.A, Addr.abs("m1")));
    }

    @Test
    public void constantToX_usesImmediateLoad() {
        ByteAssignGraphSolution solution = solve(Cpu6502Official.INSTANCE,
                ResourceNode.C, "c1", ResourceNode.X, null);
        assertOnlyOps(solution, new MicroOp.LoadImm(RegisterId.X, "#{c1}"));
    }

    @Test
    public void memoryToMemory_twoHopPath() {
        ByteAssignGraphSolution solution = solve(Cpu6502Official.INSTANCE,
                ResourceNode.M, "m2", ResourceNode.M, "m1");
        assertNotNull(solution);
        assertEquals(2, solution.sequence().getOps().size());
        assertTrue(solution.sequence().getOps().get(0) instanceof MicroOp.Load);
        assertTrue(solution.sequence().getOps().get(1) instanceof MicroOp.Store);
    }

    @Test
    public void c65ce02_aToZ_usesTaz() {
        ByteAssignGraphSolution solution = solve(Cpu65CE02.INSTANCE,
                ResourceNode.A, null, ResourceNode.Z, null);
        assertNotNull(solution);
        assertEquals(1, solution.sequence().getOps().size());
        assertEquals(new MicroOp.Transfer(RegisterId.A, RegisterId.Z), solution.sequence().getOps().get(0));
    }

    @Test
    public void yToX_unconstrained_choosesCheaperViaAccumulator() {
        // Without clobber constraint, A* picks cheaper path: Y → A → X (2 ops)
        // vs Y → $ff → X (4 ops via temp storage)
        ByteAssignGraphSolution solution = solveWithPolicy(Cpu6502Official.INSTANCE,
                ResourceNode.Y, null, ResourceNode.X, null,
                ByteAssignGraphPolicy.defaultPolicy());
        assertNotNull(solution);
        List<MicroOp> ops = solution.sequence().getOps();
        assertEquals(2, ops.size(), "Y→X unconstrained should take 2-op path via A");
        assertEquals(new MicroOp.Transfer(RegisterId.Y, RegisterId.A), ops.get(0));
        assertEquals(new MicroOp.Transfer(RegisterId.A, RegisterId.X), ops.get(1));
    }

    @Test
    public void yToX_withAProtected_choosesTempStorage() {
        // With A protected (clobber-constraint), A* avoids via-A path
        // and instead chooses: Y → scratch → X (2 typed ops: store + load).
        ByteAssignGraphSolution solution = solveWithPolicy(Cpu6502Official.INSTANCE,
                ResourceNode.Y, null, ResourceNode.X, null,
                ByteAssignGraphPolicy.withProtected(ResourceNode.A));
        assertNotNull(solution);
        List<MicroOp> ops = solution.sequence().getOps();
        assertEquals(2, ops.size(), "Y→X with A-protected should use scratch transfer (2 ops each: store + load)");
        // Scratch slot: index 0 — resolved to the project-wide $ff at lowering time.
        ScratchSlot scratch = new ScratchSlot(0, 1);
        assertEquals(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(scratch)), ops.get(0));
        assertEquals(new MicroOp.Load(RegisterId.X, new Addr.ZpScratch(scratch)), ops.get(1));
    }

    private ByteAssignGraphSolution solve(
            dk.camelot64.cpufamily6502.Cpu65xx cpu,
            ResourceNode sourceNode,
            String sourceBinding,
            ResourceNode targetNode,
            String targetBinding) {
        return solveWithPolicy(cpu, sourceNode, sourceBinding, targetNode, targetBinding,
                ByteAssignGraphPolicy.defaultPolicy());
    }

    private ByteAssignGraphSolution solveWithPolicy(
            dk.camelot64.cpufamily6502.Cpu65xx cpu,
            ResourceNode sourceNode,
            String sourceBinding,
            ResourceNode targetNode,
            String targetBinding,
            ByteAssignGraphPolicy policy) {
        ByteAssignAStarSolver policySolver = new ByteAssignAStarSolver(
                new ByteAssignGraphEdgeProvider(),
                policy);
        return policySolver.solve(new ByteAssignGraphProblem(
                sourceNode,
                sourceBinding,
                targetNode,
                targetBinding,
                ResourceSetFactory.from(cpu),
                cpu));
    }

    private static void assertOnlyOps(ByteAssignGraphSolution solution, MicroOp... expected) {
        assertNotNull(solution);
        List<MicroOp> ops = solution.sequence().getOps();
        assertEquals(expected.length, ops.size());
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], ops.get(i));
        }
    }
}


