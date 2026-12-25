package kickc.runtime;

import org.junit.jupiter.api.Test;

import static kickc.runtime.InProcess6502Runtime.StopReason.*;
import static org.junit.jupiter.api.Assertions.*;

class TestRuntimeInstructionSets {
   private static final int START = 0x2000;

   private InProcess6502Runtime program(String cpu, int... code) {
      var runtime = new InProcess6502Runtime(RuntimeCpu.parse(cpu));
      runtime.resetTo(START);
      for(int i = 0; i < code.length; i++) runtime.write(START + i, code[i]);
      return runtime;
   }

   @Test
   void everyDeclaredEncodingCanBeStepped() {
      for(var cpu : RuntimeCpu.available()) {
         var runtime = new InProcess6502Runtime(cpu);
         for(var opcode : cpu.instructionSet().getAllOpcodes()) {
            runtime.resetTo(START);
            int next = START;
            for(int b : opcode.getOpcode()) runtime.write(next++, b);
            for(int i = 0; i < 6; i++) runtime.write(next + i, 1);
            // 65CE02 and 45GS02 define EOM at the inherited NOP encoding.
            var decoded = cpu.decode(START, runtime::peek);
            String label = cpu + " " + opcode;
            if(opcode.getMnemonic().equals("nop") && cpu.instructionSet().hasRegisterZ())
               assertEquals("eom", decoded.getMnemonic(), label);
            else assertEquals(opcode.getMnemonic(), decoded.getMnemonic(), label);
            assertEquals(opcode.getAddressingMode(), decoded.getAddressingMode(), label);
            assertDoesNotThrow(runtime::step, label);
         }
      }
   }

   @Test
   void sameBytesUseInstanceLocalInstructionSets() {
      // $A7 is LAX zp on the extended NMOS CPU and SMB2 zp on the CMOS CPU.
      var extended = program("mos6502x", 0xa7, 0x40, 0);
      var cmos = program("wdc65c02", 0xa7, 0x40, 0);
      for(var cpu : new String[]{"mos6502", "rom6502"})
         assertEquals(UNSUPPORTED_OPCODE, program(cpu, 0xa7, 0x40).runUntilStop(2).stopReason());
      extended.write(0x40, 9);
      assertEquals(BRK, extended.runUntilStop(2).stopReason());
      assertEquals(9, extended.getX());
      assertEquals(BRK, cmos.runUntilStop(2).stopReason());
      assertEquals(4, cmos.peek(0x40));
      assertEquals(RuntimeCpu.parse("mos6502"), new InProcess6502Runtime().getCpu());
   }

   @Test
   void mos6509AliasOwnsBothBankRegistersEvenInFlatRt() {
      var cpu = program("6509", 0xa9, 0x72, 0x85, 0x01, 0x85, 0x00, 0);
      assertSame(RuntimeCpu.parse("mos6509"), cpu.getCpu());
      assertEquals(15, cpu.read(0));
      assertEquals(15, cpu.read(1));
      assertEquals(BRK, cpu.runUntilStop(4).stopReason());
      assertEquals(2, cpu.read(0));
      assertEquals(2, cpu.read(1));
      assertEquals(0, cpu.getMemory()[1]);
      var copy = new InProcess6502Runtime(RuntimeCpu.parse("mos6509"));
      copy.copyCpuStateFrom(cpu);
      cpu.resetFromVector();
      assertEquals(15, cpu.read(0));
      assertEquals(15, cpu.read(1));
      assertEquals(2, copy.read(0));
      assertEquals(2, copy.read(1));
   }

   @Test
   void mos6510OwnsPortAndHardwareResetEvenWithoutAC64() {
      var cpu = program("6510", 0x80, 0x44, 0); // two-byte undocumented NOP
      assertTrue(cpu.hasProcessorPort());
      cpu.step();
      assertEquals(START + 2, cpu.getProgramCounter());
      cpu.write(0, 0x0f);
      cpu.write(1, 0x05);
      assertEquals(0x35, cpu.read(1));
      assertEquals(0, cpu.getMemory()[1]);
      var copy = new InProcess6502Runtime(RuntimeCpu.parse("mos6510"));
      copy.copyCpuStateFrom(cpu);
      cpu.write(0xfffc, 0x23);
      cpu.write(0xfffd, 0x81);
      cpu.resetFromVector();
      assertEquals(0x8123, cpu.getProgramCounter());
      assertEquals(7, cpu.getCycles());
      assertEquals(0xfd, cpu.getStackPointer());
      assertEquals(0x24, cpu.getStatus());
      assertEquals(0, cpu.read(0));
      assertEquals(0x3f, cpu.read(1));
      assertEquals(0x35, copy.read(1));
   }

   @Test
   void cmosIndirectBitBranchAndStack() {
      var rt = program("wdc65c02",
            0xa2, 0x80, 0xda, 0xa2, 0, 0xfa,  // LDX #$80, PHX, LDX #0, PLX
            0xb2, 0xff, 0x89, 0x40,            // LDA ($ff), BIT #$40
            0x87, 0x20, 0x8f, 0x20, 2,        // SMB0, BBS0 skips LDA
            0xa9, 0, 0);
      rt.write(0xff, 1);
      rt.write(0, 3);
      rt.write(0x301, 0x80);
      assertEquals(BRK, rt.runUntilStop(20).stopReason());
      assertEquals(0x80, rt.getAccumulator());
      assertEquals(0x80, rt.getX());
      assertEquals(0x82, rt.getStatus() & 0xc2);
      assertEquals(0xff, rt.getStackPointer());
   }

   @Test
   void directZSpillsRequireAnAllocatedZeroPageByte() {
      var rt = program("csg65ce02", 0xa3, 5, 0x64, 0x30, 0x64, 0xff);
      rt.setMemoryMonitor(new RuntimeMemoryMonitor().protectCode(START, 6).allow(0x30, 1));
      assertEquals(MEMORY_VIOLATION, rt.runUntilStop(3).stopReason());
      assertEquals(5, rt.peek(0x30));
      assertEquals(0, rt.peek(0xff));
   }

   @Test
   void extendedRegistersAndBasePageSurviveACheckpoint() {
      var rt = program("csg65ce02",
            0xa9, 3, 0x5b, 0xa3, 5,            // LDA #3, TAB, LDZ #5
            0x64, 0x30, 0xb2, 0x10,            // STZ $30, LDA ($10),Z
            0x83, 3, 0, 0xa9, 0, 0);          // LBRA skips LDA
      rt.write(0x310, 0x10);
      rt.write(0x311, 0x50);
      rt.write(0x5015, 0xab);
      rt.runUntilStop(3);
      var copy = new InProcess6502Runtime();
      copy.copyCpuStateFrom(rt);
      rt.resetTo(START);
      assertEquals(0, rt.getZ());
      assertEquals(BRK, copy.runUntilStop(5).stopReason());
      assertEquals(5, copy.peek(0x330));
      assertEquals(0xab, copy.getAccumulator());
   }

   @Test
   void hudsonTransferFlagAndBlockCopy() {
      var rt = program("huc6280",
            0xa9, 0x42, 0xa2, 0x20, 0xf4, 0x09, 3, // SET, ORA #3 uses $20
            0x09, 1, 0x22,                         // ORA #1 uses A, SAX swaps A and X
            0x73, 0x20, 0, 0, 4, 2, 0, 0);        // TII $20,$0400,2
      rt.write(0x20, 4);
      rt.write(0x21, 8);
      assertEquals(BRK, rt.runUntilStop(10).stopReason());
      assertEquals(7, rt.peek(0x400));
      assertEquals(8, rt.peek(0x401));
      assertEquals(0x20, rt.getAccumulator());
      assertEquals(0x43, rt.getX());
   }
}
