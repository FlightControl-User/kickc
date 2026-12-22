package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.*;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.graph.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static dk.camelot64.kickc.fragment.synthesis.graph.FlagState.Bit.*;
import static dk.camelot64.kickc.fragment.synthesis.graph.FragmentGraphPolicy.Objective.*;
import static dk.camelot64.kickc.model.TargetCpu.MOS6502;
import static org.junit.jupiter.api.Assertions.*;

class TestConditionalWideUpdate {
    // signed-indexed-subtract.c passes the byte offset in A, the subtrahend in Y and keeps i in X.
    private static final String SUB = "pwsc1_derefidx_vbuaa=pwsc1_derefidx_vbuaa_minus_vbuyy";
    private static final FragmentGraphPolicy KEEP_X = FragmentGraphPolicy.withProtected(ResourceNode.X);
    private static final String OPTIONAL = "wide.alu.conditional";

    private static FragmentAddresses array(int size, int maxIndex, boolean separate) {
        return new FragmentAddresses(Map.of(),
                Map.of("c1", new FragmentAddresses.Symbolic("words", 0, size, separate)),
                Map.of("aval", new FragmentAddresses.IndexRange(0, maxIndex)));
    }

    private static FragmentGoal goal(String name) {
        var assignment = (AsmFragmentSignature.Assignment) AsmFragmentSignature.parse(name);
        return assignment.getLValue().accept(new AsmFragmentAssignmentGenerator(assignment, MOS6502));
    }

    private static FragmentEdge conditional(FragmentGoal goal) {
        return new FragmentEdgeProvider().outgoing(goal.startState(), goal, new ScratchAllocator())
                .stream().filter(e -> OPTIONAL.equals(e.ruleName())).findFirst().orElse(null);
    }

    @Test
    void keepingXCanTradeTwoBytesForAFasterHighByte() {
        var goal = goal(SUB).withAddresses(array(18, 16, true));
        var compact = FragmentAStarSolver.solveGoal(goal, KEEP_X.optimizing(SIZE));
        var fast = FragmentAStarSolver.solveGoal(goal, KEEP_X.optimizing(SPEED));
        var skip = conditional(goal);
        assertNotNull(skip);
        assertEquals(20, compact.bytes());
        assertEquals(22, skip.bytes());
        assertTrue(KEEP_X.allow(skip));
        assertFalse(FragmentGraphPolicy.withProtected(ResourceNode.Y).allow(skip));
        var branch = skip.ops().stream().filter(MicroOp.Branch.class::isInstance)
                .map(MicroOp.Branch.class::cast).findFirst().orElseThrow();
        assertEquals(BranchCond.GE_U, branch.cond());
        assertEquals(Math.min(skip.cycles(), compact.cycles()), fast.cycles());
        if (branch.fallThroughRate() == 0.5) {
            assertEquals(OPTIONAL, fast.edges().get(0).ruleName());
            assertEquals(27.75, fast.cycles());
            var free = FragmentAStarSolver.solveGoal(goal, FragmentGraphPolicy.defaultPolicy().optimizing(SPEED));
            assertEquals("wide.alu.index-x", free.edges().get(0).ruleName());
            assertEquals(25.5, free.cycles());
            assertTrue(free.clobber().isRegisterX());
        }
    }

    @Test
    void requiresAnInPlaceZeroExtensionIntoOrdinaryMemoryWithDeadFlags() {
        var base = goal(SUB);
        assertNull(conditional(base));
        assertNull(conditional(base.withAddresses(new FragmentAddresses(Map.of("c1", 0xd000)))));
        assertNull(conditional(base.withAddresses(array(18, 16, false))));
        assertNull(conditional(base.withAddresses(array(18, 17, true))));
        var safe = array(18, 16, true);
        var goal = base.withAddresses(safe);
        var decimal = new FlagState(UNKNOWN, UNKNOWN, UNKNOWN, UNKNOWN, SET, UNKNOWN, UNKNOWN);
        assertNull(conditional(goal.withFlags(decimal, FlagState.EMPTY)));
        assertNull(conditional(goal.withFlags(FlagState.EMPTY, FlagState.EMPTY.withCarry(SET))));
        assertNull(conditional(goal(SUB.replace("minus_vbuyy", "minus_vbsyy")).withAddresses(safe)));
        assertNull(conditional(goal(SUB.replace("=pwsc1", "=pwsc2")).withAddresses(safe)));
        assertNull(conditional(goal(SUB.replace("pwsc1", "pwsz1")).withAddresses(safe)));
    }

    @Test
    void priceOnlyCompletedConditionalBlocks() {
        var target = Addr.abs("m1");
        var cpu = MOS6502.getCpu65xx();
        var load = new MicroOp.Load(RegisterId.A, target);
        var sub = new MicroOp.Sbc(Addr.imm("#0"));
        var store = new MicroOp.Store(RegisterId.A, target);
        for (double rate : List.of(0.0, 0.25, 0.5, 1.0)) {
            var branch = MicroOp.Branch.skipNext(BranchCond.GE_U, rate);
            var priced = MicroOps.of(cpu, branch, load, sub, store, new MicroOp.Label("!:"));
            assertEquals(3 + 9 * rate, priced.cycles());
            assertEquals(10, priced.bytes());
            assertTrue(priced.clobber().isRegisterA());
            assertTrue(priced.clobber().isFlagC());
            for (var nativeUpdate : List.of(new MicroOp.Inc(target), new MicroOp.Dec(target))) {
                var nativeBlock = MicroOps.of(cpu, branch, nativeUpdate, new MicroOp.Label("!:"));
                assertEquals(3 + 5 * rate, nativeBlock.cycles());
                assertEquals(5, nativeBlock.bytes());
            }
            assertEquals(12.5, MicroOps.of(cpu, branch, load, sub, store).cycles());
            assertEquals(12.5, MicroOps.of(cpu, branch, load, new MicroOp.Label("!other:"),
                    sub, store, new MicroOp.Label("!:")).cycles());
        }
    }

    @Test
    void runsBothPathsWithCarryAndBorrowAcrossOneOrMoreHighBytes(@TempDir Path output) throws IOException {
        var pairs = new LinkedHashMap<String, CorpusMismatch.Bodies>();
        for (String name : List.of(SUB,
                "pwuc1_derefidx_vbuyy=vbuaa_plus_pwuc1_derefidx_vbuyy",
                "pduc1_derefidx_vbuaa=pduc1_derefidx_vbuaa_plus_vbuyy",
                "pduc1_derefidx_vbuyy=pduc1_derefidx_vbuyy_minus_vwum2",
                // The first store may overwrite the second byte of the subtrahend.
                "pduc1_derefidx_vbuyy=pduc1_derefidx_vbuyy_minus_pwuc1_derefidx_vbuaa")) {
            var goal = goal(name).withAddresses(array(260, 255, true));
            var skip = conditional(goal);
            assertNotNull(skip, name);
            assertTrue(KEEP_X.allow(skip));
            var compact = FragmentAStarSolver.solveGoal(goal, KEEP_X.optimizing(SIZE));
            var body = AsmFragmentSolutionLowerer.lower(name, skip.microOps(), MOS6502).getBody();
            var reference = AsmFragmentSolutionLowerer.lower(name, compact, MOS6502).getBody();
            pairs.put(name, new CorpusMismatch.Bodies(body, reference));
        }
        Mos6502CorpusVerifier.replay(pairs, output, input -> {});
    }
}
