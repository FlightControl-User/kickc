package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TestFragmentAddresses {
    private static WideOperand indexed(String key, String index) {
        return indexed(key, index, 2);
    }

    private static WideOperand indexed(String key, String index, int width) {
        return new WideOperand(new ValueSlot.IndexedLoad(new ValueSlot.Binding(key),
                new ValueSlot.Binding(index)), width, false, 0);
    }

    private static FragmentAddresses.Symbolic object(String key, int delta, int bytes) {
        return new FragmentAddresses.Symbolic(key, delta, bytes, true);
    }

    @Test
    void sameObjectCancelsIndexAndOffsetAcrossRelocation() {
        var dst = indexed("c1", "xval", 1);
        var same = indexed("c2", "xval");
        var other = indexed("c2", "yval");
        for (int delta : List.of(-65537, -2, -1, 0, 1, 254, 255, 65535)) {
            var relative = new FragmentAddresses(Map.of(), Map.of(
                    "c1", object("array", 0, 0), "c2", object("array", delta, 0)), Map.of());
            assertEquals(((delta + 1) & 0xffff) == 0, relative.overlaps(dst, 0, same, 1));
            for (int origin : List.of(0, 0xf0, 0xfffc)) {
                var concrete = new FragmentAddresses(Map.of("c1", origin, "c2", (origin + delta) & 0xffff));
                assertEquals(concrete.overlaps(dst, 0, other, 1), relative.overlaps(dst, 0, other, 1));
            }
        }
    }

    @Test
    void independentObjectsNeedBothAccessesWithinTheirExtents() {
        var dst = WideOperand.binding("m1", 1, false);
        var src = indexed("c1", "xval");
        var slots = Map.of("c1", object("table", 0, 256), "m1", object("result", 0, 2));
        var unknown = new FragmentAddresses(Map.of(), slots, Map.of());
        assertFalse(unknown.overlaps(dst, 0, src, 0));
        assertTrue(unknown.overlaps(dst, 0, src, 1), "255 + 1 is outside a 256 byte table");
        var range = new HashMap<>(Map.of("xval", new FragmentAddresses.IndexRange(0, 254)));
        var typed = new FragmentAddresses(Map.of(), slots, Map.of(), range);
        assertTrue(typed.indexFits(new ValueSlot.Binding("xval"), 2));
        assertTrue(typed.overlaps(dst, 0, src, 1));
        assertFalse(typed.ordinary(src));
        var restricted = new FragmentAddresses(Map.of(), slots, range);
        range.clear();
        assertFalse(restricted.overlaps(dst, 0, src, 1));
        var overlap = new FragmentAddresses(Map.of("c1", 0x4000, "m1", 0x4001), slots, Map.of());
        assertTrue(overlap.overlaps(dst, 0, src, 1), "numeric overlap takes priority");
        for (var table : List.of(object("table", 0, 0), object("table", -2, 400),
                new FragmentAddresses.Symbolic("table", 0, 400, false))) {
            var unproven = new FragmentAddresses(Map.of(), Map.of("c1", table, "m1", slots.get("m1")), Map.of());
            assertTrue(unproven.overlaps(dst, 0, src, 1));
        }
    }

    @Test
    void ordinaryMemoryNeedsEveryLaneInTheSameKnownAllocation() {
        var target = indexed("c1", "aval");
        var words = Map.of("c1", object("words", 0, 18));
        var bounded = Map.of("aval", new FragmentAddresses.IndexRange(0, 16));
        assertTrue(new FragmentAddresses(Map.of(), words, bounded).ordinary(target));
        assertFalse(new FragmentAddresses(Map.of(), words, Map.of()).ordinary(target));
        assertFalse(new FragmentAddresses(Map.of(), words,
                Map.of("aval", new FragmentAddresses.IndexRange(0, 17))).ordinary(target));
        assertFalse(new FragmentAddresses(Map.of("c1", 0xd000), words, bounded).ordinary(target));
        assertFalse(new FragmentAddresses(Map.of(), words, bounded).ordinary(indexed("z1", "aval")));
        assertFalse(new FragmentAddresses(Map.of(),
                Map.of("c1", new FragmentAddresses.Symbolic("overlay", 0, 18, false)), bounded).ordinary(target));
    }

    @Test
    void checkIndexStorageAsWellAsTheElement() {
        var dst = WideOperand.binding("m1", 2, false);
        var src = indexed("c1", "z2");
        var slots = new HashMap<>(Map.of("m1", object("result", 0, 2), "c1", object("table", 0, 257),
                "z2", object("result", 0, 2)));
        assertTrue(new FragmentAddresses(Map.of(), slots, Map.of()).overlaps(dst, 0, src, 1));
        slots.put("z2", object("index", 0, 1));
        assertFalse(new FragmentAddresses(Map.of(), slots, Map.of()).overlaps(dst, 0, src, 1));
        assertTrue(new FragmentAddresses(Map.of(), slots, Map.of()).overlaps(dst, 0, indexed("z2", "xval"), 0));
    }

    @Test
    void independentIndexRangesMatchEnumeratedByteAddresses() {
        var dst = indexed("c1", "xval", 1);
        var src = indexed("c2", "yval");
        var x = new FragmentAddresses.IndexRange(243, 249);
        var y = new FragmentAddresses.IndexRange(14, 21);
        var ranges = Map.of("xval", x, "yval", y);
        // Include both ends of a wrapping interval and adjacent nonintersecting bytes.
        for (int delta = 200; delta < 260; delta++) {
            var slots = Map.of("c1", object("array", -246, 0), "c2", object("array", delta - 246, 0));
            boolean hit = false;
            for (int i = x.min(); i <= x.max(); i++)
                for (int j = y.min(); j <= y.max(); j++)
                    hit |= ((i - 246) & 0xffff) == ((delta - 246 + 1 + j) & 0xffff);
            assertEquals(hit, new FragmentAddresses(Map.of(), slots, ranges).overlaps(dst, 0, src, 1));
        }
        assertThrows(IllegalArgumentException.class, () -> new FragmentAddresses.IndexRange(0, 256));
        assertThrows(IllegalArgumentException.class, () -> new FragmentAddresses.IndexRange(1, 0));
    }

    @Test
    void sameIndexCancelsButDifferentIndicesMayMeet() {
        var dst = indexed("c1", "xval", 1);
        var same = indexed("c2", "xval");
        var other = indexed("c2", "yval");
        var adjacent = new FragmentAddresses(Map.of("c1", 0x3000, "c2", 0x3001));
        assertFalse(adjacent.overlaps(dst, 0, same, 1));
        assertTrue(adjacent.overlaps(dst, 0, other, 1));
        assertTrue(FragmentAddresses.UNKNOWN.overlaps(dst, 0, same, 1));
        var shifted = new FragmentAddresses(Map.of("c1", 0x3000, "c2", 0x2fff));
        assertTrue(shifted.overlaps(dst, 0, same, 1));
        assertFalse(shifted.overlaps(dst, 0, same, 0));
    }

    @Test
    void rangeIncludesTheLastIndexAndWrapsAtTheEndOfRam() {
        var dst = WideOperand.binding("m1", 1, false);
        var src = indexed("c1", "xval");
        for (int base : List.of(0x2000, 0xff80)) {
            for (int distance : List.of(0, 1, 254, 255, 256, 257, 65535)) {
                var addresses = new FragmentAddresses(Map.of("c1", base, "m1", (base + 1 + distance) & 0xffff));
                assertEquals(distance <= 255, addresses.overlaps(dst, 0, src, 1));
            }
        }
        var low = new FragmentAddresses(Map.of("m1", 0x20, "c1", 0xf0));
        assertFalse(low.overlaps(dst, 0, src, 1));
        var acrossPage = new FragmentAddresses(Map.of("m1", 0x120, "c1", 0xf0));
        assertTrue(acrossPage.overlaps(dst, 0, src, 1));
    }

    @Test
    void anIndexInMemoryIsAlsoAnInputAndAPointerSlotIsNotItsTarget() {
        var dst = WideOperand.binding("m1", 2, false);
        var src = indexed("c1", "z2");
        var addresses = new FragmentAddresses(Map.of("c1", 0x2000, "m1", 0x20, "z2", 0x20));
        assertTrue(addresses.overlaps(dst, 0, src, 1));
        var separate = new FragmentAddresses(Map.of("c1", 0x2000, "m1", 0x600, "z2", 0x20));
        assertFalse(separate.overlaps(dst, 0, src, 1));
        assertTrue(separate.overlaps(dst, 0, indexed("z2", "yval"), 0));
    }

    @Test
    void dwordCompositionUsesTheSameAddressProofAndFlagsKeepIt() {
        var cpu = Cpu6502Official.INSTANCE;
        var dst = WideOperand.binding("m1", 4, false);
        var src = indexed("c1", "xval", 4);
        var goal = FragmentGoal.multiByteCompose(dst, List.of(src), -1, 4, ResourceSetFactory.from(cpu), cpu);
        var bases = new HashMap<>(Map.of("m1", 0x4000, "c1", 0x5000));
        var known = goal.withAddresses(new FragmentAddresses(bases)).withFlags(FlagState.EMPTY, FlagState.EMPTY);
        bases.put("c1", 0x3ffe);
        var straight = FragmentAStarSolver.solveGoal(known);
        var delayed = FragmentAStarSolver.solveGoal(goal.withAddresses(new FragmentAddresses(bases)));
        assertNotNull(straight);
        assertNotNull(delayed);
        // A dword shifted by one word can overwrite unread source bytes.
        assertInstanceOf(MicroOp.Store.class, straight.sequence().getOps().get(1));
        assertFalse(delayed.sequence().getOps().get(1) instanceof MicroOp.Store);
        assertFalse(FragmentAStarSolver.solveGoal(goal).sequence().getOps().get(1) instanceof MicroOp.Store);
    }
}
