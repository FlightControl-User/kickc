package kickc.runtime;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static kickc.ic.CpuEngine.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TestQuadInstructions {
   private final InProcess6502Runtime cpu = new InProcess6502Runtime(RuntimeCpu.parse("mega45gs02"));
   private final ByteBuffer ram = ByteBuffer.wrap(cpu.getMemory()).order(ByteOrder.LITTLE_ENDIAN);

   /** Execute one prefixed instruction and check that all opcode and operand bytes were consumed. */
   private void quad(int... bytes) {
      ram.position(0x2000).put((byte) 0x42).put((byte) 0x42);
      for(int b : bytes) ram.put((byte) b);
      cpu.setProgramCounter(0x2000);
      cpu.step();
      assertEquals(ram.position(), cpu.getProgramCounter());
   }

   private void loadQ(int value) {
      ram.putInt(0x10, value);
      quad(0xa5, 0x10);
   }

   private void assertQ(int value) {
      assertEquals(value & 0xff, cpu.getAccumulator());
      assertEquals((value >>> 8) & 0xff, cpu.getX());
      assertEquals((value >>> 16) & 0xff, cpu.getY());
      assertEquals(value >>> 24, cpu.getZ());
   }

   private void assertFlags(int expected) {
      assertEquals(expected, cpu.getStatus() & (FLAG_NEGATIVE | FLAG_OVERFLOW | FLAG_ZERO | FLAG_CARRY));
   }

   @Test
   void longIndirectLoadIndexesWithOldZAndStoreLeavesFlagsFromA() {
      cpu.setZ(3);
      ram.putInt(0x20, 0x3000);
      ram.putInt(0x3003, 0x89abcd00);
      quad(0xea, 0xb2, 0x20); // LDQ [$20],Z
      assertQ(0x89abcd00);
      assertFlags(FLAG_NEGATIVE);
      quad(0xea, 0x92, 0x20); // STQ [$20]
      assertEquals(0x89abcd00, ram.getInt(0x3000));
      assertFlags(FLAG_ZERO);
   }

   @Test
   void arithmeticHandlesCarryBorrowAndSignedOverflowAcrossAllFourBytes() {
      ram.putInt(0x30, 1);
      loadQ(0x7fff_ffff);
      quad(0x65, 0x30); // ADCQ
      assertQ(0x8000_0000);
      assertFlags(FLAG_OVERFLOW | FLAG_NEGATIVE);
      quad(0xe5, 0x30); // SBCQ including borrow
      assertQ(0x7fff_fffe);
      assertFlags(FLAG_OVERFLOW | FLAG_CARRY);
      loadQ(0xffff_fffe);
      quad(0x65, 0x30);
      assertQ(0);
      assertFlags(FLAG_ZERO | FLAG_CARRY);
      quad(0xe5, 0x30);
      assertQ(-1);
      assertFlags(FLAG_NEGATIVE);
   }

   @Test
   void logicComparisonAndBitTestUseAllBytes() {
      loadQ(0x0011_2200);
      ram.putInt(0x30, 0xc000_0000);
      quad(0x24, 0x30); // BITQ
      assertFlags(FLAG_NEGATIVE | FLAG_OVERFLOW | FLAG_ZERO);
      assertQ(0x0011_2200);
      quad(0x05, 0x30); // ORQ
      assertQ(0xc011_2200);
      quad(0x25, 0x30); // ANDQ
      assertQ(0xc000_0000);
      quad(0xc5, 0x30); // CPQ
      assertFlags(FLAG_CARRY | FLAG_ZERO | FLAG_OVERFLOW);
      quad(0x45, 0x30); // EORQ
      assertQ(0);
      quad(0xc5, 0x30);
      assertFlags(FLAG_OVERFLOW);
   }

   @Test
   void registerShiftsAndRotatesUseBit31AndCarry() {
      loadQ(0x8000_0001);
      quad(0x43); // ASRQ
      assertQ(0xc000_0000);
      assertFlags(FLAG_NEGATIVE | FLAG_CARRY);
      quad(0x2a); // ROLQ
      assertQ(0x8000_0001);
      assertFlags(FLAG_NEGATIVE | FLAG_CARRY);
      quad(0x4a); // LSRQ
      assertQ(0x4000_0000);
      assertFlags(FLAG_CARRY);
      quad(0x6a); // RORQ
      assertQ(0xa000_0000);
      assertFlags(FLAG_NEGATIVE);
      quad(0x0a); // ASLQ
      assertQ(0x4000_0000);
      assertFlags(FLAG_CARRY);
   }

   @Test
   void indexedMemoryUpdatesPreserveQAndCarryAcrossIncrementAndDecrement() {
      loadQ(0x1234_0200);
      ram.putInt(0x3002, 0x8000_0000);
      quad(0x1e, 0x00, 0x30); // ASLQ $3000,X
      assertEquals(0, ram.getInt(0x3002));
      assertFlags(FLAG_CARRY | FLAG_ZERO);
      quad(0xde, 0x00, 0x30); // DEQ $3000,X
      assertEquals(-1, ram.getInt(0x3002));
      assertFlags(FLAG_CARRY | FLAG_NEGATIVE);
      quad(0xfe, 0x00, 0x30); // INQ $3000,X
      assertEquals(0, ram.getInt(0x3002));
      assertFlags(FLAG_CARRY | FLAG_ZERO);
      assertQ(0x1234_0200);
   }
}
