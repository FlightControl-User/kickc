package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static dk.camelot64.kickc.fragment.synthesis.graph.FlagState.Bit.*;
import static org.junit.jupiter.api.Assertions.*;

class TestFlagReuse {
    private static final Cpu65xx CPU = Cpu6502Official.INSTANCE;
    private static final ResourceSet RESOURCES = ResourceSetFactory.from(CPU);
    private static final ValueSlot LEFT = new ValueSlot.Binding("aval");
    private static final ValueSlot RIGHT = new ValueSlot.Binding("m1");
    private static final FlagState CMP = FlagState.EMPTY.compare(LEFT, RIGHT, 8);

    private static FragmentGoal branch(String op, boolean signed, BranchCond condition) {
        return FragmentGoal.byteCompareBranch(LEFT, RIGHT, op, signed, condition, RESOURCES, CPU);
    }

    private static FragmentEdge edge(FragmentGoal goal, String rule) {
        return new FragmentEdgeProvider().outgoing(goal.startState(), goal, new ScratchAllocator()).stream()
                .filter(e -> rule.equals(e.ruleName())).findFirst().orElseThrow();
    }

    private static List<MicroOp> solve(FragmentGoal goal) {
        var result = FragmentAStarSolver.solveGoal(goal);
        assertNotNull(result);
        var s = goal.startState();
        for (var edge : result.edges()) {
            assertTrue(edge.canTake(s));
            s = edge.apply(s);
        }
        assertTrue(s.satisfies(goal.goalState()));
        return result.sequence().getOps();
    }

    @Test
    void compareAndBranchCanBeSeparatedByARegisterClobber() {
        var goal = branch("LT", false, BranchCond.LT_U);
        var prepare = edge(goal, "compare.prepare");
        var branch = edge(goal, "branch.flags");
        assertFalse(branch.canTake(goal.startState()));
        var compared = prepare.apply(goal.startState());
        assertEquals(CMP, compared.flags());
        var changed = FlagEffects.step(compared, new MicroOp.LoadImm(RegisterId.A, "#100"), CPU);
        assertTrue(branch.canTake(changed));
        assertTrue(branch.apply(changed).satisfies(goal.goalState()));
        assertFalse(edge(branch("EQ", false, BranchCond.EQ), "branch.flags").canTake(changed));
        assertFalse(branch.canTake(changed.withCarry(CarryState.SET)));
        assertEquals(List.of(new MicroOp.Branch(BranchCond.LT_U, "{la1}")),
                solve(goal.withFlags(changed.flags(), FlagState.EMPTY)));
    }

    @Test
    void aLoadSuppliesZeroAndSignButAnUnrelatedLoadDoesNot() {
        for (boolean signed : new boolean[]{true, false}) {
            BranchCond test = signed ? BranchCond.MINUS : BranchCond.EQ;
            var goal = FragmentGoal.byteCompareBranch(LEFT, new ValueSlot.Const(0),
                    signed ? "LT" : "EQ", signed, test, RESOURCES, CPU);
            var expected = new MicroOp.Branch(test, "{la1}");
            assertEquals(List.of(expected), solve(goal.withFlags(FlagState.EMPTY.nz(LEFT, 8), FlagState.EMPTY)));
            for (var stale : List.of(FlagState.EMPTY.nz(LEFT, 16), FlagState.EMPTY.nz(RIGHT, 8), FlagState.EMPTY))
                assertTrue(solve(goal.withFlags(stale, FlagState.EMPTY)).size() > 1);
        }
    }

    @Test
    void signedOrderRequiresOverflowFromTheSameSubtraction() {
        var goal = branch("LT", true, BranchCond.MINUS);
        var consumer = edge(goal, "branch.flags");
        var prepared = edge(goal, "compare.prepare").apply(goal.startState());
        assertTrue(consumer.canTake(prepared));
        assertFalse(consumer.canTake(prepared.withFlags(CMP)));
        assertFalse(consumer.canTake(FlagEffects.step(prepared, new MicroOp.Clv(), CPU)));
        assertFalse(consumer.canTake(prepared.withRegister(ResourceNode.A, LEFT)));
        assertTrue(consumer.apply(prepared).satisfies(goal.goalState()));
    }

    @Test
    void booleanUsesTheIncomingCarryWithoutAnotherComparison() {
        var goal = FragmentGoal.byteAssignValue(ResourceNode.A, null,
                new ValueSlot.CompareResult("GE", LEFT, RIGHT, false), RESOURCES, CPU);
        assertEquals(List.of(new MicroOp.LoadImm(RegisterId.A, "#0"), new MicroOp.Rol(Addr.acc())),
                solve(goal.withFlags(CMP, FlagState.EMPTY)));
        var swapped = FlagState.EMPTY.compare(RIGHT, LEFT, 8);
        assertTrue(solve(goal.withFlags(swapped, FlagState.EMPTY)).stream().anyMatch(MicroOp.Cmp.class::isInstance));
    }

    @Test
    void statusCanBeTheOnlyMissingPartOfAGoal() {
        var goal = FragmentGoal.byteAssignValue(ResourceNode.A, null, LEFT, RESOURCES, CPU);
        var wanted = FlagState.EMPTY.withCarry(SET);
        assertEquals(List.of(new MicroOp.Sec()), solve(goal.withFlags(FlagState.EMPTY, wanted)));
        assertEquals(List.of(), solve(goal.withFlags(wanted, wanted)));
        var nz = FlagState.EMPTY.nz(LEFT, 8);
        assertEquals(List.of(new MicroOp.Cmp(RegisterId.A, Addr.imm("#0"))),
                solve(goal.withFlags(FlagState.EMPTY, nz)));
        assertEquals(List.of(), solve(goal.withFlags(nz, nz)));
    }

    @Test
    void emulationModeIsOnlyAvailableOnSupportingCpus() {
        var cpu = dk.camelot64.kickc.model.TargetCpu.CSG65CE02.getCpu65xx();
        var goal = FragmentGoal.byteAssignValue(ResourceNode.A, null, LEFT, ResourceSetFactory.from(cpu), cpu);
        var nativeMode = new FlagState(UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, CLEAR);
        var emulation = new FlagState(UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, SET);
        assertEquals(List.of(new MicroOp.Cle()), solve(goal.withFlags(emulation, nativeMode)));
        assertEquals(List.of(new MicroOp.See()), solve(goal.withFlags(nativeMode, emulation)));
        var mos = FragmentGoal.byteAssignValue(ResourceNode.A, null, LEFT, RESOURCES, CPU);
        assertNull(FragmentAStarSolver.solveGoal(mos.withFlags(FlagState.EMPTY, nativeMode)));
    }

    @Test
    void elideOnlyAnAlreadyEstablishedCarryInput() {
        for (AluOp op : List.of(AluOp.PLUS, AluOp.MINUS)) {
            var goal = FragmentGoal.byteAlu(ResourceNode.A, null, op,
                    ResourceNode.A, null, ResourceNode.M, "m1", RESOURCES, CPU);
            var input = FlagState.EMPTY.withCarry(op == AluOp.PLUS ? CLEAR : SET);
            var wrong = FlagState.EMPTY.withCarry(op == AluOp.PLUS ? SET : CLEAR);
            var full = solve(goal);
            assertEquals(2, full.size());
            assertEquals(full, solve(goal.withFlags(wrong, FlagState.EMPTY)));
            assertEquals(full, solve(goal.withFlags(CMP, FlagState.EMPTY)));
            assertEquals(full.subList(1, 2), solve(goal.withFlags(input, FlagState.EMPTY)));
        }
    }
}
