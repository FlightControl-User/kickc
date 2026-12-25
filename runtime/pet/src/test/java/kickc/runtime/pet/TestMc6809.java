package kickc.runtime.pet;

import org.junit.jupiter.api.Test;

import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

class TestMc6809 implements Mc6809.Bus {
   private final byte[] memory = new byte[65536];
   private final Mc6809 cpu = new Mc6809(this);

   @Override public int read(int address) { return memory[address] & 255; }
   @Override public void write(int address, int value) { memory[address] = (byte)value; }

   private void put(int address, String data) {
      byte[] bytes = HexFormat.of().parseHex(data.replace(" ", ""));
      System.arraycopy(bytes, 0, memory, address, bytes.length);
   }

   private void boot(String code) {
      put(0x2000, code);
      put(0xfffe, "2000");
      cpu.reset();
      assertEquals(0x2000, cpu.pc());
      assertEquals(0x50, cpu.cc());
   }

   private void step(int... clocks) {
      for(int cycles : clocks) {
         int pc = cpu.pc();
         assertEquals(cycles, cpu.step(), () -> "Cycles at $%04X".formatted(pc));
      }
   }

   @Test
   void arithmeticAndDecimalCarry() {
      // LDA #$7F, ADDA #1, ORCC #1, SBCA #0, LDA #$49, ADDA #$51, DAA
      boot("867f 8b01 1a01 8200 8649 8b51 19");
      step(2, 2);
      assertEquals(0x80, cpu.a());
      assertEquals(0x2a, cpu.cc() & 0x2f);
      step(3, 2);
      assertEquals(0x7f, cpu.a());
      assertEquals(2, cpu.cc() & 15);
      step(2, 2, 2);
      assertEquals(0, cpu.a());
      assertEquals(5, cpu.cc() & 15);
   }

   @Test
   void signExtensionAndUnsignedMultiplication() {
      boot("c680 1d c30080 830001 8602 c6ff 3d");
      step(2, 2);
      assertEquals(0xff80, cpu.d());
      assertEquals(8, cpu.cc() & 15);
      step(4);
      assertEquals(0, cpu.d());
      assertEquals(5, cpu.cc() & 15);
      step(4);
      assertEquals(0xffff, cpu.d());
      assertEquals(9, cpu.cc() & 15);
      step(2, 2, 11);
      assertEquals(510, cpu.d());
      assertEquals(1, cpu.cc() & 5);
   }

   @Test
   void rotateShiftAndIncrement() {
      boot("8640 48 47 49 40 4a 4c 43 46 44");
      step(2, 2); // ASLA
      assertEquals(10, cpu.cc() & 15);
      step(2); // ASRA
      assertEquals(0xc0, cpu.a());
      assertEquals(10, cpu.cc() & 15);
      step(2); // ROLA
      assertEquals(0x80, cpu.a());
      assertEquals(9, cpu.cc() & 15);
      step(2); // NEGA
      assertEquals(11, cpu.cc() & 15);
      step(2); // DECA
      assertEquals(3, cpu.cc() & 15);
      step(2); // INCA
      assertEquals(11, cpu.cc() & 15);
      step(2, 2); // COMA, RORA
      assertEquals(0xbf, cpu.a());
      assertEquals(9, cpu.cc() & 15);
      step(2); // LSRA
      assertEquals(0x5f, cpu.a());
      assertEquals(1, cpu.cc() & 15);
   }

   @Test
   void directPageAndWordBoundary() {
      // Transfer A to DP, store on that page, then increment an individual byte.
      boot("8642 1f8b ccabcd ddff 0cff dcff fdffff 4f 5f fcffff");
      step(2, 6, 3, 5);
      assertEquals(0x42, cpu.dp());
      assertEquals(0xab, read(0x42ff));
      assertEquals(0xcd, read(0x4300));
      step(6, 5, 6);
      assertEquals(0xac, read(0xffff));
      assertEquals(0xcd, read(0x0000));
      step(2, 2, 6);
      assertEquals(0xaccd, cpu.d());
   }

   @Test
   void indexedOffsetsUseSignedDisplacementsAndPcAfterOperand() {
      boot("8e1000 ccfffe 3110 3186 3185 318b 3188fd 3189f123 318cfc 318dff00");
      step(3, 3, 5); // LEAY -16,X
      assertEquals(0xff0, cpu.y());
      step(5); // LEAY A,X
      assertEquals(0xfff, cpu.y());
      step(5); // LEAY B,X
      assertEquals(0xffe, cpu.y());
      step(8); // LEAY D,X
      assertEquals(0xffe, cpu.y());
      step(5, 8);
      assertEquals(0x123, cpu.y());
      step(5);
      assertEquals(cpu.pc() - 4, cpu.y());
      step(9);
      assertEquals(cpu.pc() - 256, cpu.y());
   }

   @Test
   void indirectAddressingAndAutomaticIndexUpdates() {
      boot("ce4100 a6d1 a6d3 a69f4102 a6c0 a6c2");
      put(0x4100, "4210 4211");
      put(0x4210, "12 ab");
      step(3, 10); // LDA [,U++]
      assertEquals(0x12, cpu.a());
      assertEquals(0x4102, cpu.u());
      step(10); // LDA [,--U]
      assertEquals(0x12, cpu.a());
      assertEquals(0x4100, cpu.u());
      step(9); // LDA [$4102]
      assertEquals(0xab, cpu.a());
      step(6); // LDA ,U+
      assertEquals(0x42, cpu.a());
      assertEquals(0x4101, cpu.u());
      step(6); // LDA ,-U
      assertEquals(0x4100, cpu.u());
   }

   @Test
   void systemAndUserStacksHaveDifferentBitSixRegisters() {
      boot("862a 1f8b cc1234 8e5678 108e9abc cedef0 10ce8000 34ff 35ff 3646 4f 5f 3746");
      step(2, 6, 3, 3, 4, 3, 4, 17);
      assertEquals(0x7ff4, cpu.s());
      assertEquals("5812342a56789abcdef02017", HexFormat.of().formatHex(memory, cpu.s(), 0x8000));
      // PULS PC returns to the PULS itself. Redirect the stacked PC to PSHU.
      put(0x7ffe, "2019");
      step(17, 9);
      assertEquals(0x8000, cpu.s());
      assertEquals(0xdeec, cpu.u());
      assertEquals("12348000", HexFormat.of().formatHex(memory, cpu.u(), 0xdef0));
      step(2, 2, 9);
      assertEquals(0x1234, cpu.d());
      assertEquals(0xdef0, cpu.u());
   }

   @Test
   void shortLongAndIndirectSubroutineCalls() {
      boot("10ce8000 8d0a 170007 ad9f4000 12 12 12 4c 39");
      put(0x4000, "2010");
      step(4, 7);
      assertEquals(0x2010, cpu.pc());
      step(2, 5, 9, 2, 5, 12, 2, 5);
      assertEquals(3, cpu.a());
      assertEquals(0x8000, cpu.s());
      assertEquals(0x200d, cpu.pc());
   }

   @Test
   void signedAndUnsignedBranchesUseDistinctConditions() {
      // -128 < 1 (signed), 128 > 1 (unsigned), and the subtraction overflows.
      boot("8680 8101 2d01 12 10220001 12 10230001 12");
      step(2, 2, 3);
      assertEquals(0x2007, cpu.pc());
      step(6);
      assertEquals(0x200c, cpu.pc());
      step(5);
      assertEquals(0x2010, cpu.pc());
   }

   @Test
   void bothPrefixPagesCompareWithoutChangingRegisters() {
      boot("ceeeee 10ce8000 108e1234 1183eeee 118c8001 108c1234 1083ffff");
      step(3, 4, 4, 5);
      assertEquals(4, cpu.cc() & 15);
      step(5);
      assertEquals(9, cpu.cc() & 15);
      step(5);
      assertEquals(4, cpu.cc() & 15);
      step(5);
      assertEquals(1, cpu.cc() & 15);
      assertEquals(0xeeee, cpu.u());
      assertEquals(0x8000, cpu.s());
      assertEquals(0x1234, cpu.y());
      assertEquals(0, cpu.d());
   }

   @Test
   void interruptPriorityAndPartialFastReturn() {
      boot("10ce8000 1caf 12");
      put(0xfff6, "3000 3010 0000 3020");
      put(0x3000, "4c 3b");
      put(0x3010, "4c 3b");
      put(0x3020, "3b");
      cpu.nmi(true); // Ignored until the hardware stack is initialized.
      cpu.nmi(false);
      step(4, 3);
      cpu.irq(true);
      cpu.firq(true);
      cpu.nmi(true);
      step(19);
      assertTrue(cpu.interruptTaken());
      assertEquals(0x3020, cpu.pc());
      assertEquals(0x7ff4, cpu.s());
      step(15); // NMI is edge triggered.
      assertFalse(cpu.interruptTaken());
      step(10);
      assertEquals(0x3000, cpu.pc());
      assertEquals(0x7ffd, cpu.s());
      assertEquals(0, read(cpu.s()) & 0x80);
      cpu.firq(false);
      step(2, 6);
      assertEquals(1, cpu.a());
      step(19);
      assertEquals(0x3010, cpu.pc());
      cpu.irq(false);
      step(2, 15);
      assertEquals(1, cpu.a());
      assertEquals(0x2006, cpu.pc());
      assertEquals(0x8000, cpu.s());
   }

   @Test
   void maskedRequestReleasesSyncButCwaiStacksOnlyOnce() {
      boot("10ce8000 13 4c 3cef 12");
      put(0xfff8, "3010");
      put(0x3010, "3b");
      step(4, 4, 1);
      assertTrue(cpu.waiting());
      cpu.irq(true);
      step(2);
      assertFalse(cpu.waiting());
      assertEquals(1, cpu.a());
      cpu.irq(false);
      step(20, 1);
      assertTrue(cpu.waiting());
      assertEquals(0x7ff4, cpu.s());
      cpu.irq(true);
      step(7);
      assertEquals(0x7ff4, cpu.s());
      assertEquals(0x3010, cpu.pc());
      cpu.irq(false);
      step(15);
      assertEquals(0x8000, cpu.s());
      assertEquals(0x2008, cpu.pc());
   }

   @Test
   void softwareInterruptsHaveSeparateVectorsAndMasks() {
      boot("10ce8000 1caf 3f 103f 113f");
      put(0xfffa, "3000");
      put(0xfff2, "3020 3010");
      put(0x3000, "3b");
      put(0x3010, "3b");
      put(0x3020, "3b");
      step(4, 3, 19);
      assertEquals(0x3000, cpu.pc());
      assertEquals(0x50, cpu.cc() & 0x50);
      step(15, 20);
      assertEquals(0x3010, cpu.pc());
      assertEquals(0, cpu.cc() & 0x50);
      step(15, 20);
      assertEquals(0x3020, cpu.pc());
      step(15);
      assertEquals(0x200b, cpu.pc());
   }

   @Test
   void restorePreservesWaitStateAndUsesDestinationBus() {
      boot("10ce8000 13");
      step(4, 4);
      var other = new TestMc6809();
      other.put(0x2005, "865a");
      other.cpu.restore(cpu);
      other.step(1);
      other.cpu.irq(true);
      other.step(2);
      assertEquals(0x5a, other.cpu.a());
      assertTrue(cpu.waiting());
      assertEquals(0, cpu.a());
   }

   @Test
   void rejectUndefinedOpcodesAndInvalidIndexedPostbytes() {
      boot("1080");
      assertTrue(assertThrows(IllegalStateException.class, cpu::step).getMessage().contains("$2000"));
      boot("a690");
      assertTrue(assertThrows(IllegalStateException.class, cpu::step).getMessage().contains("$90"));
   }
}
