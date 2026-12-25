package kickc.runtime.pet;

import kickc.runtime.KeyboardLayout;
import org.junit.jupiter.api.Test;

import java.awt.Canvas;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static java.awt.event.KeyEvent.*;
import static kickc.runtime.pet.PetModel.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestPetKeyboard {
   private final Canvas source = new Canvas();

   private KeyEvent key(int event, int code) {
      return new KeyEvent(source, event, 0, 0, code, CHAR_UNDEFINED);
   }

   private static InProcessPetRuntime machine(PetModel model) {
      var board = new InProcessPetRuntime(new PetRoms(model, new byte[0xe000 - model.basicStart()],
            new byte[2048], new byte[4096], new byte[2048]));
      board.write(0xe811, 0);
      board.write(0xe810, 0x0f);
      board.write(0xe811, 4);
      board.write(0xe813, 4);
      return board;
   }

   private static int scan(InProcessPetRuntime machine, int row) {
      machine.write(0xe810, row);
      return machine.read(0xe812);
   }

   @Test
   void graphicsKeyboardScanAndRelease() {
      var machine = machine(PET3032);
      PetKeyboard keyboard = new PetKeyboard(machine);
      keyboard.keyPressed(key(KEY_PRESSED, VK_A));
      keyboard.keyPressed(key(KEY_PRESSED, VK_A));
      keyboard.keyPressed(key(KEY_PRESSED, VK_D));
      keyboard.keyPressed(key(KEY_PRESSED, VK_ESCAPE));
      assertEquals(0xfc, scan(machine, 4));
      assertEquals(0xef, scan(machine, 9));
      keyboard.keyReleased(key(KEY_RELEASED, VK_A));
      assertEquals(0xfd, scan(machine, 4));
      keyboard.focusLost(null);
      assertEquals(0xff, scan(machine, 4));
      assertEquals(0xff, scan(machine, 9));
   }

   @Test
   void businessKeyboardHasSeparateKeypadAndShiftedCursorKeys() {
      var machine = machine(PET4032B);
      PetKeyboard keyboard = new PetKeyboard(machine);
      keyboard.setLayout(KeyboardLayout.US);
      keyboard.keyPressed(key(KEY_PRESSED, VK_A));
      keyboard.keyPressed(key(KEY_PRESSED, VK_NUMPAD1));
      keyboard.keyPressed(key(KEY_PRESSED, VK_LEFT));
      assertEquals(0xfe, scan(machine, 3));
      assertEquals(0x7f, scan(machine, 8));
      assertEquals(0xdf, scan(machine, 0));
      assertEquals(0xfe, scan(machine, 6));
      keyboard.keyPressed(key(KEY_PRESSED, VK_EQUALS));
      keyboard.keyReleased(key(KEY_RELEASED, VK_LEFT));
      assertEquals(0xf7, scan(machine, 0)); // Shift + minus
      assertEquals(0xfe, scan(machine, 6));
      keyboard.setLayout(KeyboardLayout.BE);
      assertEquals(0xff, scan(machine, 6));
      keyboard.keyPressed(key(KEY_PRESSED, VK_1)); // Belgian & is PET Shift + 6
      assertEquals(0xfb, scan(machine, 9));
      assertEquals(0xfe, scan(machine, 6));
   }

   @Test
   void graphicsKeyboardHasDedicatedPunctuationKeys() {
      var machine = machine(PET2001);
      PetKeyboard keyboard = new PetKeyboard(machine);
      keyboard.keyPressed(key(KEY_PRESSED, VK_SHIFT));
      keyboard.keyPressed(new KeyEvent(source, KEY_PRESSED, 0, SHIFT_DOWN_MASK, VK_2, '@'));
      assertEquals(0xfd, scan(machine, 8));
      keyboard.keyReleased(key(KEY_RELEASED, VK_2));
      assertEquals(0xfe, scan(machine, 8));
   }

   @Test
   void stockEditorsScanTheMatrixAndEchoTypedKeys() throws IOException {
      Path roms = Path.of("roms");
      for(String file : new String[]{"basic-4.901465-23-20-21.bin", "kernal-4.901465-22.bin",
            "characters-2.901447-10.bin", "edit-4-40-n-50Hz.901498-01.bin", "edit-4-80-b-50Hz.901474-04.bin"})
         assumeTrue(Files.isRegularFile(roms.resolve(file)), "Missing stock ROM " + file);
      for(PetModel model : new PetModel[]{PET4032, PET8032}) {
         var machine = new InProcessPetRuntime(PetRoms.load(model, roms));
         var keyboard = new PetKeyboard(machine);
         keyboard.setLayout(KeyboardLayout.US);
         machine.runUntilStopOrCycles(Integer.MAX_VALUE, 5_000_000);
         for(int code : new int[]{VK_A, VK_EQUALS, VK_2}) {
            keyboard.keyPressed(key(KEY_PRESSED, code));
            machine.runUntilStopOrCycles(Integer.MAX_VALUE, machine.getCycles() + 100_000);
            keyboard.keyReleased(key(KEY_RELEASED, code));
            machine.runUntilStopOrCycles(Integer.MAX_VALUE, machine.getCycles() + 100_000);
         }
         var rows = PetDisplay.rows(machine);
         assertTrue(rows.stream().anyMatch(row -> row.strip().equalsIgnoreCase("a=2")),
               () -> model + " screen after typing:\n" + String.join("\n", rows));
      }
   }
}
