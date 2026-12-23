package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.*;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.graph.*;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode.*;
import static dk.camelot64.kickc.model.TargetCpu.MOS6502;
import static org.junit.jupiter.api.Assertions.*;

class TestProjectedWordShifts {
    // KickAssembler can retain its last input file past JUnit's per-test cleanup on Windows.
    private static final Path OUTPUT = Path.of("target/fragment-verification/projected-word-shifts");
    private static final String SEVEN = "vbuaa=vwuz1_ror_7";
    private static final String REVERSE = "shift.word-to-byte.reverse";
    private static final FragmentAddresses ALLOCATED = new FragmentAddresses(
            Map.of("z1", 0x28), Map.of("z1", new FragmentAddresses.Symbolic("word", 0, 2, true)), Map.of());

    private static FragmentGoal goal(String name) {
        var assignment = (AsmFragmentSignature.Assignment) AsmFragmentSignature.parse(name);
        return assignment.getLValue().accept(new AsmFragmentAssignmentGenerator(assignment, MOS6502));
    }

    private static List<FragmentEdge> alternatives(FragmentGoal goal) {
        return new FragmentEdgeProvider().outgoing(goal.startState(), goal, new ScratchAllocator())
                .stream().filter(e -> REVERSE.equals(e.ruleName())).toList();
    }

    @Test
    void publicRouteReadsHighFirstAndPreservesLiveRegisters() {
        var template = AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(SEVEN), MOS6502);
        assertNotNull(template);
        var best = FragmentAStarSolver.lastSolution();
        assertEquals(7, best.bytes(), template.getBody());
        assertEquals(REVERSE, best.edges().get(0).ruleName());
        var first = assertInstanceOf(MicroOp.Load.class, best.sequence().getOps().get(0));
        assertEquals(RegisterId.X, first.reg());
        assertEquals(Addr.zpOff("z1", 1), first.addr());

        var goal = goal(SEVEN);
        var input = goal.startState().withRegister(X, new ValueSlot.Const(23)).withRegister(Y, new ValueSlot.Const(17));
        var after = best.edges().get(0).apply(input);
        assertInstanceOf(ValueSlot.Unknown.class, after.get(X));
        assertEquals(input.get(Y), after.get(Y));
        var keepX = FragmentAStarSolver.solveGoal(goal, FragmentGraphPolicy.withProtected(X));
        assertEquals(7, keepX.bytes());
        assertFalse(keepX.clobber().isRegisterX());
        assertTrue(keepX.clobber().isRegisterY());
        var keepBoth = FragmentAStarSolver.solveGoal(goal, FragmentGraphPolicy.withProtected(X, Y));
        assertEquals(REVERSE, keepBoth.edges().get(0).ruleName());
        assertFalse(keepBoth.clobber().isRegisterX());
        assertFalse(keepBoth.clobber().isRegisterY());
    }

    @Test
    void onlyProvenOrdinaryWordsCanReverseReadOrder() {
        var goal = goal(SEVEN);
        for (var facts : List.of(FragmentAddresses.UNKNOWN, new FragmentAddresses(Map.of("z1", 0x28)))) {
            for (var edge : alternatives(goal.withAddresses(facts)))
                assertEquals(Addr.zpOff("z1", 1), edge.ops().get(0).addr());
        }
        var safe = FragmentAStarSolver.solveGoal(goal.withAddresses(ALLOCATED));
        assertEquals(6, safe.bytes());
        assertEquals(Addr.zp("z1"), safe.sequence().getOps().get(0).addr());
        assertFalse(safe.clobber().isRegisterX() || safe.clobber().isRegisterY());
        var flags = FlagState.EMPTY.withCarry(FlagState.Bit.SET);
        assertTrue(alternatives(goal.withFlags(FlagState.EMPTY, flags)).isEmpty());
        assertTrue(alternatives(goal("vbuaa=vwuz1_ror_8")).isEmpty());
    }

    @Test
    void selectedShiftsConsumeTheWholeWord() throws IOException {
        var names = new ArrayList<String>();
        for (String source : List.of("vwuz1", "vwsm1"))
            for (int count = 1; count <= 16; count++) names.add("vbuaa=" + source + "_ror_" + count);
        for (String source : List.of("pwuc1_derefidx_vbuxx", "pwsc1_derefidx_vbuyy",
                "pwuc1_derefidx_vbuaa", "pwuz1_derefidx_vbuyy", "pwum1_derefidx_vbuxx", "vwuc1"))
            for (int count : new int[]{5, 6, 7}) names.add("vbuaa=" + source + "_ror_" + count);
        Mos6502CorpusVerifier.verifyGenerated(names, OUTPUT.resolve("selected"));
    }

    @Test
    void bothDirectionsWorkForEverySplitAndBothIncomingCarries() throws IOException {
        var cases = new LinkedHashMap<String, CorpusMismatch.Bodies>();
        for (String source : List.of("vwuz1", "vwsm1")) {
            for (int bits = 1; bits < Byte.SIZE; bits++) {
                String name = "vbuaa=" + source + "_ror_" + bits;
                var goal = goal(name).withAddresses(ALLOCATED);
                var edge = alternatives(goal).stream().filter(FragmentGraphPolicy.withProtected(X, Y)::allow)
                        .findFirst().orElseThrow();
                var reverse = AsmFragmentSolutionLowerer.lower(name, edge.microOps(), MOS6502);
                var reference = AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(name), MOS6502);
                cases.put(name, new CorpusMismatch.Bodies(reverse.getBody(), reference.getBody()));
            }
        }
        Mos6502CorpusVerifier.replay(cases, OUTPUT.resolve("directions"), input -> {});
    }
}
