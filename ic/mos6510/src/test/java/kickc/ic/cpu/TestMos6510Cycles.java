package kickc.ic.cpu;

import kickc.ic.ClockedCpu;
import kickc.ic.ClockedCpu.Event;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;
import kickc.ic.mos6510.Mos6510;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static kickc.ic.CpuEngine.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Each trace token is one phi2 slot. An address alone is a read, AAAA=DD is a write.
 * @see <a href="https://fceux.com/web/help/6502CPU.html">64doc, 6510 instruction timing</a>
 * @see <a href="https://www.pagetable.com/94">Visual6502 interrupt and reset traces</a>
 * @see <a href="https://www.nesdev.org/wiki/Interrupts">NMOS interrupt polling and vector selection</a>
 */
class TestMos6510Cycles {
   private static final int START = 0x2000;
   private final Bus bus = new Bus();
   private final Mos6510 module = new Mos6510();
   private final CpuEngine cpu = module.create(bus);
   private final ClockedCpu clock = (ClockedCpu)cpu;

   TestMos6510Cycles() {
      cpu.reset(START);
   }

   private static final class Bus implements CpuBus {
      final byte[] ram = new byte[65536];
      final List<String> trace = new ArrayList<>();
      int extra;

      void put(int address, int... data) {
         for(int value : data) ram[address++] = (byte)value;
      }

      @Override public int read(int address) {
         trace.add("%04X".formatted(address));
         return ram[address] & 255;
      }

      @Override public void write(int address, int value) {
         trace.add("%04X=%02X".formatted(address, value));
         ram[address] = (byte)value;
      }

      @Override public int fetch(int address) { return read(address); }
      @Override public int pop(int address, boolean returnByte) { return read(address); }
      @Override public void push(int address, int value, boolean returnByte) { write(address, value); }
      @Override public void changingStackPointer() {}
      @Override public boolean monitored() { return false; }
      @Override public boolean emulateDummyWrites() { return true; }
      @Override public void advance(int cycles) { extra += cycles; }
   }

   private Event cycle(boolean ready, boolean aec, boolean irq, boolean nmi) {
      int before = bus.trace.size();
      Event event = clock.tick(ready, aec, irq, nmi);
      assertEquals(before + (aec ? 1 : 0), bus.trace.size(), bus.trace::toString);
      assertEquals(0, bus.extra, "Clocked CPU must not charge any cycles in bulk");
      return event;
   }

   private void expect(String trace) {
      expect(Event.INSTRUCTION, false, false, trace);
   }

   private void expect(Event end, boolean irq, boolean nmi, String trace) {
      bus.trace.clear();
      var expected = List.of(trace.split(" "));
      for(int i = 0; i < expected.size(); i++) {
         Event event = cycle(true, true, irq, nmi);
         boolean last = i == expected.size() - 1;
         assertEquals(last, clock.atInstructionBoundary(), bus.trace::toString);
         if(last) assertEquals(end, event, bus.trace::toString);
      }
      assertEquals(expected, bus.trace);
   }

   @Test
   void immediateImpliedAndZeroPageIndexing() {
      bus.put(START, 0xa9, 0x41, 0x0a, 0x85, 0x20, 0xb5, 0xfc, 0x96, 0xff);
      cpu.setX(0x24);
      cpu.setY(3);
      expect("2000 2001"); // LDA #$41
      expect("2002 2003"); // ASL A reads the next opcode without consuming it
      expect("2003 2004 0020=82");
      expect("2005 2006 00FC 0020");
      assertEquals(0x82, cpu.getAccumulator());
      expect("2007 2008 00FF 0002=24");
   }

   @Test
   void absoluteIndexedReadCorrectsThePageWhileStoresAlwaysReadFirst() {
      bus.put(START, 0xbd, 0x10, 0x12, 0xbd, 0xff, 0x12, 0x9d, 0x10, 0x12, 0x99, 0xff, 0x12);
      cpu.setX(2);
      cpu.setY(4);
      bus.put(0x1301, 0x42);
      expect("2000 2001 2002 1212");
      expect("2003 2004 2005 1201 1301");
      assertEquals(0x42, cpu.getAccumulator());
      expect("2006 2007 2008 1212 1212=42");
      expect("2009 200A 200B 1203 1303=42");
   }

   @Test
   void indirectIndexingWrapsPointerAndExposesUncorrectedAddress() {
      bus.put(START, 0xa1, 0xfe, 0xb1, 0xff, 0x91, 0xff);
      cpu.setX(1);
      cpu.setY(3);
      bus.put(0xff, 0xfe);
      bus.put(0x00, 0x34);
      bus.put(0x34fe, 0x11);
      bus.put(0x3501, 0x22);
      expect("2000 2001 00FE 00FF 0000 34FE");
      assertEquals(0x11, cpu.getAccumulator());
      expect("2002 2003 00FF 0000 3401 3501");
      assertEquals(0x22, cpu.getAccumulator());
      expect("2004 2005 00FF 0000 3401 3501=22");
   }

   @Test
   void indexedModifyWritesBothOriginalAndModifiedData() {
      bus.put(START, 0xfe, 0x40, 0x12, 0xd3, 0x80); // INC abs,X and undocumented DCP (zp),Y
      cpu.setX(1);
      cpu.setY(2);
      bus.put(0x1241, 0xff);
      bus.put(0x80, 0xff, 0x13);
      bus.put(0x1401, 0x41);
      expect("2000 2001 2002 1241 1241 1241=FF 1241=00");
      expect("2003 2004 0080 0081 1301 1401 1401=41 1401=40");
   }

   @Test
   void relativeBranchReadsFallThroughAndWrongPageOnlyWhenNeeded() {
      bus.put(START, 0xf0, 0x10, 0xd0, 0x02, 0xea, 0xea, 0xd0, 0xf6);
      expect("2000 2001"); // BEQ not taken
      expect("2002 2003 2004"); // BNE to $2006
      expect("2006 2007 2008 20FE"); // BNE to $1ffe
      assertEquals(0x1ffe, cpu.getProgramCounter());
   }

   @Test
   void indirectJumpWrapsHighByteWithinPage() {
      bus.put(START, 0x6c, 0xff, 0x30);
      bus.put(0x30ff, 0x78, 0x11);
      bus.put(0x3000, 0x56);
      expect("2000 2001 2002 30FF 3000");
      assertEquals(0x5678, cpu.getProgramCounter());
   }

   @Test
   void jsrFetchesHighByteAfterStackWritesAndRtsReadsBeforeIncrement() {
      bus.put(START, 0x20, 0x78, 0x56);
      bus.put(0x5678, 0x60);
      expect("2000 2001 01FF 01FF=20 01FE=02 2002");
      expect("5678 5679 01FD 01FE 01FF 2002");
      assertEquals(0x2003, cpu.getProgramCounter());
   }

   @Test
   void brkPushesPcPlusTwoAndBreakFlagAndRtiRestoresState() {
      bus.put(START, 0x00, 0xea);
      bus.put(0xfffe, 0x00, 0x90);
      bus.put(0x9000, 0x40);
      expect("2000 2001 01FF=20 01FE=02 01FD=30 FFFE FFFF");
      assertTrue(cpu.getFlag(FLAG_INTERRUPT_DISABLE));
      expect("9000 9001 01FC 01FD 01FE 01FF");
      assertEquals(0x2002, cpu.getProgramCounter());
      assertEquals(FLAG_UNUSED, cpu.getStatus());
   }

   @Test
   void cliDelaysIrqByOneInstructionAndIrqPushesPcWithoutBreak() {
      cpu.setFlag(FLAG_INTERRUPT_DISABLE, true);
      bus.put(START, 0x58, 0xea, 0xea);
      bus.put(0xfffe, 0x34, 0x12);
      expect(Event.INSTRUCTION, true, false, "2000 2001");
      expect(Event.INSTRUCTION, true, false, "2001 2002");
      expect(Event.IRQ, true, false, "2002 2002 01FF=20 01FE=02 01FD=20 FFFE FFFF");
      assertEquals(0x1234, cpu.getProgramCounter());
   }

   @Test
   void takenBranchPollsForLateIrqOnlyWhenFixingTheHighByte() {
      for(boolean cross : new boolean[]{false, true}) {
         cpu.reset(START);
         bus.put(START, 0xd0, cross ? 0xfc : 2);
         cycle(true, true, false, false); // IRQ inactive at the ordinary branch poll
         cycle(true, true, true, false);
         cycle(true, true, true, false);
         if(cross) cycle(true, true, true, false);
         assertTrue(clock.atInstructionBoundary());
         assertEquals(cross, clock.interruptPending());
      }
   }

   @Test
   void nmiDuringBrkCanChangeTheVectorButNotTheStackFrame() {
      for(int edge : new int[]{4, 5}) {
         cpu.reset(START);
         bus.put(START, 0x00);
         bus.put(0xfffa, 0x34, 0x12);
         bus.put(0xfffe, 0x78, 0x56);
         for(int i = 1; i <= 7; i++) cycle(true, true, false, i >= edge);
         assertEquals(edge == 4 ? 0x1234 : 0x5678, cpu.getProgramCounter());
         assertEquals(0x02, bus.ram[0x01fe]);
         assertEquals(FLAG_BREAK | FLAG_UNUSED, bus.ram[0x01fd]);
      }
   }

   @Test
   void nmiIsEdgeTriggeredAndIgnoresTheInterruptMask() {
      cpu.setFlag(FLAG_INTERRUPT_DISABLE, true);
      bus.put(START, 0xea, 0xea);
      bus.put(0xfffa, 0x00, 0x90);
      bus.put(0x9000, 0xea, 0xea);
      expect(Event.INSTRUCTION, false, true, "2000 2001");
      expect(Event.NMI, false, true, "2001 2001 01FF=20 01FE=01 01FD=24 FFFA FFFB");
      expect(Event.INSTRUCTION, false, true, "9000 9001");
      expect(Event.INSTRUCTION, false, true, "9001 9002");
   }

   @Test
   void resetReadsTheStackInsteadOfWriting() {
      cpu.reset(0);
      bus.put(0xfffc, 0x34, 0x12);
      clock.beginReset();
      expect(Event.RESET, false, false, "0000 0000 0100 01FF 01FE FFFC FFFD");
      assertEquals(0x1234, cpu.getProgramCounter());
      assertEquals(0xfd, cpu.getStackPointer());
   }

   @Test
   void rdyHoldsReadsButAllowsWritesAndAecDisconnectsTheBus() {
      bus.put(START, 0xa9, 0x55, 0x85, 0x20);
      cycle(true, true, false, false);
      assertEquals(Event.STALLED, cycle(false, true, false, false));
      assertEquals(Event.STALLED, cycle(false, false, false, false));
      assertEquals(0x2001, cpu.getProgramCounter());
      assertEquals(0, cpu.getAccumulator());
      bus.put(0x2001, 0x66);
      assertEquals(Event.INSTRUCTION, cycle(true, true, false, false));
      assertEquals(0x66, cpu.getAccumulator());
      cycle(true, true, false, false);
      cycle(true, true, false, false);
      assertEquals(Event.INSTRUCTION, cycle(false, true, false, false));
      assertEquals(List.of("2000", "2001", "2001", "2002", "2003", "0020=66"), bus.trace);
   }

   @Test
   void checkpointBetweenReadAndDummyWriteRetainsLatchedData() {
      bus.put(START, 0x0e, 0x19, 0xd0); // ASL $d019
      bus.put(0xd019, 0x81);
      for(int i = 0; i < 4; i++) cycle(true, true, false, false);
      assertEquals(List.of("2000", "2001", "2002", "D019"), bus.trace);
      var otherBus = new Bus();
      var copy = module.create(otherBus);
      copy.copyStateFrom(cpu);
      var otherClock = (ClockedCpu)copy;
      assertFalse(otherClock.atInstructionBoundary());
      otherClock.tick(true, true, false, false);
      assertEquals(Event.INSTRUCTION, otherClock.tick(true, true, false, false));
      assertEquals(List.of("D019=81", "D019=02"), otherBus.trace);
      assertEquals(0x81, bus.ram[0xd019] & 0xff);
      expect("D019=81 D019=02");
      assertEquals(copy.getStatus(), cpu.getStatus());
   }

   @Test
   void eachDeclaredOpcodeMatchesTheInstructionEngineInBothIndexCases() {
      var referenceBus = new Bus();
      var reference = new Mos6502XEngine(referenceBus);
      for(var opcode : module.instructionSet().getAllOpcodes()) {
         for(int operand : new int[]{0x40, 0xf8}) {
            String label = opcode + " operand " + operand;
            cpu.reset(START);
            cpu.setAccumulator(0xa5);
            cpu.setX(0x13);
            cpu.setY(0x1b);
            cpu.setStackPointer(0xf0);
            cpu.setStatus(operand == 0x40 ? FLAG_CARRY : FLAG_ZERO | FLAG_OVERFLOW | FLAG_NEGATIVE);
            Arrays.fill(bus.ram, (byte)0x3c);
            bus.put(START, opcode.getOpcode()[0], operand, 0x34);
            bus.put(operand, operand, 0x56);
            bus.put((operand + cpu.getX()) & 255, 0x21, 0x43);
            bus.put(0x01f1, 0x61, 0x12, 0x34);
            bus.put(0xfffe, 0x78, 0x56);
            bus.put(0x3400 + operand, 0x81);
            bus.put(0x3400 + operand + cpu.getX(), 0x43);
            bus.put(0x3400 + operand + cpu.getY(), 0x65);
            System.arraycopy(bus.ram, 0, referenceBus.ram, 0, bus.ram.length);
            reference.copyStateFrom(cpu);
            reference.setProgramCounter(START + 1);
            referenceBus.trace.clear();
            referenceBus.extra = 0;
            reference.execute(opcode);

            bus.trace.clear();
            int cycles = (int)opcode.getCycles() + referenceBus.extra;
            for(int i = 1; i <= cycles; i++) {
               var event = cycle(true, true, false, false);
               assertEquals(i == cycles, event == Event.INSTRUCTION, label);
            }
            assertTrue(clock.atInstructionBoundary(), label);
            assertEquals(reference.getProgramCounter(), cpu.getProgramCounter(), label);
            assertEquals(reference.getStatus(), cpu.getStatus(), label);
            assertEquals(reference.getAccumulator(), cpu.getAccumulator(), label);
            assertEquals(reference.getX(), cpu.getX(), label);
            assertEquals(reference.getY(), cpu.getY(), label);
            assertEquals(reference.getStackPointer(), cpu.getStackPointer(), label);
            assertArrayEquals(referenceBus.ram, bus.ram, label);
         }
      }
   }
}
