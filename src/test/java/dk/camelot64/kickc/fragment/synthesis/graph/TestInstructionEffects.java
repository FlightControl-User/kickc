package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TestInstructionEffects {
    private static final ValueSlot A = new ValueSlot.Binding("aval");
    private static final ValueSlot X = new ValueSlot.Binding("xval");

    @Test
    void axsIsCostedBeforeSelectionAndPreservesAAndScratch() {
        var cpu = TargetCpu.MOS6502X.getCpu65xx();
        var goal = FragmentGoal.byteAluValue(ResourceNode.X, null, AluOp.AND, X, A,
                ResourceSetFactory.from(cpu), cpu);
        var solver = new FragmentAStarSolver();
        var solution = solver.solve(goal, FragmentGraphPolicy.withProtected(ResourceNode.A));
        assertNotNull(solution);
        assertEquals(2, solution.bytes());
        assertEquals(2.0, solution.cycles());
        assertEquals(1, solution.edges().size());
        var edge = solution.edges().get(0);
        assertInstanceOf(MicroOp.Axs.class, edge.ops().get(0));
        assertFalse(FragmentGraphPolicy.preserving(new CpuClobber("c")).allow(edge));
        assertFalse(FragmentGraphPolicy.preserving(new CpuClobber("n")).allow(edge));
        assertTrue(FragmentGraphPolicy.preserving(new CpuClobber("Av")).allow(edge));
        var scratch = new MemKey.Scratch(new ScratchSlot(0, 1));
        var before = goal.startState().withMem(scratch, X).withCarry(CarryState.CLEAR);
        var after = edge.apply(before);
        assertTrue(after.satisfies(goal.goalState()));
        assertEquals(A, after.get(ResourceNode.A));
        assertEquals(X, after.getMem(scratch));
        assertEquals(CarryState.SET, after.carry());
    }

    @Test
    void indirectLaxWritesBothRegistersAndPreservesCarry() {
        var cpu = TargetCpu.MOS6502X.getCpu65xx();
        var read = new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Binding("yval"));
        var goal = FragmentGoal.byteAssignValue(ResourceNode.X, null, read, ResourceSetFactory.from(cpu), cpu);
        var solution = FragmentAStarSolver.solveGoal(goal);
        assertNotNull(solution);
        var edge = solution.edges().get(0);
        assertEquals(new MicroOp.Lax(new Addr.ZpIndY("z1")), edge.ops().get(0));
        assertFalse(FragmentGraphPolicy.withProtected(ResourceNode.A).allow(edge));
        var after = edge.apply(goal.startState().withCarry(CarryState.SET));
        assertEquals(read, after.get(ResourceNode.A));
        assertEquals(read, after.get(ResourceNode.X));
        assertEquals(CarryState.SET, after.carry());
    }

    @Test
    void laxRequiresBothDestinationResources() {
        var cpu = TargetCpu.MOS6502X.getCpu65xx();
        var read = new ValueSlot.IndexedLoad(new ValueSlot.Binding("z1"), new ValueSlot.Binding("yval"));
        for (ResourceNode missing : new ResourceNode[]{ResourceNode.A, ResourceNode.X}) {
            var resources = java.util.EnumSet.of(ResourceNode.A, ResourceNode.X, ResourceNode.Y, ResourceNode.M);
            resources.remove(missing);
            var goal = FragmentGoal.byteAssignValue(ResourceNode.X, null, read, ResourceSet.copyOf(resources), cpu);
            var edges = new FragmentEdgeProvider().outgoing(goal.startState(), goal,
                    new dk.camelot64.kickc.fragment.microop.ScratchAllocator());
            assertFalse(edges.stream().flatMap(e -> e.ops().stream()).anyMatch(MicroOp.Lax.class::isInstance));
        }
    }

    @Test
    void preservingOverflowChangesTheBestBitUpdateOnHuC6280() {
        for (var target : new TargetCpu[]{TargetCpu.WDC65C02, TargetCpu.HUC6280}) {
            var cpu = target.getCpu65xx();
            var goal = FragmentGoal.byteAluValue(ResourceNode.M, "m1", AluOp.OR,
                    A, new ValueSlot.Binding("m1"), ResourceSetFactory.from(cpu), cpu);
            var solver = new FragmentAStarSolver();
            assertInstanceOf(MicroOp.Tsb.class, solver.solve(goal).sequence().getOps().get(0));
            var safe = solver.solve(goal, FragmentGraphPolicy.preserving(new CpuClobber("v")));
            assertNotNull(safe);
            assertFalse(safe.clobber().isFlagV());
            assertEquals(target == TargetCpu.WDC65C02 ? 3 : 6, safe.bytes());
        }
    }

    @Test
    void policyAlsoProtectsBasePageAndStatusRestores() {
        var cpu = TargetCpu.CSG65CE02.getCpu65xx();
        var tab = new FragmentEdge(s -> true, s -> s, new MicroOp.Transfer(RegisterId.A, RegisterId.B), cpu);
        assertFalse(FragmentGraphPolicy.withProtected(ResourceNode.B).allow(tab));
        for (MicroOp op : new MicroOp[]{new MicroOp.PullFlags(), new MicroOp.Rti()}) {
            var edge = new FragmentEdge(s -> true, s -> s, op, TargetCpu.MOS6502.getCpu65xx());
            for (String flag : new String[]{"c", "n", "z", "v", "i", "d", "S"})
                assertFalse(FragmentGraphPolicy.preserving(new CpuClobber(flag)).allow(edge), flag);
        }
    }
}
