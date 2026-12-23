package kickc.test;

import kickc.OutputFileManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class TestOutputFileManager {

   private static final Path WORK_DIR = Path.of("target", "test-output", "output-file-manager");
   private static final Path INPUT_DIR = WORK_DIR.resolve("input");
   private static final Path OUTPUT_DIR = WORK_DIR.resolve("output");

   private final OutputFileManager outputFileManager = new OutputFileManager();

   @BeforeEach
   void setUp() {
      outputFileManager.setCurrentDir(WORK_DIR);
      outputFileManager.setBinaryExtension("prg");
      outputFileManager.setPrimaryCFile(INPUT_DIR.resolve("test.c"));
   }

   @Test
   /** The default file is current-dir / primary-file-basename . extension */
   void testDefaultFileNames() {
      outputFileManager.setPrimaryCFile(Path.of("test.c"));
      assertEquals(WORK_DIR.resolve("test.prg"), outputFileManager.getBinaryOutputFile());
      assertEquals(WORK_DIR.resolve("test.asm"), outputFileManager.getAsmOutputFile());
   }

   @Test
   /** If the input file is in a folder the output file is  input-dir / primary-file-basename . extension */
   void testInputFolder() {
      assertEquals(INPUT_DIR.resolve("test.prg"), outputFileManager.getBinaryOutputFile());
      assertEquals(INPUT_DIR.resolve("test.asm"), outputFileManager.getAsmOutputFile());
   }

   @Test
   /** If -odir is passed this overwrites the input folder odir / primary-file-basename . extension */
   void testOutputDirFolder() {
      outputFileManager.setOutputDir(OUTPUT_DIR);
      assertEquals(OUTPUT_DIR.resolve("test.prg"), outputFileManager.getBinaryOutputFile());
      assertEquals(OUTPUT_DIR.resolve("test.asm"), outputFileManager.getAsmOutputFile());
   }

   @Test
   /** If -o is passed with a folder name this overwrites the input folder and odir - output-dir / primary-file-basename . extension */
   void testOutputFileFolder() {
      outputFileManager.setOutputDir(OUTPUT_DIR);
      outputFileManager.setAssembleOutput(true);
      outputFileManager.setOutputFileName("explicit/test.prg");
      assertEquals(WORK_DIR.resolve("explicit/test.prg"), outputFileManager.getBinaryOutputFile());
      assertEquals(WORK_DIR.resolve("explicit/test.asm"), outputFileManager.getAsmOutputFile());
   }

   @Test
   /** If -o is passed without a folder name we fall back to odir - odir / primary-file-basename . extension */
   void testOutputFileNoFolder() {
      outputFileManager.setOutputDir(OUTPUT_DIR);
      outputFileManager.setAssembleOutput(true);
      outputFileManager.setOutputFileName("test.prg");
      assertEquals(OUTPUT_DIR.resolve("test.prg"), outputFileManager.getBinaryOutputFile());
      assertEquals(OUTPUT_DIR.resolve("test.asm"), outputFileManager.getAsmOutputFile());
   }

   @Test
   /** If -o is passed this overwrites the basename of the input file - output-dir / primary-file-basename . extension */
   void testOutputFileBaseName() {
      outputFileManager.setOutputDir(OUTPUT_DIR);
      outputFileManager.setAssembleOutput(true);
      outputFileManager.setOutputFileName("explicit/prod.prg");
      assertEquals(WORK_DIR.resolve("explicit/prod.prg"), outputFileManager.getBinaryOutputFile());
      assertEquals(WORK_DIR.resolve("explicit/prod.asm"), outputFileManager.getAsmOutputFile());
   }

   @Test
   /** If -o is passed and assembleout=true this overwrites the file binary extension - output-dir / primary-file-basename . output-extension */
   void testOutputFileExtension() {
      outputFileManager.setOutputDir(OUTPUT_DIR);
      outputFileManager.setAssembleOutput(true);
      outputFileManager.setOutputFileName("explicit/prod.bin");
      assertEquals(WORK_DIR.resolve("explicit/prod.bin"), outputFileManager.getBinaryOutputFile());
      assertEquals(WORK_DIR.resolve("explicit/prod.asm"), outputFileManager.getAsmOutputFile());
   }

   @Test
   /** If -o is passed and assembleout=false this overwrites the ASM file extension - output-dir / primary-file-basename . output-extension */
   void testOutputFileAsmExtension() {
      outputFileManager.setOutputDir(OUTPUT_DIR);
      outputFileManager.setAssembleOutput(false);
      outputFileManager.setOutputFileName("explicit/prod.s");
      assertEquals(WORK_DIR.resolve("explicit/prod.prg"), outputFileManager.getBinaryOutputFile());
      assertEquals(WORK_DIR.resolve("explicit/prod.s"), outputFileManager.getAsmOutputFile());
   }


}
