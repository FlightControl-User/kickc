package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.synthesis.graph.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestWideProgramScheduling {
    @TempDir Path temp;

    @Test
    void followingProjectionReusesTheCopiedLowByte() throws IOException {
        byte[] source = {0x12, 0x34, (byte)0xab, (byte)0xcd};
        byte[] ram = FragmentCompilation.run(temp, Path.of("src/test/kc/rt/arrays/word-array-0.c"),
                mem -> System.arraycopy(source, 0, mem, 0x402, source.length));
        assertArrayEquals(source, Arrays.copyOfRange(ram, 0x4f0, 0x4f4));
    }

    @Test
    void consumerCostRanksStoresWithoutChargingTheEmittedFragment() {
        var cpu = Cpu6502Official.INSTANCE;
        var dst = WideOperand.binding("z1", 2, false);
        var src = WideOperand.binding("m1", 2, false);
        var goal = FragmentGoal.multiByteCompose(dst, List.of(src), -1, 2, ResourceSetFactory.from(cpu), cpu);
        var normal = FragmentAStarSolver.solveGoal(goal);
        var projected = goal.withConsumer(new ConsumerRequirement(0, RegisterId.A));
        var selected = FragmentAStarSolver.solveGoal(projected);
        assertNotNull(normal);
        assertNotNull(selected);
        assertEquals(normal.bytes(), selected.bytes());
        assertEquals(normal.cycles(), selected.cycles());
        assertTrue(selected.clobber().isRegisterX() || selected.clobber().isRegisterY());
        var protectedCopy = FragmentAStarSolver.solveGoal(projected, FragmentGraphPolicy.withProtected(ResourceNode.X, ResourceNode.Y));
        assertNotNull(protectedCopy);
        assertEquals(normal.sequence().getOps(), protectedCopy.sequence().getOps());
    }
}
