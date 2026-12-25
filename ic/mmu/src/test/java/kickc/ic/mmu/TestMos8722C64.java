package kickc.ic.mmu;

import kickc.ic.C128Mmu;
import kickc.ic.C128Mmu.Mapping;
import kickc.ic.IcModules;
import org.junit.jupiter.api.Test;

import static kickc.ic.C128Mmu.Target.*;
import static org.junit.jupiter.api.Assertions.*;

class TestMos8722C64 {
   private final C128Mmu.Module module = IcModules.discover().require(C128Mmu.Module.class, "mos8722");
   private final C128Mmu mmu = module.create();

   @Test
   void commodoreKeyBootHandsOffDirectlyFromZ80BiosToC64Pla() {
      assertFalse(mmu.c64Mode());
      assertTrue(mmu.z80Selected());
      assertEquals(new Mapping(KERNAL, 0xd000), mmu.z80Memory(0, false));
      mmu.write(0xff00, 0x3e);
      var port = mmu.z80Port(0xd505, true);
      assertEquals(new Mapping(MMU, 0xd505), port);
      mmu.write(port.address(), 0xb0);
      assertFalse(mmu.c64Mode());
      // The Z80 BIOS writes $F1 when the Commodore key is held during the CIA1 scan.
      mmu.write(port.address(), 0xf1);
      assertTrue(mmu.c64Mode());
      assertFalse(mmu.z80Selected());
      for(boolean write : new boolean[]{true, false}) {
         for(int address = 0xff00; address <= 0xff04; address++) {
            assertEquals(RAM, mmu.cpu(address, write));
            assertEquals(new Mapping(RAM, address), mmu.z80Memory(address, write));
         }
         for(int address = 0xd500; address <= 0xd50b; address++) {
            assertEquals(RAM, mmu.cpu(address, write));
            assertEquals(new Mapping(RAM, address), mmu.z80Memory(address, write));
            assertNotEquals(MMU, mmu.z80Port(address, write).target());
         }
      }
   }

   @Test
   void go64FreezesBothRegisterWindowsUntilResetAndCopiesTheLatch() {
      mmu.set80Columns(true);
      mmu.write(0xd505, 0xb1);
      mmu.write(0xd500, 0x7e);
      mmu.write(0xd506, 0x40);
      assertEquals(MMU, mmu.cpu(0xd505, true));
      mmu.write(0xd505, 0xf7);
      mmu.write(0xd505, 0xb0);
      mmu.write(0xd506, 0);
      mmu.write(0xff00, 0);
      mmu.write(0xff01, 0);
      assertTrue(mmu.c64Mode());
      assertFalse(mmu.z80Selected());
      assertEquals(1, mmu.vicBank());
      for(int address : new int[]{0x80, 0x1ff, 0x8000, 0xd505, 0xff00})
         assertEquals(0x10000 + address, mmu.ramAddress(address));

      var saved = module.create();
      saved.copyStateFrom(mmu);
      mmu.reset();
      assertFalse(mmu.c64Mode());
      assertTrue(mmu.z80Selected());
      assertEquals(0x30, mmu.read(0xd505)); // The mechanical 40/80 key is still down.
      assertEquals(MMU, mmu.cpu(0xff00, true));
      assertEquals(0, mmu.vicBank());
      assertTrue(saved.c64Mode());
      assertEquals(0x10400, saved.ramAddress(0x400));
   }

   @Test
   void commonRamAndVicBankRemainIndependentOfTheC64Pla() {
      mmu.write(0xd500, 0x4e);
      mmu.write(0xd506, 0x4e); // VIC bank 1, common 8 KiB at both ends.
      mmu.write(0xd505, 0xf1);
      assertEquals(1, mmu.vicBank());
      assertEquals(0x0100, mmu.ramAddress(0x0100));
      assertEquals(0x1fff, mmu.ramAddress(0x1fff));
      assertEquals(0x12000, mmu.ramAddress(0x2000));
      assertEquals(0x1dfff, mmu.ramAddress(0xdfff));
      assertEquals(0xe000, mmu.ramAddress(0xe000));
   }

   @Test
   void z80CanStaySelectedWithTheBiosAndNativeWindowsRemoved() {
      mmu.write(0xd505, 0xf0);
      assertTrue(mmu.c64Mode());
      assertTrue(mmu.z80Selected());
      assertEquals(new Mapping(RAM, 0), mmu.z80Memory(0, false));
      assertEquals(new Mapping(RAM, 0x1000), mmu.z80Memory(0x1000, true));
      assertEquals(new Mapping(IO, 0xd020), mmu.z80Port(0xd020, true));
      mmu.write(0xd505, 0xf1);
      assertTrue(mmu.z80Selected());
   }
}
