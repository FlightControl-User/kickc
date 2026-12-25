package kickc.runtime.c64;

import kickc.ic.C64Cia;
import kickc.ic.C64VicII;
import kickc.runtime.diskdrive.c1541.C1541;
import org.junit.jupiter.api.Test;

import static kickc.ic.ClockedCpu.Event.*;
import static kickc.runtime.InProcess6502Runtime.StopReason.CYCLE_BUDGET;
import static org.junit.jupiter.api.Assertions.*;

/** The CPU, VIC and both CIAs share one timeline, even between instructions. */
class TestC64CycleClock {
   private static InProcessC64Runtime machine(int... bytes) {
      byte[] kernal = new byte[8192];
      kernal[0x1ffd] = 8;
      kernal[0x1ffb] = 9;
      var board = new InProcessC64Runtime(new C64Roms(new byte[8192], kernal, new byte[4096]));
      int pc = 0x0800;
      for(int b : bytes) board.write(pc++, b);
      return board;
   }

   @Test
   void cia2DirectionRmwDrivesBothWritesAndTheNextDriveReadSeesTheFinalLines() {
      var board = machine(0x0e, 0x02, 0xdd, 0x4c, 3, 8); // ASL $DD02 / JMP *
      byte[] rom = new byte[16384];
      rom[0x3ffd] = (byte)0xc0;
      // LDA $00 / LDA $1800 / STA $10 samples the IEC bus on drive clock 7.
      byte[] code = {(byte)0xa5, 0, (byte)0xad, 0, 0x18, (byte)0x85, 0x10};
      System.arraycopy(code, 0, rom, 0, code.length);
      board.attachDrive(new C1541(rom));
      board.write(0xdd00, 0); // As in Krill's loader, toggle the drivers via DDRA.
      board.write(0xdd02, 0x2c); // CLK input pulled high, inverted to low on IEC
      for(int i = 0; i < 5; i++) board.tick();
      assertTrue(board.cpuBusWrite());
      assertEquals(0x2c, board.cpuBusData());
      assertEquals(4, board.drive8().peek(0x1800) & 5);
      board.tick();
      assertTrue(board.cpuBusWrite());
      assertEquals(0x58, board.cpuBusData());
      assertEquals(1, board.drive8().peek(0x1800) & 5); // DATA low, CLK released
      for(int i = 0; i < 4; i++) board.tick();
      assertEquals(1, board.drive8().peek(0x10) & 5);
   }

   @Test
   void internalPortWritesLeaveTheVicPhi1ByteInPhysicalRam() {
      var board = machine(0x85, 0, 0x85, 1);
      board.getMemory()[0x3fff] = 0x2a;
      board.getMemory()[0x3ffd] = 0x5a;
      board.setAccumulator(7);
      board.step(); // PAL cycle 10, idle sprite fetch
      assertEquals(7, board.peek(0));
      assertEquals(0x2a, board.cpuBusData());
      assertEquals(0x2a, board.videoRead(0));
      board.setAccumulator(5);
      board.step(); // PAL cycle 13, third refresh access
      assertEquals(5, board.peek(1) & 7);
      assertEquals(0x5a, board.cpuBusData());
      assertEquals(0x5a, board.videoRead(1));
   }

   @Test
   void resetAndIndexedStoreHaveOneBusTransactionPerClock() {
      var board = machine(0x9d, 0xff, 0x12); // STA $12ff,X
      assertEquals(7, board.getCycles());
      assertEquals(8, board.vic().cycle());
      assertEquals(0xfffd, board.cpuBusAddress());
      board.setX(2);
      board.setAccumulator(0x42);
      int[] pins = {0x0800, 0x0801, 0x0802, 0x1201, 0x1301};
      for(int i = 0; i < pins.length; i++) {
         var event = board.tick();
         assertEquals(i == 0 ? FETCH : i == 4 ? INSTRUCTION : RUNNING, event);
         assertEquals(8 + i, board.getCycles());
         assertEquals(9 + i, board.vic().cycle());
         assertEquals(pins[i], board.cpuBusAddress());
         assertEquals(i == 4, board.cpuBusWrite());
         assertEquals(i == 4 ? 0x42 : 0, board.peek(0x1301));
      }
   }

   @Test
   void pageCorrectionReadAcknowledgesOnlyTheAddressActuallyDriven() {
      var board = machine(0xbd, 0xff, 0xdc); // LDA $dcff,X, dummy $dc0d then $dd0d
      board.setX(14);
      for(var cia : new C64Cia[]{board.cia1(), board.cia2()}) cia.setFlag(false);
      for(int i = 0; i < 3; i++) board.tick();
      assertEquals(0x10, board.peek(0xdc0d));
      assertEquals(0x10, board.peek(0xdd0d));
      board.tick();
      assertEquals(0xdc0d, board.cpuBusAddress());
      assertEquals(0, board.peek(0xdc0d));
      assertEquals(0x10, board.peek(0xdd0d));
      assertEquals(INSTRUCTION, board.tick());
      assertEquals(0xdd0d, board.cpuBusAddress());
      assertEquals(0, board.peek(0xdd0d));
      assertEquals(0x10, board.getAccumulator());
   }

   @Test
   void frameBudgetCanStopBetweenTheTwoVicWritesAndResumeOnAnotherBoard() {
      var board = machine(0x0e, 0x19, 0xd0); // ASL $d019
      board.write(0xd01a, 1);
      assertTrue(board.irq());
      var result = board.runUntilStopOrCycles(1, board.getCycles() + 4);
      assertEquals(CYCLE_BUDGET, result.stopReason());
      assertEquals(0, result.executedInstructions());
      assertEquals(11, result.cycles());
      assertFalse(board.atInstructionBoundary());
      int status = board.cpuBusData();
      assertEquals(0x81, status & 0x81);
      var copy = board.fork();
      assertEquals(RUNNING, board.tick());
      assertTrue(board.cpuBusWrite());
      assertEquals(0xd019, board.cpuBusAddress());
      assertEquals(status, board.cpuBusData());
      assertFalse(board.irq());
      assertTrue(copy.irq());
      assertEquals(INSTRUCTION, board.tick());
      assertEquals((status << 1) & 255, board.cpuBusData());
      assertTrue(board.atInstructionBoundary());
      copy.step();
      assertEquals(board.getCycles(), copy.getCycles());
      assertEquals(board.getStatus(), copy.getStatus());
      assertEquals(board.vic().cycle(), copy.vic().cycle());
      assertEquals(board.peek(0xd019), copy.peek(0xd019));
   }

   @Test
   void baAllowsTheLastWriteButHoldsTheNextReadUntilDmaEnds() {
      var board = machine(0x8d, 0x00, 4, 0xea); // STA $0400 then NOP
      board.setAccumulator(42);
      board.write(0xd011, 0x1b);
      for(int cia : new int[]{0xdc00, 0xdd00}) {
         board.write(cia + 4, 255);
         board.write(cia + 5, 255);
         board.write(cia + 14, 1);
      }
      board.idle(51 * C64VicII.CYCLES_PER_LINE + 8 - (int)board.getCycles());
      assertEquals(9, board.vic().cycle());
      for(int i = 0; i < 3; i++) board.tick();
      assertFalse(board.vic().baLow());
      assertEquals(INSTRUCTION, board.tick()); // cycle 12
      assertTrue(board.vic().baLow());
      assertEquals(42, board.peek(0x0400));
      int timer = board.peek(0xdc04) | board.peek(0xdc05) << 8;
      for(int cycle = 13; cycle <= 54; cycle++) {
         assertEquals(cycle, board.vic().cycle());
         assertEquals(STALLED, board.tick());
         assertEquals(cycle <= 14 ? 0x803 : -1, board.cpuBusAddress());
         assertEquals(0x803, board.getProgramCounter());
      }
      for(int cia : new int[]{0xdc00, 0xdd00})
         assertEquals(timer - 42, board.peek(cia + 4) | board.peek(cia + 5) << 8);
      assertEquals(FETCH, board.tick()); // cycle 55
      assertFalse(board.vic().baLow());
      assertEquals(0x804, board.getProgramCounter());
   }

   @Test
   void cia2IcrReadOnUnderflowCancelsNmiButOneClockLaterTheCpuLatchesTheEdge() {
      // LDA $dd0d reads ICR on the fourth cycle. A latch of 2 underflows
      // on that clock, a latch of 1 asserts the interrupt pin on that clock.
      for(int latch : new int[]{2, 1}) {
         var board = machine(0xad, 0x0d, 0xdd, 0xea);
         board.write(0xdd04, latch);
         board.write(0xdd05, 0);
         board.write(0xdd0d, 0x81);
         board.write(0xdd0e, 9);
         board.step();
         assertEquals(latch == 2 ? 1 : 0x81, board.getAccumulator());
         assertFalse(board.nmi()); // Both reads acknowledged the device.
         board.step(); // NOP polls the latched edge.
         assertEquals(latch == 1, board.servicePendingInterrupts());
         assertEquals(latch == 1 ? 0x0900 : 0x0804, board.getProgramCounter());
         assertEquals(latch == 1 ? 20 : 13, board.getCycles());
      }
   }

   @Test
   void ciaNmiDuringVicDmaIsRetainedAcrossACheckpoint() {
      var board = machine(0xea); // NOP
      board.write(0xd011, 0x1b);
      board.idle(51 * C64VicII.CYCLES_PER_LINE + 14 - (int)board.getCycles());
      board.write(0xdd04, 3);
      board.write(0xdd05, 0);
      board.write(0xdd0d, 0x81);
      board.write(0xdd0e, 9);
      for(int i = 0; i < 6; i++) assertEquals(STALLED, board.tick());
      assertTrue(board.nmi());
      assertEquals(0x81, board.read(0xdd0d));
      assertFalse(board.nmi());
      var saved = board.fork();
      for(var machine : new InProcessC64Runtime[]{board, saved}) {
         machine.step(); // The held fetch and NOP finish on cycles 55 and 56.
         assertEquals(57, machine.vic().cycle());
         assertTrue(machine.servicePendingInterrupts());
         assertEquals(1, machine.nmiCount());
         assertEquals(0x900, machine.getProgramCounter());
         assertEquals(1, machine.vic().cycle());
      }
   }

   @Test
   void exactFrameBoundaryDoesNotSkipOrRepeatAPartialInstruction() {
      var board = machine(0xe6, 0x20, 0x4c, 0, 8); // five plus three cycles per loop
      long frame = C64VicII.CYCLES_PER_FRAME;
      var result = board.runUntilStopOrCycles(10000, frame);
      assertEquals(CYCLE_BUDGET, result.stopReason());
      assertEquals(frame, board.getCycles());
      assertEquals(1, board.vic().frames());
      assertEquals(1, board.vic().cycle());
      assertFalse(board.atInstructionBoundary()); // one cycle after the last complete loop
      assertEquals((frame - 7) / 8 * 2, result.executedInstructions());
      int old = board.peek(0x20);
      board.step();
      assertEquals(frame + 4, board.getCycles());
      assertEquals((old + 1) & 255, board.peek(0x20));
   }
}
