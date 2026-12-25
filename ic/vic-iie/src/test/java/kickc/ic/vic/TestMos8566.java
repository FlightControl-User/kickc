package kickc.ic.vic;

import kickc.ic.C64Palette;
import kickc.ic.C64VicII;
import kickc.ic.IcModules;
import org.junit.jupiter.api.Test;

import static kickc.ic.C64VicII.*;
import static org.junit.jupiter.api.Assertions.*;

class TestMos8566 {
   private static final C64VicII.Module MODULE = IcModules.discover().require(C64VicII.Module.class, "mos8566");
   private int reads;
   private final C64VicII vic = MODULE.create(a -> { reads++; return 0; }, a -> { reads++; return 1; });

   @Test
   void extendedRegistersAreMirroredAndSurviveCheckpoints() {
      assertEquals("mos8566", MODULE.id());
      vic.write(0xd02f, 5);
      vic.write(0xd070, 0x83);
      assertEquals(0xfd, vic.read(0xd06f));
      assertEquals(0xff, vic.read(0xd030));
      var copy = MODULE.create(a -> 0, a -> 0);
      copy.copyStateFrom(vic);
      vic.reset();
      assertEquals(0xff, vic.peek(0x2f));
      assertEquals(0xfc, vic.peek(0x30));
      assertEquals(0xfd, copy.peek(0x2f));
      assertEquals(0xff, copy.peek(0x30));
   }

   @Test
   void fastClockReleasesTheBusButRasterAndIrqsContinue() {
      vic.write(0xd011, 0x1b);
      vic.write(0xd012, 51);
      vic.write(0xd01a, 1);
      vic.write(0xd030, 1);
      for(int i = 0; i < 52 * CYCLES_PER_LINE; i++) {
         assertFalse(vic.tick());
         assertFalse(vic.baLow());
      }
      assertEquals(0, reads);
      assertEquals(51, vic.read(0xd012));
      assertTrue(vic.irq());

      vic.write(0xd030, 0);
      int stolen = 0;
      for(int i = 0; i < 8 * CYCLES_PER_LINE; i++)
         if(vic.tick()) stolen++;
      assertTrue(reads > 0);
      assertEquals(40, stolen);
   }

   @Test
   void blankingChangesOnTheNextEightDotsWithoutDelayingTheBeam() {
      vic.write(0xd011, 0x1b);
      vic.write(0xd016, 8);
      vic.write(0xd020, 14);
      vic.write(0xd021, 6);
      for(int i = 0; i < 51 * CYCLES_PER_LINE + 18; i++) vic.tick();
      for(int mode : new int[]{1, 0, 2, 0}) {
         vic.write(0xd030, mode);
         vic.tick();
      }
      assertEquals(23, vic.cycle());
      // The $ff fetched in FAST still shifts out after blanking ends.
      // Its first four foreground dots are visible before TEST blanks the next group.
      int[] colors = {14, 14, 6, 1, 14, 14, 6, 6};
      for(int dot = 0; dot < 32; dot++)
         assertEquals(C64Palette.get(colors[dot / 4]).getRGB(),
               vic.image().getRGB(BORDER_LEFT + 12 + dot, BORDER_TOP));
   }

   @Test
   void snapshotReflectsBlankingAndReturnToFortyColumns() {
      vic.write(0xd011, 0x1b);
      vic.write(0xd016, 8);
      vic.write(0xd020, 14);
      vic.write(0xd021, 6);
      for(int mode : new int[]{1, 2, 0}) {
         vic.write(0xd030, mode);
         assertEquals(C64Palette.get(mode == 0 ? 6 : 14).getRGB(),
               vic.snapshot().getRGB(BORDER_LEFT + 16, BORDER_TOP + 16));
      }
      assertEquals(0, vic.frames());
   }
}
