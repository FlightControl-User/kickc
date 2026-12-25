package kickc.ic.mmu;

import kickc.ic.C128Mmu;
import kickc.ic.C128Mmu.Mapping;
import kickc.ic.IcModules;
import org.junit.jupiter.api.Test;

import static kickc.ic.C128Mmu.Target.*;
import static org.junit.jupiter.api.Assertions.*;

class TestMos8722Z80 {
   private final C128Mmu.Module module = IcModules.discover().require(C128Mmu.Module.class, "mos8722");
   private final C128Mmu mmu = module.create();

   @Test
   void bootCanCopyThe8502TrampolineAndHandOffThroughAnOutInstruction() {
      assertTrue(mmu.z80Selected());
      assertEquals(new Mapping(KERNAL, 0xd000), mmu.z80Memory(0, false));
      assertEquals(new Mapping(MMU, 0xff00), mmu.z80Memory(0xff00, true));
      mmu.write(0xff00, 0x3e);
      assertEquals(new Mapping(KERNAL, 0xd03b), mmu.z80Memory(0x003b, false));
      assertEquals(new Mapping(IO, 0xd02f), mmu.z80Port(0xd02f, true));
      assertEquals(new Mapping(IO, 0xdc01), mmu.z80Port(0xdc01, false));
      mmu.write(0xd500, 0x3f);
      assertEquals(new Mapping(KERNAL, 0xdd1a), mmu.z80Memory(0x0d1a, false));
      assertEquals(new Mapping(RAM, 0x1100), mmu.z80Memory(0x1100, true));
      assertEquals(new Mapping(RAM, 0xfffc), mmu.z80Memory(0xfffc, true));
      assertEquals(new Mapping(RAM, 0xffe0), mmu.z80Memory(0xffe0, false));

      mmu.write(0xff00, 0x3e);
      assertEquals(new Mapping(RAM, 0xd505), mmu.z80Memory(0xd505, true));
      var handoff = mmu.z80Port(0xd505, true);
      assertEquals(new Mapping(MMU, 0xd505), handoff);
      mmu.write(handoff.address(), 0xb1);
      assertFalse(mmu.z80Selected());
      assertEquals(RAM, mmu.cpu(0xfffc, false));
      mmu.write(0xff00, 0);
      assertEquals(KERNAL, mmu.cpu(0xfffc, false));
      mmu.write(0xd505, 0xb0);
      assertTrue(mmu.z80Selected());
      mmu.write(0xd505, 0xb1);
      mmu.reset();
      assertTrue(mmu.z80Selected());
      assertEquals(0, mmu.read(0xff00));
   }

   @Test
   void bankZeroPortsAndWritesReachTheRamUnderTheBios() {
      mmu.write(0xd507, 0x20);
      mmu.write(0xd509, 0x21);
      mmu.write(0xff00, 0x3f);
      for(int address : new int[]{0, 1, 0xff, 0x100, 0x200, 0xfff}) {
         var ram = new Mapping(RAM, 0xd000 + address);
         assertEquals(new Mapping(KERNAL, 0xd000 + address), mmu.z80Memory(address, false));
         assertEquals(ram, mmu.z80Memory(address, true));
         assertEquals(ram, mmu.z80Port(address, false));
         assertEquals(ram, mmu.z80Port(address, true));
         assertEquals(ram, mmu.z80Memory(ram.address(), false));
      }
      assertEquals(new Mapping(RAM, 0x2000), mmu.z80Memory(0x2000, false));
      assertEquals(new Mapping(RAM, 0x2100), mmu.z80Memory(0x2100, false));
      assertEquals(0, mmu.ramAddress(0x2000)); // 8502 page swapping remains active.
   }

   @Test
   void bankOneUsesPagePointersCommonRamAndTheConfigurationStrobes() {
      mmu.write(0xd501, 0x7f);
      mmu.write(0xd502, 0x3e);
      mmu.write(0xd506, 0x0b);
      mmu.write(0xd508, 1);
      mmu.write(0xd507, 0);
      mmu.write(0xd50a, 1);
      mmu.write(0xd509, 1);
      mmu.write(0xff01, 0);
      for(int address : new int[]{0, 1, 0x100, 0xfff, 0x1000, 0x13ff, 0xbfff}) {
         var ram = new Mapping(RAM, 0x10000 + address);
         assertEquals(ram, mmu.z80Memory(address, false));
         assertEquals(ram, mmu.z80Memory(address, true));
         assertEquals(ram, mmu.z80Port(address, false));
      }
      for(int address : new int[]{0xc000, 0xd000, 0xd505, 0xff05, 0xffff})
         assertEquals(new Mapping(RAM, address), mmu.z80Memory(address, false));
      for(int address = 0xff00; address <= 0xff04; address++) {
         assertEquals(new Mapping(MMU, address), mmu.z80Memory(address, false));
         assertEquals(new Mapping(MMU, address), mmu.z80Memory(address, true));
      }
      mmu.write(0xff02, 0);
      assertEquals(new Mapping(KERNAL, 0xd000), mmu.z80Memory(0, false));
   }

   @Test
   void colorRamHasALowMemoryWindowAndDevicesUseFullPortAddresses() {
      for(int bank : new int[]{0, 0x40}) {
         mmu.write(0xff00, bank);
         for(int address : new int[]{0x1000, 0x13ff}) {
            var color = new Mapping(IO, 0xd800 + address - 0x1000);
            assertEquals(color, mmu.z80Memory(address, false));
            assertEquals(color, mmu.z80Memory(address, true));
            assertEquals(color, mmu.z80Port(address, false));
            assertEquals(color, mmu.z80Port(color.address(), true));
         }
         int base = bank << 10;
         assertEquals(new Mapping(RAM, base + 0x1400), mmu.z80Memory(0x1400, false));
         assertEquals(new Mapping(BASIC, 0x8000), mmu.z80Memory(0x8000, false));
         assertEquals(new Mapping(RAM, base + 0x8000), mmu.z80Memory(0x8000, true));
         assertEquals(new Mapping(MMU, 0xd500), mmu.z80Port(0xd500, true));
         mmu.write(0xff00, bank | 1);
         assertEquals(new Mapping(RAM, base + 0x1000), mmu.z80Memory(0x1000, false));
         assertEquals(new Mapping(RAM, base + 0xd600), mmu.z80Memory(0xd600, false));
         assertEquals(new Mapping(IO, 0xd600), mmu.z80Port(0xd600, false));
         assertEquals(new Mapping(IO, 0xd601), mmu.z80Port(0xd601, true));
         assertNotEquals(MMU, mmu.z80Port(0xd505, true).target());
      }
   }
}
