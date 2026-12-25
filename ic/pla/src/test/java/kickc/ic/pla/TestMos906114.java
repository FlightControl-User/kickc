package kickc.ic.pla;

import kickc.ic.C64Pla;
import kickc.ic.IcModules;
import org.junit.jupiter.api.Test;

import static kickc.ic.C64Pla.Target.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TestMos906114 {
   private final C64Pla pla = IcModules.discover().require(C64Pla.class, "mos906114");

   @Test
   void portLinesSelectRomAndIoForReadsButOnlyIoInterceptsWrites() {
      C64Pla.Target[] pageD = {RAM, CHARGEN, CHARGEN, CHARGEN, RAM, IO, IO, IO};
      for(int pins = 0; pins < 8; pins++) {
         int port = pins | 0xf8;
         for(int address : new int[]{0xa000, 0xbfff}) {
            assertEquals(pins == 3 || pins == 7 ? BASIC : RAM, pla.cpu(address, port, false));
            assertEquals(RAM, pla.cpu(address, port, true));
         }
         for(int address : new int[]{0xd000, 0xdfff}) {
            assertEquals(pageD[pins], pla.cpu(address, port, false));
            assertEquals(pageD[pins] == IO ? IO : RAM, pla.cpu(address, port, true));
         }
         for(int address : new int[]{0xe000, 0xffff}) {
            assertEquals((pins & 2) == 0 ? RAM : KERNAL, pla.cpu(address, port, false));
            assertEquals(RAM, pla.cpu(address, port, true));
         }
         for(int address : new int[]{0, 0x9fff, 0xc000, 0xcfff})
            assertEquals(RAM, pla.cpu(address, port, false));
      }
   }

   @Test
   void vicSeesOnlyTwoCharacterRomWindows() {
      for(int address = 0; address < 0x10000; address++) {
         boolean rom = address >= 0x1000 && address < 0x2000 || address >= 0x9000 && address < 0xa000;
         assertEquals(rom ? CHARGEN : RAM, pla.vic(address));
      }
   }
}
