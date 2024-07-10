package dk.camelot64.kickc.test;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Compile a number of source files and compare the resulting assembler with expected output
 */
public class TestLibraries extends TestPrograms {

   @Test
   public void test1Export2Functions() throws IOException {
      List<String> makeFiles = new ArrayList<String>();
      makeFiles.add("library/test1-export-2-functions/mem-stackcall/test1-export-2-functions.m");
      makeFiles.add("library/test1-export-2-functions/mem-varcall/test1-export-2-functions.m");
      makeFiles.add("library/test1-export-2-functions/zp-stackcall/test1-export-2-functions.m");
      makeFiles.add("library/test1-export-2-functions/zp-varcall/test1-export-2-functions.m");
      makeAndCompare(makeFiles);
   }

   @Test
   public void test2InternalFunction() throws IOException {
      List<String> makeFiles = new ArrayList<String>();
      makeFiles.add("library/test2-internal-function/mem-stackcall/test2-internal-function.m");
      makeFiles.add("library/test2-internal-function/mem-varcall/test2-internal-function.m");
      makeFiles.add("library/test2-internal-function/zp-stackcall/test2-internal-function.m");
      makeFiles.add("library/test2-internal-function/zp-varcall/test2-internal-function.m");
      makeAndCompare(makeFiles);
   }

   @Test
   public void test3DifferentTypes() throws IOException {
      List<String> makeFiles = new ArrayList<String>();
      makeFiles.add("library/test3-different-types/mem-stackcall/test3-different-types.m");
      makeFiles.add("library/test3-different-types/mem-varcall/test3-different-types.m");
      makeFiles.add("library/test3-different-types/zp-stackcall/test3-different-types.m");
      makeFiles.add("library/test3-different-types/zp-varcall/test3-different-types.m");
      makeAndCompare(makeFiles);
   }

   @Test
   public void test4SingleCompileExportAll() throws IOException {
      List<String> makeFiles = new ArrayList<String>();
      makeFiles.add("library/test4-single-compile-export-all/mem-stackcall/test4-single-compile-export-all.m");
      makeFiles.add("library/test4-single-compile-export-all/mem-varcall/test4-single-compile-export-all.m");
      makeFiles.add("library/test4-single-compile-export-all/zp-stackcall/test4-single-compile-export-all.m");
      makeFiles.add("library/test4-single-compile-export-all/zp-varcall/test4-single-compile-export-all.m");
      makeAndCompare(makeFiles);
   }

   @Test
   public void test5LibraryReuse() throws IOException {
      List<String> makeFiles = new ArrayList<String>();
      makeFiles.add("library/test5-library-reuse/mem-stackcall/test5-calc-lib.m");
      makeFiles.add("library/test5-library-reuse/mem-varcall/test5-calc-lib.m");
      makeFiles.add("library/test5-library-reuse/zp-stackcall/test5-calc-lib.m");
      makeFiles.add("library/test5-library-reuse/zp-varcall/test5-calc-lib.m");
      makeFiles.add("library/test5-library-reuse/mem-stackcall/test5-reuse1.m");
      makeFiles.add("library/test5-library-reuse/mem-varcall/test5-reuse1.m");
      makeFiles.add("library/test5-library-reuse/zp-stackcall/test5-reuse1.m");
      makeFiles.add("library/test5-library-reuse/zp-varcall/test5-reuse1.m");
      makeFiles.add("library/test5-library-reuse/mem-stackcall/test5-reuse2.m");
      makeFiles.add("library/test5-library-reuse/mem-varcall/test5-reuse2.m");
      makeFiles.add("library/test5-library-reuse/zp-stackcall/test5-reuse2.m");
      makeFiles.add("library/test5-library-reuse/zp-varcall/test5-reuse2.m");
      makeFiles.add("library/test5-library-reuse/mem-stackcall/test5-reuse3.m");
      makeFiles.add("library/test5-library-reuse/mem-varcall/test5-reuse3.m");
      makeFiles.add("library/test5-library-reuse/zp-stackcall/test5-reuse3.m");
      makeFiles.add("library/test5-library-reuse/zp-varcall/test5-reuse3.m");
      makeAndCompare(makeFiles);
   }

   @Test
   public void testSnake() throws IOException {
      List<String> makeFiles = new ArrayList<String>();
      makeFiles.add("library/snake/mem-stackcall/snake-library.m");
      makeFiles.add("library/snake/mem-varcall/snake-library.m");
      makeFiles.add("library/snake/zp-stackcall/snake-library.m");
      makeFiles.add("library/snake/zp-varcall/snake-library.m");
      makeAndCompare(makeFiles);
   }

   @Test
   public void testPrintf() throws IOException {
      List<String> makeFiles = new ArrayList<String>();
      makeFiles.add("library/printf/mem-stackcall/printf-library.m");
      makeFiles.add("library/printf/mem-varcall/printf-library.m");
      makeFiles.add("library/printf/zp-stackcall/printf-library.m");
      makeFiles.add("library/printf/zp-varcall/printf-library.m");
      makeAndCompare(makeFiles);
   }

   @Test
   public void testLruCache() throws IOException {
      List<String> makeFiles = new ArrayList<String>();
      makeFiles.add("library/lru-cache/mem-stackcall/lru-cache-library.m");
      makeFiles.add("library/lru-cache/mem-varcall/lru-cache-library.m");
      makeFiles.add("library/lru-cache/zp-stackcall/lru-cache-library.m");
      makeFiles.add("library/lru-cache/zp-varcall/lru-cache-library.m");
      makeAndCompare(makeFiles);
   }

   @Test
   public void testEightQueens() throws IOException {
      List<String> makeFiles = new ArrayList<String>();
      makeFiles.add("library/eightqueens/mem-stackcall/eightqueens-library.m");
      makeFiles.add("library/eightqueens/mem-varcall/eightqueens-library.m");
      makeFiles.add("library/eightqueens/zp-stackcall/eightqueens-library.m");
      makeFiles.add("library/eightqueens/zp-varcall/eightqueens-library.m");
      makeAndCompare(makeFiles);
   }

   @Test
   public void testBacteria() throws IOException {
      List<String> makeFiles = new ArrayList<String>();
      makeFiles.add("library/bacteria/mem-stackcall/bacteria-library.m");
      makeFiles.add("library/bacteria/mem-varcall/bacteria-library.m");
      makeFiles.add("library/bacteria/zp-stackcall/bacteria-library.m");
      makeFiles.add("library/bacteria/zp-varcall/bacteria-library.m");
      makeAndCompare(makeFiles);
   }

   @Test
   public void testAlphabet() throws IOException {
      List<String> makeFiles = new ArrayList<String>();
      makeFiles.add("library/alphabet/mem-stackcall/alphabet-library.m");
      makeFiles.add("library/alphabet/mem-varcall/alphabet-library.m");
      makeFiles.add("library/alphabet/zp-stackcall/alphabet-library.m");
      makeFiles.add("library/alphabet/zp-varcall/alphabet-library.m");
      makeAndCompare(makeFiles);
   }
}