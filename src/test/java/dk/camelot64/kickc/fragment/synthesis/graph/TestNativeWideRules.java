package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOp.QInstruction;
import dk.camelot64.kickc.fragment.microop.MicroOp.QOp;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static dk.camelot64.kickc.fragment.microop.MicroOp.QInstruction.*;
import static org.junit.jupiter.api.Assertions.*;

/** Search and policy checks. TestNativeCpuInstructions executes the selected code. */
class TestNativeWideRules {
    private static final Cpu65xx MEGA = TargetCpu.MEGA45GS02.getCpu65xx();
    private static final Cpu65xx CE = TargetCpu.CSG65CE02.getCpu65xx();
    private static final ResourceSet RESOURCES = ResourceSetFactory.from(MEGA);

    private static List<MicroOp> solve(FragmentGoal goal) {
        var result = FragmentAStarSolver.solveGoal(goal);
        assertNotNull(result);
        return result.sequence().getOps();
    }

    private static boolean offersQuad(FragmentGoal goal) {
        return new FragmentEdgeProvider().outgoing(goal.startState(), goal, new ScratchAllocator()).stream()
                .flatMap(e -> e.ops().stream()).anyMatch(QOp.class::isInstance);
    }

    @ParameterizedTest
    @CsvSource({"PLUS,ADCQ", "MINUS,SBCQ", "AND,ANDQ", "OR,ORQ", "XOR,EORQ"})
    void qAluConsumesBothOriginalInputsEvenWhenDestinationIsRight(AluOp op, QInstruction instruction) {
        var goal = FragmentGoal.multiByteAlu("m1", false, "m2", false,
                "m1", false, false, 4, op, RESOURCES, MEGA);
        var ops = solve(goal);
        assertEquals(new QOp(LDQ, Addr.abs("m2")), ops.get(0));
        if (op == AluOp.PLUS) assertEquals(new MicroOp.Clc(), ops.get(1));
        if (op == AluOp.MINUS) assertEquals(new MicroOp.Sec(), ops.get(1));
        assertEquals(op == AluOp.PLUS || op == AluOp.MINUS ? 4 : 3, ops.size());
        assertEquals(new QOp(instruction, Addr.abs("m1")), ops.get(ops.size() - 2));
        assertEquals(new QOp(STQ, Addr.abs("m1")), ops.get(ops.size() - 1));
        var protectedZ = FragmentAStarSolver.solveGoal(goal, FragmentGraphPolicy.withProtected(ResourceNode.Z));
        assertNotNull(protectedZ);
        assertFalse(protectedZ.clobber().isRegisterZ());
        assertFalse(protectedZ.sequence().getOps().stream().anyMatch(QOp.class::isInstance));
    }

    @Test
    void copyTracksRegisterLanesAndCapsTheHeuristic() {
        var goal = FragmentGoal.multiByteAssign("m1", false, 4, "m2", false, false, 4, RESOURCES, MEGA);
        var result = FragmentAStarSolver.solveGoal(goal);
        assertNotNull(result);
        assertEquals(List.of(new QOp(LDQ, Addr.abs("m2")), new QOp(STQ, Addr.abs("m1"))),
                result.sequence().getOps());
        assertEquals(10, result.bytes());
        var estimator = new SubtermCostEstimator(goal);
        assertTrue(estimator.h(goal.startState()) <= result.bytes());
        var edge = result.edges().get(0);
        var after = edge.apply(goal.startState().withCarry(CarryState.SET));
        assertEquals(CarryState.SET, after.carry());
        assertTrue(after.satisfies(goal.goalState()));
        assertEquals(0, estimator.h(after));
        var registers = List.of(ResourceNode.A, ResourceNode.X, ResourceNode.Y, ResourceNode.Z);
        for (int i = 0; i < 4; i++) {
            var source = new MemKey.BindingOff("m2", i);
            assertEquals(goal.startState().getMem(source), after.get(registers.get(i)));
            assertFalse(edge.canTake(goal.startState().withMem(source, ValueSlot.UNKNOWN)));
            assertFalse(FragmentGraphPolicy.withProtected(registers.get(i)).allow(edge));
        }
    }

    @Test
    void nativeOperationsRejectIncompleteOrRearrangedLanes() {
        var source = new ValueSlot.Binding("m2");
        var swapped = FragmentGoal.multiByteAssignValues("m1", false, List.of(
                new ValueSlot.ByteOf(source, 0), new ValueSlot.ByteOf(source, 2),
                new ValueSlot.ByteOf(source, 1), new ValueSlot.ByteOf(source, 3)), RESOURCES, MEGA);
        assertFalse(offersQuad(swapped));
        assertFalse(offersQuad(FragmentGoal.multiByteAssign("m1", false, 4,
                "m2", false, false, 2, RESOURCES, MEGA)));
        assertFalse(offersQuad(FragmentGoal.multiByteAssign("m1", false, 4,
                "c1", false, true, 4, RESOURCES, MEGA)));
        assertFalse(offersQuad(FragmentGoal.multiByteAlu(WideOperand.binding("m1", 4, false),
                WideOperand.binding("m2", 4, false), WideOperand.binding("z1", 2, false),
                AluOp.PLUS, RESOURCES, MEGA)));
        assertFalse(offersQuad(FragmentGoal.multiByteAssign("m1", false, 4,
                "m2", false, false, 4, ResourceSetFactory.from(CE), CE)));
    }

    @Test
    void qCompareUsesCarryOnlyForUnsignedOrdering() {
        var u = WideOperand.binding("m1", 4, false);
        var s = WideOperand.binding("m1", 4, true);
        var rhs = WideOperand.binding("z2", 4, false);
        var lt = FragmentGoal.multiByteCompareBranch(u, rhs, "LT", BranchCond.LT_U, RESOURCES, MEGA);
        assertEquals(List.of(new QOp(LDQ, Addr.abs("m1")), new QOp(CPQ, Addr.zp("z2")),
                new MicroOp.Branch(BranchCond.LT_U, "{la1}")), solve(lt));
        assertFalse(offersQuad(FragmentGoal.multiByteCompareBranch(s, rhs,
                "GE", BranchCond.GE_U, RESOURCES, MEGA)));
    }

    @Test
    void inPlaceQuadUpdatesCanPreserveEveryByteRegister() {
        for (boolean increment : new boolean[]{true, false}) {
            var goal = FragmentGoal.multiByteIncDec("z1", true, "z1", true, 4, increment, RESOURCES, MEGA);
            var result = FragmentAStarSolver.solveGoal(goal, FragmentGraphPolicy.withProtected(
                    ResourceNode.A, ResourceNode.X, ResourceNode.Y, ResourceNode.Z));
            assertNotNull(result);
            assertEquals(List.of(new QOp(increment ? INQ : DEQ, Addr.zp("z1"))), result.sequence().getOps());
        }
        var shift = FragmentGoal.multiByteShift("m1", false, "m1", false, 4, 1, true, false, RESOURCES, MEGA);
        assertEquals(List.of(new QOp(ASLQ, Addr.abs("m1"))), solve(shift));
    }

    @Test
    void arithmeticRightShiftRespectsNativeAddressingModes() {
        var abs = FragmentGoal.multiByteShift("m1", false, "m1", false, 4, 2, false, true, RESOURCES, MEGA);
        assertEquals(List.of(new QOp(LDQ, Addr.abs("m1")), new QOp(ASRQ, Addr.acc()),
                new QOp(ASRQ, Addr.acc()), new QOp(STQ, Addr.abs("m1"))), solve(abs));
        var zp = FragmentGoal.multiByteShift("z1", true, "z1", true, 4, 1, false, true, RESOURCES, MEGA);
        assertEquals(List.of(new QOp(ASRQ, Addr.zp("z1"))), solve(zp));
    }

    @Test
    void ceWordShiftPassesCarryFromLowWordToHighWord() {
        var goal = FragmentGoal.multiByteShift("m1", false, "m1", false, 4, 1, true, false,
                ResourceSetFactory.from(CE), CE);
        assertEquals(List.of(new MicroOp.Asw(Addr.abs("m1")), new MicroOp.Row(Addr.absOff("m1", 2))), solve(goal));
        var cpu = TargetCpu.MOS6502.getCpu65xx();
        var plain = FragmentGoal.multiByteShift("m1", false, "m1", false, 4, 1, true, false,
                ResourceSetFactory.from(cpu), cpu);
        assertTrue(solve(plain).stream().allMatch(op -> op instanceof MicroOp.Asl || op instanceof MicroOp.Rol));
    }
}
