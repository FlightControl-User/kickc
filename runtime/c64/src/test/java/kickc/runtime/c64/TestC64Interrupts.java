package kickc.runtime.c64;

import kickc.ic.C64VicII;
import org.junit.jupiter.api.Test;

import static kickc.runtime.InProcess6502Runtime.StopReason.CYCLE_BUDGET;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Drive the interrupt pins and VIC bus requests through real 6510 instruction streams. */
class TestC64Interrupts {
   private final InProcessC64Runtime machine;

   TestC64Interrupts() {
      byte[] kernal = new byte[8192];
      kernal[0x1ffb] = 9;  // NMI   -> $0900
      kernal[0x1ffd] = 8;  // RESET -> $0800
      kernal[0x1fff] = 10; // IRQ   -> $0a00
      machine = new InProcessC64Runtime(new C64Roms(new byte[8192], kernal, new byte[4096]));
      code(0x0800, 0x4c, 0x00, 0x08); // JMP $0800, IRQ masked by reset
   }

   private void code(int address, int... bytes) {
      for(int value : bytes)
         machine.write(address++, value);
   }

   private void runTo(long cycles) {
      var result = machine.runUntilStopOrCycles(10000, cycles);
      assertEquals(CYCLE_BUDGET, result.stopReason(), result::toString);
      assertEquals(cycles, machine.getCycles());
      // Inspect a settled PC and patch code only after the current instruction.
      if(!machine.atInstructionBoundary()) machine.step();
   }

   private void oneShotTimerA(int cia) {
      machine.write(cia + 4, 11);
      machine.write(cia + 5, 0);
      machine.write(cia + 13, 0x81); // Enable timer A interrupt
      machine.write(cia + 14, 0x19); // Force load, one shot, start
   }

   @Test
   void cia1TimerIrqWaitsForCliAndClearsOnCpuRead() {
      code(0x0a00, 0xad, 0x0d, 0xdc, // LDA $dc0d
                   0x85, 0x20,       // STA $20
                   0xe6, 0x21,       // INC $21
                   0x40);            // RTI
      oneShotTimerA(0xdc00);
      runTo(60);
      assertEquals(0x81, machine.peek(0xdc0d));
      assertEquals(0, machine.read(0x21));

      code(0x0800, 0x58, 0x4c, 0x01, 0x08); // CLI / JMP $0801
      runTo(180);
      assertEquals(0x81, machine.read(0x20));
      assertEquals(1, machine.read(0x21));
      assertEquals(0, machine.peek(0xdc0d));
      assertEquals(0x0801, machine.getProgramCounter());
   }

   @Test
   void aslAcknowledgesRasterIrqWithTheUnmodifiedWrite() {
      code(0x0800, 0x58, 0x4c, 0x01, 0x08); // CLI / JMP $0801
      code(0x0a00, 0xe6, 0x21,       // INC $21
                   0x0e, 0x19, 0xd0, // ASL $d019
                   0x40);            // RTI
      machine.write(0xd012, 4);
      machine.write(0xd019, 1); // Clear the line-zero match during reset
      machine.write(0xd01a, 1);
      runTo(3 * C64VicII.CYCLES_PER_LINE);
      assertEquals(0, machine.read(0x21));
      runTo(7 * C64VicII.CYCLES_PER_LINE);
      // ASL's final value has bit zero clear. Only the dummy write can clear the latch.
      assertEquals(0, machine.peek(0xd019) & 0x81);
      assertEquals(1, machine.read(0x21));
      assertEquals(0x0801, machine.getProgramCounter());
   }

   @Test
   void cia2NmiRequiresANewEdgeEvenWithIrqMasked() {
      code(0x0900, 0xe6, 0x22, 0x40); // INC $22 / RTI, deliberately leave CIA2 asserted
      oneShotTimerA(0xdd00);
      runTo(150);
      assertEquals(1, machine.read(0x22));
      assertEquals(0x81, machine.peek(0xdd0d));
      machine.write(0xdd0e, 0x19);
      runTo(300);
      assertEquals(1, machine.read(0x22));

      assertEquals(0x81, machine.read(0xdd0d));
      machine.write(0xdd0e, 0x19);
      runTo(450);
      assertEquals(2, machine.read(0x22));
      assertEquals(0x0800, machine.getProgramCounter());
   }

   @Test
   void badLineDmaStallsTheCpuButKeepsTheCiaClockRunning() {
      machine.write(0xd011, 0x1b); // Display enabled, first bad line is $33
      machine.write(0xdc04, 0xff);
      machine.write(0xdc05, 0xff);
      machine.write(0xdc0e, 0x11);
      long start = machine.getCycles();
      for(int i = 0; i < 6300; i++)
         machine.step(); // Each JMP consumes three CPU cycles
      // BA holds the all-read JMP stream from cycle 12. AEC takes over for cycles 15–54.
      int elapsed = 6300 * 3 + 25 * 43;
      assertEquals(start + elapsed, machine.getCycles());
      assertEquals(1, machine.vic().frames());
      assertEquals(0xffff - (elapsed - 3), machine.read(0xdc04) | machine.read(0xdc05) << 8);
   }
}
