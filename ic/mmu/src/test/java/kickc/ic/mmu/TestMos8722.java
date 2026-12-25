package kickc.ic.mmu;

import kickc.ic.C128Mmu;
import kickc.ic.IcModules;
import org.junit.jupiter.api.Test;

import static kickc.ic.C128Mmu.Target.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TestMos8722 {
   private final C128Mmu.Module module = IcModules.discover().require(C128Mmu.Module.class, "mos8722");
   private final C128Mmu mmu = module.create();

   @Test
   void configurationSelectsEachRomRegionAndIoIndependently() {
      C128Mmu.Target[] middle = {BASIC, INTERNAL, EXTERNAL, RAM};
      C128Mmu.Target[] high = {KERNAL, INTERNAL, EXTERNAL, RAM};
      C128Mmu.Target[] underIo = {CHARGEN, INTERNAL, EXTERNAL, RAM};
      for(int cr = 0; cr < 256; cr++) {
         mmu.write(0xff00, cr);
         assertEquals(cr, mmu.read(0xd500));
         assertEquals(RAM, mmu.cpu(0x3fff, false));
         assertEquals((cr & 2) == 0 ? BASIC : RAM, mmu.cpu(0x4000, false));
         assertEquals(middle[(cr >> 2) & 3], mmu.cpu(0x8000, false));
         int hi = (cr >> 4) & 3;
         for(int address : new int[]{0xc000, 0xcfff, 0xe000, 0xfeff, 0xff05, 0xffff})
            assertEquals(high[hi], mmu.cpu(address, false));
         for(int address : new int[]{0x7fff, 0xbfff, 0xc000, 0xfffe})
            assertEquals(RAM, mmu.cpu(address, true));
         boolean io = (cr & 1) == 0;
         for(int address : new int[]{0xd000, 0xd50c, 0xd600, 0xdfff}) {
            assertEquals(io ? IO : underIo[hi], mmu.cpu(address, false));
            assertEquals(io ? IO : RAM, mmu.cpu(address, true));
         }
         for(int address = 0xd500; address <= 0xd50b; address++) {
            assertEquals(io ? MMU : underIo[hi], mmu.cpu(address, false));
            assertEquals(io ? MMU : RAM, mmu.cpu(address, true));
         }
      }
   }

   @Test
   void loadStrobesRemainVisibleWithIoDisabled() {
      for(int i = 1; i <= 4; i++) mmu.write(0xd500 + i, 0x40 * (i - 1) + 0x3f);
      assertEquals(0, mmu.read(0xff00));
      mmu.write(0xd500, 1);
      for(int i = 1; i <= 4; i++) {
         assertEquals(MMU, mmu.cpu(0xff00 + i, true));
         assertEquals(MMU, mmu.cpu(0xff00 + i, false));
         mmu.write(0xff00 + i, 0);
         assertEquals(MMU, mmu.cpu(0xff00, false));
         assertEquals(MMU, mmu.cpu(0xff00, true));
         assertEquals(0x40 * (i - 1) + 0x3f, mmu.read(0xff00));
         assertEquals(mmu.read(0xff00), mmu.read(0xff00 + i));
         assertEquals((i & 1) == 0 ? 0x18000 : 0x8000, mmu.ramAddress(0x8000));
      }
   }

   @Test
   void commonWindowsOnlyAffectCpuAndLeaveVicBankIndependent() {
      mmu.write(0xff00, 0x7f);
      assertEquals(0, mmu.vicBank());
      int[] sizes = {1024, 4096, 8192, 16384};
      for(int rcr = 0; rcr < 16; rcr++) {
         mmu.write(0xd506, rcr | 0x40);
         assertEquals(1, mmu.vicBank());
         int boundary = sizes[rcr & 3];
         assertEquals(((rcr & 4) == 0 ? 0x10000 : 0) + boundary - 1, mmu.ramAddress(boundary - 1));
         assertEquals(0x10000 + boundary, mmu.ramAddress(boundary));
         assertEquals(0x1ffff - boundary, mmu.ramAddress(0xffff - boundary));
         assertEquals(((rcr & 8) == 0 ? 0x20000 : 0x10000) - boundary, mmu.ramAddress(0x10000 - boundary));
      }
      mmu.write(0xff00, 0);
      assertEquals(1, mmu.vicBank());
      assertEquals(0x4567, mmu.ramAddress(0x4567));
   }

   @Test
   void pagePointersCommitOnLowByteAndOnlySwapVisibleRam() {
      mmu.write(0xd508, 1);
      assertEquals(0x0042, mmu.ramAddress(0x0042));
      mmu.write(0xd507, 0x20);
      assertEquals(0x12042, mmu.ramAddress(0x0042));
      assertEquals(0x2042, mmu.ramAddress(0x2042));
      mmu.write(0xff00, 0x40);
      assertEquals(0x10042, mmu.ramAddress(0x2042));
      mmu.write(0xd506, 4);
      assertEquals(0x2042, mmu.ramAddress(0x0042));
      mmu.write(0xff00, 0);
      mmu.write(0xd509, 0x80);
      assertEquals(0x80ff, mmu.ramAddress(0x01ff));
      assertEquals(BASIC, mmu.cpu(0x80ff, false));
      assertEquals(0x80ff, mmu.ramAddress(0x80ff));
      mmu.write(0xff00, 0x0e);
      assertEquals(0x01ff, mmu.ramAddress(0x80ff));
   }

   @Test
   void checkpointsPreserveBothPendingBankLatchesAndTheDisplayKey() {
      mmu.set80Columns(true);
      mmu.write(0xd505, 0xb1);
      mmu.write(0xd508, 1);
      mmu.write(0xd50a, 1);
      C128Mmu copy = module.create();
      copy.copyStateFrom(mmu);
      copy.write(0xd507, 0x50);
      copy.write(0xd509, 0x60);
      assertEquals(0x150ff, copy.ramAddress(0xff));
      assertEquals(0x160ff, copy.ramAddress(0x1ff));
      assertEquals(0xff, mmu.ramAddress(0xff));
      assertEquals(0x1ff, mmu.ramAddress(0x1ff));
      assertEquals(0x31, copy.read(0xd505));
      mmu.set80Columns(false);
      assertEquals(0xb1, mmu.read(0xd505));
      copy.reset();
      assertEquals(0x30, copy.read(0xd505));
      assertEquals(0x1ff, copy.ramAddress(0x1ff));
      copy.write(0xd50b, 0xff);
      assertEquals(0x20, copy.read(0xd50b));
   }
}
