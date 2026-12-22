package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestWideCarryScheduling {
    private static final Cpu65xx CPU = Cpu6502Official.INSTANCE;
    private static final ResourceSet RESOURCES = ResourceSetFactory.from(CPU);

    private static List<FragmentEdge> candidates(FragmentGoal goal) {
        return new FragmentEdgeProvider().outgoing(goal.startState(), goal, new ScratchAllocator());
    }

    @Test
    void borrowCanTradeStraightLineCyclesForFewerBytes() {
        var dst = WideOperand.binding("m1", 4, false);
        var word = WideOperand.binding("m2", 2, false);
        var goal = FragmentGoal.multiByteAlu(dst, dst, word, AluOp.MINUS, RESOURCES, CPU);
        var choices = candidates(goal);
        var chain = choices.stream().filter(e -> e.ruleName().equals("wide.alu")).findFirst().orElseThrow();
        var tail = choices.stream().filter(e -> e.ruleName().equals("wide.alu.carry")).findFirst().orElseThrow();
        assertEquals(4, chain.ops().stream().filter(MicroOp.Sbc.class::isInstance).count());
        assertEquals(2, tail.ops().stream().filter(MicroOp.Sbc.class::isInstance).count());
        assertEquals(2, tail.ops().stream().filter(MicroOp.Dec.class::isInstance).count());
        assertTrue(tail.bytes() < chain.bytes());
        assertTrue(tail.cycles() > chain.cycles());
    }

    @Test
    void theFirstShiftPassCanRunDuringCopy() {
        for (boolean left : new boolean[]{true, false}) {
            var goal = FragmentGoal.multiByteShift("m1", false, "m2", false,
                    4, 1, left, false, RESOURCES, CPU);
            var choices = candidates(goal);
            var copy = choices.stream().filter(e -> e.ruleName().equals("wide.shift")).findFirst().orElseThrow();
            var fused = choices.stream().filter(e -> e.ruleName().equals("wide.shift.copy")).findFirst().orElseThrow();
            assertEquals(36, copy.bytes());
            assertEquals(28, fused.bytes());
            assertTrue(fused.cycles() < copy.cycles());
        }
    }

    @Test
    void unsignedTailsAreNotValidForSignedExtensions() {
        var dst = WideOperand.binding("m1", 2, false);
        var signed = WideOperand.binding("m2", 1, true);
        for (AluOp op : List.of(AluOp.PLUS, AluOp.MINUS)) {
            var goal = FragmentGoal.multiByteAlu(dst, dst, signed, op, RESOURCES, CPU);
            assertTrue(candidates(goal).stream().noneMatch(edge -> edge.ruleName().equals("wide.alu.carry")));
        }
    }
}
