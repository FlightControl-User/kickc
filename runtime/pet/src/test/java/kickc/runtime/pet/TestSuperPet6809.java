package kickc.runtime.pet;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.abort;

class TestSuperPet6809 {
   private static SuperPet6809 machine() {
      var pet = new PetRoms(PetModel.SUPERPET, new byte[12288], new byte[2048], new byte[4096], new byte[4096]);
      byte[] image = new byte[0x6000];
      // $A000 LDS #$8000, ANDCC #$EF, BRA *    $A008 LDA $E844, INC <$02, RTI
      byte[] code = HexFormat.of().parseHex("10ce80001cef20feb6e8440c023b");
      System.arraycopy(code, 0, image, 0, code.length);
      image[0x5ffe] = image[0x5ff8] = (byte)0xa0;
      image[0x5ff9] = 8;
      return new SuperPet6809(new WaterlooRoms(pet, image));
   }

   @Test
   void viaTimerInterruptUses6809StackAndVector() {
      var machine = machine();
      assertEquals(0xa000, machine.cpu().pc());
      long heldCycles = machine.board().getCycles();
      machine.step(); // LDS
      machine.step(); // ANDCC
      machine.write(0xe84e, 0xc0); // enable VIA timer 1 interrupt
      machine.write(0xe844, 1);
      machine.write(0xe845, 0);
      for(int i = 0; i < 10 && !machine.board().irq(); i++) machine.step();
      assertTrue(machine.board().irq());
      machine.peek(0xe844);
      assertTrue(machine.board().irq(), "Inspection must leave the IRQ pending");
      machine.step();
      assertEquals(1, machine.interrupts());
      assertEquals(0xa008, machine.cpu().pc());
      assertEquals(0x7ff4, machine.cpu().s());
      assertEquals(0xa0, machine.peek(0x7ffe));
      assertEquals(6, machine.peek(0x7fff));
      machine.step(); // LDA clears the timer interrupt
      assertFalse(machine.board().irq());
      machine.step(); // INC
      machine.step(); // RTI
      assertEquals(1, machine.peek(2));
      assertEquals(0xa006, machine.cpu().pc());
      assertEquals(0x8000, machine.cpu().s());
      assertEquals(heldCycles, machine.board().getCycles(), "The 6502 must remain stopped");
   }

   @Test
   void forkAndRestoreIncludeBankedRamAndDeviceState() {
      var machine = machine();
      machine.step();
      machine.write(0x9000, 0x11);
      machine.write(0xeffc, 0x8f); // bank 15, control register writable
      machine.write(0x9000, 0x22);
      machine.write(0xeff8, 0); // protect expansion RAM
      machine.write(0x9000, 0x33);
      machine.write(0xeff3, 0x1e);
      var saved = machine.fork();
      machine.write(0xeff8, 2);
      machine.write(0x9000, 0x44);
      machine.write(0xeff3, 0);
      machine.write(0xeffc, 0);
      assertEquals(0x11, machine.read(0x9000));
      machine.runFrames(2);
      machine.restore(saved);
      assertEquals(0x22, machine.read(0x9000));
      assertFalse(machine.board().expansionWritable(0x9000));
      assertEquals(0x1e, machine.read(0xeff3));
      assertEquals(0xa004, machine.cpu().pc());
      assertEquals(0, machine.board().frames());
      assertEquals(saved.runFrames(1), machine.runFrames(1));
   }

   @Test
   void waterlooMenuAndMonitorAcceptBusinessKeyboard() {
      WaterlooRoms roms;
      try {
         roms = WaterlooRoms.discover();
      } catch(IOException ex) {
         abort("Optional Waterloo ROMs unavailable: " + ex.getMessage());
         return;
      }
      var machine = new SuperPet6809(roms);
      machine.runFrames(180);
      String menu = String.join("\n", PetDisplay.rows(machine.board()));
      assertTrue(menu.contains("Waterloo microSystems"), menu);
      assertTrue(menu.contains("monitor"), menu);
      assertTrue(machine.interrupts() > 0);
      press(machine, 8, 3); // m
      press(machine, 3, 4); // Return
      machine.runFrames(24);
      String monitor = String.join("\n", PetDisplay.rows(machine.board()));
      assertTrue(monitor.contains("Waterloo microMonitor"), monitor);
      assertTrue(monitor.contains(">"), monitor);
   }

   private static void press(SuperPet6809 machine, int row, int column) {
      machine.board().setKey(row, column, true);
      machine.runFrames(6);
      machine.board().setKey(row, column, false);
      machine.runFrames(6);
   }
}
