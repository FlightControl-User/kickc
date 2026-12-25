package kickc.runtime.c64;

import kickc.runtime.diskdrive.c1541.C1541;
import kickc.runtime.diskdrive.image.G64Image;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.image.DataBufferInt;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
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

   @Test
   void iecAttentionAndFractionalDriveClockSurviveRestore() {
      byte[] rom = new byte[16384];
      rom[0x3ffd] = (byte)0xc0;
      // INC $10 / JMP $C000, so a fork in mid-instruction must also copy drive CPU state.
      byte[] program = {(byte)0xe6, 0x10, 0x4c, 0, (byte)0xc0};
      System.arraycopy(program, 0, rom, 0, program.length);
      machine.attachDrive(new C1541(rom));
      machine.attachDrive(new C1541(rom, 11));
      machine.write(0xdd00, 0x08);
      assertEquals(0, machine.peek(0xdd00) & 0xc0); // Pull-ups drive both inverters while DDRA is zero.
      machine.write(0xdd12, 0x38); // mirrored DDRA, assert ATN
      assertEquals(0x40, machine.peek(0xdd00) & 0xc0); // immediate drive acknowledgement
      machine.idle(65);
      var checkpoint = machine.fork();
      assertNotSame(checkpoint.drive8(), machine.drive8());
      assertNotSame(checkpoint.drive(11), machine.drive(11));
      assertEquals(2, checkpoint.drives().size());
      machine.write(0xdd00, 0x10);
      assertEquals(0x80, machine.peek(0xdd00) & 0xc0);
      assertEquals(0x40, checkpoint.peek(0xdd00) & 0xc0);
      machine.idle(1000);
      long cycles = machine.drive8().getCycles();
      int count = machine.drive8().peek(0x10);
      assertEquals(7 + 1065L * 1_000_000 / machine.clockHz(), cycles);
      machine.restore(checkpoint);
      assertEquals(0x40, machine.peek(0xdd00) & 0xc0);
      machine.write(0xdd00, 0x10);
      machine.idle(1000);
      assertEquals(cycles, machine.drive8().getCycles());
      assertEquals(count, machine.drive8().peek(0x10));
      assertEquals(cycles, machine.drive(11).getCycles());
      assertEquals(count, machine.drive(11).peek(0x10));
   }

   private static int[] pixels(InProcessC64Runtime runtime) {
      return ((DataBufferInt) runtime.vic().image().getRaster().getDataBuffer()).getData();
   }

   @Test
   void conflictOnOneBackingFileDoesNotPreventFlushingTheOthers(@TempDir Path temp) throws IOException {
      byte[] rom = new byte[16384];
      rom[0x3ffd] = (byte)0xc0;
      // Start the motor, write a zero into the first sync mark and wait.
      byte[] code = HexFormat.of().parseHex("a96f8d021ca9ff8d031ca9448d001ca9ce8d0c1ca9008d011cb850fea9ee8d0c1cd0fe");
      System.arraycopy(code, 0, rom, 0, code.length);
      var disk = G64Image.blank("TEST", "KC");
      for(int unit = 8; unit <= 9; unit++) {
         Path path = temp.resolve(unit + ".g64");
         disk.create(path);
         var drive = new C1541(rom, unit);
         drive.mountWritable(disk, path);
         machine.attachDrive(drive);
      }
      machine.idle(128);
      assertTrue(machine.drive8().isDirty());
      assertTrue(machine.drive(9).isDirty());
      var other = G64Image.blank("CHANGED", "ZZ");
      other.save(temp.resolve("8.g64"));
      assertThrows(IOException.class, machine::flushDrives);
      assertTrue(other.matches(temp.resolve("8.g64")));
      assertTrue(machine.drive8().isDirty());
      assertFalse(machine.drive(9).isDirty());
      assertTrue(machine.drive(9).mountedImage().matches(temp.resolve("9.g64")));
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
      fork.idle(100);
      assertTrue(audio.isEmpty());
      machine.idle(100);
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
      machine.idle(98000);
      code(0xdd04, 3, 0);
      code(0xdd0d, 0x88, 0x41);
      machine.write(0xdd0c, 0x85);
      machine.idle(29); // Seven half-bits after the timer start delay
      machine.cia1().setFlag(false);
      machine.write(0xdc0d, 0x90);
      assertFalse(machine.irq());
      machine.idle(1); // Old 6526 asserts the pin a clock after enabling a latched source
      assertTrue(machine.irq());
      checkpoint.restore(machine);
      machine.resetFromVector();
      machine.restore(checkpoint);
      assertTrue(machine.irq());
      assertEquals(0x90, machine.read(0xdc0d));
      assertFalse(machine.irq());
      machine.idle(35); // Clock 65. Last serial bit sent, pin delay still outstanding.
      assertFalse(machine.nmi());
      machine.idle(1);
      assertTrue(machine.nmi());
      machine.step(); // CLI polls the new NMI edge before the next opcode fetch.
      checkpoint.restore(machine);
      machine.step();
      machine.restore(checkpoint);
      assertEquals(0, machine.nmiCount());
      machine.step();
      assertEquals(1, machine.nmiCount());
      machine.idle(500);
      assertEquals(7, machine.read(0xdc08));
      assertEquals(8, machine.read(0xdc08));
   }
}
