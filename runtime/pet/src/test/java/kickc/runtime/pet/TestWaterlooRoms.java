package kickc.runtime.pet;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TestWaterlooRoms {
   private static PetRoms superPet(int characterBytes) {
      return new PetRoms(PetModel.SUPERPET, new byte[12288], new byte[2048], new byte[4096],
            new byte[characterBytes]);
   }

   @Test
   void keepsFirmwareSeparateAndLeavesIoWindowOpen() {
      var pet = superPet(4096);
      byte[] image = new byte[0x6000];
      image[0] = 1;
      image[0x47ff] = 2;
      image[0x5000] = 3;
      image[0x5fff] = 4;
      var roms = new WaterlooRoms(pet, image);
      image[0] = 9;
      assertSame(pet, roms.pet());
      assertEquals(0, pet.read(0xf000));
      assertEquals(255, roms.peek(0x9fff));
      assertEquals(1, roms.peek(0xa000));
      assertEquals(2, roms.peek(0xe7ff));
      assertEquals(255, roms.peek(0xe800));
      assertEquals(255, roms.peek(0xefff));
      assertEquals(3, roms.peek(0xf000));
      assertEquals(4, roms.peek(0xffff));
   }

   @Test
   void requiresFullCharacterRomAndAddressSpace() {
      assertThrows(IllegalArgumentException.class, () -> new WaterlooRoms(superPet(2048), new byte[0x6000]));
      assertThrows(IllegalArgumentException.class, () -> new WaterlooRoms(superPet(4096), new byte[0x5800]));
   }

   @Test
   void loadsSixChipsOnlyFor6809Mode(@TempDir Path directory) throws IOException {
      Files.write(directory.resolve("basic.rom"), new byte[12288]);
      Files.write(directory.resolve("editor.rom"), new byte[2048]);
      Files.write(directory.resolve("kernal.rom"), new byte[4096]);
      Files.write(directory.resolve("chargen.rom"), new byte[4096]);
      assertSame(PetModel.SUPERPET, PetRoms.load(PetModel.SUPERPET, directory).model());
      assertThrows(IOException.class, () -> WaterlooRoms.load(directory));

      for(int address = 0xa000; address <= 0xf000; address += 0x1000) {
         byte[] bytes = new byte[address == 0xe000 ? 2048 : 4096];
         bytes[0] = (byte)(address >> 8);
         Files.write(directory.resolve("waterloo-%04x.rom".formatted(address)), bytes);
      }
      var roms = WaterlooRoms.load(directory);
      for(int address = 0xa000; address <= 0xf000; address += 0x1000)
         assertEquals(address >> 8, roms.peek(address));

      // A present VICE name takes precedence over a generic dump, even if malformed.
      Path e = directory.resolve("waterloo-e000.901897-01.bin");
      Files.write(e, new byte[4096]);
      assertThrows(IOException.class, () -> WaterlooRoms.load(directory));
      Files.write(e, new byte[2048]);
      assertEquals(0, WaterlooRoms.load(directory).peek(0xe000));
   }
}
