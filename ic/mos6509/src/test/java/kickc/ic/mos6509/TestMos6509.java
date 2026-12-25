package kickc.ic.mos6509;

import kickc.ic.BankedCpu;
import kickc.ic.ClockedCpu;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;
import kickc.ic.CpuModule;
import kickc.ic.IcModules;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestMos6509 implements CpuBus {
   private final CpuModule module = IcModules.discover().require(CpuModule.class, "mos6509");
   private final CpuEngine cpu = module.create(this);
   private final ClockedCpu clock = (ClockedCpu)cpu;
   private final BankedCpu banks = (BankedCpu)cpu;
   private final byte[] ram = new byte[1 << 20];
   private final List<Integer> accesses = new ArrayList<>();
   private int extra;

   TestMos6509() { cpu.reset(0x2000); }

   @Override public int read(int address) {
      int physical = banks.currentBank() << 16 | address;
      accesses.add(physical);
      return address < 2 ? banks.readBank(address) : ram[physical] & 255;
   }

   @Override public void write(int address, int value) {
      int physical = banks.currentBank() << 16 | address;
      accesses.add(physical);
      if(address < 2) banks.writeBank(address, value);
      else ram[physical] = (byte)value;
   }

   @Override public int fetch(int address) { return read(address); }
   @Override public int pop(int address, boolean returnByte) { return read(address); }
   @Override public void push(int address, int value, boolean returnByte) { write(address, value); }
   @Override public void changingStackPointer() {}
   @Override public boolean monitored() { return false; }
   @Override public boolean emulateDummyWrites() { return true; }
   @Override public void advance(int cycles) { extra += cycles; }

   private void put(int address, int... data) {
      for(int value : data) ram[address++] = (byte)value;
   }

   private void instruction(Integer... addresses) {
      accesses.clear();
      for(int i = 0; i < addresses.length; i++) {
         var event = clock.tick(true, true, false, false);
         assertEquals(i == addresses.length - 1, event == ClockedCpu.Event.INSTRUCTION);
      }
      assertEquals(List.of(addresses), accesses);
      assertEquals(0, extra);
   }

   @Test void switchesExecutionOnTheNextFetchAndResetsBothRegisters() {
      put(0xf2000, 0x85, 0x00);
      put(0x32002, 0x85, 0x01);
      cpu.setAccumulator(0xf3);
      instruction(0xf2000, 0xf2001, 0xf0000);
      assertEquals(3, banks.executionBank());
      assertEquals(15, banks.indirectBank());
      cpu.setAccumulator(0x24);
      instruction(0x32002, 0x32003, 0x30001);
      assertEquals(4, banks.indirectBank());
      put(0xffffc, 0x34, 0x12);
      clock.beginReset();
      for(int i = 0; i < 7; i++) clock.tick(true, true, false, false);
      assertEquals(0x1234, cpu.getProgramCounter());
      assertEquals(15, banks.executionBank());
      assertEquals(15, banks.indirectBank());
   }

   @Test void onlyLdaAndStaIndexedIndirectDataUseBankOne() {
      banks.writeBank(1, 2);
      put(0xf2000, 0xb1, 0x40, 0x91, 0x42, 0x71, 0x40, 0xa1, 0x42);
      put(0xf0040, 0xff, 0x30, 0x00, 0x44);
      put(0x23100, 0x71);
      put(0xf3100, 0x03);
      put(0xf4400, 0x99);
      cpu.setY(1);
      instruction(0xf2000, 0xf2001, 0xf0040, 0xf0041, 0x23000, 0x23100);
      assertEquals(0x71, cpu.getAccumulator());
      instruction(0xf2002, 0xf2003, 0xf0042, 0xf0043, 0x24401, 0x24401);
      assertEquals(0x71, ram[0x24401]);
      // ADC (zp),Y and LDA (zp,X) use the execution bank throughout.
      instruction(0xf2004, 0xf2005, 0xf0040, 0xf0041, 0xf3000, 0xf3100);
      assertEquals(0x74, cpu.getAccumulator());
      instruction(0xf2006, 0xf2007, 0xf0042, 0xf0042, 0xf0043, 0xf4400);
      assertEquals(0x99, cpu.getAccumulator());
   }

   @Test void ramTestStoreDoesNotAcknowledgeSystemBankInterrupts() {
      // The CBM-II KERNAL checks every byte of bank 1 while the TPI in bank
      // 15 can already have an interrupt latched at $DE07.
      banks.writeBank(1, 1);
      put(0xf2000, 0x91, 0x40);
      put(0xf0040, 0, 0xde);
      cpu.setY(7);
      instruction(0xf2000, 0xf2001, 0xf0040, 0xf0041, 0x1de07, 0x1de07);
   }

   @Test void stalledReadResumesFromACheckpoint() {
      put(0xf2000, 0xb1, 0x40);
      put(0xf0040, 0, 0x31);
      put(0x23100, 0x28);
      banks.writeBank(1, 2);
      for(int i = 0; i < 4; i++) clock.tick(true, true, false, false);
      assertEquals(ClockedCpu.Event.STALLED, clock.tick(false, true, false, false));
      assertEquals(0x23100, accesses.getLast());
      assertEquals(15, banks.currentBank());
      var copy = new TestMos6509();
      copy.cpu.copyStateFrom(cpu);
      copy.put(0x23100, 0x66);
      copy.instruction(0x23100);
      instruction(0x23100);
      assertEquals(0x66, copy.cpu.getAccumulator());
      assertEquals(0x28, cpu.getAccumulator());
   }

   @Test void instructionLevelExecutionUsesTheSameSelectionAndPagePenalty() {
      banks.writeBank(1, 2);
      put(0xf2000, 0x40, 0x42);
      put(0xf0040, 0xff, 0x30, 0x00, 0x44);
      put(0x23100, 0x71);
      cpu.setY(1);
      for(int opcode : new int[]{0xb1, 0x91})
         cpu.execute(module.instructionSet().getAllOpcodes().stream()
               .filter(op -> op.getOpcode()[0] == opcode).findFirst().orElseThrow());
      assertEquals(1, extra);
      assertEquals(0x71, ram[0x24401]);
   }
}
