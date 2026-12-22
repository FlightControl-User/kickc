package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import org.junit.jupiter.api.Test;

import java.util.List;

import static dk.camelot64.kickc.fragment.microop.RegisterId.*;
import static org.junit.jupiter.api.Assertions.*;

class TestConsumerCost {
    private static final Cpu65xx CPU = Cpu6502Official.INSTANCE;
    private static final ResourceSet RESOURCES = ResourceSetFactory.from(CPU);

    private static MicroOp.Store lastStore(FragmentSolution solution) {
        assertNotNull(solution);
        var ops = solution.sequence().getOps();
        return assertInstanceOf(MicroOp.Store.class, ops.get(ops.size() - 1));
    }

    @Test
    void scalarCopyCanPreferAnIndexRegisterWithoutRequiringIt() {
        var base = FragmentGoal.byteAssign(ResourceNode.M, "m1", ResourceNode.M, "z2", RESOURCES, CPU);
        var hinted = base.withConsumer(new ConsumerRequirement(0, Y));
        assertEquals(base.startState(), hinted.startState());
        assertEquals(base.goalState(), hinted.goalState());
        var normal = FragmentAStarSolver.solveGoal(base);
        var result = FragmentAStarSolver.solveGoal(hinted);
        assertEquals(Y, lastStore(result).reg());
        assertEquals(normal.bytes(), result.bytes());
        assertEquals(normal.cycles(), result.cycles());
        var protectedY = FragmentGraphPolicy.withProtected(ResourceNode.Y);
        assertNotEquals(Y, lastStore(FragmentAStarSolver.solveGoal(hinted, protectedY)).reg());
        assertNull(base.withConsumer(new ConsumerRequirement(1, A)).consumer());
    }

    @Test
    void arithmeticKeepsTheLowByteAcrossTheHighByteCarry() {
        var dst = WideOperand.binding("m1", 2, false);
        var left = WideOperand.binding("m2", 2, false);
        var right = WideOperand.binding("m3", 2, false);
        for (var op : List.of(AluOp.PLUS, AluOp.MINUS)) {
            var base = FragmentGoal.multiByteAlu(dst, left, right, op, RESOURCES, CPU);
            var low = base.withConsumer(new ConsumerRequirement(0, X));
            var high = base.withConsumer(new ConsumerRequirement(1, A));
            var normal = FragmentAStarSolver.solveGoal(base);
            var result = FragmentAStarSolver.solveGoal(low);
            assertEquals(X, lastStore(result).reg());
            assertEquals(BindingRules.address("m1", false, 0), lastStore(result).addr());
            assertEquals(normal.bytes() + 1, result.bytes(), "TAX only, no consumer in the emitted fragment");
            assertEquals(normal.sequence().getOps(), FragmentAStarSolver.solveGoal(high).sequence().getOps());
            var protect = FragmentGraphPolicy.withProtected(ResourceNode.X, ResourceNode.Y);
            assertEquals(normal.sequence().getOps(), FragmentAStarSolver.solveGoal(low, protect).sequence().getOps());
            assertEquals(normal.sequence().getOps(), FragmentAStarSolver.solveGoal(low.withConsumer(null)).sequence().getOps());
        }
    }

    @Test
    void aTieAfterChargingTheReloadKeepsTheCheaperCarryChain() {
        var dst = WideOperand.binding("z1", 2, false);
        var addend = WideOperand.binding("c1", 1, false);
        for (var op : List.of(AluOp.PLUS, AluOp.MINUS)) {
            var base = FragmentGoal.multiByteAlu(dst, dst, addend, op, RESOURCES, CPU);
            var high = base.withConsumer(new ConsumerRequirement(1, A));
            for (var objective : FragmentGraphPolicy.Objective.values()) {
                var policy = FragmentGraphPolicy.defaultPolicy().optimizing(objective);
                var normal = FragmentAStarSolver.solveGoal(base, policy);
                var hinted = FragmentAStarSolver.solveGoal(high, policy);
                // Conditional update + LDA zp ties an unconditional update at 13B / 18cy.
                assertEquals(11, normal.bytes());
                assertEquals(15, normal.cycles());
                assertEquals(normal.sequence().getOps(), hinted.sequence().getOps(), op + " " + objective);
            }
        }
    }

    @Test
    void flagsAndLocationsSurviveHintBindingAndIndirectDestinationsOptOut() {
        var src = WideOperand.binding("m1", 2, false);
        var dst = WideOperand.binding("z1", 2, false);
        var hint = new ConsumerRequirement(0, X);
        var goal = FragmentGoal.multiByteCompose(dst, List.of(src), -1, 2, RESOURCES, CPU);
        var facts = new FragmentAddresses(java.util.Map.of("z1", 2, "m1", 0x3000));
        var flags = FlagState.EMPTY.withCarry(FlagState.Bit.SET);
        var bound = goal.withConsumer(hint).withFlags(flags, flags).withAddresses(facts);
        assertEquals(goal.withAddresses(facts).withFlags(flags, flags).withConsumer(hint).consumer(), bound.consumer());
        assertNotNull(bound.consumer());
        assertEquals(facts, bound.addresses());
        assertEquals(flags, bound.goalState().flags());
        assertEquals(A, lastStore(FragmentAStarSolver.solveGoal(bound)).reg());
        var location = new ValueSlot.IndexedLoad(new ValueSlot.Binding("c1"), new ValueSlot.Binding("yval"));
        var indirect = new WideOperand(location, 2, false, 0);
        var store = FragmentGoal.multiByteCompose(indirect, List.of(src), -1, 2, RESOURCES, CPU);
        assertNull(store.withConsumer(hint).consumer());
        assertThrows(IllegalArgumentException.class, () -> new ConsumerRequirement(-1, X));
    }
}
