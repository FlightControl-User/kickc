package dk.camelot64.kickc.test.runtime;

import dk.camelot64.kickc.runtime.CbmKeyboard;
import dk.camelot64.kickc.runtime.InProcess6502Runtime;
import dk.camelot64.kickc.runtime.RuntimeMemoryMonitor;
import org.junit.jupiter.api.Test;

import javax.swing.JPanel;
import java.awt.event.KeyEvent;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class TestCbmKernal {
   private final InProcess6502Runtime cpu = new InProcess6502Runtime();
   private final byte[] ram = cpu.getMemory();

   private void call(int entry) {
      cpu.setProgramCounter(0x2000);
      ram[0x2000] = 0x20;
      ram[0x2001] = (byte) entry;
      ram[0x2002] = (byte) (entry >>> 8);
      ram[0x2003] = (byte) 0xea;
      cpu.step();
      assertTrue(cpu.isKernalEntry());
      cpu.step();
      assertEquals(0x2003, cpu.getProgramCounter());
      assertEquals(0xff, cpu.getStackPointer());
   }

   @Test
   void checkedExecutionUsesTrapsOnlyInRtAndResumesTheCaller() {
      cpu.resetTo(0x2000);
      byte[] code = { (byte) 0xa9, 'A', 0x20, (byte) 0xd2, -1, 0x20, (byte) 0xed, -1, (byte) 0xea, 0 };
      System.arraycopy(code, 0, ram, 0x2000, code.length);
      assertEquals(0xffd3, cpu.runUntilStop(10).programCounter()); // plain CPU sees BRK
      cpu.resetTo(0x2000);
      cpu.enableCbmKernal();
      cpu.setTraceEnabled(true);
      var monitor = new RuntimeMemoryMonitor().allow(0x400, 1).allow(0xd800, 1);
      cpu.setMemoryMonitor(monitor);
      var result = cpu.runUntilStopOrCycles(10, 1000);
      assertEquals(InProcess6502Runtime.StopReason.BRK, result.stopReason());
      assertEquals(0x200a, result.programCounter());
      assertEquals(1, monitor.writeCount(0x400));
      assertEquals(1, ram[0x400]);
      assertEquals(40, cpu.getX());
      assertEquals(25, cpu.getY());
      assertTrue(cpu.getTraceLog().stream().anyMatch(line -> line.contains("CHROUT") && line.contains("W:$0400")));
   }

   @Test
   void servicesLeaveWorkspaceVectorsAndRomUntouched() {
      Arrays.fill(ram, (byte) 0x57);
      byte[] expected = ram.clone();
      cpu.enableCbmKernal();
      cpu.setX(4);
      cpu.setY(11);
      call(0xfff0); // PLOT, carry clear
      cpu.setAccumulator('Z');
      call(0xffd2);
      cpu.setStatus(1);
      call(0xfff0);
      assertEquals(4, cpu.getX());
      assertEquals(12, cpu.getY());
      cpu.enqueueKey('A');
      for(int entry : new int[]{0xffed, 0xff7e, 0xffe4, 0xffe1, 0xffdb, 0xffde, 0xffb7, 0xffcc})
         call(entry);
      // The only changes are the test program, JSR stack bytes and visible cell.
      System.arraycopy(ram, 0x2000, expected, 0x2000, 4);
      expected[0x1fe] = 2;
      expected[0x1ff] = 0x20;
      expected[0x400 + 171] = 26;
      expected[0xd800 + 171] = 14;
      assertArrayEquals(expected, ram);
   }

   @Test
   void keyboardEventsAndStopUseThePrivateQueue() {
      cpu.enableCbmKernal();
      var keyboard = new CbmKeyboard(cpu::enqueueKey, cpu::setStopPressed);
      var screen = new JPanel();
      keyboard.keyTyped(new KeyEvent(screen, KeyEvent.KEY_TYPED, 0, 0, KeyEvent.VK_UNDEFINED, 'q'));
      keyboard.keyPressed(new KeyEvent(screen, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_LEFT, KeyEvent.CHAR_UNDEFINED));
      call(0xff7e);
      assertEquals(1, cpu.getAccumulator());
      call(0xffe4);
      assertEquals('Q', cpu.getAccumulator());
      call(0xffe4);
      assertEquals(0x9d, cpu.getAccumulator());
      assertEquals(0x80, cpu.getStatus() & 0x83);
      call(0xffe4);
      assertEquals(0, cpu.getAccumulator());
      assertEquals(2, cpu.getStatus() & 0x83);
      cpu.enqueueKey('X');
      keyboard.keyPressed(new KeyEvent(screen, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_ESCAPE, (char) 27));
      call(0xffe1);
      assertEquals(2, cpu.getStatus() & 2);
      keyboard.focusLost(null);
      call(0xffe1);
      assertEquals(0, cpu.getStatus() & 2);
      call(0xff7e);
      assertEquals(0, cpu.getAccumulator());
   }

   @Test
   void chrinWaitsForReturnWithoutConsumingTheCallOrSubsequentKeys() {
      cpu.enableCbmKernal();
      cpu.setProgramCounter(0x2000);
      ram[0x2000] = 0x20;
      ram[0x2001] = (byte) 0xcf;
      ram[0x2002] = -1;
      ram[0x2003] = (byte) 0xea;
      cpu.enqueueKey('A');
      var wait = cpu.runUntilStop(10);
      assertEquals(InProcess6502Runtime.StopReason.WAITING_FOR_INPUT, wait.stopReason());
      assertEquals(1, wait.executedInstructions());
      assertEquals(0xffcf, cpu.getProgramCounter());
      assertEquals(0xfd, cpu.getStackPointer());
      cpu.enqueueKey(0x14);
      cpu.enqueueKey('B');
      cpu.enqueueKey(0x0d);
      cpu.enqueueKey('C');
      cpu.step();
      assertEquals('B', cpu.getAccumulator());
      assertEquals(0x2003, cpu.getProgramCounter());
      call(0xffcf);
      assertEquals(0x0d, cpu.getAccumulator());
      call(0xffe4);
      assertEquals('C', cpu.getAccumulator());
   }

   @Test
   void virtualClockUsesLowMiddleHighRegistersAndRollsOver() {
      cpu.enableCbmKernal();
      int last = 24 * 60 * 60 * 60 - 1;
      cpu.setAccumulator(last);
      cpu.setX(last >>> 8);
      cpu.setY(last >>> 16);
      call(0xffdb);
      call(0xffde);
      assertEquals(last, clock());
      ram[0x3000] = 0x4c;
      ram[0x3001] = 0;
      ram[0x3002] = 0x30;
      cpu.setProgramCounter(0x3000);
      cpu.runUntilStop(5556); // 16668 CPU cycles
      call(0xffde);
      assertEquals(0, clock());
      cpu.setProgramCounter(0x3000);
      cpu.runUntilStop(5556);
      call(0xffde);
      assertEquals(1, clock());
   }

   private int clock() {
      return cpu.getAccumulator() | cpu.getX() << 8 | cpu.getY() << 16;
   }
}
