package kickc.runtime.pet;

import org.junit.jupiter.api.Test;

import static kickc.runtime.pet.PetModel.*;
import static org.junit.jupiter.api.Assertions.*;

class TestPetDisplay {
   private static InProcessPetRuntime display(PetModel model) {
      byte[] characters = new byte[model == SUPERPET ? 4096 : 2048];
      characters[8] = (byte)0x80; // A, first row
      characters[1024 + 8] = 0x40; // a, first row
      if(model == SUPERPET) characters[2048 + 65 * 8] = 0x20;
      return new InProcessPetRuntime(new PetRoms(model, new byte[0xe000 - model.basicStart()],
            new byte[2048], new byte[4096], characters));
   }

   private static void crtc(InProcessPetRuntime machine, int register, int value) {
      machine.write(0xe880, register);
      machine.write(0xe881, value);
   }

   @Test
   void characterGeneratorAndReverseVideoFollowTheVia() {
      var machine = display(PET3032);
      machine.write(0xe84c, 12); // CA2 low
      machine.write(0x8000, 1);
      machine.write(0x8001, 0x81);
      var image = PetDisplay.image(machine);
      assertEquals(320, image.getWidth());
      assertEquals(200, image.getHeight());
      assertNotEquals(image.getRGB(0, 0), image.getRGB(1, 0));
      assertEquals(image.getRGB(0, 0), image.getRGB(9, 0));
      assertEquals(image.getRGB(1, 0), image.getRGB(8, 0));
      assertTrue(PetDisplay.rows(machine).getFirst().startsWith("AA"));
      machine.write(0xe84c, 14); // CA2 high
      assertEquals(image.getRGB(0, 0), PetDisplay.image(machine).getRGB(1, 0));
      assertTrue(PetDisplay.rows(machine).getFirst().startsWith("aa"));
   }

   @Test
   void eightyColumnsAndInterlineSpacingFollowTheCrtc() {
      var machine = display(PET8032);
      crtc(machine, 1, 40);
      crtc(machine, 6, 25);
      crtc(machine, 9, 9);
      crtc(machine, 12, 0x10);
      machine.write(0xe84c, 14);
      machine.write(0x8000 + 80, 1);
      machine.write(0x8000 + 1999, 0xc1);
      var rows = PetDisplay.rows(machine);
      assertEquals(25, rows.size());
      assertEquals(80, rows.getLast().length());
      assertEquals('A', rows.getLast().charAt(79));
      var image = PetDisplay.image(machine);
      assertEquals(640, image.getWidth());
      assertEquals(250, image.getHeight());
      assertNotEquals(image.getRGB(1, 9), image.getRGB(1, 10));
   }

   @Test
   void crtcAddressLinesSelectVideoPolarityAndSuperPetCharacters() {
      for(var model : new PetModel[]{SUPERPET, PET8296}) {
         var machine = display(model);
         machine.write(0xe84c, 12);
         crtc(machine, 1, 1); // two cells per row
         crtc(machine, 6, 2);
         crtc(machine, 9, 7);
         crtc(machine, 12, 0x30);
         crtc(machine, 13, 1); // first row starts at $8002
         machine.write(0x8004, model == SUPERPET ? 65 : 1);
         machine.write(0x8005, 32);
         assertTrue(PetDisplay.rows(machine).get(1).startsWith("A "));
         int x = model == SUPERPET ? 2 : 0;
         var normal = PetDisplay.image(machine);
         assertNotEquals(normal.getRGB(x, 8), normal.getRGB(16, 8));
         crtc(machine, 12, 0x20);
         var toggled = PetDisplay.image(machine);
         assertEquals(model == PET8296, toggled.getRGB(x, 8) == normal.getRGB(x, 8));
      }
   }

   @Test
   void originalMixedCaseFontHasUppercaseFirst() {
      var machine = display(PET2001);
      machine.write(0xe84c, 14);
      machine.write(0x8000, 1);
      machine.write(0x8001, 65);
      assertTrue(PetDisplay.rows(machine).getFirst().startsWith("Aa"));
   }
}
