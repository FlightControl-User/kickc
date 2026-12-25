package kickc.test.runtime;

import kickc.runtime.C64MemoryMap;
import kickc.runtime.InProcess6502Runtime;
import kickc.runtime.InProcess6502Runtime.StopReason;
import kickc.runtime.RuntimeMemoryMonitor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Tiny machine-code programs isolate monitor behavior from the compiler under test. */
class TestRuntimeMemoryMonitor {
   private static final int START = 0x1000;
   private final InProcess6502Runtime cpu = new InProcess6502Runtime();
   private final RuntimeMemoryMonitor monitor = new RuntimeMemoryMonitor();
   private final byte[] ram = cpu.getMemory();

   private void load(int... program) {
      for (int i = 0; i < program.length; i++) ram[START + i] = (byte) program[i];
      cpu.resetTo(START);
      cpu.setMemoryMonitor(monitor);
   }

   private void assertViolation(InProcess6502Runtime.ExecutionResult result, int pc) {
      assertEquals(StopReason.MEMORY_VIOLATION, result.stopReason(), result::toString);
      assertEquals(pc, result.programCounter());
      assertNotNull(monitor.summary().violation());
   }

   @Test
   void countsSameValueWritesAndRestoredBytesWithoutTracing() {
      monitor.allow(0x20, 2);
      load(0x85, 0x20,  // STA $20, writing zero over zero
           0xe6, 0x21,  // INC $21
           0xc6, 0x21,  // DEC $21
           0x00);
      assertEquals(StopReason.BRK, cpu.runUntilStop(4).stopReason());
      assertEquals(0, ram[0x21]);
      assertEquals(3, monitor.summary().writes());
      assertEquals(2, monitor.summary().distinctWrites());
      assertEquals(1, monitor.writeCount(0x20));
      assertEquals(2, monitor.writeCount(0x21));
      assertTrue(cpu.getTraceLog().isEmpty());
      assertNull(monitor.summary().violation());
   }

   @Test
   void rejectsAnUnlistedWriteEvenWhenTheValueIsUnchanged() {
      monitor.allow(0x400, 1);
      load(0x8d, 0x01, 0x04);  // STA $0401
      cpu.setAccumulator(0x20); // Same as the initial space at $0401.
      assertViolation(cpu.runUntilStop(1), START);
   }

   @Test
   void stackParametersCanOnlyReplaceLiveData() {
      monitor.allowStackParameters();
      load(0x48,              // PHA
           0xa9, 0x31,        // LDA #$31
           0x8d, 0xff, 0x01,  // STA $01FF
           0x68,              // PLA
           0x8d, 0xff, 0x01); // Released slot
      assertViolation(cpu.runUntilStop(5), START + 7);
      assertEquals(0x31, ram[0x1ff]);
      assertEquals(2, monitor.writeCount(0x1ff));
   }

   @Test
   void stackParametersCannotOverwriteReturnAddress() {
      monitor.allowStackParameters();
      load(0x20, 0x04, 0x10, 0x00, // JSR $1004, BRK
           0x8d, 0xfe, 0x01);      // STA $01FE
      assertViolation(cpu.runUntilStop(2), START + 4);
      assertEquals(1, monitor.writeCount(0x1fe));
   }

   @Test
   void requiredWritesDistinguishSameValueStoresFromMissingOutput() {
      monitor.requireWrites(0x400, 2);
      load(0x8d, 0x00, 0x04, 0x00);  // STA $0400, BRK
      cpu.setAccumulator(0x20);
      assertEquals(StopReason.BRK, cpu.runUntilStop(2).stopReason());
      assertEquals(2, monitor.summary().requiredBytes());
      assertEquals(1, monitor.summary().missingBytes());
      assertEquals(0x401, monitor.summary().firstMissingWrite());
   }

   @Test
   void zeroPagePermissionDoesNotAllowIndirectStoresToOtherBytes() {
      monitor.protectCode(START, 6).allow(0x42, 1);
      ram[0x20] = (byte) 0xff;
      load(0xa2, 0x42,  // LDX #$42
           0x86, 0x42,  // STX $42
           0x91, 0x20); // STA ($20),Y
      assertViolation(cpu.runUntilStop(3), START + 4);
      assertEquals(0x42, ram[0x42]);
      assertEquals(0xff, monitor.summary().fault().address());
      assertEquals(0, monitor.writeCount(0xff));
   }

   @Test
   void directStoresFromLinkedCodeNeedPermissionForEveryZeroPageByte() {
      for (int addr = 0xfc; addr <= 0xff; addr++) {
         load(0x85, addr); // STA zp
         var protection = new RuntimeMemoryMonitor().protectCode(START, 2);
         cpu.setMemoryMonitor(protection);
         assertEquals(StopReason.MEMORY_VIOLATION, cpu.runUntilStop(1).stopReason());
         assertEquals(addr, protection.summary().fault().address());
         assertEquals(0, protection.writeCount(addr));
      }
   }

   @Test
   void pageFillCanAdvanceTheAllocatedPointerOnly() {
      monitor.protectCode(START, 8).allow(0x36, 2);
      load(0x85, 0x36, 0x85, 0x37, 0xe6, 0x37, 0xe6, 0x38);
      assertViolation(cpu.runUntilStop(4), START + 6);
      assertEquals(1, ram[0x37]);
      assertEquals(0x38, monitor.summary().fault().address());
   }

   @Test
   void guardOverridesAnAllocatedZeroPageByte() {
      monitor.protectCode(START, 2).allow(0xfe, 1).guard(0xfe, 1);
      load(0x85, 0xfe);
      assertViolation(cpu.runUntilStop(1), START);
      assertEquals(0, monitor.summary().writes());
   }

   @Test
   void guardTripsBeforeAnOverrunCanBeRestored() {
      monitor.allow(0x400, 16);
      monitor.guard(0x40f, 1);
      ram[0x40f] = (byte) 0xa5;
      load(0xa2, 0x0f,        // LDX #15
           0x9d, 0x00, 0x04,  // STA $0400,X
           0xa9, 0xa5,        // LDA #$A5
           0x8d, 0x0f, 0x04); // STA $040F
      assertViolation(cpu.runUntilStopOrCycles(4, 100), START + 2);
      assertEquals(0xa5, ram[0x40f] & 0xff);
      var violation = monitor.summary().fault();
      assertEquals(0x40f, violation.address());
      assertEquals(0xa5, violation.previousValue());
      assertEquals(0, violation.attemptedValue());
   }

   @Test
   void protectedCodeRejectsReadModifyWriteWithTracingEnabled() {
      monitor.allow(START, 3);
      monitor.protectCode(START, 3);
      cpu.setTraceEnabled(true);
      load(0xee, 0x00, 0x10);  // INC $1000
      assertViolation(cpu.runUntilStop(1), START);
      assertEquals(0xee, ram[START] & 0xff);
   }

   @Test
   void tracksStackDepthAcrossCycleSlicesAndCleanReturn() {
      monitor.limitStack(3);
      load(0x20, 0x04, 0x10, 0x00,  // JSR $1004, BRK
           0x48, 0x68, 0x60);       // PHA, PLA, RTS
      assertEquals(StopReason.CYCLE_BUDGET, cpu.runUntilStopOrCycles(5, 6).stopReason());
      assertEquals(2, monitor.summary().stackDepth());
      assertTrue(cpu.runUntilStop(3).returnedTo(START + 3));
      assertEquals(3, monitor.summary().maxStackDepth());
      assertEquals(0, monitor.summary().stackDepth());
      assertEquals(1, monitor.writeCount(0x1fd));
      assertNull(monitor.summary().violation());
   }

   @Test
   void interruptFrameCountsEvenWhenRtiExecutesInTheSameStep() {
      load(0x00);
      ram[C64MemoryMap.VECTOR_IRQ_BRK] = 0;
      ram[C64MemoryMap.VECTOR_IRQ_BRK + 1] = 0x20;
      ram[0x2000] = 0x40; // RTI
      cpu.requestIrq();
      cpu.step();
      assertEquals(START, cpu.getProgramCounter());
      assertEquals(3, monitor.summary().maxStackDepth());
      assertEquals(0, monitor.summary().stackDepth());
      assertEquals(1, monitor.writeCount(0x1ff));
      assertEquals(1, monitor.writeCount(0x1fd));
   }

   @Test
   void stackBudgetAppliesToInterruptEntry() {
      monitor.limitStack(2);
      load(0x00);
      ram[0x1fd] = 42;
      cpu.requestNmi();
      assertViolation(cpu.runUntilStop(1), START);
      assertEquals(42, ram[0x1fd]);
   }

   @Test
   void detectsOverflowAfterTheStackPointerWraps() {
      load(0x48, 0x4c, 0x00, 0x10); // PHA, JMP $1000
      assertEquals(StopReason.TIMEOUT, cpu.runUntilStop(512).stopReason());
      assertEquals(0xff, cpu.getStackPointer());
      assertEquals(256, monitor.summary().stackDepth());
      assertEquals(256, monitor.summary().maxStackDepth());
      cpu.setAccumulator(42);
      assertViolation(cpu.runUntilStop(1), START);
      assertEquals(0, ram[0x1ff]);
   }

   @Test
   void detectsUnderflowBeforeACompensatingPush() {
      load(0x68, 0x48); // PLA, PHA
      assertViolation(cpu.runUntilStop(2), START);
   }

   @Test
   void aDataPopCannotConsumeAndRestoreTheReturnAddress() {
      load(0x20, 0x04, 0x10, 0x00, // JSR $1004, BRK
           0x68, 0x48, 0x60);      // PLA, PHA, RTS
      assertViolation(cpu.runUntilStop(4), START + 4);
   }

   @Test
   void rejectsDirectStackPointerChanges() {
      load(0xa2, 0x40, 0x9a); // LDX #$40, TXS
      assertViolation(cpu.runUntilStop(2), START + 2);
   }

   @Test
   void ordinaryStoresCannotOverwriteALiveReturnAddress() {
      load(0x20, 0x04, 0x10, 0x00, // JSR $1004, BRK
           0x8d, 0xfe, 0x01, 0x60); // STA $01FE, RTS
      assertViolation(cpu.runUntilStop(3), START + 4);
      assertEquals(0x02, ram[0x1fe]);
   }
}
