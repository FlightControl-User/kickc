package kickc.ic.z80;

import kickc.ic.IcModules;
import kickc.ic.Z80;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestZilogZ80 {
   private static final Z80.Module MODULE = IcModules.discover().require(Z80.Module.class, "z80");

   private static final class Bus implements Z80.Bus {
      final byte[] memory = new byte[65536];
      final List<Integer> ports = new ArrayList<>();
      final List<Integer> output = new ArrayList<>();
      int vector = 255;

      void put(int address, String code) {
         for(byte b : HexFormat.of().parseHex(code.replace(" ", ""))) write(address++ & 65535, b);
      }

      @Override public int read(int address) { return memory[address] & 255; }
      @Override public void write(int address, int value) { memory[address] = (byte)value; }
      @Override public int in(int port) { ports.add(port); return 0x81; }
      @Override public void out(int port, int value) { ports.add(port); output.add(value); }
      @Override public int acknowledge() { return vector; }
   }

   private final Bus bus = new Bus();
   private final Z80 cpu = MODULE.create(bus);

   private void steps(int... timings) {
      for(int cycles : timings) {
         int pc = cpu.pc();
         assertEquals(cycles, cpu.step(), () -> "T states at $%04X".formatted(pc));
      }
   }

   @Test
   void baseOpcodeTimingsWithFlagsClearAndZeroDisplacement() {
      // NZ, NC, PO and P succeed. DJNZ with B initially zero takes the branch.
      // Prefix bytes are followed by opcode 00.
      int[] low = {
            4,10, 7, 6, 4, 4, 7, 4, 4,11, 7, 6, 4, 4, 7, 4,
           13,10, 7, 6, 4, 4, 7, 4,12,11, 7, 6, 4, 4, 7, 4,
           12,10,16, 6, 4, 4, 7, 4, 7,11,16, 6, 4, 4, 7, 4,
           12,10,13, 6,11,11,10, 4, 7,11,13, 6, 4, 4, 7, 4
      };
      int[] high = {
           11,10,10,10,17,11, 7,11, 5,10,10, 8,10,17, 7,11,
           11,10,10,11,17,11, 7,11, 5, 4,10,11,10, 8, 7,11,
           11,10,10,19,17,11, 7,11, 5, 4,10, 4,10, 8, 7,11,
           11,10,10, 4,17,11, 7,11, 5, 6,10, 4,10, 8, 7,11
      };
      for(int op = 0; op < 256; op++) {
         cpu.reset();
         cpu.af(0);
         cpu.pc(0x100);
         bus.write(0x100, op);
         boolean memory = (op & 7) == 6 || (op >= 0x70 && op <= 0x77);
         int cycles = op < 0x40 ? low[op] : op >= 0xc0 ? high[op - 0xc0] : memory && op != 0x76 ? 7 : 4;
         assertEquals(cycles, cpu.step(), "Opcode $" + Integer.toHexString(op));
      }
   }

   @Test
   void nibbleRotationsRoundTripThroughTheBusAndPreserveCarry() {
      bus.put(0, "ed67 ed6f");
      bus.write(0x2000, 0x34);
      cpu.hl(0x2000);
      cpu.af(0x1201);
      steps(18);
      assertEquals(0x1405, cpu.af());
      assertEquals(0x23, bus.read(0x2000));
      steps(18);
      assertEquals(0x1205, cpu.af());
      assertEquals(0x34, bus.read(0x2000));
   }

   @Test
   void adcAndSbcFlagsForAllBytePairsAndCarryInputs() {
      for(boolean subtract : new boolean[]{false, true}) {
         bus.write(0, subtract ? 0x98 : 0x88); // SBC A,B or ADC A,B
         for(int left = 0; left < 256; left++)
            for(int right = 0; right < 256; right++)
               for(int carry = 0; carry < 2; carry++) {
                  cpu.pc(0);
                  cpu.af(left << 8 | carry);
                  cpu.bc(right << 8);
                  int result = subtract ? left - right - carry : left + right + carry;
                  int signed = subtract ? (byte)left - (byte)right - carry : (byte)left + (byte)right + carry;
                  int low = subtract ? (left & 15) - (right & 15) - carry : (left & 15) + (right & 15) + carry;
                  int status = (result & 0xa8) | ((result & 255) == 0 ? 64 : 0) | (subtract ? 2 : 0)
                        | (result < 0 || result > 255 ? 1 : 0) | (low < 0 || low > 15 ? 16 : 0)
                        | (signed < -128 || signed > 127 ? 4 : 0);
                  assertEquals(4, cpu.step());
                  assertEquals((result & 255) << 8 | status, cpu.af());
               }
      }
   }

   @Test
   void bcdAndNegationPreserveTheDocumentedFlags() {
      bus.put(0, "3e49 c651 27 d601 27 3e80 ed44");
      steps(7, 7, 4);
      assertEquals(0x0055, cpu.af()); // 49 + 51 = 100
      steps(7, 4);
      assertEquals(0x998f, cpu.af()); // 00 - 01 = 99 with borrow
      steps(7, 8);
      assertEquals(0x8087, cpu.af()); // signed overflow on NEG -128
   }

   @Test
   void wordArithmeticExchangeAndStackWrap() {
      bus.put(0x200, "21ff7f 010100 37 ed4a ed42 08 d9 08 d9 e5 e3 d1");
      cpu.pc(0x200);
      cpu.sp(1);
      steps(10, 10, 4, 15);
      assertEquals(0x8001, cpu.hl());
      assertEquals(0x94, cpu.af() & 255);
      steps(15);
      assertEquals(0x8000, cpu.hl());
      int af = cpu.af();
      steps(4, 4);
      assertEquals(af, cpu.af2());
      assertEquals(0x8000, cpu.hl2());
      assertEquals(1, cpu.bc2());
      steps(4, 4, 11);
      assertEquals(0xffff, cpu.sp());
      assertEquals(0x80, bus.read(0));
      cpu.hl(0x1234);
      steps(19, 10);
      assertEquals(0x1234, cpu.de());
      assertEquals(0x8000, cpu.hl());
      assertEquals(1, cpu.sp());
   }

   @Test
   void indexedDisplacementsPrefixOverridesAndOrdinaryHAndL() {
      bus.put(0, "dd210020 fd210030 dd36fe81 dd66fe fd7401 ddfd2e10 dded44");
      cpu.af(0x0100);
      steps(14, 14, 19, 19, 19);
      assertEquals(0x2000, cpu.ix());
      assertEquals(0x8100, cpu.hl());
      assertEquals(0x81, bus.read(0x3001));
      steps(15, 12);
      assertEquals(0x3010, cpu.iy());
      assertEquals(0xff, cpu.af() >>> 8);
      assertEquals(16, cpu.r());
   }

   @Test
   void indexedBitOperationsCopyResultsButBitOnlyTestsMemory() {
      bus.put(0, "fd210028 fdcbff00 fdcbff78 fdcbff86 fdcbfff9");
      bus.write(0x27ff, 0x81);
      steps(14, 23);
      assertEquals(0x0300, cpu.bc());
      assertEquals(3, bus.read(0x27ff));
      assertEquals(5, cpu.af() & 255);
      steps(20);
      assertEquals(0x0300, cpu.bc());
      assertEquals(0x75, cpu.af() & 255);
      steps(23, 23);
      assertEquals(0x82, bus.read(0x27ff));
      assertEquals(0x0382, cpu.bc());
      assertEquals(10, cpu.r());
   }

   @Test
   void branchCallAndReturnTimingDependsOnTheCondition() {
      bus.put(0, "0602 10fe 2001 00 cc1000 c41000 76");
      bus.put(0x10, "c8 c0");
      cpu.af(0);
      steps(7, 13, 8, 12, 10, 17);
      assertEquals(0x10, cpu.pc());
      assertEquals(13, bus.read(cpu.sp()));
      steps(5, 11, 4, 4);
      assertTrue(cpu.halted());
      assertEquals(14, cpu.pc());
   }

   @Test
   void repeatingBlockTransferAndCompareRetireOneIteration() {
      bus.put(0, "edb0 edb1");
      bus.put(0x2000, "102030");
      cpu.hl(0x2000);
      cpu.de(0x2100);
      cpu.bc(3);
      steps(21);
      assertEquals(0, cpu.pc());
      assertEquals(0x10, bus.read(0x2100));
      assertEquals(0, bus.read(0x2101));
      steps(21, 16);
      assertEquals(2, cpu.pc());
      assertEquals(0, cpu.bc());
      cpu.hl(0x2100);
      cpu.af(0x2001);
      cpu.bc(3);
      steps(21, 16);
      assertEquals(4, cpu.pc());
      assertEquals(1, cpu.bc());
      assertEquals(0x2102, cpu.hl());
      assertEquals(0x47, cpu.af() & 255);
   }

   @Test
   void portAddressesUseAllSixteenBitsAndBlockIoChangesBAtDifferentTimes() {
      bus.put(0, "3ed5 d305 db06 0100d6 ed79 ed78 012002 edb2 012002 edbb");
      cpu.hl(0x5000);
      steps(7, 11, 11, 10, 12, 12, 10, 21, 16);
      assertEquals(0x81, bus.read(0x5000));
      assertEquals(0x81, bus.read(0x5001));
      assertEquals(0x5002, cpu.hl());
      cpu.hl(0x5001);
      steps(10, 21, 16);
      assertEquals(List.of(0xd505, 0xd506, 0xd600, 0xd600, 0x220, 0x120, 0x120, 0x20), bus.ports);
      assertEquals(List.of(0xd5, 0x81, 0x81, 0x81), bus.output);
      assertEquals(0x57, cpu.af() & 255); // B = 0, transferred $81 plus new L = $180
   }

   @Test
   void haltRefreshAndEiDelayBeforeImOne() {
      bus.put(0, "ed56 fb 76");
      bus.put(0x38, "ed4d");
      cpu.irq(true);
      steps(8, 4, 4);
      assertTrue(cpu.halted());
      assertTrue(cpu.iff1());
      assertFalse(cpu.interruptTaken());
      steps(13);
      assertTrue(cpu.interruptTaken());
      assertFalse(cpu.halted());
      assertFalse(cpu.iff2());
      assertEquals(0x38, cpu.pc());
      assertEquals(5, cpu.r());
      steps(14);
      assertEquals(4, cpu.pc());
   }

   @Test
   void modeZeroExecutesTheAcknowledgedOpcodeAndModeTwoWrapsVectorRead() {
      bus.vector = 0xcf; // RST 08
      bus.put(0, "fb 00");
      cpu.irq(true);
      steps(4, 4, 13);
      assertEquals(8, cpu.pc());
      bus.put(8, "3eff ed47 ed5e fb 00");
      bus.vector = 255;
      bus.write(0xffff, 0x34);
      bus.write(0, 0x12);
      steps(7, 9, 8, 4, 4, 19);
      assertEquals(0x1234, cpu.pc());
      assertEquals(2, cpu.im());
   }

   @Test
   void checkpointRetainsPendingNmiAndHaltWhileKeepingTheNewBus() {
      bus.put(0, "3eff ed4f fb 76");
      steps(7, 9, 4, 4, 4);
      assertEquals(0x82, cpu.r());
      cpu.nmi();
      var otherBus = new Bus();
      otherBus.put(0x66, "ed45");
      var copy = MODULE.create(otherBus);
      copy.copyStateFrom(cpu);
      assertTrue(copy.halted());
      assertEquals(11, copy.step());
      assertFalse(copy.iff1());
      assertTrue(copy.iff2());
      assertEquals(0x66, copy.pc());
      assertEquals(14, copy.step());
      assertTrue(copy.iff1());
      assertEquals(6, copy.pc());
      assertTrue(cpu.halted());
      assertEquals(0, bus.read(0xfffd));
      assertEquals(6, otherBus.read(0xfffd));
   }
}
