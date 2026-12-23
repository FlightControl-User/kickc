package dk.camelot64.kickc.runtime;

import org.junit.jupiter.api.Test;

import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestC64Checkpoint {
   private final InProcessC64Runtime machine;

   TestC64Checkpoint() {
      byte[] kernal = new byte[8192];
      kernal[0x1ffd] = 8;
      kernal[0x1fff] = 9;
      kernal[0x1ffb] = 10;
      machine = new InProcessC64Runtime(new C64Roms(new byte[8192], kernal, new byte[4096]));
      code(0x0800, 0x58, 0xe6, 0x20, 0x4c, 1, 8); // CLI / INC $20 / JMP $0801
      code(0x0900, 0xad, 0x0d, 0xdc, 0x40);        // LDA $dc0d / RTI
      code(0x0a00, 0xe6, 0x21, 0x40);             // INC $21 / RTI
   }

   private void code(int address, int... values) {
      for(int value : values) machine.write(address++, value);
   }

   private static int[] pixels(InProcessC64Runtime runtime) {
      return ((DataBufferInt) runtime.vic().image().getRaster().getDataBuffer()).getData();
   }

   @Test
   void forkIsolatesProcessorPortMatrixMemoryAndAudio() {
      machine.write(0, 7);
      machine.write(1, 0x27);
      machine.setTapeSense(true);
      machine.setJoystick(1, 1);
      machine.setJoystick(2, 8);
      machine.setKey(1, 2, true);
      machine.write(0xdc02, 0xff);
      machine.write(0xdc00, 0xfd);
      machine.write(0xd800, 13);
      machine.write(0xe123, 42);
      List<Integer> audio = new ArrayList<>();
      machine.sid().audio(audio::add);
      var fork = machine.fork();
      assertNotSame(machine.getMemory(), fork.getMemory());
      assertNotSame(pixels(machine), pixels(fork));
      machine.write(1, 0);
      machine.setTapeSense(false);
      machine.setKey(1, 2, false);
      machine.setJoystick(1, 0);
      machine.setJoystick(2, 0);
      machine.write(0xe123, 0);
      assertEquals(7, fork.peek(1));
      fork.write(0, 0x27);
      assertEquals(0x27, fork.peek(1));
      assertEquals(0xf5, fork.peek(0xdc00));
      assertEquals(0xfa, fork.peek(0xdc01));
      assertEquals(0xfd, fork.peek(0xd800));
      fork.write(0xd800, 2);
      fork.write(1, 0);
      assertEquals(2, fork.colorRead(0));
      assertEquals(42, fork.peek(0xe123));
      machine.write(1, 7);
      assertEquals(0xfd, machine.peek(0xd800));
      fork.advance(100);
      assertTrue(audio.isEmpty());
      machine.advance(100);
      assertFalse(audio.isEmpty());
   }

   @Test
   void restoreReplaysActiveRasterSpritesInterruptsAndFilteredAudio() {
      machine.write(0xd011, 0x9b);
      machine.write(0xd012, 8);
      machine.write(0xd016, 8);
      machine.write(0xd018, 0x18);
      machine.write(0xd020, 2);
      machine.write(0xd021, 5);
      machine.write(0xd800, 4);
      code(0x2000, 0xaa, 0x88, 0xaa, 0x33, 0xff, 0xcc, 0x44, 0x22);
      code(0xd000, 180, 54);
      machine.write(0xd015, 1);
      machine.write(0xd017, 1);
      machine.write(0xd027, 7);
      machine.write(0x07f8, 0xc0);
      Arrays.fill(machine.getMemory(), 0x3000, 0x303f, (byte)0xf0);
      code(0xd400, 0x80, 0x24, 0, 0, 0x21, 0, 0xa0);
      code(0xd40e, 0xf0, 0x44, 0, 0, 0x81, 0, 0x80);
      code(0xd415, 7, 34, 0x55, 0x1f);
      code(0xdc04, 151, 0);
      code(0xdc0d, 0x81, 0x11);
      machine.setRestorePressed(true);
      while(machine.getCycles() < 64 * 63 + 24) machine.step();
      assertTrue(machine.irqCount() > 0);
      assertEquals(1, machine.nmiCount());
      assertEquals(0x108, machine.vic().rasterCompare());
      assertEquals(1, machine.cia1().interruptMask());
      assertEquals(0x81, machine.sid().register(0xd412));
      assertEquals(machine.peek(0xd41b), machine.sid().oscillator(2) >>> 4);
      assertEquals(machine.peek(0xd41c), machine.sid().envelope(2));
      var checkpoint = machine.fork();
      var image = machine.vic().image();
      var memory = machine.getMemory();
      List<Integer> samples = new ArrayList<>();
      machine.sid().audio(samples::add);
      for(int i = 0; i < 600; i++) machine.step();
      var expected = machine.fork();
      assertFalse(Arrays.equals(pixels(expected), pixels(checkpoint)));
      assertTrue(samples.stream().distinct().count() > 1);
      List<Integer> expectedSamples = List.copyOf(samples);

      machine.setRestorePressed(false);
      machine.resetFromVector();
      samples.clear();
      machine.restore(checkpoint);
      assertSame(image, machine.vic().image());
      assertSame(memory, machine.getMemory());
      assertTrue(machine.restorePressed());
      assertTrue(machine.nmi());
      assertArrayEquals(pixels(checkpoint), pixels(machine));
      for(int i = 0; i < 600; i++) machine.step();
      assertEquals(expectedSamples, samples);
      assertArrayEquals(pixels(expected), pixels(machine));
      assertArrayEquals(expected.getMemory(), machine.getMemory());
      assertEquals(expected.getCycles(), machine.getCycles());
      assertEquals(expected.vic().cycle(), machine.vic().cycle());
      assertEquals(expected.nmiCount(), machine.nmiCount());
      assertEquals(expected.irqCount(), machine.irqCount());
      assertEquals(expected.getProgramCounter(), machine.getProgramCounter());
      for(int address = 0xd000; address < 0xde00; address++)
         assertEquals(expected.peek(address), machine.peek(address));
   }

   @Test
   void reusedCheckpointPreservesPendingEdgesSerialAndLatchedTime() {
      var checkpoint = machine.fork();
      machine.write(0xdc0e, 0x80);
      machine.write(0xdc08, 7);
      machine.read(0xdc0b);
      machine.advance(98000);
      code(0xdd04, 3, 0);
      code(0xdd0d, 0x88, 0x41);
      machine.write(0xdd0c, 0x85);
      machine.advance(28); // Seven half-bits into a serial transfer
      machine.cia1().setFlag(false);
      machine.write(0xdc0d, 0x90);
      assertTrue(machine.irq());
      checkpoint.restore(machine);
      machine.resetFromVector();
      machine.restore(checkpoint);
      assertTrue(machine.irq());
      assertEquals(0x90, machine.read(0xdc0d));
      assertFalse(machine.irq());
      machine.advance(35);
      assertFalse(machine.nmi());
      machine.advance(1);
      assertTrue(machine.nmi());
      checkpoint.restore(machine);
      machine.step();
      machine.restore(checkpoint);
      assertEquals(0, machine.nmiCount());
      machine.step();
      assertEquals(1, machine.nmiCount());
      machine.advance(500);
      assertEquals(7, machine.read(0xdc08));
      assertEquals(8, machine.read(0xdc08));
   }
}
