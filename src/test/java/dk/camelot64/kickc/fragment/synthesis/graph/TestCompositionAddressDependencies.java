package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentSolutionLowerer;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.runtime.InProcess6502Runtime;
import kickass.KickAssembler65CE02;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Exercise each offered schedule because register protection can change the winner. */
class TestCompositionAddressDependencies {
    private static final Cpu6502Official CPU = Cpu6502Official.INSTANCE;
    private static final ResourceSet RESOURCES = ResourceSetFactory.from(CPU);
    private static final int SOURCE = 0x600;
    private static final int COUNT = 3;

    @TempDir Path output;

    @Test
    void oneRegisterCanSupplyBothAnEarlyAndADelayedStore() throws IOException {
        var a = WideOperand.binding("aval", 1, false);
        var b = WideOperand.binding("m2", 1, false);
        var goal = FragmentGoal.multiByteCompose(dst(4), List.of(a, b, a, WideOperand.binding("0", 1, false)),
                -1, 1, RESOURCES, CPU);
        check(goal, 4, 0, 0xb7, 0x0003b703);
        var shared = new FragmentAddresses.Symbolic("buffer", 0, 4, false);
        var symbolic = new FragmentAddresses(Map.of(), Map.of("m1", shared, "m2", shared), Map.of());
        var numeric = new FragmentAddresses(Map.of("m1", SOURCE, "m2", SOURCE));
        assertEquals(FragmentAStarSolver.solveGoal(goal.withAddresses(numeric)).sequence().getOps(),
                FragmentAStarSolver.solveGoal(goal.withAddresses(symbolic)).sequence().getOps());
    }

    @Test
    void indexedCommitKeepsTheOriginalIndexWhenTheHighStoreOverwritesIt() throws IOException {
        var address = new ValueSlot.IndexedLoad(new ValueSlot.Binding("c1"), new ValueSlot.Binding("m3"));
        var dst = new WideOperand(address, 2, false, 0);
        var goal = FragmentGoal.multiByteCompose(dst, List.of(src(2)), -1, 2, RESOURCES, CPU);
        check(goal, 2, 2, 0x43b7, 0x43b7);
    }

    @Test
    void countInMemoryOrAWillSurviveAnOverlappingCopy() throws IOException {
        for (String count : List.of("aval", "m3")) {
            var goal = FragmentGoal.multiByteShift(dst(2), src(2), new ValueSlot.Binding(count),
                    ShiftOp.ASL, RESOURCES, CPU);
            check(goal, 2, 0, 0x43b7, 0x43b7 << COUNT);
        }
    }

    @Test
    void incrementAndDecrementUseTheOriginalHighByte() throws IOException {
        for (boolean increment : List.of(false, true)) {
            var goal = FragmentGoal.multiByteIncDec(dst(2), src(2), increment, RESOURCES, CPU);
            int value = increment ? 0x43ff : 0x4300;
            check(goal, 2, 0, value, value + (increment ? 1 : -1));
        }
    }

    @Test
    void reverseShiftsCannotOverwriteLaterInputs() throws IOException {
        int value = 0x8bc40db7;
        var count = new ValueSlot.Const(7);
        check(FragmentGoal.multiByteShift(dst(4), src(4), count, ShiftOp.ASL, RESOURCES, CPU),
                4, -2, value, value << 7);
        check(FragmentGoal.multiByteShift(dst(4), src(4), count, ShiftOp.LSR, RESOURCES, CPU),
                4, 2, value, value >>> 7);
        check(FragmentGoal.multiByteShift(dst(4), src(2), count, ShiftOp.ASL, RESOURCES, CPU),
                4, -2, 0x43b7, 0x43b7 << 7);
    }

    private static WideOperand dst(int width) { return WideOperand.binding("m1", width, false); }
    private static WideOperand src(int width) { return WideOperand.binding("m2", width, false); }

    private void check(FragmentGoal goal, int width, int displacement, int input, int expected) throws IOException {
        int target = SOURCE + displacement;
        boolean indexed = goal.goalSpec() instanceof FragmentGoal.MultiByteComposeSpec spec && spec.dst().indexed();
        var addresses = Map.of("m1", target, "m2", SOURCE, "m3", indexed ? target + 1 : 0x640, "c1", target - COUNT);
        var bound = goal.withAddresses(new FragmentAddresses(addresses));
        assertNotNull(FragmentAStarSolver.solveGoal(bound));
        var edges = new FragmentEdgeProvider().outgoing(bound.startState(), bound, new ScratchAllocator());
        StringBuilder text = new StringBuilder("*=$1000\n");
        for (int i = 0; i < edges.size(); i++) text.append(".word f").append(i).append('\n');
        for (int i = 0; i < edges.size(); i++) {
            String body = AsmFragmentSolutionLowerer.lowerBody(edges.get(i).microOps(), TargetCpu.MOS6502, 0xff);
            for (var entry : addresses.entrySet())
                body = body.replace("{" + entry.getKey() + "}", entry.getValue().toString());
            text.append("f").append(i).append(": {\n").append(body).append("\nbrk\n}\n");
        }
        Path dir = Files.createDirectories(output.resolve("asm")).toAbsolutePath();
        Path asm = Files.writeString(dir.resolve("dependencies.asm"), text);
        Path prg = dir.resolve("dependencies.prg");
        assertEquals(0, KickAssembler65CE02.main2(new String[]{asm.toString(), "-o", prg.toString()}));
        byte[] image = Files.readAllBytes(prg);
        var cpu = new InProcess6502Runtime();
        for (int i = 0; i < edges.size(); i++) {
            cpu.resetTo((image[2 + 2 * i] & 255) | ((image[3 + 2 * i] & 255) << 8));
            var ram = cpu.getMemory();
            System.arraycopy(image, 2, ram, 0x1000, image.length - 2);
            for (int b = 0; b < 4; b++) ram[SOURCE + b] = (byte) (input >>> (8 * b));
            ram[addresses.get("m3")] = COUNT;
            cpu.setAccumulator(COUNT);
            cpu.setX(7);
            cpu.setY(9);
            cpu.setStatus(i & 1);
            assertEquals(InProcess6502Runtime.StopReason.BRK, cpu.runUntilStop(4000).stopReason());
            assertEquals(255, cpu.getStackPointer());
            for (int b = 0; b < width; b++)
                assertEquals((byte) (expected >>> (8 * b)), ram[target + b], edges.get(i)::opsToString);
        }
    }
}
