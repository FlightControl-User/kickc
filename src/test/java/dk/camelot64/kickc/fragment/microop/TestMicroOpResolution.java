package dk.camelot64.kickc.fragment.microop;

import dk.camelot64.cpufamily6502.CpuAddressingMode;
import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.cpufamily6502.CpuOpcode;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static dk.camelot64.cpufamily6502.CpuAddressingMode.*;
import static dk.camelot64.kickc.fragment.microop.MicroOp.QInstruction.*;
import static dk.camelot64.kickc.fragment.microop.RegisterId.*;
import static dk.camelot64.kickc.model.TargetCpu.*;
import static org.junit.jupiter.api.Assertions.*;

/** Cross-check the priced sequence against the CPU table for the expected assembly. */
class TestMicroOpResolution {

    private static void check(TargetCpu cpu, MicroOp op, String body, CpuAddressingMode... modes) {
        String[] lines = body.split("\n");
        assertEquals(modes.length, lines.length);
        int bytes = 0;
        double cycles = 0;
        CpuClobber clobber = CpuClobber.CLOBBER_NONE;
        for (int i = 0; i < modes.length; i++) {
            String mnemonic = lines[i].split(" ", 2)[0];
            CpuOpcode opcode = cpu.getCpu65xx().getOpcode(mnemonic, modes[i], false);
            assertNotNull(opcode, cpu + " " + lines[i]);
            bytes += opcode.getBytes();
            cycles += opcode.getCycles();
            clobber = new CpuClobber(clobber, opcode.getClobber());
        }
        MicroOps sequence = MicroOps.tryOf(cpu.getCpu65xx(), op);
        assertNotNull(sequence, op.toString());
        assertEquals(body, CpuTargetRegistry.of(cpu).lowerAll(sequence).toAsmBody());
        assertEquals(bytes, sequence.bytes(), body);
        assertEquals(cycles, sequence.cycles(), body);
        assertEquals(clobber.toClobberString(), sequence.clobber().toClobberString(), body);
    }

    @Test
    void conditionalUpdatePricesBothPathsButAlwaysCountsItsBytesAndClobbers() {
        var cpu = MOS6502.getCpu65xx();
        var increment = new MicroOp.IncReg(Y);
        var join = new MicroOp.Label("!:");
        var unprofiled = MicroOps.of(cpu, new MicroOp.Branch(BranchCond.LT_U, "!+"), increment, join);
        assertEquals(4.5, unprofiled.cycles());
        for (double rate : List.of(0.0, 0.25, 0.5, 1.0)) {
            var branch = MicroOp.Branch.skipNext(BranchCond.LT_U, rate);
            var sequence = MicroOps.of(cpu, branch, increment, join);
            assertEquals(3 + rate, sequence.cycles());
            assertEquals(3, sequence.bytes());
            assertTrue(sequence.clobber().isRegisterY());
            assertEquals(4.5, MicroOps.of(cpu, branch, increment, new MicroOp.Label("!other:")).cycles());
            assertEquals(sequence.cycles(), MicroOps.concat(List.of(sequence)).cycles());
        }
        assertThrows(IllegalArgumentException.class, () -> MicroOp.Branch.skipNext(BranchCond.JUMP, 0.5));
        assertThrows(IllegalArgumentException.class, () -> MicroOp.Branch.skipNext(BranchCond.GE_U, Double.NaN));
    }

    private static void reject(TargetCpu cpu, MicroOp op) {
        assertNull(op.info(cpu.getCpu65xx()), op.toString());
        assertNull(MicroOps.tryOf(cpu.getCpu65xx(), op));
        assertThrows(IllegalArgumentException.class, () -> MicroOps.of(cpu.getCpu65xx(), op));
        assertThrows(IllegalArgumentException.class, () -> CpuTargetRegistry.of(cpu).lower(op));
    }

    @ParameterizedTest
    @EnumSource(TargetCpu.class)
    void flagsAndBranches(TargetCpu cpu) {
        check(cpu, new MicroOp.Clc(), "clc", NON);
        check(cpu, new MicroOp.Sec(), "sec", NON);
        check(cpu, new MicroOp.Cld(), "cld", NON);
        check(cpu, new MicroOp.Sed(), "sed", NON);
        check(cpu, new MicroOp.Cli(), "cli", NON);
        check(cpu, new MicroOp.Sei(), "sei", NON);
        check(cpu, new MicroOp.Clv(), "clv", NON);
        if (cpu.getCpu65xx().getOpcode("cle", NON, false) != null) {
            check(cpu, new MicroOp.Cle(), "cle", NON);
            check(cpu, new MicroOp.See(), "see", NON);
        } else {
            reject(cpu, new MicroOp.Cle());
            reject(cpu, new MicroOp.See());
        }
        check(cpu, new MicroOp.Branch(BranchCond.JUMP, "{la1}"), "jmp {la1}", ABS);
        MicroOp local = new MicroOp.Branch(BranchCond.JUMP, "!e+");
        if (cpu.getCpu65xx().getOpcode("bra", REL, false) != null)
            check(cpu, local, "bra !e+", REL);
        else check(cpu, local, "jmp !e+", ABS);
    }

    @ParameterizedTest
    @EnumSource(TargetCpu.class)
    void zeroAndRegisterStores(TargetCpu cpu) {
        MicroOp zero = new MicroOp.StoreZero(Addr.zp("z1"));
        MicroOp storeZ = new MicroOp.Store(Z, Addr.zp("z1"));
        if (cpu.getCpu65xx().hasRegisterZ()) {
            check(cpu, storeZ, "stz {z1}", ZP);
            check(cpu, zero, "lda #0\nsta {z1}", IMM, ZP);
            check(cpu, new MicroOp.Load(A, new Addr.ZpScratchIndIdx(new ScratchSlot(0, 2), Z)),
                    "lda ($fe),z", IZZ);
        } else {
            reject(cpu, storeZ);
            if (cpu.getCpu65xx().getOpcode("stz", ZP, false) != null) check(cpu, zero, "stz {z1}", ZP);
            else check(cpu, zero, "lda #0\nsta {z1}", IMM, ZP);
        }
        // Even a CPU with STZ has no STZ abs,Y form.
        check(cpu, new MicroOp.StoreZero(new Addr.AbsIdxY("m1")), "lda #0\nsta {m1},y", IMM, ABY);
    }

    @Test
    void stackFallbackAndAccumulatorUpdates() {
        check(MOS6502, new MicroOp.Push(X), "txa\npha", NON, NON);
        check(MOS6502, new MicroOp.Pull(Y), "pla\ntay", NON, NON);
        check(WDC65C02, new MicroOp.Push(X), "phx", NON);
        check(WDC65C02, new MicroOp.Pull(Y), "ply", NON);
        check(MOS6502, new MicroOp.Tagged(new MicroOp.Push(X), MicroOp.Tag.CLOB_A),
                "txa @clob_a\npha @clob_a", NON, NON);
        reject(MOS6502, new MicroOp.Inc(Addr.acc()));
        reject(MOS6502, new MicroOp.Dec(Addr.acc()));
        check(WDC65C02, new MicroOp.Inc(Addr.acc()), "inc", NON);
        check(WDC65C02, new MicroOp.Dec(Addr.acc()), "dec", NON);
    }

    @ParameterizedTest
    @EnumSource(TargetCpu.class)
    void nativeBitOperations(TargetCpu cpu) {
        MicroOp set = new MicroOp.Tsb(Addr.zp("z1"));
        MicroOp clear = new MicroOp.Trb(Addr.abs("m1"));
        if (cpu.getCpu65xx().getOpcode("tsb", ZP, false) != null) check(cpu, set, "tsb {z1}", ZP);
        else reject(cpu, set);
        if (cpu.getCpu65xx().getOpcode("trb", ABS, false) != null) check(cpu, clear, "trb {m1}", ABS);
        else reject(cpu, clear);
        reject(cpu, new MicroOp.Tsb(Addr.imm(1)));
    }

    @ParameterizedTest
    @EnumSource(TargetCpu.class)
    void nativeWordUpdatesRequireZeroPage(TargetCpu cpu) {
        MicroOp inc = new MicroOp.Inw(Addr.zp("z1"));
        MicroOp dec = new MicroOp.Dew(Addr.zp("z1"));
        if (cpu == CSG65CE02 || cpu == MEGA45GS02) {
            check(cpu, inc, "inw {z1}", ZP);
            check(cpu, dec, "dew {z1}", ZP);
            check(cpu, new MicroOp.Inw(new Addr.ZpScratch(new ScratchSlot(0, 2))), "inw $fe", ZP);
            check(cpu, new MicroOp.Dew(new Addr.Fixed(0x20)), "dew $20", ZP);
        } else {
            reject(cpu, inc);
            reject(cpu, dec);
        }
        for (Addr invalid : List.of(Addr.abs("m1"), new Addr.Fixed(0xff), new Addr.Fixed(0x100), Addr.imm(1),
                new Addr.ZpScratch(new ScratchSlot(0, 1)), new Addr.ZpScratchOff(new ScratchSlot(0, 2), 1),
                new Addr.ZpIndY("z1"), new Addr.AbsIdxX("m1"), Addr.acc())) {
            reject(cpu, new MicroOp.Inw(invalid));
            reject(cpu, new MicroOp.Dew(invalid));
        }
    }

    @ParameterizedTest
    @EnumSource(TargetCpu.class)
    void wordShiftsEncodeAbsoluteEvenForZeroPage(TargetCpu cpu) {
        MicroOp shift = new MicroOp.Asw(Addr.abs("m1"));
        MicroOp rotate = new MicroOp.Row(Addr.zp("z1"));
        if (cpu == CSG65CE02 || cpu == MEGA45GS02) {
            check(cpu, shift, "asw {m1}", ABS);
            check(cpu, rotate, "row {z1}", ABS);
            check(cpu, new MicroOp.Asw(new Addr.ZpScratch(new ScratchSlot(0, 2))), "asw $fe", ABS);
            assertTrue(shift.info(cpu.getCpu65xx()).clobber().isFlagC());
        } else {
            reject(cpu, shift);
            reject(cpu, rotate);
        }
        reject(cpu, new MicroOp.Row(new Addr.ZpScratch(new ScratchSlot(0, 1))));
        reject(cpu, new MicroOp.Asw(Addr.acc()));
        reject(cpu, new MicroOp.Row(new Addr.AbsIdxX("m1")));
    }

    @ParameterizedTest
    @EnumSource(TargetCpu.class)
    void huC6280ClearAndExchangePreserveFlags(TargetCpu cpu) {
        for (RegisterId reg : List.of(A, X, Y)) {
            MicroOp clear = new MicroOp.Clear(reg);
            if (cpu == HUC6280) {
                check(cpu, clear, reg == A ? "cla" : reg == X ? "clx" : "cly", NON);
                assertFalse(clear.info(cpu.getCpu65xx()).clobber().isFlagZ());
            } else reject(cpu, clear);
            for (RegisterId other : List.of(A, X, Y)) {
                MicroOp swap = new MicroOp.Swap(reg, other);
                if (cpu == HUC6280 && reg != other) {
                    String mnemonic = reg != A && other != A ? "sxy" : reg == X || other == X ? "sax" : "say";
                    check(cpu, swap, mnemonic, NON);
                    assertFalse(swap.info(cpu.getCpu65xx()).clobber().isFlagN());
                } else reject(cpu, swap);
            }
        }
        reject(cpu, new MicroOp.Clear(Z));
        reject(cpu, new MicroOp.Swap(A, Z));
    }

    @ParameterizedTest
    @EnumSource(TargetCpu.class)
    void quadInstructionsUseNativePrefixAndAddressMode(TargetCpu cpu) {
        for (MicroOp.QInstruction instruction : MicroOp.QInstruction.values()) {
            MicroOp memory = new MicroOp.QOp(instruction, Addr.zp("z1"));
            MicroOp implicit = new MicroOp.QOp(instruction, Addr.acc());
            reject(cpu, new MicroOp.QOp(instruction, Addr.imm(1)));
            if (cpu != MEGA45GS02) {
                reject(cpu, memory);
                reject(cpu, implicit);
                continue;
            }
            String mnemonic = instruction.name().toLowerCase(java.util.Locale.ROOT);
            check(cpu, memory, mnemonic + " {z1}", ZP);
            assertEquals(4, memory.info(cpu.getCpu65xx()).bytes());
            var absolute = new MicroOp.QOp(instruction, Addr.abs("m1"));
            if (instruction == ASRQ) reject(cpu, absolute);
            else check(cpu, absolute, mnemonic + " {m1}", ABS);
            switch (instruction) {
                case ASLQ, LSRQ, ASRQ, ROLQ, RORQ, INQ, DEQ -> {
                    check(cpu, implicit, mnemonic, NON);
                    assertTrue(implicit.info(cpu.getCpu65xx()).clobber().isRegisterZ());
                    assertFalse(memory.info(cpu.getCpu65xx()).clobber().isRegisterZ());
                }
                default -> reject(cpu, implicit);
            }
        }
    }

    @Test
    void quadOperandsDistinguishTheZRegisterFromTheZeroFlag() {
        var cpu = MEGA45GS02.getCpu65xx();
        var indexed = new Addr.ZpIndIdx("z1", Z);
        var indirect = new Addr.ZpInd("z1");
        check(MEGA45GS02, new MicroOp.QOp(LDQ, indexed), "ldq ({z1}),z", IZZ);
        check(MEGA45GS02, new MicroOp.QOp(STQ, indirect), "stq ({z1})", INZ);
        check(MEGA45GS02, new MicroOp.QOp(ADCQ, indirect), "adcq ({z1})", INZ);
        reject(MEGA45GS02, new MicroOp.QOp(LDQ, indirect));
        reject(MEGA45GS02, new MicroOp.QOp(STQ, indexed));
        reject(MEGA45GS02, new MicroOp.QOp(ADCQ, indexed));
        reject(MEGA45GS02, new MicroOp.QOp(STQ, new Addr.ZpScratch(new ScratchSlot(0, 2))));
        check(MEGA45GS02, new MicroOp.QOp(STQ, new Addr.ZpScratch(new ScratchSlot(0, 4))), "stq $fc", ZP);
        var arithmetic = new MicroOp.QOp(SBCQ, Addr.zp("z1")).info(cpu).clobber();
        assertTrue(arithmetic.isRegisterA() && arithmetic.isRegisterX() && arithmetic.isRegisterY() && arithmetic.isRegisterZ());
        assertTrue(arithmetic.isFlagC() && arithmetic.isFlagV() && arithmetic.isFlagN() && arithmetic.isFlagZ());
        var compare = new MicroOp.QOp(CPQ, Addr.zp("z1")).info(cpu).clobber();
        assertTrue(compare.isFlagZ());
        assertFalse(compare.isRegisterZ());
    }

    @ParameterizedTest
    @EnumSource(TargetCpu.class)
    void undocumentedInstructions(TargetCpu cpu) {
        Addr scratch = new Addr.ZpScratch(new ScratchSlot(0, 1));
        MicroOp axs = new MicroOp.Axs(Addr.imm("#0"));
        MicroOp lax = new MicroOp.Lax(scratch);
        MicroOp sax = new MicroOp.Sax(scratch);
        reject(cpu, new MicroOp.Sax(Addr.acc()));
        if (cpu == MOS6502X || cpu == ROM6502X) {
            check(cpu, axs, "axs #0", IMM);
            check(cpu, lax, "lax $ff", ZP);
            check(cpu, sax, "sax $ff", ZP);
        } else {
            reject(cpu, axs);
            reject(cpu, lax);
            reject(cpu, sax);
        }
        reject(cpu, new MicroOp.Lax(Addr.imm(0)));
        reject(cpu, new MicroOp.Axs(scratch));
        reject(cpu, new MicroOp.Sax(Addr.imm(0)));
    }

    @Test
    void loweringPreservesTheScoredSequenceAndScratchLayout() {
        Addr scratch = new Addr.ZpScratch(new ScratchSlot(0, 1));
        MicroOps sequence = MicroOps.of(MOS6502X.getCpu65xx(), new MicroOp.Store(X, scratch),
                new MicroOp.And(scratch), new MicroOp.Transfer(A, X), new MicroOp.Store(A, Addr.abs("m1")));
        CpuTarget target = CpuTargetRegistry.of(MOS6502X);
        for (int top : List.of(0xff, 0x80, 0xff)) {
            String slot = "$" + Integer.toHexString(top);
            String expected = "stx " + slot + "\nand " + slot + "\ntax\nsta {m1}";
            assertEquals(expected, target.lowerAll(sequence, ScratchLayout.fromSolution(sequence, top)).toAsmBody());
        }
    }

    @Test
    void controlFlowAndInlineData() {
        check(MOS6502, new MicroOp.Jsr(new Addr.Fixed(0xff6e)), "jsr $ff6e", ABS);
        check(MOS6502, new MicroOp.Jump(new Addr.ZpScratch(new ScratchSlot(0, 2)), true),
                "jmp ($fe)", IND);
        reject(MOS6502, new MicroOp.Jsr(Addr.imm(1)));
        reject(MOS6502, new MicroOp.Jump(new Addr.ZpIndY("z1"), true));
        MicroOps sequence = MicroOps.of(MOS6502.getCpu65xx(),
                new MicroOp.Label("!e:"), new MicroOp.DataByte("c1", MicroOp.Part.HIGH));
        assertEquals("!e:\n.byte >{c1}", CpuTargetRegistry.of(MOS6502).lowerAll(sequence).toAsmBody());
        assertEquals(1, sequence.bytes());
        assertEquals(0.0, sequence.cycles());
        assertEquals(CpuClobber.CLOBBER_NONE.toClobberString(), sequence.clobber().toClobberString());
    }

    @Test
    void rejectedOperationDoesNotChangeBuilder() {
        MicroOps.Builder builder = MicroOps.builder(MOS6502.getCpu65xx()).add(new MicroOp.Clc());
        assertFalse(builder.tryAdd(new MicroOp.Sax(Addr.zp("z1"))));
        MicroOps sequence = builder.build();
        assertEquals(List.of(new MicroOp.Clc()), sequence.getOps());
        assertEquals(1, sequence.bytes());
    }
}
