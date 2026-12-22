package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.cpufamily6502.CpuAddressingMode;
import dk.camelot64.kickc.fragment.AsmFragmentClobber;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import kickass.KickAssembler65CE02;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/** Cross-check generated templates against the encoded opcodes and their observed effects. */
class TestArchitectureSemantics {
    private static final int M1 = 0x3000, M2 = 0x3020, Z1 = 0x20, BASE = 0x40f0;
    private static final int[] BOUNDARIES = {0, 1, 15, 16, 0x7f, 0x80, 0xfe, 0xff};

    @ParameterizedTest
    @EnumSource(TargetCpu.class)
    void commonArithmeticAndBranch(TargetCpu target) throws IOException {
        Program add = assemble(target, "vbuaa=vbuaa_plus_vbum1");
        Program branch = assemble(target, "vbuaa_lt_vbuxx_then_la1");
        for (int a : BOUNDARIES) {
            for (int b : BOUNDARIES) {
                for (int carry = 0; carry <= 1; carry++) {
                    var cpu = add.reset(carry);
                    cpu.setAccumulator(a);
                    cpu.write(M1, 1, b);
                    add.run(false);
                    assertEquals((a + b) & 255, cpu.getAccumulator());
                    cpu = branch.reset(carry);
                    cpu.setAccumulator(a);
                    cpu.setX(b);
                    branch.run(a < b);
                }
            }
        }
    }

    @ParameterizedTest
    @EnumSource(TargetCpu.class)
    void wideningClearsBothHighBytesWithNonzeroZ(TargetCpu target) throws IOException {
        Program program = assemble(target, "vdum1=vwum2");
        for (int word : new int[]{0, 0xff, 0x8001, 0xffff}) {
            var cpu = program.reset(1);
            cpu.z = 0x95;
            cpu.write(M2, 2, word);
            cpu.write(M1, 4, 0xa5a5a5a5);
            program.run(false, M1, 4);
            assertEquals(word, cpu.read(M1, 4));
        }
    }

    @ParameterizedTest
    @EnumSource(TargetCpu.class)
    void irqEntryAndExitReportClobbersSeparately(TargetCpu target) throws IOException {
        Program entry = assemble(target, "isr_hardware_all_entry");
        Program exit = assemble(target, "isr_hardware_all_exit");
        int[] registers = {0x13, 0x42, 0x79, 0xe7};
        int count = target.getCpu65xx().hasRegisterZ() ? 4 : 3;
        var cpu = entry.reset(0);
        cpu.setStackPointer(0xfc);
        cpu.setAccumulator(registers[0]);
        cpu.setX(registers[1]);
        cpu.setY(registers[2]);
        cpu.z = registers[3];
        entry.run(false, 0x1fd - count, count);
        assertEquals(0xfc - count, cpu.getStackPointer());
        for (int i = 0; i < count; i++) assertEquals(registers[i], cpu.read(0x1fc - i, 1));

        cpu = exit.reset(0);
        cpu.setStackPointer(0xfc - count);
        for (int i = 0; i < count; i++) cpu.write(0x1fc - i, 1, registers[i]);
        cpu.write(0x1fd, 1, 0x61);
        cpu.write(0x1fe, 2, ExtendedFragmentCpu.START + cpu.size());
        exit.run(false);
        assertEquals(registers[0], cpu.getAccumulator());
        assertEquals(registers[1], cpu.getX());
        assertEquals(registers[2], cpu.getY());
        if (count == 4) assertEquals(registers[3], cpu.z);
        assertEquals(0xff, cpu.getStackPointer());
        assertEquals(0x61, cpu.getStatus());
    }

    @ParameterizedTest
    @EnumSource(value = TargetCpu.class, names = {"CSG65CE02", "MEGA45GS02"})
    void storeAndCompareZDistinguishTheRegisterFromTheZeroFlag(TargetCpu target) throws IOException {
        Program store = assemble(target, "vbum1=vbuzz");
        Program compare = assemble(target, "vbuzz_gt_vbum1_then_la1");
        Program indexed = assemble(target, "vbuaa_eq_pbuz1_derefidx_vbuzz_then_la1");
        for (int z : BOUNDARIES) {
            var cpu = store.reset(0);
            cpu.z = z;
            cpu.write(M1, 1, ~z);
            store.run(false, M1, 1);
            assertEquals(z, cpu.read(M1, 1));
            for (int b : BOUNDARIES) {
                cpu = compare.reset(1);
                cpu.z = z;
                cpu.write(M1, 1, b);
                compare.run(z > b);
                cpu = indexed.reset(1);
                cpu.z = z;
                cpu.setAccumulator(b);
                cpu.write(Z1, 2, BASE);
                cpu.write(BASE + cpu.getY(), 1, ~z);
                cpu.write(BASE + z, 1, z);
                indexed.run(b == z);
            }
        }
    }

    @ParameterizedTest
    @EnumSource(value = TargetCpu.class, names = {"CSG65CE02", "MEGA45GS02"})
    void byteNegationAndSelfIndexedSignedShifts(TargetCpu target) throws IOException {
        Program negate = assemble(target, "vbsaa=_neg__sbyte_vbuaa");
        Program shiftX = assemble(target, "vbsaa=vbsxx_ror_vbuxx");
        Program shiftY = assemble(target, "vbsaa=vbsyy_ror_vbuyy");
        for (int value = 0; value < 256; value++) {
            for (int carry = 0; carry <= 1; carry++) {
                var cpu = negate.reset(carry);
                cpu.setAccumulator(value);
                negate.run(false);
                assertEquals(-value & 255, cpu.getAccumulator());
                // Beyond seven arithmetic shifts every bit is the original sign.
                int expected = ((byte) value >> Math.min(7, value)) & 255;
                cpu = shiftX.reset(carry);
                cpu.setX(value);
                shiftX.run(false);
                assertEquals(expected, cpu.getAccumulator());
                cpu = shiftY.reset(carry);
                cpu.setY(value);
                shiftY.run(false);
                assertEquals(expected, cpu.getAccumulator());
            }
        }
    }

    @ParameterizedTest
    @EnumSource(value = TargetCpu.class, names = {"CSG65CE02", "MEGA45GS02"})
    void directAndIndexedZArithmetic(TargetCpu target) throws IOException {
        Program plus = assemble(target, "vbuaa=vbuaa_plus_vbuzz");
        Program minus = assemble(target, "vbuaa=vbuaa_minus_vbuzz");
        Program reverse = assemble(target, "vbuaa=pbuz1_derefidx_vbuzz_minus_vbuaa");
        for (int z : BOUNDARIES) {
            for (int a : BOUNDARIES) {
                for (int carry = 0; carry <= 1; carry++) {
                    var cpu = plus.reset(carry);
                    cpu.setAccumulator(a);
                    cpu.z = z;
                    plus.run(false);
                    assertEquals((a + z) & 255, cpu.getAccumulator());
                    cpu = minus.reset(carry);
                    cpu.setAccumulator(a);
                    cpu.z = z;
                    minus.run(false);
                    assertEquals((a - z) & 255, cpu.getAccumulator());
                    cpu = reverse.reset(carry);
                    int value = z ^ 0x95;
                    cpu.setAccumulator(a);
                    cpu.z = z;
                    cpu.write(Z1, 2, BASE);
                    cpu.write(BASE + cpu.getY(), 1, ~value);
                    cpu.write(BASE + z, 1, value);
                    reverse.run(false);
                    assertEquals((value - a) & 255, cpu.getAccumulator());
                }
            }
        }
    }

    @ParameterizedTest
    @EnumSource(value = TargetCpu.class, names = {"MOS6502X", "ROM6502X"})
    void andWithAccumulatorWritesX(TargetCpu target) throws IOException {
        Program program = assemble(target, "vbuxx=vbuxx_band_vbuaa");
        program.assertEncoding(0xcb, 0); // AXS #0
        for (int x = 0; x < 256; x++) {
            for (int a : BOUNDARIES) {
                var cpu = program.reset(x & 1);
                cpu.setX(x);
                cpu.setAccumulator(a);
                cpu.setStatus((x & 1) == 0 ? 0 : 0xc3);
                int flags = cpu.getStatus();
                program.runExact(0, 0);
                assertEquals(x & a, cpu.getX());
                assertEquals(a, cpu.getAccumulator());
                assertEquals(withNZ(flags | 1, x & a), cpu.getStatus());
            }
        }
    }

    @ParameterizedTest
    @EnumSource(value = TargetCpu.class, names = {"MOS6502X", "ROM6502X"})
    void saxStoresTheConjunctionWithoutChangingInputsOrFlags(TargetCpu target) throws IOException {
        Program store = assemble(target, "vbum1=vbuaa_band_vbuxx");
        store.assertEncoding(0x8f, M1 & 255, M1 >>> 8);
        for (int a : BOUNDARIES) {
            for (int x : BOUNDARIES) {
                var cpu = store.reset(0);
                cpu.setAccumulator(a);
                cpu.setX(x);
                cpu.setStatus((a ^ x) & 0xc3);
                int flags = cpu.getStatus();
                cpu.write(M1, 1, ~(a & x));
                store.runExact(M1, 1);
                assertEquals(a & x, cpu.read(M1, 1));
                assertEquals(a, cpu.getAccumulator());
                assertEquals(x, cpu.getX());
                assertEquals(flags, cpu.getStatus());
            }
        }
    }

    @ParameterizedTest
    @EnumSource(value = TargetCpu.class, names = {"MOS6502X", "ROM6502X"})
    void laxReadsBothRegistersThroughAnIndexedPointer(TargetCpu target) throws IOException {
        Program load = assemble(target, "vbuxx=pbuz1_derefidx_vbuyy");
        load.assertEncoding(0xb3, Z1);
        for (int y : BOUNDARIES) {
            for (int value : BOUNDARIES) {
                var cpu = load.reset(0);
                cpu.setY(y);
                cpu.setStatus(y & 0xc3);
                int flags = cpu.getStatus();
                cpu.write(Z1, 2, BASE);
                cpu.write(BASE, 1, ~value);
                cpu.write(BASE + y, 1, value);
                load.runExact(0, 0);
                assertEquals(value, cpu.getAccumulator());
                assertEquals(value, cpu.getX());
                assertEquals(y, cpu.getY());
                assertEquals(withNZ(flags, value), cpu.getStatus());
            }
        }
    }

    private static int withNZ(int flags, int value) {
        return (flags & ~0x82) | (value & 0x80) | (value == 0 ? 2 : 0);
    }

    @ParameterizedTest
    @ValueSource(strings = {"vbuxx=vbuxx_band_vbuaa", "vbum1=vbuaa_band_vbuxx",
            "vbuxx=pbuz1_derefidx_vbuyy", "vbum1=vbum1_bor_vbuaa", "vbum1=vbum1_band_vbuaa"})
    void official6502UsesOnlyLegalEncodingsForTheSameGoals(String signature) throws IOException {
        // The assembler and decoder both reject extended opcodes for this CPU.
        assemble(TargetCpu.MOS6502, signature);
    }

    @ParameterizedTest
    @EnumSource(value = TargetCpu.class, names = {"WDC65C02", "HUC6280"})
    void bitUpdatesUseNativeFlagsAndCycles(TargetCpu target) throws IOException {
        boolean hudson = target == TargetCpu.HUC6280;
        for (String mnemonic : new String[]{"tsb", "trb"}) {
            for (var mode : new CpuAddressingMode[]{CpuAddressingMode.ZP, CpuAddressingMode.ABS}) {
                var op = target.getCpu65xx().getOpcode(mnemonic, mode, false);
                int cycles = mode == CpuAddressingMode.ZP ? 5 : 6;
                assertEquals(cycles + (hudson ? 1 : 0), op.getCycles());
                assertEquals(hudson, op.getClobber().isFlagN());
                assertEquals(hudson, op.getClobber().isFlagV());
                assertTrue(op.getClobber().isFlagZ());
                assertFalse(op.getClobber().isFlagC());
            }
        }
        Program set = assemble(target, "vbum1=vbum1_bor_vbuaa");
        Program clear = assemble(target, "vbum1=vbum1_band_vbuaa");
        set.assertEncoding(0x0c, M1 & 255, M1 >>> 8); // TSB
        clear.assertEncoding(0x49, 255, 0x1c, M1 & 255, M1 >>> 8); // EOR #$ff, TRB
        assertEquals(hudson ? 7 : 6, set.cpu().estimatedCycles());
        assertEquals(hudson ? 9 : 8, clear.cpu().estimatedCycles());
        for (int a : BOUNDARIES) {
            for (int old : BOUNDARIES) {
                for (int initial : new int[]{0, 0xc3}) {
                    var cpu = set.reset(0);
                    cpu.setStatus(initial);
                    int flags = cpu.getStatus();
                    cpu.setAccumulator(a);
                    cpu.write(M1, 1, old);
                    set.runExact(M1, 1);
                    assertEquals(old | a, cpu.read(M1, 1));
                    assertEquals(a, cpu.getAccumulator());
                    int originalNV = (flags & ~0xc2) | (old & 0xc0);
                    assertEquals(hudson ? originalNV | ((old | a) == 0 ? 2 : 0)
                            : (flags & ~2) | ((old & a) == 0 ? 2 : 0), cpu.getStatus());

                    cpu = clear.reset(0);
                    cpu.setStatus(initial);
                    cpu.setAccumulator(a);
                    cpu.write(M1, 1, old);
                    clear.runExact(M1, 1);
                    assertEquals(old & a, cpu.read(M1, 1));
                    assertEquals(a ^ 255, cpu.getAccumulator());
                    // WDC retains N from EOR. Hudson replaces N and V with the original memory bits.
                    assertEquals(hudson ? originalNV | ((old & a) == 0 ? 2 : 0)
                            : (flags & ~0x82) | (~a & 0x80) | ((old & ~a) == 0 ? 2 : 0), cpu.getStatus());
                }
            }
        }
    }

    @ParameterizedTest
    @EnumSource(value = TargetCpu.class, names = {"CSG65CE02", "MEGA45GS02"})
    void nativeWordUpdatePreservesAccumulatorAndCarry(TargetCpu target) throws IOException {
        for (int delta : new int[]{1, -1}) {
            Program update = assemble(target, delta == 1 ? "vwuz1=vwuz1_plus_1" : "vwuz1=_dec_vwuz1");
            update.assertEncoding(delta == 1 ? 0xe3 : 0xc3, Z1);
            for (int value : new int[]{0, 1, 0xff, 0x100, 0x7fff, 0x8000, 0xffff}) {
                for (int carry = 0; carry <= 1; carry++) {
                    var cpu = update.reset(carry);
                    cpu.write(Z1, 2, value);
                    int a = cpu.getAccumulator();
                    update.runExact(Z1, 2);
                    assertEquals((value + delta) & 0xffff, cpu.read(Z1, 2));
                    assertEquals(a, cpu.getAccumulator());
                    assertEquals(carry, cpu.getStatus() & 1);
                }
            }
        }
    }

    private record Program(ExtendedFragmentCpu cpu, String name, byte[] before) {
        void assertEncoding(int... expected) {
            assertEquals(expected.length, cpu.size(), name);
            cpu.reset(0);
            for (int i = 0; i < expected.length; i++)
                assertEquals(expected[i], cpu.read(ExtendedFragmentCpu.START + i, 1), name);
        }

        ExtendedFragmentCpu reset(int carry) {
            cpu.reset(carry);
            return cpu;
        }

        void run(boolean branch) {
            run(branch, 0, 0);
        }

        /** Check all memory outside the declared output, stack frame and compiler scratch. */
        void run(boolean branch, int start, int count) {
            run(branch, start, count, true);
        }

        /** Direct instructions must leave even compiler scratch untouched. */
        void runExact(int start, int count) {
            run(false, start, count, false);
        }

        private void run(boolean branch, int start, int count, boolean allowScratch) {
            byte[] memory = cpu.getMemory();
            System.arraycopy(memory, 0, before, 0, memory.length);
            int sp = cpu.getStackPointer();
            assertEquals(branch, cpu.executeCheckingClobber(), name);
            if (!name.contains("isr_")) assertEquals(sp, cpu.getStackPointer(), name);
            System.arraycopy(memory, start, before, start, count);
            if (allowScratch) System.arraycopy(memory, 0xfc, before, 0xfc, 4);
            assertEquals(-1, Arrays.mismatch(memory, before), name);
        }
    }

    private static Program assemble(TargetCpu target, String signature) throws IOException {
        var template = AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(signature), target);
        String name = target.getName() + "-" + signature;
        assertNotNull(template, name);
        String body = template.getBody().replaceAll(" @clob_[a-z]+", "")
                .replace("{m1}", Integer.toString(M1)).replace("{m2}", Integer.toString(M2))
                .replace("{z1}", Integer.toString(Z1)).replace("{la1}", "taken");
        String source = ".cpu " + target.getAsmName() + "\n*=$1000\n" + body + "\nbrk\ntaken: brk\n";
        Path dir = Files.createDirectories(Path.of("target/architecture-coverage/asm")).toAbsolutePath();
        Path asm = Files.writeString(dir.resolve(name + ".asm"), source);
        Path prg = dir.resolve(name + ".prg");
        assertEquals(0, KickAssembler65CE02.main2(new String[]{asm.toString(), "-o", prg.toString()}), source);
        ExtendedFragmentCpu cpu = new ExtendedFragmentCpu(target, Files.readAllBytes(prg));
        assertEquals(new AsmFragmentClobber(cpu.nativeClobber()), template.getClobber(), name);
        return new Program(cpu, name, new byte[cpu.getMemory().length]);
    }
}
