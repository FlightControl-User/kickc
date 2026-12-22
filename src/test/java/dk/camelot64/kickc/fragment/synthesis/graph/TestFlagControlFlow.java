package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import org.junit.jupiter.api.Test;

import java.util.List;

import static dk.camelot64.kickc.fragment.microop.BranchCond.*;
import static org.junit.jupiter.api.Assertions.*;

class TestFlagControlFlow {
    private static final MachineState START = MachineState.empty()
            .withRegister(ResourceNode.A, new ValueSlot.Binding("aval"))
            .withCarry(CarryState.SET);

    private static MachineState run(MachineState start, MicroOp... ops) {
        return FlagControlFlow.run(start, List.of(ops), (s, op) -> {
            if (op instanceof MicroOp.Clc) return s.withCarry(CarryState.CLEAR);
            if (op instanceof MicroOp.Sec) return s.withCarry(CarryState.SET);
            if (op instanceof MicroOp.Jsr || op instanceof MicroOp.Rti) return MachineState.empty();
            throw new AssertionError("Unexpected instruction " + op);
        });
    }

    @Test
    void knownConditionsVisitOnlyTheSelectedArm() {
        assertEquals(START, run(START, new MicroOp.Branch(GE_U, "!e+"),
                new MicroOp.Cld(), new MicroOp.Label("!e:")));
        assertEquals(CarryState.CLEAR, run(START, new MicroOp.Branch(LT_U, "!e+"),
                new MicroOp.Clc(), new MicroOp.Label("!e:")).carry());
        assertEquals(START, run(START));
    }

    @Test
    void unknownConditionKeepsOnlySharedFacts() {
        var after = run(START, new MicroOp.Branch(NEQ, "!+"), new MicroOp.Clc(), new MicroOp.Label("!:"));
        assertEquals(START.withCarry(CarryState.UNKNOWN), after);
        var symbolic = START.withFlags(START.flags().nz(START.get(ResourceNode.A), 8));
        assertEquals(symbolic, run(symbolic, new MicroOp.Branch(EQ, "!+"),
                new MicroOp.Sec(), new MicroOp.Label("!:")));
    }

    @Test
    void takenCarryAndFallthroughEstablishTheSameFact() {
        var start = START.withCarry(CarryState.UNKNOWN);
        assertEquals(START, run(start, new MicroOp.Branch(GE_U, "!+"),
                new MicroOp.Sec(), new MicroOp.Label("!:")));
        assertEquals(CarryState.CLEAR, run(start, new MicroOp.Branch(LT_U, "!+"),
                new MicroOp.Clc(), new MicroOp.Label("!:")).carry());
    }

    @Test
    void anonymousReferencesCountOnlyMatchingLabels() {
        assertEquals(START, run(START,
                new MicroOp.Branch(JUMP, "!++"), new MicroOp.Label("!named:"),
                new MicroOp.Label("!:"), new MicroOp.Clc(), new MicroOp.Label("!:")));
        assertEquals(START, run(START, new MicroOp.Jump(new Addr.Symbol("!e+"), false),
                new MicroOp.Clc(), new MicroOp.Label("!e:")));
    }

    @Test
    void loopsRevisitHeadersWhenABackEdgeInvalidatesAnEarlierFact() {
        for (String label : List.of("!", "!loop")) {
            var after = run(START, new MicroOp.Label(label + ":"),
                    new MicroOp.Branch(LT_U, "!done+"), new MicroOp.Clc(),
                    new MicroOp.Branch(JUMP, label + "-"), new MicroOp.Label("!done:"));
            assertEquals(START.withCarry(CarryState.CLEAR), after);
        }
        assertEquals(MachineState.empty(), run(START, new MicroOp.Label("!:"), new MicroOp.Branch(JUMP, "!-")));
    }

    @Test
    void externalTransfersJoinExitsAndIgnoreUnreachableInstructions() {
        assertEquals(START.withCarry(CarryState.UNKNOWN),
                run(START, new MicroOp.Branch(EQ, "{la1}"), new MicroOp.Clc()));
        assertEquals(START, run(START, new MicroOp.Jump(new Addr.Fixed(0x8000), false), new MicroOp.Clc()));
        assertEquals(MachineState.empty(), run(START, new MicroOp.Rti(), new MicroOp.Sec()));
        assertEquals(MachineState.empty(), run(START, new MicroOp.Jsr(Addr.abs("c1")), new MicroOp.Sec()));
        assertEquals(START.withCarry(CarryState.CLEAR), run(START,
                new MicroOp.Tagged(new MicroOp.Jump(Addr.zp("z1"), true), MicroOp.Tag.OUTSIDE_FLOW),
                new MicroOp.Clc()));
    }
}
