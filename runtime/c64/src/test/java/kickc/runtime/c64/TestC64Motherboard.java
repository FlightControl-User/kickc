package kickc.runtime.c64;

import kickc.ic.C64Cia;
import kickc.ic.C64Palette;
import kickc.ic.IcModules;
import kickc.runtime.C64ScreenViewer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TestC64Motherboard {
   private final InProcessC64Runtime machine = new InProcessC64Runtime(roms());

   private static C64Roms roms() {
      byte[] basic = new byte[8192];
      byte[] kernal = new byte[8192];
      byte[] chargen = new byte[4096];
      basic[0x456] = (byte) 0xba;
      kernal[0xabc] = (byte) 0xec;
      chargen[0x20] = (byte) 0xc0;
      chargen[8] = (byte) 0x80;
      kernal[0x1ffd] = (byte) 0xe0; // reset vector $e000
      byte[] program = {(byte) 0xa9, 0x4f, (byte) 0x8d, (byte) 0xf8, (byte) 0xd7}; // LDA #$4f / STA $d7f8
      System.arraycopy(program, 0, kernal, 0, program.length);
      return new C64Roms(basic, kernal, chargen);
   }

   @Test
   void machineWiresTheSelectedSocketsAndRetainsThemAcrossForks() {
      var installed = C64Chips.pal(IcModules.discover());
      assertEquals("mos6510", installed.cpu().id());
      var second = new C64Cia.Module() {
         int count;
         @Override public String id() { return "second"; }
         @Override public C64Cia create(int clockHz, int mainsHz) {
            count++;
            return installed.cia2().create(clockHz, mainsHz);
         }
      };
      var selected = new C64Chips(installed.cpu(), installed.vic(), installed.cia1(),
            second, installed.sid(), installed.pla());
      var board = new InProcessC64Runtime(roms(), selected);
      assertSame(installed.cpu(), board.getCpu());
      assertNotSame(board.cia1(), board.cia2());
      assertEquals(1, second.count);
      var copy = board.fork();
      assertEquals(2, second.count);
      assertNotSame(board.cia2(), copy.cia2());
      assertNotSame(board.sid(), copy.sid());
      assertNotSame(board.vic(), copy.vic());
   }

   @Test
   void plaSelectsAllEightConfigurationsAndWritesThroughRom() {
      machine.write(0, 7);
      machine.write(1, 7);
      machine.write(0xa456, 0x11);
      machine.write(0xeabc, 0x33);
      machine.write(0xd020, 5);
      machine.write(1, 3);
      machine.write(0xd020, 0x22);

      // CPU reads at BASIC, I/O and KERNAL, indexed by CHAREN/HIRAM/LORAM.
      int[][] expected = {
            {0x11, 0x22, 0x33},
            {0x11, 0xc0, 0x33},
            {0x11, 0xc0, 0xec},
            {0xba, 0xc0, 0xec},
            {0x11, 0x22, 0x33},
            {0x11, 0xf5, 0x33},
            {0x11, 0xf5, 0xec},
            {0xba, 0xf5, 0xec}
      };
      for(int port = 0; port < expected.length; port++) {
         machine.write(1, port);
         assertEquals(expected[port][0], machine.read(0xa456), "BASIC, port " + port);
         assertEquals(expected[port][1], machine.read(0xd020), "I/O, port " + port);
         assertEquals(expected[port][2], machine.read(0xeabc), "KERNAL, port " + port);
      }
   }

   @Test
   void processorPortUsesExternalInputsUntilOutputIsEnabled() {
      machine.write(1, 0);
      assertEquals(0x17, machine.read(1));
      machine.setTapeSense(true);
      assertEquals(7, machine.read(1));
      machine.write(0, 0x17);
      assertEquals(0, machine.read(1));
      machine.write(1, 0x10);
      assertEquals(0x10, machine.read(1));
      assertEquals(0, machine.read(0xeabc));
      machine.resetFromVector();
      assertEquals(0, machine.read(0));
      assertEquals(7, machine.read(1) & 7);
      assertEquals(0xe000, machine.getProgramCounter());
   }

   @Test
   void vicUsesInvertedCia2BankAndSeesCharacterRomOnlyInBanksZeroAndTwo() {
      machine.write(0xdd02, 3);
      machine.write(0, 7);
      for(int bank = 0; bank < 4; bank++) {
         machine.write(1, 7);
         machine.write(0xdd00, 3 - bank);
         machine.write(1, 0); // CPU sees physical RAM throughout the bank
         machine.write(bank * 0x4000 + 0x400, 0x40 + bank);
         machine.write(bank * 0x4000 + 0x1020, 0x50 + bank);
         assertEquals(0x40 + bank, machine.videoRead(0x400));
         assertEquals((bank & 1) == 0 ? 0xc0 : 0x50 + bank, machine.videoRead(0x1020));
         assertEquals(0x50 + bank, machine.read(bank * 0x4000 + 0x1020));
      }
   }

   @Test
   void mirroredVicAndCiaRegistersAndSeparateFourBitColorRam() {
      machine.write(0xd3e0, 0x89);
      assertEquals(0xf9, machine.peek(0xd020));
      machine.write(0xdcf2, 0x53);
      machine.write(0xdd32, 0x18);
      assertEquals(0x53, machine.read(0xdc02));
      assertEquals(0x18, machine.read(0xdd02));

      machine.write(0x400, 1);
      machine.write(0xd800, 0xab);
      machine.write(0xdbff, 0x34);
      machine.write(0xd011, 0x1b);
      machine.write(0xd016, 8);
      machine.write(0xd018, 0x14);
      assertEquals(0xfb, machine.read(0xd800));
      assertEquals(0xf4, machine.read(0xdbff));
      machine.write(0, 7);
      machine.write(1, 0);
      machine.write(0xd800, 0x38);
      assertEquals(0x38, machine.read(0xd800));
      assertEquals(C64Palette.get(11).getRGB(), machine.vic().snapshot().getRGB(
            C64ScreenViewer.BORDER_LEFT, C64ScreenViewer.BORDER_TOP));
      machine.write(1, 7);
      assertEquals(0xfb, machine.read(0xd800));
   }

   @Test
   void resetVectorExecutesKernalRomAndStoreReachesMirroredSid() {
      assertEquals(0xe000, machine.getProgramCounter());
      machine.step();
      machine.step();
      assertEquals(0xe005, machine.getProgramCounter());
      assertEquals(0x4f, machine.peek(0xd418));
      assertEquals(0x4f, machine.sid().peek(0x18));
      assertEquals(0, machine.getMemory()[0xd7f8]);
   }

   @Test
   void keyboardScansInBothDirectionsAndSharesCia1WithJoysticks() {
      machine.setKey(1, 2, true);
      machine.write(0xdc02, 0xff);
      machine.write(0xdc00, 0xfd);
      assertEquals(0xfb, machine.read(0xdc01));
      machine.write(0xdc02, 0);
      machine.write(0xdc03, 0xff);
      machine.write(0xdc01, 0xfb);
      assertEquals(0xfd, machine.read(0xdc00));
      machine.write(0xdc03, 0);
      machine.setJoystick(1, 0x14);
      machine.setJoystick(2, 1);
      assertEquals(0xeb, machine.read(0xdc01));
      assertEquals(0xfc, machine.read(0xdc00)); // grounded row 2 also grounds column 1
      machine.setKey(1, 2, false);
      assertEquals(0xfe, machine.read(0xdc00));
      machine.setJoystick(1, 0);
      assertEquals(0xff, machine.read(0xdc01));
   }
}
