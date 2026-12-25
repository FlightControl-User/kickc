package kickc.runtime.pet;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static kickc.runtime.pet.PetModel.*;
import static org.junit.jupiter.api.Assertions.*;

class TestPetRoms {
   @Test
   void acceptsCompilerAndViceNames() {
      assertEquals(12, values().length);
      for(PetModel model : values()) {
         assertSame(model, PetModel.parse(model.id()));
         assertSame(model, PetModel.parse(model == SUPERPET ? "SuperPET" : model.name().substring(3)));
      }
      assertThrows(IllegalArgumentException.class, () -> PetModel.parse("pet"));
      assertThrows(IllegalArgumentException.class, () -> PetModel.parse("pet3033"));
   }

   @Test
   void mapsRomBoundariesWithoutExposingMutableData() {
      for(PetModel model : values()) {
         int start = model.basicVersion() == 4 ? 0xb000 : 0xc000;
         byte[] basic = new byte[0xe000 - start];
         byte[] editor = new byte[2048];
         byte[] kernal = new byte[4096];
         byte[] chargen = new byte[model == SUPERPET ? 4096 : 2048];
         basic[0] = 1;
         basic[basic.length - 1] = 2;
         editor[0] = 3;
         editor[2047] = 4;
         kernal[0] = 5;
         kernal[4095] = (byte)0xfe;
         chargen[chargen.length - 1] = 7;
         var roms = new PetRoms(model, basic, editor, kernal, chargen);
         basic[0] = editor[0] = kernal[0] = chargen[chargen.length - 1] = 0;
         assertSame(model, roms.model());
         assertEquals(255, roms.read(start - 1));
         assertEquals(1, roms.read(start));
         assertEquals(2, roms.read(0xdfff));
         assertEquals(3, roms.read(0xe000));
         assertEquals(4, roms.read(0xe7ff));
         assertEquals(255, roms.read(0xe800));
         assertEquals(255, roms.read(0xefff));
         assertEquals(5, roms.read(0xf000));
         assertEquals(254, roms.read(0xffff));
         assertEquals(7, roms.character(0x1fff));
      }
   }

   @Test
   void validatesSingleModelDumps(@TempDir Path directory) throws IOException {
      assertThrows(IOException.class, () -> PetRoms.load(PET2001, directory));
      Files.write(directory.resolve("basic.rom"), new byte[8192]);
      Files.write(directory.resolve("editor.rom"), new byte[2048]);
      Files.write(directory.resolve("kernal.rom"), new byte[4096]);
      Files.write(directory.resolve("chargen.rom"), new byte[2048]);
      assertSame(PET2001, PetRoms.load(PET2001, directory).model());
      assertThrows(IllegalArgumentException.class, () -> PetRoms.load(PET4032, directory));
      Files.write(directory.resolve("chargen.rom"), new byte[2047]);
      assertThrows(IllegalArgumentException.class, () -> PetRoms.load(PET2001, directory));
   }

   @Test
   void choosesMatchingEditorFromSharedViceDirectory(@TempDir Path directory) throws IOException {
      Files.write(directory.resolve("basic-4.901465-23-20-21.bin"), new byte[12288]);
      Files.write(directory.resolve("kernal-4.901465-22.bin"), new byte[4096]);
      Files.write(directory.resolve("characters-2.901447-10.bin"), new byte[2048]);
      byte[] editor = new byte[2048];
      editor[0] = 1;
      Files.write(directory.resolve("edit-4-40-n-50Hz.901498-01.bin"), editor);
      editor[0] = 2;
      Files.write(directory.resolve("edit-4-40-b-50Hz.ts.bin"), editor);
      editor[0] = 3;
      Files.write(directory.resolve("edit-4-80-b-50Hz.901474-04.bin"), editor);
      assertEquals(1, PetRoms.load(PET4016, directory).read(0xe000));
      assertEquals(2, PetRoms.load(PET4032B, directory).read(0xe000));
      assertEquals(3, PetRoms.load(PET8296, directory).read(0xe000));
   }
}
