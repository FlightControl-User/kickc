package kickc.runtime.diskdrive.c1581;

import kickc.runtime.diskdrive.image.D81Image;
import kickc.runtime.diskdrive.mfm.Wd1770;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TestWd1770 {
   private static void waitFor(Wd1770 fdc, int mask, int expected) {
      for(int i = 0; i < 500_000 && (fdc.peek(0) & mask) != expected; i++) fdc.tick(true, 1);
      assertEquals(expected, fdc.peek(0) & mask);
   }

   private static Wd1770 controller(boolean writable) {
      var fdc = new Wd1770();
      fdc.reset();
      fdc.mount(D81Image.blank("TEST", "81"), writable);
      fdc.write(3, 5);
      fdc.write(0, 0x12); // SEEK, 2 ms per step
      assertTrue(fdc.diskChanged());
      for(int i = 0; i < 19_999; i++) fdc.tick(true, 1);
      assertEquals(1, fdc.peek(0) & 1);
      fdc.tick(true, 1);
      assertFalse(fdc.diskChanged());
      assertEquals(5, fdc.cylinder());
      assertEquals(5, fdc.peek(1));
      fdc.write(2, 4);
      return fdc;
   }

   @Test
   void writeAndReadPhysicalSectorWithCheckpointDuringTransfer() {
      var fdc = controller(true);
      var original = fdc.image();
      fdc.write(0, 0xa0);
      waitFor(fdc, 3, 3);
      for(int i = 0; i < 512; i++) {
         fdc.write(3, i);
         for(int cycle = 0; cycle < 63; cycle++) fdc.tick(true, 1);
         assertEquals(1, fdc.peek(0) & 3);
         fdc.tick(true, 1);
      }
      assertEquals(0, fdc.peek(0) & 0x7f);
      assertNotSame(original, fdc.image());
      assertEquals(255, fdc.image().readPhysical(5, 1, 4)[511] & 255);
      fdc.write(0, 0x80);
      waitFor(fdc, 3, 3);
      var checkpoint = new Wd1770();
      checkpoint.copyStateFrom(fdc);
      for(var board : new Wd1770[]{fdc, checkpoint}) {
         for(int i = 0; i < 512; i++) {
            waitFor(board, 3, 3);
            assertEquals(i & 255, board.peek(3));
            assertEquals(i & 255, board.read(3));
         }
         waitFor(board, 0x7f, 0);
      }
   }

   @Test
   void protectedInterruptedAndLateWritesLeaveOriginalSectorIntact() {
      var protectedDrive = controller(false);
      var disk = protectedDrive.image();
      protectedDrive.write(0, 0xa0);
      waitFor(protectedDrive, 0x7f, 0x40);
      assertSame(disk, protectedDrive.image());

      var fdc = controller(true);
      disk = fdc.image();
      fdc.write(0, 0xa0);
      waitFor(fdc, 3, 3);
      fdc.write(3, 42);
      fdc.write(0, 0xd0);
      assertEquals(0, fdc.peek(0) & 1);
      assertSame(disk, fdc.image());
      fdc.write(0, 0xa0);
      waitFor(fdc, 3, 3);
      waitFor(fdc, 0x7f, 4);
      assertSame(disk, fdc.image());
      fdc.write(2, 11);
      fdc.write(0, 0x80);
      waitFor(fdc, 0x7f, 0x10);
   }
}
