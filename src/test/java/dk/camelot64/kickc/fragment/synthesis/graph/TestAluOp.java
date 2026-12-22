package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import dk.camelot64.kickc.model.operators.Operators;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestAluOp {
    private static final Cpu65xx CPU = Cpu6502Official.INSTANCE;
    private static final ValueSlot A = new ValueSlot.Binding("aval");

    @Test
    void mapsOperatorsAndRejectsUnsupportedOperations() {
        assertSame(AluOp.PLUS, AluOp.fromOperator(Operators.PLUS));
        assertSame(AluOp.MINUS, AluOp.fromOperator(Operators.MINUS));
        assertSame(AluOp.AND, AluOp.fromOperator(Operators.BOOL_AND));
        assertSame(AluOp.AND, AluOp.fromOperator(Operators.LOGIC_AND));
        assertSame(AluOp.OR, AluOp.fromOperator(Operators.BOOL_OR));
        assertSame(AluOp.OR, AluOp.fromOperator(Operators.LOGIC_OR));
        assertSame(AluOp.XOR, AluOp.fromOperator(Operators.BOOL_XOR));
        assertNull(AluOp.fromOperator(Operators.SHIFT_LEFT));
        assertNull(AluOp.fromOperator(null));
    }

    @Test
    void unsupportedAddressDoesNotLeaveCarrySetupInBuilder() {
        MicroOps.Builder builder = MicroOps.builder(CPU);
        assertFalse(AluOp.PLUS.appendTo(builder, new Addr.ZpInd("z1"), CPU));
        assertTrue(builder.build().isEmpty());
    }

    @ParameterizedTest
    @EnumSource(AluOp.class)
    void directEdgesPreserveTypedOperandsAndCarrySetup(AluOp op) {
        assertEquals(op != AluOp.MINUS, op.isCommutative());
        ValueSlot constant = new ValueSlot.Binding("c1");
        ValueSlot absolute = new ValueSlot.Binding("m1");
        ValueSlot zp = new ValueSlot.Binding("z1");
        checkEdge(op, constant, Addr.imm("#{c1}"));
        checkEdge(op, absolute, Addr.abs("m1"));
        checkEdge(op, zp, Addr.zp("z1"));
        for (int offset = 0; offset <= 1; offset++) {
            checkEdge(op, new ValueSlot.ByteOf(constant, offset), Addr.imm(offset == 0 ? "#<{c1}" : "#>{c1}"));
            checkEdge(op, new ValueSlot.ByteOf(absolute, offset), Addr.absOff("m1", offset));
            checkEdge(op, new ValueSlot.ByteOf(zp, offset), Addr.zpOff("z1", offset));
        }
    }

    private static void checkEdge(AluOp op, ValueSlot right, Addr address) {
        FragmentGoal goal = FragmentGoal.byteAluValue(ResourceNode.A, null, op, A, right,
                ResourceSetFactory.from(CPU), CPU);
        List<MicroOp> expected = switch (op) {
            case PLUS -> List.of(new MicroOp.Clc(), new MicroOp.Adc(address));
            case MINUS -> List.of(new MicroOp.Sec(), new MicroOp.Sbc(address));
            case AND -> List.of(new MicroOp.And(address));
            case OR -> List.of(new MicroOp.Ora(address));
            case XOR -> List.of(new MicroOp.Eor(address));
        };
        MachineState start = goal.startState();
        List<FragmentEdge> edges = new FragmentEdgeProvider().outgoing(start, goal, new ScratchAllocator());
        assertTrue(edges.stream().anyMatch(edge -> edge.ops().equals(expected)
                        && edge.canTake(start) && edge.apply(start).satisfies(goal.goalState())),
                () -> "Missing direct " + op + " edge for " + right + " using " + address);
    }
}
