package dk.camelot64.kickc.test;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;

/**
 * Compile a number of source files and compare the resulting assembler with expected output
 */
public class TestProgramsFast extends TestPrograms {

   @BeforeAll
   public static void setUp() {
      ReferenceHelper.initTestOutput("testprogramsfast");
      dk.camelot64.kickc.TmpDirManager.init(new java.io.File("").toPath());
   }

   @AfterAll
   public static void tearDown() {
      if (dk.camelot64.kickc.TmpDirManager.MANAGER != null)
         dk.camelot64.kickc.TmpDirManager.MANAGER.cleanup();
   }

   // ── File routing: asm/log subfolders ─────────────────────────────────────

   /**
    * Routes {@code .asm} files into an {@code asm/} subfolder and
    * {@code .log} files into a {@code log/} subfolder, placed inside the same
    * directory that would normally contain the file.
    * <p>
    * Example: for {@code baseFileName = "pointer-swap"} the paths become
    * {@code …/bin/asm/pointer-swap.asm} and {@code …/bin/log/pointer-swap.log}.
    */
   @Override
   public java.io.File getBinFile(String fileName, String extension) {
      String subDir = null;
      if (".asm".equals(extension)) subDir = "asm";
      else if (".log".equals(extension)) subDir = "log";
      if (subDir != null) {
         int lastSep = Math.max(fileName.lastIndexOf('/'), fileName.lastIndexOf('\\'));
         String newName = (lastSep >= 0)
                 ? fileName.substring(0, lastSep + 1) + subDir + "/" + fileName.substring(lastSep + 1)
                 : subDir + "/" + fileName;
         return super.getBinFile(newName, extension);
      }
      return super.getBinFile(fileName, extension);
   }


   @Test
   public void testPointerSwap() throws IOException {
      compileAndCompare("pointer-swap.c");
   }

   @Test
   public void testDucksTotal() throws IOException {
      compileAndCompare("ducks-total.c");
   }

   @Test
   public void testDucksLoop211() throws IOException {
      compileAndCompare("ducks-loop211.c");
   }

   @Test
   public void testDucksArray() throws IOException {
      compileAndCompare("ducks-array.c");
   }


   @Test
   public void testSepaOptimizeProblem1() throws IOException {
      compileSuccessfully("rt/optimization/sepa-optimize-problem-1.c");
   }

   @Test
   public void testLoByte1() throws IOException {
      compileAndCompare("lobyte-1.c");
   }

   @Test
   public void testPceaPointer1() throws IOException {
      compileAndCompare("pcea-pointer-1.c");
   }

   /* Fix problem where removing empty method can cause NPE (because a local variable in the method is still used)
   https://gitlab.com/camelot/kickc/-/issues/724
   @Test
   public void testStructOptimizeProblem() throws IOException {
      compileAndCompare("struct-optimize-problem.c",log().verboseSSAOptimize());
   }
    */

   @Test
   public void testTmpZpProblem() throws IOException {
      compileAndCompare("tmp-zp-problem.c");
   }

   @Test
   public void testConstBoolReturnProblem() throws IOException {
      compileSuccessfully("rt/constants/const-bool-return-problem.c");
   }

   @Test
   public void testStructFunction() throws IOException {
      compileSuccessfully("rt/structs/struct-function.c");
   }

   @Test
   public void testStructWithHugeArray() throws IOException {
      compileSuccessfully("rt/structs/struct-with-huge-array.c");
   }

   @Test
   public void testOldKeywords() throws IOException {
      compileSuccessfully("rt/declarations/old-keywords.c");
   }

   @Test
   public void testStrcmp0() throws IOException {
      compileAndCompare("strcmp-0.c");
   }

   @Test
   public void testLabelGoto5() throws IOException {
      compileSuccessfully("rt/control-flow/labelgoto-5.c");
   }

   @Test
   public void testLabelGoto3() throws IOException {
      compileSuccessfully("rt/control-flow/labelgoto-3.c");
   }

   @Test
   public void testLabelGoto2() throws IOException {
      compileSuccessfully("rt/control-flow/labelgoto-2.c");
   }

   @Test
   public void testLabelGoto0() throws IOException {
      compileSuccessfully("rt/control-flow/labelgoto-0.c");
   }

   //@Test
   //public void testShadowVariableError1() throws IOException {
   //   compileAndCompare("shadow-variable-error-1.c");
   //}

   @Test
   public void testMainParam1() throws IOException {
      compileSuccessfully("rt/functions/main-param-1.c");
   }

   @Test
   public void testMainParam0() throws IOException {
      compileSuccessfully("rt/functions/main-param-0.c");
   }

   @Test
   public void testMainReturn() throws IOException {
      compileSuccessfully("rt/functions/main-return.c");
   }

   @Test
   public void testNullConstant() throws IOException {
      compileSuccessfully("rt/constants/null-constant.c");
   }

   @Test
   public void testNullConstant1() throws IOException {
      compileSuccessfully("rt/constants/null-constant-1.c");
   }

   @Test
   public void testBlockError2() throws IOException {
      compileAndCompare("block-error-2.c");
   }

   @Test
   public void testBlockError1() throws IOException {
      compileAndCompare("block-error-1.c");
   }

   @Test
   public void testMakeLong41() throws IOException {
      compileSuccessfully("rt/byte-word-operations/makelong4-1.c");
   }

   @Test
   public void testMakeLong40() throws IOException {
      compileSuccessfully("rt/byte-word-operations/makelong4-0.c");
   }

   @Test
   public void testMakeLong0() throws IOException {
      compileSuccessfully("rt/byte-word-operations/makelong-0.c");
   }

   @Test
   public void testMakeWord1() throws IOException {
      compileAndCompare("makeword-1.c");
   }

   @Test
   public void testMakeWord0() throws IOException {
      compileSuccessfully("rt/byte-word-operations/makeword-0.c");
   }

   @Test
   public void testMissingInstruction() throws IOException {
      compileAndCompare("missing-instruction.c");
   }

   @Test
   public void testNpeProblem0() throws IOException {
      compileSuccessfully("rt/declarations/npe-problem-0.c");
   }

   @Test
   public void testProcedureDeclare11() throws IOException {
      compileAndCompare("procedure-declare-11.c");
   }

   @Test
   public void testProcedureDeclare10() throws IOException {
      compileSuccessfully("rt/functions/procedure-declare-10.c");
   }

   @Test
   public void testProcedureDeclare9() throws IOException {
      compileAndCompare("procedure-declare-9.c");
   }

   @Test
   public void testProcedureDeclare8() throws IOException {
      compileSuccessfully("rt/functions/procedure-declare-8.c");
   }

   @Test
   public void testProcedureDeclare5() throws IOException {
      compileSuccessfully("rt/functions/procedure-declare-5.c");
   }

   @Test
   public void testProcedureDeclare4() throws IOException {
      compileSuccessfully("rt/functions/procedure-declare-4.c");
   }

   @Test
   public void testProcedureDeclare3() throws IOException {
      compileSuccessfully("rt/functions/procedure-declare-3.c");
   }

   @Test
   public void testProcedureDeclare2() throws IOException {
      compileSuccessfully("rt/functions/procedure-declare-2.c");
   }

   @Test
   public void testProcedureDeclare1() throws IOException {
      compileSuccessfully("rt/functions/procedure-declare-1.c");
   }

   @Test
   public void testProcedureDeclare0() throws IOException {
      compileSuccessfully("rt/functions/procedure-declare-0.c");
   }

   @Test
   public void testSizeNoParen() throws IOException {
      compileSuccessfully("rt/types/sizeof-noparen.c");
   }

   @Test
   public void testSizeOfProblem() throws IOException {
      compileAndCompare("sizeof-problem.c");
   }

   @Test
   public void testStructPointerTyping() throws IOException {
      compileAndCompare("struct-pointer-typing.c");
   }

   @Test
   public void testInitValueNpe() throws IOException {
      compileSuccessfully("rt/declarations/init-value-npe.c");
   }

   @Test
   public void testOperatorByte0LValue1() throws IOException {
      compileSuccessfully("rt/byte-word-operations/operator-byte0-lvalue-1.c");
   }

   @Test
   public void testOperatorByte0Iintializer() throws IOException {
      compileSuccessfully("rt/byte-word-operations/operator-byte0-initializer.c");
   }

   @Test
   public void testOperatorWord1() throws IOException {
      compileSuccessfully("rt/byte-word-operations/operator-word1.c");
   }

   @Test
   public void testOperatorWord0() throws IOException {
      compileSuccessfully("rt/byte-word-operations/operator-word0.c");
   }

   @Test
   public void testOperatorByte3() throws IOException {
      compileSuccessfully("rt/byte-word-operations/operator-byte3.c");
   }

   @Test
   public void testOperatorByte2() throws IOException {
      compileSuccessfully("rt/byte-word-operations/operator-byte2.c");
   }

   @Test
   public void testOperatorByte1() throws IOException {
      compileSuccessfully("rt/byte-word-operations/operator-byte1.c");
   }

   @Test
   public void testOperatorByte0() throws IOException {
      compileSuccessfully("rt/byte-word-operations/operator-byte0.c");
   }

   @Test
   public void testMissingBand() throws IOException {
      compileSuccessfully("rt/expressions/missing-band.c");
   }

   // https://gitlab.com/camelot/kickc/-/issues/564
   //@Test
   //public void testUnknownVarProblem() throws IOException {
   //   compileAndCompare("unknown-var-problem.c", log().verboseParse());
   //}

   // TODO: Fix functions returning __ma/__ssa structs
   //@Test
   //public void testStructUnwinding3() throws IOException {
   //   compileAndCompare("struct-unwinding-3.c", log().verboseCreateSsa().verboseCreateSsa());
   //}

   @Test
   public void testStructUnwinding2() throws IOException {
      compileAndCompare("struct-unwinding-2.c");
   }
   @Test
   public void testStructUnwinding1() throws IOException {
      compileSuccessfully("rt/structs/struct-unwinding-1.c");
   }

   @Test
   public void testVarCall9() throws IOException {
      compileAndCompare("varcall-9.c");
   }

   @Test
   public void testVarCall8() throws IOException {
      compileAndCompare("varcall-8.c");
   }

   @Test
   public void testVarCall7() throws IOException {
      compileAndCompare("varcall-7.c");
   }
   @Test
   public void testVarCall6() throws IOException {
      compileAndCompare("varcall-6.c");
   }
   @Test
   public void testVarCall5() throws IOException {
      compileAndCompare("varcall-5.c");
   }
   @Test
   public void testVarCall4() throws IOException {
      compileAndCompare("varcall-4.c");
   }

   @Test
   public void testVarCall3() throws IOException {
      compileAndCompare("varcall-3.c");
   }

   @Test
   public void testVarCall2() throws IOException {
      compileAndCompare("varcall-2.c");
   }

   @Test
   public void testVarCall1() throws IOException {
      compileAndCompare("varcall-1.c");
   }

   @Test
   public void testConstVolatileProblem1() throws IOException {
      compileAndCompare("const-volatile-problem.c");
   }

   @Test
   public void testFunctionPointerProblem1() throws IOException {
      compileAndCompare("function-pointer-problem-1.c");
   }

   @Test
   public void testInlineAsmUsesProblem2() throws IOException {
      compileAndCompare("inline-asm-uses-problem-2.c");
   }

   @Test
   public void testInlineKickasmUsesProblem() throws IOException {
      compileAndCompare("inline-kickasm-uses-problem.c");
   }

   @Test
   public void testAtariXlMd5b() throws IOException {
      compileAndCompare("atarixl-md5b.c");
   }

   @Test
   public void testZpReserveCoalesceProblem() throws IOException {
//      assertError("zp-reserve-coalesce-problem.c", "This zero page variable is conflicting", false);
      compileAndCompare("zp-reserve-coalesce-problem.c");
   }

   @Test
   public void testChipsetTest() throws IOException {
      compileAndCompare("chipset-test.c");
   }

   @Test
   public void testConstRefNotLiteralProblem() throws IOException {
      compileAndCompare("constref-not-literal-problem.c");
   }

   @Test
   public void testStrengthReduction1() throws IOException {
      compileSuccessfully("rt/optimization/strength-reduction-1.c");
   }

   @Test
   public void testProblemBoolCompare2() throws IOException {
      compileSuccessfully("rt/conditions/problem-bool-compare-2.c");
   }

   @Test
   public void testProblemBoolCompare() throws IOException {
      compileSuccessfully("rt/conditions/problem-bool-compare.c");
   }

   @Test
   public void testIndexSizeofReuse() throws IOException {
      compileAndCompare("index-sizeof-reuse.c");
   }

   @Test
   public void testIndexSizeofReuse2() throws IOException {
      compileAndCompare("index-sizeof-reuse-2.c");
   }

   @Test
   public void testIndexPointerRewrite0() throws IOException {
      compileAndCompare("index-pointer-rewrite-0.c");
   }

   @Test
   public void testIndexPointerRewrite1() throws IOException {
      compileAndCompare("index-pointer-rewrite-1.c");
   }

   @Test
   public void testIndexPointerRewrite2() throws IOException {
      compileAndCompare("index-pointer-rewrite-2.c");
   }

   @Test
   public void testIndexPointerRewrite3() throws IOException {
      compileAndCompare("index-pointer-rewrite-3.c");
   }

   @Test
   public void testIndexPointerRewrite4() throws IOException {
      compileAndCompare("index-pointer-rewrite-4.c");
   }

   @Test
   public void testIndexPointerRewrite5() throws IOException {
      compileAndCompare("index-pointer-rewrite-5.c");
   }

   @Test
   public void testIndexPointerRewrite6() throws IOException {
      compileAndCompare("index-pointer-rewrite-6.c");
   }

   @Test
   public void testIndexPointerRewrite7() throws IOException {
      compileAndCompare("index-pointer-rewrite-7.c");
   }

   @Test
   public void testIndexPointerRewrite8() throws IOException {
      compileAndCompare("index-pointer-rewrite-8.c");
   }

   @Test
   public void testIndexPointerRewrite9() throws IOException {
      compileAndCompare("index-pointer-rewrite-9.c");
   }

   @Test
   public void testPragmaNoParenthesis() throws IOException {
      compileAndCompare("pragma-noparenthesis.c");
   }

   @Test
   public void testPragmaUnknown() throws IOException {
      compileSuccessfully("rt/preprocessor/pragma-unknown.c");
   }

   @Test
   public void testPragmaNoParametersNoParenthesis() throws IOException {
      compileSuccessfully("rt/preprocessor/pragma-noparam-noparen.c");
   }

   @Test
   public void testLibraryConstructor3() throws IOException {
      compileAndCompare("library-constructor-3.c");
   }

   @Test
   public void testLibraryConstructor2() throws IOException {
      compileAndCompare("library-constructor-2.c");
   }

   @Test
   public void testLibraryConstructor1() throws IOException {
      compileAndCompare("library-constructor-1.c");
   }

   //@Test
   //public void testLibraryConstructor0() throws IOException {
   //   compileAndCompare("library-constructor-0.c");
   //}

   @Test
   public void testCpuHuc6280Transfer() throws IOException {
      compileAndCompare("cpu-huc6280-transfer.c");
   }

   @Test
   public void testCpuHuc6280Tst() throws IOException {
      compileAndCompare("cpu-huc6280-tst.c");
   }

   @Test
   public void testCpuHuc6280() throws IOException {
      compileAndCompare("cpu-huc6280.c");
   }

   @Test
   public void testCpu45GS02AddressingModes() throws IOException {
      compileAndCompare("cpu-45gs02-addressing-modes.c");
   }

   @Test
   public void testCpu65CE02AddressingModes() throws IOException {
      compileAndCompare("cpu-65ce02-addressing-modes.c");
   }

   @Test
   public void testCpu65C02AddressingModes() throws IOException {
      compileAndCompare("cpu-65c02-addressing-modes.c");
   }

   @Test
   public void testCpu6502AddressingModes() throws IOException {
      compileAndCompare("cpu-6502-addressing-modes.c");
   }

   @Test
   public void testCpu45GS02() throws IOException {
      compileAndCompare("cpu-45gs02.c");
   }

   @Test
   public void testCpu65CE02b() throws IOException {
      compileAndCompare("cpu-65ce02-b.c");
   }

   @Test
   public void testCpu65CE02() throws IOException {
      compileAndCompare("cpu-65ce02.c");
   }

   @Test
   public void testCpu65C02() throws IOException {
      compileAndCompare("cpu-65c02.c");
   }

   @Test
   public void testCpu6502() throws IOException {
      compileAndCompare("cpu-6502.c");
   }

   @Test
   public void testCastingNegative() throws IOException {
      compileAndCompare("casting-negative.c");
   }

   @Test
   public void testForEver2() throws IOException {
      compileSuccessfully("rt/loops/for-ever-2.c");
   }

   @Test
   public void testForEver() throws IOException {
      compileAndCompare("for-ever.c");
   }

   @Test
   public void testPointerToPointerProblem() throws IOException {
      compileAndCompare("pointer-to-pointer-problem.c");
   }

   @Test
   public void testPointerToPointerConst() throws IOException {
      compileAndCompare("pointer-to-pointer-const.c");
   }

   @Test
   public void testStmtEmpty1() throws IOException {
      compileSuccessfully("rt/control-flow/stmt-empty-1.c");
   }

   @Test
   public void testStmtEmpty0() throws IOException {
      compileSuccessfully("rt/control-flow/stmt-empty.c");
   }

   @Test
   public void testEmptyFunction2() throws IOException {
      compileAndCompare("empty-function-2.c");
   }

   @Test
   public void testEmptyFunction1() throws IOException {
      compileSuccessfully("rt/functions/empty-function-1.c");
   }

   @Test
   public void testEmptyFunction0() throws IOException {
      compileSuccessfully("rt/functions/empty-function-0.c");
   }

   @Test
   public void testStaticInitCode2() throws IOException {
      compileSuccessfully("rt/declarations/static-init-code-2.c");
   }

   @Test
   public void testStaticInitCode1() throws IOException {
      compileSuccessfully("rt/declarations/static-init-code-1.c");
   }

   @Test
   public void testStaticInitCode0() throws IOException {
      compileSuccessfully("rt/declarations/static-init-code-0.c");
   }

   @Test
   public void testStrcpy0() throws IOException {
      compileSuccessfully("rt/strings/strcpy-0.c");
   }

   @Test
   public void testConstParenthesis() throws IOException {
      compileSuccessfully("rt/constants/const-parenthesis.c");
   }

   @Test
   public void testGlobalLabelProblem() throws IOException {
      compileAndCompare("global-label-problem.c");
   }

   @Test
   public void testProblemMaVarOverwrite() throws IOException {
      compileAndCompare("problem-ma-var-overwrite.c");
   }

   @Test
   public void testPrecedence1() throws IOException {
      compileSuccessfully("rt/expressions/precedence-1.c");
   }

   @Test
   public void testMinusPrecedenceProblem() throws IOException {
      compileSuccessfully("rt/expressions/minus-precedence-problem.c");
   }

   @Test
   public void testRom() throws IOException {
      compileAndCompare("examples/rom/rom.c");
   }

   @Test
   public void testMemFast() throws IOException {
      compileAndCompare("examples/memfast/memfast.c");
   }

   @Test
   public void testNesDxycp() throws IOException {
      compileAndCompare("examples/nes/nes-dxycp.c");
   }


   @Test
   public void testCx16Rasterbars() throws IOException {
      compileAndCompare("examples/cx16/cx16-rasterbars.c");
   }

   //@Test
   //public void testCx16Banking() throws IOException {
   //   compileAndCompare("examples/cx16/banking/cx16-banking.c");
   //}

   @Test
   public void testMega65Camelot1536Dots() throws IOException {
      compileAndCompare("examples/mega65/camelot-1536dots.c");
   }

   @Test
   public void testMega65BankedMusic() throws IOException {
      compileAndCompare("examples/mega65/banked-music.c");
   }

   @Test
   public void testMega65DmaTest6() throws IOException {
      compileAndCompare("examples/mega65/dma-test6.c");
   }

   @Test
   public void testMega65DmaTest5() throws IOException {
      compileAndCompare("examples/mega65/dma-test5.c");
   }

   @Test
   public void testMega65DmaTest4() throws IOException {
      compileAndCompare("examples/mega65/dma-test4.c");
   }

   @Test
   public void testMega65DmaTest3() throws IOException {
      compileAndCompare("examples/mega65/dma-test3.c");
   }

   @Test
   public void testMega65DmaTest2() throws IOException {
      compileAndCompare("examples/mega65/dma-test2.c");
   }

   @Test
   public void testMega65DmaTest() throws IOException {
      compileAndCompare("examples/mega65/dma-test.c");
   }

   @Test
   public void testMega65MemoryMapTest() throws IOException {
      compileAndCompare("examples/mega65/memorymap-test.c");
   }

   @Test
   public void testMega65Addressing32bit() throws IOException {
      compileAndCompare("examples/mega65/32bit-addressing-mega65.c");
   }

   @Test
   public void testMega65HelloWorld() throws IOException {
      compileAndCompare("examples/mega65/helloworld-mega65.c");
   }

   @Test
   public void testMega65Hello() throws IOException {
      compileAndCompare("examples/mega65/hello-mega65.c");
   }

   @Test
   public void testMega65Vic4() throws IOException {
      compileAndCompare("examples/mega65/test-vic4.c");
   }

   @Test
   public void testMega65Raster65() throws IOException {
      compileAndCompare("examples/mega65/raster65.c");
   }

   @Test
   public void testMega65Dypp65() throws IOException {
      compileAndCompare("examples/mega65/dypp65.c");
   }

   @Test
   public void testAtariXlRasterbars() throws IOException {
      compileAndCompare("examples/atarixl/atarixl-rasterbars.c");
   }

   @Test
   public void testAtariXlHello() throws IOException {
      compileAndCompare("examples/atarixl/atarixl-hello.c");
   }

   @Test
   public void testAtari2600Sprites() throws IOException {
      compileAndCompare("examples/atari2600/atari2600-sprites.c");
   }

   @Test
   public void testAtari2600Demo() throws IOException {
      compileAndCompare("examples/atari2600/atari2600-demo.c");
   }

   @Test
   public void testVic20Raster() throws IOException {
      compileAndCompare("vic20-raster.c");
   }

   @Test
   public void testVic20Simple() throws IOException {
      compileAndCompare("vic20-simple.c");
   }

   @Test
   public void testVic20_3kSimple() throws IOException {
      compileAndCompare("vic20-3k-simple.c");
   }

   @Test
   public void testVic20_8kSimple() throws IOException {
      compileAndCompare("vic20-8k-simple.c");
   }

   @Test
   public void testPlus4KeyboardTest() throws IOException {
      compileAndCompare("plus4-keyboard-test.c");
   }

   @Test
   public void testPlus4Kbhit() throws IOException {
      compileAndCompare("plus4-kbhit.c");
   }

   @Test
   public void testPlatformPlus4Define() throws IOException {
      compileAndCompare("platform-plus4-define.c");
   }

   @Test
   public void testPlatformDefaultDefine() throws IOException {
      compileSuccessfully("rt/preprocessor/platform-default-define.c");
   }

   @Test
   public void testIncludeDefine() throws IOException {
      compileSuccessfully("rt/preprocessor/include-define.c");
   }

   @Test
   public void testStructPointerInts() throws IOException {
      compileAndCompare("struct-pointer-ints.c");
   }

   @Test
   public void testPlus4Walk() throws IOException {
      compileAndCompare("examples/plus4/plus4-randomwalk.c");
   }

   @Test
   public void testStars2() throws IOException {
      compileAndCompare("stars-2.c");
   }

   @Test
   public void testMultiply4() throws IOException {
      compileSuccessfully("rt/arithmetic/multiply-4.c");
   }

   /* TODO: Add support for var*var
   @Test
   public void testMultiply3() throws IOException {
      compileAndCompare("multiply-3.c");
   }
    */

   @Test
   public void testMultiply2() throws IOException {
      compileSuccessfully("rt/arithmetic/multiply-2.c");
   }

   @Test
   public void testMultiply1() throws IOException {
      compileSuccessfully("rt/arithmetic/multiply-1.c");
   }

   @Test
   public void testStructPointerToMember2() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-pointer-to-member-2.c");
   }

   @Test
   public void testStructPointerToMember() throws IOException {
      compileAndCompare("struct-pointer-to-member.c");
   }

   @Test
   public void testSizeOfInConstPointer() throws IOException {
      compileSuccessfully("rt/types/sizeof-in-const-pointer.c");
   }

   @Test
   public void testTod1() throws IOException {
      compileAndCompare("tod-1.c");
   }

   @Test
   public void testToUpper1() throws IOException {
      compileAndCompare("toupper-1.c");
   }

   @Test
   public void testPrintf19() throws IOException {
      compileAndCompare("printf-19.c");
   }

   @Test
   public void testPrintf18() throws IOException {
      compileAndCompare("printf-18.c");
   }

   @Test
   public void testPrintf17() throws IOException {
      compileAndCompare("printf-17.c");
   }

   @Test
   public void testPrintf15() throws IOException {
      compileAndCompare("printf-15.c");
   }

   @Test
   public void testPrintf14() throws IOException {
      compileAndCompare("printf-14.c");
   }

   @Test
   public void testPrintf12() throws IOException {
      compileAndCompare("printf-12.c");
   }

   @Test
   public void testPrintf11() throws IOException {
      compileAndCompare("printf-11.c");
   }

   @Test
   public void testPrintf10() throws IOException {
      compileAndCompare("printf-10.c");
   }

   @Test
   public void testPrintf1() throws IOException {
      compileAndCompare("printf-1.c");
   }

   @Test
   public void testProblemNegateConst() throws IOException {
      compileAndCompare("problem-negate-const.c");
   }

   @Test
   public void testProblemStructInlineParameter1() throws IOException {
      compileAndCompare("problem-struct-inline-parameter-1.c");
   }

   @Test
   public void testProblemStructInlineParameter() throws IOException {
      compileAndCompare("problem-struct-inline-parameter.c");
   }

   @Test
   public void testPrimes10002() throws IOException {
      compileAndCompare("primes-1000-2.c");
   }

   @Test
   public void testPostIncrementProblem4() throws IOException {
      compileSuccessfully("rt/expressions/post-increment-problem-4.c");
   }

   @Test
   public void testPostIncrementProblem3() throws IOException {
      compileSuccessfully("rt/expressions/post-increment-problem-3.c");
   }

   @Test
   public void testPostIncrementProblem2() throws IOException {
      compileSuccessfully("rt/expressions/post-increment-problem-2.c");
   }

   @Test
   public void testPostIncrementProblem() throws IOException {
      compileSuccessfully("rt/expressions/post-increment-problem.c");
   }

   @Test
   public void testStrncat0() throws IOException {
      compileSuccessfully("rt/strings/strncat-0.c");
   }

   @Test
   public void testIncludes3() throws IOException {
      compileSuccessfully("rt/preprocessor/includes/includes-3.c");
   }

   @Test
   public void testIncludes2() throws IOException {
      compileSuccessfully("rt/preprocessor/includes/includes-2.c");
   }

   @Test
   public void testIncludes1() throws IOException {
      compileSuccessfully("rt/preprocessor/includes/includes-1.c");
   }

   @Test
   public void testCStyleDeclVarMultiple() throws IOException {
      compileSuccessfully("rt/declarations/cstyle-decl-var-multiple.c");
   }

   @Test
   public void testCStyleDeclVar() throws IOException {
      compileSuccessfully("rt/declarations/cstyle-decl-var.c");
   }

   @Test
   public void testCStyleDeclFunctionIntrinsic() throws IOException {
      compileAndCompare("cstyle-decl-function-intrinsic.c");
   }

   @Test
   public void testCStyleDeclFunction() throws IOException {
      compileSuccessfully("rt/declarations/cstyle-decl-function.c");
   }

   @Test
   public void testPreprocessor17() throws IOException {
      compileSuccessfully("rt/preprocessor/preprocessor-17.c");
   }

   @Test
   public void testPreprocessor16() throws IOException {
      compileAndCompare("preprocessor-16.c");
   }

   @Test
   public void testPreprocessor14() throws IOException {
      compileSuccessfully("rt/preprocessor/preprocessor-14.c");
   }

   @Test
   public void testPreprocessor13() throws IOException {
      compileSuccessfully("rt/preprocessor/preprocessor-13.c");
   }

   @Test
   public void testPreprocessor12() throws IOException {
      compileSuccessfully("rt/preprocessor/preprocessor-12.c");
   }

   @Test
   public void testPreprocessor11() throws IOException {
      compileSuccessfully("rt/preprocessor/preprocessor-11.c");
   }

   @Test
   public void testPreprocessor9() throws IOException {
      compileSuccessfully("rt/preprocessor/preprocessor-9.c");
   }

   @Test
   public void testPreprocessor8() throws IOException {
      compileAndCompare("preprocessor-8.c");
   }

   @Test
   public void testPreprocessor7() throws IOException {
      compileAndCompare("preprocessor-7.c");
   }

   @Test
   public void testPreprocessor6() throws IOException {
      compileSuccessfully("rt/preprocessor/preprocessor-6.c");
   }

   @Test
   public void testPreprocessor5() throws IOException {
      compileSuccessfully("rt/preprocessor/preprocessor-5.c");
   }

   @Test
   public void testPreprocessor4() throws IOException {
      compileSuccessfully("rt/preprocessor/preprocessor-4.c");
   }

   @Test
   public void testPreprocessor3() throws IOException {
      compileSuccessfully("rt/preprocessor/preprocessor-3.c");
   }

   @Test
   public void testPreprocessor2() throws IOException {
      compileSuccessfully("rt/preprocessor/preprocessor-2.c");
   }

   @Test
   public void testPreprocessor1() throws IOException {
      compileSuccessfully("rt/preprocessor/preprocessor-1.c");
   }

   @Test
   public void testPreprocessor0() throws IOException {
      compileSuccessfully("rt/preprocessor/preprocessor-0.c");
   }

   @Test
   public void testMaCoalesceProblem() throws IOException {
      compileAndCompare("ma_coalesce_problem.c");
   }

   @Test
   public void testVarModelMaMem5() throws IOException {
      compileSuccessfully("rt/memory/varmodel-ma_mem-5.c");
   }

   @Test
   public void testVarModelMaMem4() throws IOException {
      compileSuccessfully("rt/memory/varmodel-ma_mem-4.c");
   }

   @Test
   public void testVarModelMaMem3() throws IOException {
      compileSuccessfully("rt/memory/varmodel-ma_mem-3.c");
   }

   @Test
   public void testVarModelMaMem2() throws IOException {
      compileSuccessfully("rt/memory/varmodel-ma_mem-2.c");
   }

   @Test
   public void testVarModelMaMem() throws IOException {
      compileSuccessfully("rt/memory/varmodel-ma_mem.c");
   }

   @Test
   public void testVarModelMem1() throws IOException {
      compileSuccessfully("rt/memory/varmodel-mem-1.c");
   }

   @Test
   public void testMillforkPlasma() throws IOException {
      compileAndCompare("millfork-benchmarks/plasma-kc.c");
   }

   @Test
   public void testMillforkRomsum() throws IOException {
      compileAndCompare("millfork-benchmarks/romsum-kc.c");
   }

   @Test
   public void testMillforkSieve() throws IOException {
      compileAndCompare("millfork-benchmarks/sieve-kc.c");
   }

   @Test
   public void testMillforkLinkedlist() throws IOException {
      compileAndCompare("millfork-benchmarks/linkedlist-kc.c");
   }

   @Test
   public void testSqrDelta() throws IOException {
      compileSuccessfully("rt/algorithms/sqr-delta.c");
   }

   @Test
   public void testRegister0() throws IOException {
      compileAndCompare("register-0.c");
   }

   // TODO: Fix this. Currently a volatile __address() variable can still be optimized away completely.
   //@Test
   //public void testAddress7() throws IOException {
   //   compileAndCompare("address-7.c", log());
   //}

   @Test
   public void testAddress9() throws IOException {
      compileSuccessfully("rt/addresses/address-9.c");
   }

   @Test
   public void testAddressWithExpressionValue() throws IOException {
      compileSuccessfully("rt/addresses/address-with-expression-value.c");
   }

   @Test
   public void testAddress8() throws IOException {
      compileSuccessfully("rt/addresses/address-8.c");
   }

   @Test
   public void testAddress6() throws IOException {
      compileAndCompare("address-6.c");
   }

   @Test
   public void testAddress5() throws IOException {
      compileAndCompare("address-5.c");
   }

   @Test
   public void testAddress4() throws IOException {
      compileSuccessfully("rt/addresses/address-4.c");
   }

   @Test
   public void testAddress3() throws IOException {
      compileSuccessfully("rt/addresses/address-3.c");
   }

   @Test
   public void testAddress2() throws IOException {
      compileSuccessfully("rt/addresses/address-2.c");
   }

   @Test
   public void testAddress1() throws IOException {
      compileSuccessfully("rt/addresses/address-1.c");
   }

   @Test
   public void testAddress0() throws IOException {
      compileSuccessfully("rt/addresses/address-0.c");
   }

   @Test
   public void testVolatile2() throws IOException {
      compileSuccessfully("rt/declarations/volatile-2.c");
   }

   @Test
   public void testVolatile1() throws IOException {
      compileSuccessfully("rt/declarations/volatile-1.c");
   }

   @Test
   public void testVolatile0() throws IOException {
      compileSuccessfully("rt/declarations/volatile-0.c");
   }

   @Test
   public void testNomodify4() throws IOException {
      compileAndCompare("nomodify-4.c");
   }

   @Test
   public void testNomodify3() throws IOException {
      compileSuccessfully("rt/declarations/nomodify-3.c");
   }

   @Test
   public void testKernalLoad() throws IOException {
      compileAndCompare("examples/c64/kernalload/kernalload.c");
   }

   @Test
   public void testKrillLoad() throws IOException {
      compileAndCompare("examples/c64/krillload/krillload.c");
   }


   @Test
   public void testUnaryPlus() throws IOException {
      compileSuccessfully("rt/expressions/unary-plus.c");
   }

   @Test
   public void testConstDeclaration() throws IOException {
      compileSuccessfully("rt/constants/const-declaration.c");
   }

   @Test
   public void testStaticRegisterOptimizationProblem() throws IOException {
      compileSuccessfully("rt/register-allocation/static-register-optimization-problem.c");
   }

   @Test
   public void testDeclaredSsaVar0() throws IOException {
      compileSuccessfully("rt/memory/declared-ssa-var-0.c");
   }

   @Test
   public void testDeclaredMemoryVar8() throws IOException {
      compileSuccessfully("rt/memory/declared-memory-var-8.c");
   }

   @Test
   public void testDeclaredMemoryVar7() throws IOException {
      compileSuccessfully("rt/memory/declared-memory-var-7.c");
   }

   @Test
   public void testDeclaredMemoryVar6() throws IOException {
      compileSuccessfully("rt/memory/declared-memory-var-6.c");
   }

   @Test
   public void testDeclaredMemoryVar5() throws IOException {
      compileSuccessfully("rt/memory/declared-memory-var-5.c");
   }

   @Test
   public void testDeclaredMemoryVar4() throws IOException {
      compileSuccessfully("rt/memory/declared-memory-var-4.c");
   }

   @Test
   public void testDeclaredMemoryVar3() throws IOException {
      compileSuccessfully("rt/memory/declared-memory-var-3.c");
   }

   @Test
   public void testDeclaredMemoryVar2() throws IOException {
      compileSuccessfully("rt/memory/declared-memory-var-2.c");
   }

   @Test
   public void testDeclaredMemoryVar1() throws IOException {
      compileSuccessfully("rt/memory/declared-memory-var-1.c");
   }

   @Test
   public void testDeclaredMemoryVar0() throws IOException {
      compileSuccessfully("rt/memory/declared-memory-var-0.c");
   }

   @Test
   public void testBankedPhiCase1Near0() throws IOException {
      compileAndCompare("call-banked-phi-case-1-near-0.c");
   }

   @Test
   public void testBankedPhiCase1Near1() throws IOException {
      compileAndCompare("call-banked-phi-case-1-near-1.c");
   }

   @Test
   public void testBankedPhiCase2Close0() throws IOException {
      compileAndCompare("call-banked-phi-case-2-close-0.c");
   }

   @Test
   public void testBankedPhiCase2Close1() throws IOException {
      compileAndCompare("call-banked-phi-case-2-close-1.c");
   }

   @Test
   public void testBankedPhiCase3Near0() throws IOException {
      compileAndCompare("call-banked-phi-case-3-near-0.c");
   }

   @Test
   public void testBankedPhiCase3Near1() throws IOException {
      compileAndCompare("call-banked-phi-case-3-near-1.c");
   }

   @Test
   public void testBankedPhiCase4Near0() throws IOException {
      compileAndCompare("call-banked-phi-case-4-near-0.c");
   }

   @Test
   public void testBankedPhiCase4Near1() throws IOException {
      compileAndCompare("call-banked-phi-case-4-near-1.c");
   }

   @Test
   public void testBankedPhiCase5Far0() throws IOException {
      compileAndCompare("call-banked-phi-case-5-far-0.c");
   }

   @Test
   public void testBankedPhiCase5Far1() throws IOException {
      compileAndCompare("call-banked-phi-case-5-far-1.c");
   }

   @Test
   public void testBankedPhiCase6Close0() throws IOException {
      compileAndCompare("call-banked-phi-case-6-close-0.c");
   }

   @Test
   public void testBankedPhiCase6Close1() throws IOException {
      compileAndCompare("call-banked-phi-case-6-close-1.c");
   }

   @Test
   public void testBankedPhiMemvars() throws IOException {
      compileAndCompare("call-banked-phi-memvars.c");
   }


   @Test
   public void testBankedStackCase2Close0() throws IOException {
      compileAndCompare("call-banked-stack-case-2-close-0.c");
   }


   @Test
   public void testProcedureCallingConventionStack13() throws IOException {
      compileSuccessfully("rt/stack-calls/procedure-callingconvention-stack-13.c");
   }

   @Test
   public void testProcedureCallingConventionStack12() throws IOException {
      compileAndCompare("procedure-callingconvention-stack-12.c");
   }

   @Test
   public void testProcedureCallingConventionStack11() throws IOException {
      compileAndCompare("procedure-callingconvention-stack-11.c");
   }

   @Test
   public void testProcedureCallingConventionStack10() throws IOException {
      compileAndCompare("procedure-callingconvention-stack-10.c");
   }

   @Test
   public void testProcedureCallingConventionStack9() throws IOException {
      compileAndCompare("procedure-callingconvention-stack-9.c");
   }

   @Test
   public void testProcedureCallingConventionStack8() throws IOException {
      compileAndCompare("procedure-callingconvention-stack-8.c");
   }

   @Test
   public void testProcedureCallingConventionStack7() throws IOException {
      compileAndCompare("procedure-callingconvention-stack-7.c");
   }

   /*
   @Test
   public void testProcedureCallingConventionStack6() throws IOException {
      compileAndCompare("procedure-callingconvention-stack-6.c", log()); //, log().verboseCreateSsa().verboseParse().verboseStatementSequence());
   }
   */

   @Test
   public void testProcedureCallingConventionStack5() throws IOException {
      compileSuccessfully("rt/stack-calls/procedure-callingconvention-stack-5.c"); //, log().verboseCreateSsa().verboseParse().verboseStatementSequence());
   }

   @Test
   public void testProcedureCallingConventionStack4() throws IOException {
      compileSuccessfully("rt/stack-calls/procedure-callingconvention-stack-4.c"); //, log().verboseCreateSsa().verboseParse().verboseStatementSequence());
   }

   @Test
   public void testProcedureCallingConventionStack3() throws IOException {
      compileSuccessfully("rt/stack-calls/procedure-callingconvention-stack-3.c"); //, log().verboseCreateSsa().verboseParse().verboseStatementSequence());
   }

   @Test
   public void testProcedureCallingConventionStack2() throws IOException {
      compileSuccessfully("rt/stack-calls/procedure-callingconvention-stack-2.c"); //, log().verboseCreateSsa().verboseParse().verboseStatementSequence());
   }

   @Test
   public void testProcedureCallingConventionStack1() throws IOException {
      compileSuccessfully("rt/stack-calls/procedure-callingconvention-stack-1.c");
   }

   @Test
   public void testProcedureCallingConventionStack0() throws IOException {
      compileSuccessfully("rt/stack-calls/procedure-callingconvention-stack-0.c");
   }

   @Test
   public void testSignedCharComparison() throws IOException {
      compileSuccessfully("rt/conditions/signed-char-comparison.c");
   }

   @Test
   public void testBitmapLineAnim2() throws IOException {
      compileAndCompare("bitmap-line-anim-2.c");
   }

   @Test
   public void testBitmapLineAnim1() throws IOException {
      compileAndCompare("bitmap-line-anim-1.c");
   }

   @Test
   public void testStackRelativeAddressing() throws IOException {
      compileAndCompare("stack-relative-addressing.c");
   }

   @Test
   public void testStringPointerProblem() throws IOException {
      compileSuccessfully("rt/strings/string-pointer-problem.c");
   }

   @Test
   public void testZpCode() throws IOException {
      compileAndCompare("examples/c64/zpcode/zpcode.c");
   }

   @Test
   public void testConstBool0() throws IOException {
      compileSuccessfully("rt/constants/const-bool-0.c");
   }

   @Test
   public void testAsmCullingJmp() throws IOException {
      compileAndCompare("asm-culling-jmp.c");
   }

   @Test
   public void testZeropageDetectAdvanced() throws IOException {
      compileSuccessfully("rt/zero-page/zeropage-detect-advanced.c");
   }

   @Test
   public void testKickasmUsesPreventDeletion() throws IOException {
      compileAndCompare("kickasm-uses-prevent-deletion.c");
   }

   @Test
   public void testAsmUses0() throws IOException {
      compileAndCompare("asm-uses-0.c");
   }

   // TODO: Fix inline kickasm uses handling of used variables. https://gitlab.com/camelot/kickc/issues/296
   /*
   @Test
   public void testKickasmUses1() throws IOException {
      compileAndCompare("kickasm-uses-1.c");
   }

   @Test
   public void testKickasmUses0() throws IOException {
      compileAndCompare("kickasm-uses-0.c");
   }
   */


   @Test
   public void testBitmapCircleStandalone() throws IOException {
      compileAndCompare("bitmap-circle-standalone.c");
   }

   @Test
   public void testBitmapCircle2() throws IOException {
      compileAndCompare("bitmap-circle-2.c");
   }

   @Test
   public void testBitmapCircle() throws IOException {
      compileAndCompare("bitmap-circle.c");
   }

   // TODO: Optimize comparisons with values outside the range of types https://gitlab.com/camelot/kickc/issues/291
   @Test
   public void testOptimizeUnsignedComparisons() throws IOException {
      compileSuccessfully("rt/conditions/optimize-unsigned-comparisons.c");
   }

   @Test
   public void testLoopHeadTrivial1() throws IOException {
      compileSuccessfully("rt/loops/loophead-trivial-1.c");
   }

   // TODO: Fix loop head problem! https://gitlab.com/camelot/kickc/issues/290
   @Test
   public void testLoopheadProblem3() throws IOException {
      compileAndCompare("loophead-problem-3.c");
   }

   // TODO: Fix loop head problem! https://gitlab.com/camelot/kickc/issues/290
   @Test
   public void testLoopheadProblem2() throws IOException {
      compileSuccessfully("rt/loops/loophead-problem-2.c");
   }

   // TODO: Fix loop head problem! https://gitlab.com/camelot/kickc/issues/261
   @Test
   public void testLoopheadProblem() throws IOException {
      compileSuccessfully("rt/loops/loophead-problem.c");
   }

   @Test
   public void testPointerPlusSignedWord() throws IOException {
      compileSuccessfully("rt/pointers/pointer-plus-signed-word.c");
   }

   @Test
   public void testAsmMnemonicNames() throws IOException {
      compileAndCompare("asm-mnemonic-names.c");
   }

   @Test
   public void testParseNegatedStructRef() throws IOException {
      compileAndCompare("parse-negated-struct-ref.c");
   }

   @Test
   public void testLongPointer0() throws IOException {
      compileAndCompare("long-pointer-0.c");
   }

   @Test
   public void testPointerAnding() throws IOException {
      compileSuccessfully("rt/pointers/pointer-anding.c");
   }

   @Test
   public void testForcedZeropage() throws IOException {
      compileAndCompare("forced-zeropage.c");
   }

   //@Test
   //public void testFunctionInfiniteLoop() throws IOException {
   //   compileAndCompare("function-infinite-loop.c");
   //}

   @Test
   public void testCodeAfterReturn1() throws IOException {
      compileSuccessfully("rt/control-flow/code-after-return-1.c");
   }

   @Test
   public void testCodeAfterReturn() throws IOException {
      compileSuccessfully("rt/control-flow/code-after-return.c");
   }

   @Test
   public void testStringEscapes10() throws IOException {
      compileSuccessfully("rt/strings/string-escapes-10.c");
   }

   @Test
   public void testStringEscapes9() throws IOException {
      compileSuccessfully("rt/strings/string-escapes-9.c");
   }

   @Test
   public void testStringEscapes8() throws IOException {
      compileSuccessfully("rt/strings/string-escapes-8.c");
   }

   @Test
   public void testStringEscapes7() throws IOException {
      compileSuccessfully("rt/strings/string-escapes-7.c");
   }

   @Test
   public void testStringEscapes6() throws IOException {
      compileSuccessfully("rt/strings/string-escapes-6.c");
   }

   @Test
   public void testStringEscapes5() throws IOException {
      compileSuccessfully("rt/strings/string-escapes-5.c");
   }

   @Test
   public void testStringEscapes4() throws IOException {
      compileAndCompare("string-escapes-4.c");
   }

   @Test
   public void testStringEscapes3() throws IOException {
      compileSuccessfully("rt/strings/string-escapes-3.c");
   }

   @Test
   public void testStringEscapes2() throws IOException {
      compileAndCompare("string-escapes-2.c");
   }

   @Test
   public void testStringEscapes1() throws IOException {
      compileSuccessfully("rt/strings/string-escapes-1.c");
   }

   @Test
   public void testStringEscapes0() throws IOException {
      compileSuccessfully("rt/strings/string-escapes-0.c");
   }

   @Test
   public void testSwitch4() throws IOException {
      compileSuccessfully("rt/control-flow/switch-4.c");
   }

   @Test
   public void testSwitch2() throws IOException {
      compileSuccessfully("rt/control-flow/switch-2.c");
   }

   @Test
   public void testSwitch1() throws IOException {
      compileSuccessfully("rt/control-flow/switch-1.c");
   }

   @Test
   public void testSwitch0() throws IOException {
      compileSuccessfully("rt/control-flow/switch-0.c");
   }

   @Test
   public void testInlineAsmUses1() throws IOException {
      compileAndCompare("inline-asm-uses-1.c");
   }

   @Test
   public void testInlineAsmMaVar() throws IOException {
      compileAndCompare("inline-asm-ma-var.c");
   }

   @Test
   public void testInlineAsmParam() throws IOException {
      compileAndCompare("inline-asm-param.c");
   }

   @Test
   public void testAtariTempest() throws IOException {
      compileAndCompare("complex/ataritempest/ataritempest.c");
   }

   @Test
   public void testXMega65() throws IOException {
      compileAndCompare("complex/xmega65/xmega65.c");
   }

   @Test
   public void testLinking() throws IOException {
      compileAndCompare("examples/c64/linking/linking.c");
   }

   @Test
   public void testNmiSamples() throws IOException {
      compileAndCompare("examples/c64/nmisamples/nmisamples.c");
   }

   @Test
   public void testEncodingAtascii() throws IOException {
      compileSuccessfully("rt/strings/encoding-atascii.c");
   }

   @Test
   public void testEncodingLiteralChar() throws IOException {
      compileSuccessfully("rt/strings/encoding-literal-char.c");
   }

   @Test
   public void testKcKaStringEncoding() throws IOException {
      compileAndCompare("kc-ka-string-encoding.c");
   }

   @Test
   public void testGlobalPcMultiple() throws IOException {
      compileAndCompare("global-pc-multiple.c");
   }

   @Test
   public void testStructPosFill() throws IOException {
      compileAndCompare("struct-pos-fill.c");
   }

   @Test
   public void testDannyJoystickProblem() throws IOException {
      compileAndCompare("danny-joystick-problem.c");
   }

   @Test
   public void testZeropageSinus() throws IOException {
      compileAndCompare("zeropage-sinus.c");
   }

   @Test
   public void testProcessorPortTest() throws IOException {
      compileAndCompare("processor-port-test.c");
   }

   @Test
   public void testSieveMin() throws IOException {
      compileAndCompare("sieve-min.c");
   }

   @Test
   public void testCoalesceAssignment() throws IOException {
      compileSuccessfully("rt/register-allocation/coalesce-assignment.c");
   }

   @Test
   public void testCoalesceSpeedTest() throws IOException {
      compileAndCompare("coalesce-speed-test.c");
   }

   @Test
   public void testArray16bitInit() throws IOException {
      compileAndCompare("array-16bit-init.c");
   }

   @Test
   public void testArray16bitLookup() throws IOException {
      compileSuccessfully("rt/arrays/array-16bit-lookup.c");
   }

   @Test
   public void testZeropageOverflow() throws IOException {
      compileSuccessfully("rt/zero-page/zeropage-overflow.c");
   }

   @Test
   public void testZeropageExhausted() throws IOException {
      compileSuccessfully("rt/zero-page/zeropage-exhausted.c");
   }

   @Test
   public void testPlatformAsm6502() throws IOException {
      compileAndCompare("platform-asm6502.c");
   }

   @Test
   public void testEuclid3() throws IOException {
      compileAndCompare("euclid-3.c");
   }

   @Test
   public void testEuclidProblem2() throws IOException {
      compileSuccessfully("rt/algorithms/euclid-problem-2.c");
   }

   @Test
   public void testEuclidProblem() throws IOException {
      compileSuccessfully("rt/algorithms/euclid-problem.c");
   }

   @Test
   public void testProblemNegativeWordConst() throws IOException {
      compileSuccessfully("rt/constants/problem-negative-word-const.c");
   }

   //@Test
   //public void testProblemConstAddition() throws IOException {
   //   compileAndCompare("problem-const-addition.c", log());
   //}

   @Test
   public void testInnerIndexProblem() throws IOException {
      compileAndCompare("inner-index-problem.c");
   }

   @Test
   public void testInnerIncrementProblem() throws IOException {
      compileSuccessfully("rt/expressions/inner-increment-problem.c");
   }

   @Test
   public void testFillSquare() throws IOException {
      compileSuccessfully("rt/screen/fill-square.c");
   }

   @Test
   public void testNesArray() throws IOException {
      compileSuccessfully("rt/arrays/nes-array.c");
   }

   @Test
   public void testLiverangeProblem0() throws IOException {
      compileSuccessfully("rt/register-allocation/liverange-problem-0.c");
   }

   @Test
   public void testCiaTimerCyclecount() throws IOException {
      compileAndCompare("cia-timer-cyclecount.c");
   }

   @Test
   public void testCiaTimerSimple() throws IOException {
      compileAndCompare("cia-timer-simple.c");
   }

   @Test
   public void testArraysInitKasm0() throws IOException {
      compileAndCompare("arrays-init-kasm-0.c");
   }

   @Test
   public void testArraysInitKasm1() throws IOException {
      compileAndCompare("arrays-init-kasm-1.c");
   }

   @Test
   public void testCordicAtan2Clear() throws IOException {
      compileAndCompare("cordic-atan2-clear.c");
   }

   @Test
   public void testCordicAtan2_16() throws IOException {
      compileAndCompare("cordic-atan2-16.c");
   }

   @Test
   public void testCordicAtan2_8() throws IOException {
      compileAndCompare("cordic-atan2.c");
   }

   @Test
   public void testDefaultFont() throws IOException {
      compileSuccessfully("rt/screen/default-font.c");
   }

   @Test
   public void testFontHexShow() throws IOException {
      compileAndCompare("font-hex-show.c");
   }

   @Test
   public void testMemcpy1() throws IOException {
      compileSuccessfully("rt/memory/memcpy-1.c");
   }

   @Test
   public void testMemcpy0() throws IOException {
      compileAndCompare("memcpy-0.c");
   }

   @Test
   public void testBitmapPlot3() throws IOException {
      compileAndCompare("bitmap-plot-3.c");
   }

   @Test
   public void testBitmapPlot0() throws IOException {
      compileAndCompare("bitmap-plot-0.c");
   }

   @Test
   public void testCallParameterAutocast() throws IOException {
      compileAndCompare("call-parameter-autocast.c");
   }

   @Test
   public void testPointerVoid3() throws IOException {
      compileSuccessfully("rt/pointers/pointer-void-3.c");
   }

   @Test
   public void testPointerVoid2() throws IOException {
      compileAndCompare("pointer-void-2.c");
   }

   @Test
   public void testPointerVoid1() throws IOException {
      compileAndCompare("pointer-void-1.c");
   }

   @Test
   public void testPointerVoid0() throws IOException {
      compileSuccessfully("rt/pointers/pointer-void-0.c");
   }

   @Test
   public void testEnum8() throws IOException {
      compileSuccessfully("rt/types/enum-8.c");
   }

   @Test
   public void testEnum7() throws IOException {
      compileSuccessfully("rt/types/enum-7.c");
   }

   @Test
   public void testEnum6() throws IOException {
      compileSuccessfully("rt/types/enum-6.c");
   }

   @Test
   public void testEnum5() throws IOException {
      compileSuccessfully("rt/types/enum-5.c");
   }

   @Test
   public void testEnum4() throws IOException {
      compileSuccessfully("rt/types/enum-4.c");
   }

   @Test
   public void testEnum3() throws IOException {
      compileSuccessfully("rt/types/enum-3.c");
   }

   @Test
   public void testEnum2() throws IOException {
      compileSuccessfully("rt/types/enum-2.c");
   }

   @Test
   public void testEnum1() throws IOException {
      compileSuccessfully("rt/types/enum-1.c");
   }

   @Test
   public void testEnum0() throws IOException {
      compileSuccessfully("rt/types/enum-0.c");
   }

   @Test
   public void testPointerConstTypedef() throws IOException {
      compileSuccessfully("rt/pointers/pointer-const-typedef.c");
   }

   @Test
   public void testTypedef9() throws IOException {
      compileSuccessfully("rt/types/typedef-9.c");
   }

   @Test
   public void testTypedef8() throws IOException {
      compileSuccessfully("rt/types/typedef-8.c");
   }

   @Test
   public void testTypedef7() throws IOException {
      compileSuccessfully("rt/types/typedef-7.c");
   }

   @Test
   public void testTypedef6() throws IOException {
      compileSuccessfully("rt/types/typedef-6.c");
   }

   @Test
   public void testTypedef5() throws IOException {
      compileSuccessfully("rt/types/typedef-5.c");
   }

   @Test
   public void testTypedef4() throws IOException {
      compileSuccessfully("rt/types/typedef-4.c");
   }

   @Test
   public void testTypedef3() throws IOException {
      compileSuccessfully("rt/types/typedef-3.c");
   }

   @Test
   public void testTypedef2() throws IOException {
      compileSuccessfully("rt/types/typedef-2.c");
   }

   @Test
   public void testTypedef1() throws IOException {
      compileSuccessfully("rt/types/typedef-1.c");
   }

   @Test
   public void testTypedef0() throws IOException {
      compileSuccessfully("rt/types/typedef-0.c");
   }

   // TODO: Optimize unused IRQ's away (and other unused funtions that reference each other circularly)
   @Test
   public void testUnusedIrq() throws IOException {
      compileAndCompare("unused-irq.c");
   }

   @Test
   public void testNumberTernaryFail2() throws IOException {
      compileAndCompare("number-ternary-fail-2.c");
   }

   @Test
   public void testNumberTernaryFail() throws IOException {
      compileSuccessfully("rt/types/number-ternary-fail.c");
   }

   @Test
   public void testNumberTernaryFail3() throws IOException {
      compileSuccessfully("rt/types/number-ternary-fail-3.c");
   }

   @Test
   public void testInitializer0() throws IOException {
      compileSuccessfully("rt/declarations/initializer-0.c");
   }

   @Test
   public void testInitializer1() throws IOException {
      compileSuccessfully("rt/declarations/initializer-1.c");
   }

   @Test
   public void testInitializer2() throws IOException {
      compileSuccessfully("rt/declarations/initializer-2.c");
   }

   @Test
   public void testInitializer3() throws IOException {
      compileSuccessfully("rt/declarations/initializer-3.c");
   }

   @Test
   public void testInitializer4() throws IOException {
      compileSuccessfully("rt/declarations/initializer-4.c");
   }

   @Test
   public void testInitializer5() throws IOException {
      compileSuccessfully("rt/declarations/initializer-5.c");
   }

   /*
   @Test
   public void testProblemInlineStructReturn() throws IOException {
      compileAndCompare("problem-inline-struct-return.c", log().verboseCreateSsa());
   }
   */

   @Test
   public void testStructPtr35() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-35.c");
   }

   @Test
   public void testStructPtr34() throws IOException {
      compileAndCompare("struct-ptr-34.c");
   }

   @Test
   public void testStructPtr33() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-33.c");
   }

   @Test
   public void testStructPtr32() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-32.c");
   }

   @Test
   public void testStructPtr31() throws IOException {
      compileAndCompare("struct-ptr-31.c");
   }

   @Test
   public void testStructPtr30() throws IOException {
      compileAndCompare("struct-ptr-30.c");
   }

   @Test
   public void testStructPtr29() throws IOException {
      compileAndCompare("struct-ptr-29.c");
   }

   @Test
   public void testStructPtr28() throws IOException {
      compileAndCompare("struct-ptr-28.c");
   }

   @Test
   public void testStructPtr26() throws IOException {
      compileAndCompare("struct-ptr-26.c");
   }

   @Test
   public void testStructPtr25() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-25.c");
   }

   @Test
   public void testStructPtr24() throws IOException {
      compileAndCompare("struct-ptr-24.c");
   }

   @Test
   public void testStructPtr23() throws IOException {
      compileAndCompare("struct-ptr-23.c");
   }

   @Test
   public void testStructPtr22() throws IOException {
      compileAndCompare("struct-ptr-22.c");
   }

   @Test
   public void testStructPtr21() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-21.c");
   }

   @Test
   public void testStructPtr20() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-20.c");
   }

   @Test
   public void testStructPtr19() throws IOException {
      compileAndCompare("struct-ptr-19.c");
   }

   @Test
   public void testStructPtr18() throws IOException {
      compileAndCompare("struct-ptr-18.c");
   }

   @Test
   public void testStructPtr17() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-17.c");
   }

   @Test
   public void testStructPtr16() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-16.c");
   }

   @Test
   public void testStructPtr15() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-15.c");
   }

   @Test
   public void testStructPtr14() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-14.c");
   }

   @Test
   public void testStructPtr13() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-13.c");
   }

   @Test
   public void testStructPtr12Ref() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-12-ref.c");
   }

   @Test
   public void testStructPtr12() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-12.c");
   }

   @Test
   public void testStructPtr11() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-11.c");
   }

   @Test
   public void testStructPtr10() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-10.c");
   }

   @Test
   public void testStructPtr9() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-9.c");
   }

   @Test
   public void testStructPtr8() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-8.c");
   }

   @Test
   public void testStructPtr7() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-7.c");
   }

   @Test
   public void testStructPtr6() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-6.c");
   }

   @Test
   public void testStructPtr5() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-5.c");
   }

   @Test
   public void testStructPtr4() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-4.c");
   }

   @Test
   public void testStructPtr3() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-3.c");
   }

   @Test
   public void testStructPtr2() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-2.c");
   }

   @Test
   public void testStructPtr1() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-1.c");
   }

   @Test
   public void testStructPtr0() throws IOException {
      compileSuccessfully("rt/struct-pointers/struct-ptr-0.c");
   }



   @Test
   public void testStructDirectives() throws IOException {
      compileSuccessfully("rt/structs/struct-directives.c");
   }

   @Test
   public void testIntermediatesStruct() throws IOException {
      compileSuccessfully("rt/optimization/intermediates-struct.c");
   }

   @Test
   public void testIntermediatesSimple() throws IOException {
      compileSuccessfully("rt/optimization/intermediates-simple.c");
   }


   @Test
   public void testWeeipIpV4() throws IOException {
      compileSuccessfully("rt/algorithms/weeip-ipv4.c");
   }

   @Test
   public void testWeeipChecksum() throws IOException {
      compileSuccessfully("rt/algorithms/weeip-checksum.c");
   }

   @Test
   public void testWeeipBbbsList() throws IOException {
      compileAndCompare("weeip-bbslist.c");
   }

   @Test
   public void testUnion13() throws IOException {
      compileSuccessfully("rt/unions/union-13.c");
   }

   @Test
   public void testUnion12() throws IOException {
      compileSuccessfully("rt/unions/union-12.c");
   }

   @Test
   public void testUnion11() throws IOException {
      compileSuccessfully("rt/unions/union-11.c");
   }

   @Test
   public void testUnion10() throws IOException {
      compileSuccessfully("rt/unions/union-10.c");
   }

   @Test
   public void testUnion9() throws IOException {
      compileSuccessfully("rt/unions/union-9.c");
   }

   @Test
   public void testUnion8() throws IOException {
      compileSuccessfully("rt/unions/union-8.c");
   }

   @Test
   public void testUnion7() throws IOException {
      compileAndCompare("union-7.c");
   }

   @Test
   public void testUnion6() throws IOException {
      compileSuccessfully("rt/unions/union-6.c");
   }

   @Test
   public void testUnion5() throws IOException {
      compileSuccessfully("rt/unions/union-5.c");
   }

   @Test
   public void testUnion4() throws IOException {
      compileSuccessfully("rt/unions/union-4.c");
   }

   @Test
   public void testUnion3() throws IOException {
      compileSuccessfully("rt/unions/union-3.c");
   }

   @Test
   public void testUnion2() throws IOException {
      compileSuccessfully("rt/unions/union-2.c");
   }

   @Test
   public void testUnion1() throws IOException {
      compileSuccessfully("rt/unions/union-1.c");
   }

   @Test
   public void testUnion0() throws IOException {
      compileSuccessfully("rt/unions/union-0.c");
   }

   @Test
   public void testStruct49() throws IOException {
      compileAndCompare("struct-49.c");
   }

   @Test
   public void testStruct48() throws IOException {
      compileAndCompare("struct-48.c");
   }

   @Test
   public void testStruct47() throws IOException {
      compileAndCompare("struct-47.c");
   }

   @Test
   public void testStruct46() throws IOException {
      compileAndCompare("struct-46.c");
   }

   @Test
   public void testStruct45() throws IOException {
      compileAndCompare("struct-45.c");
   }

   @Test
   public void testStruct44() throws IOException {
      compileAndCompare("struct-44.c");
   }

   @Test
   public void testStruct43() throws IOException {
      compileSuccessfully("rt/structs/struct-43.c");
   }

   @Test
   public void testStruct42() throws IOException {
      compileSuccessfully("rt/structs/struct-42.c");
   }

   @Test
   public void testStruct41() throws IOException {
      compileSuccessfully("rt/structs/struct-41.c");
   }

   @Test
   public void testStruct40() throws IOException {
      compileSuccessfully("rt/structs/struct-40.c");
   }

   @Test
   public void testStruct39() throws IOException {
      compileSuccessfully("rt/structs/struct-39.c");
   }

   @Test
   public void testStruct38() throws IOException {
      compileSuccessfully("rt/structs/struct-38.c");
   }

   @Test
   public void testStruct37() throws IOException {
      compileSuccessfully("rt/structs/struct-37.c");
   }

   @Test
   public void testStruct36() throws IOException {
      compileSuccessfully("rt/structs/struct-36.c");
   }

   @Test
   public void testStruct35() throws IOException {
      compileSuccessfully("rt/structs/struct-35.c");
   }

   @Test
   public void testStruct34() throws IOException {
      compileSuccessfully("rt/structs/struct-34.c");
   }

   @Test
   public void testStruct33() throws IOException {
      compileSuccessfully("rt/structs/struct-33.c");
   }

   @Test
   public void testStruct32() throws IOException {
      compileSuccessfully("rt/structs/struct-32.c");
   }

   @Test
   public void testStruct31() throws IOException {
      compileSuccessfully("rt/structs/struct-31.c");
   }

   @Test
   public void testStruct30() throws IOException {
      compileSuccessfully("rt/structs/struct-30.c");
   }

   @Test
   public void testStruct29() throws IOException {
      compileSuccessfully("rt/structs/struct-29.c");
   }

   @Test
   public void testStruct28() throws IOException {
      compileSuccessfully("rt/structs/struct-28.c");
   }

   @Test
   public void testStruct27() throws IOException {
      compileSuccessfully("rt/structs/struct-27.c");
   }

   @Test
   public void testStruct26() throws IOException {
      compileSuccessfully("rt/structs/struct-26.c");
   }

   @Test
   public void testStruct25() throws IOException {
      compileSuccessfully("rt/structs/struct-25.c");
   }

   @Test
   public void testStruct24() throws IOException {
      compileSuccessfully("rt/structs/struct-24.c");
   }

   @Test
   public void testStruct23() throws IOException {
      compileSuccessfully("rt/structs/struct-23.c");
   }

   @Test
   public void testStruct22() throws IOException {
      compileAndCompare("struct-22.c");
   }

   @Test
   public void testStruct21() throws IOException {
      compileSuccessfully("rt/structs/struct-21.c");
   }

   @Test
   public void testStruct20() throws IOException {
      compileSuccessfully("rt/structs/struct-20.c");
   }

   @Test
   public void testStruct19() throws IOException {
      compileSuccessfully("rt/structs/struct-19.c");
   }

   @Test
   public void testStruct18() throws IOException {
      compileSuccessfully("rt/structs/struct-18.c");
   }

   @Test
   public void testStruct17() throws IOException {
      compileSuccessfully("rt/structs/struct-17.c");
   }

   @Test
   public void testStruct16() throws IOException {
      compileSuccessfully("rt/structs/struct-16.c");
   }

   @Test
   public void testStruct15() throws IOException {
      compileSuccessfully("rt/structs/struct-15.c");
   }

   @Test
   public void testStruct14() throws IOException {
      compileSuccessfully("rt/structs/struct-14.c");
   }

   @Test
   public void testStruct13() throws IOException {
      compileSuccessfully("rt/structs/struct-13.c");
   }

   @Test
   public void testStruct12() throws IOException {
      compileAndCompare("struct-12.c");
   }

   @Test
   public void testStruct11b() throws IOException {
      compileAndCompare("struct-11b.c");
   }

   @Test
   public void testStruct11() throws IOException {
      compileAndCompare("struct-11.c");
   }

   @Test
   public void testStruct10() throws IOException {
      compileSuccessfully("rt/structs/struct-10.c");
   }

   @Test
   public void testStruct9() throws IOException {
      compileSuccessfully("rt/structs/struct-9.c");
   }

   @Test
   public void testStruct8() throws IOException {
      compileSuccessfully("rt/structs/struct-8.c");
   }

   @Test
   public void testStruct7() throws IOException {
      compileSuccessfully("rt/structs/struct-7.c");
   }

   @Test
   public void testStruct6() throws IOException {
      compileSuccessfully("rt/structs/struct-6.c");
   }

   @Test
   public void testStruct5() throws IOException {
      compileSuccessfully("rt/structs/struct-5.c");
   }

   @Test
   public void testStruct4() throws IOException {
      compileSuccessfully("rt/structs/struct-4.c");
   }

   @Test
   public void testStruct3() throws IOException {
      compileAndCompare("struct-3.c");
   }

   @Test
   public void testStruct2() throws IOException {
      compileSuccessfully("rt/structs/struct-2.c");
   }

   @Test
   public void testStruct1() throws IOException {
      compileSuccessfully("rt/structs/struct-1.c");
   }

   @Test
   public void testStruct0() throws IOException {
      compileSuccessfully("rt/structs/struct-0.c");
   }

   @Test
   public void testSequenceLocality1() throws IOException {
      compileSuccessfully("rt/optimization/sequence-locality-1.c");
   }

   @Test
   public void testSequenceLocality0() throws IOException {
      compileSuccessfully("rt/optimization/sequence-locality-0.c");
   }

   @Test
   public void testVoidParameter() throws IOException {
      compileAndCompare("void-parameter.c");
   }

   @Test
   public void testConditionInteger4() throws IOException {
      compileSuccessfully("rt/conditions/condition-integer-4.c");
   }

   @Test
   public void testConditionInteger3() throws IOException {
      compileSuccessfully("rt/conditions/condition-integer-3.c");
   }

   @Test
   public void testConditionInteger2() throws IOException {
      compileSuccessfully("rt/conditions/condition-integer-2.c");
   }

   @Test
   public void testConditionInteger1() throws IOException {
      compileSuccessfully("rt/conditions/condition-integer-1.c");
   }

   @Test
   public void testConditionInteger0() throws IOException {
      compileSuccessfully("rt/conditions/condition-integer-0.c");
   }

   @Test
   public void testStringEncodingPragma() throws IOException {
      compileSuccessfully("rt/strings/string-encoding-pragma.c");
   }

   @Test
   public void testStringEncodingLiterals() throws IOException {
      compileAndCompare("string-encoding-literals.c");
   }

   @Test
   public void testRobozzleLabelProblem() throws IOException {
      compileSuccessfully("rt/control-flow/robozzle64-label-problem.c");
   }

   @Test
   public void testGlobalPc() throws IOException {
      compileAndCompare("global-pc.c");
   }

   @Test
   public void testNoopCastElimination() throws IOException {
      compileSuccessfully("rt/types/noop-cast-elimination.c");
   }

   @Test
   public void testSignedWordMinusByte2() throws IOException {
      compileSuccessfully("rt/types/signed-word-minus-byte-2.c");
   }

   @Test
   public void testForTwoVars() throws IOException {
      compileSuccessfully("rt/loops/for-two-vars.c");
   }

   @Test
   public void testConstantStringConcat0() throws IOException {
      compileSuccessfully("rt/strings/constant-string-concat-0.c");
   }

   @Test
   public void testLiterals() throws IOException {
      compileSuccessfully("rt/constants/literals.c");
   }

   @Test
   public void testConstantStringConcat() throws IOException {
      compileSuccessfully("rt/strings/constant-string-concat.c");
   }

   @Test
   public void testStatementSequence1() throws IOException {
      compileSuccessfully("rt/expressions/statement-sequence-1.c");
   }

   @Test
   public void testSubExprOptimize4() throws IOException {
      compileSuccessfully("rt/optimization/subexpr-optimize-4.c");
   }

   @Test
   public void testSubExprOptimize3() throws IOException {
      compileSuccessfully("rt/optimization/subexpr-optimize-3.c");
   }

   @Test
   public void testSubExprOptimize2() throws IOException {
      compileSuccessfully("rt/optimization/subexpr-optimize-2.c");
   }

   @Test
   public void testSubExprOptimize1() throws IOException {
      compileSuccessfully("rt/optimization/subexpr-optimize-1.c");
   }

   @Test
   public void testSubExprOptimize0() throws IOException {
      compileSuccessfully("rt/optimization/subexpr-optimize-0.c");
   }

   @Test
   public void testPtrPtrOptimize2() throws IOException {
      compileSuccessfully("rt/pointers/ptrptr-optimize-2.c");
   }

   @Test
   public void testPtrPtrOptimize1() throws IOException {
      compileSuccessfully("rt/pointers/ptrptr-optimize-1.c");
   }

   @Test
   public void testPtrPtrOptimize0() throws IOException {
      compileSuccessfully("rt/pointers/ptrptr-optimize-0.c");
   }

   @Test
   public void testHex2DecPtrPtr() throws IOException {
      compileSuccessfully("rt/algorithms/hex2dec-ptrptr.c");
   }

   @Test
   public void testHex2Dec() throws IOException {
      compileAndCompare("hex2dec.c");
   }

   @Test
   public void testMemoryHeap() throws IOException {
      compileSuccessfully("rt/memory/memory-heap.c");
   }

   @Test
   public void testMalloc1() throws IOException {
      compileAndCompare("malloc-1.c");
   }

   @Test
   public void testMalloc0() throws IOException {
      compileAndCompare("malloc-0.c");
   }

   @Test
   public void testTernaryInference() throws IOException {
      compileSuccessfully("rt/control-flow/ternary-inference.c");
   }

   @Test
   public void testMul8uMin() throws IOException {
      compileSuccessfully("rt/arithmetic/mul8u-min.c");
   }

   @Test
   public void testNumberInferenceSum() throws IOException {
      compileAndCompare("number-inference-sum.c");
   }

   @Test
   public void testGfxBankOptimization() throws IOException {
      compileAndCompare("gfxbank.c");
   }

   @Test
   public void testDoubleIndexingArrays() throws IOException {
      compileAndCompare("double-indexing-arrays.c");
   }

   @Test
   public void testDerefidxWord2() throws IOException {
      compileSuccessfully("rt/pointers/derefidx-word-2.c");
   }

   @Test
   public void testDerefidxWord1() throws IOException {
      compileSuccessfully("rt/pointers/derefidx-word-1.c");
   }

   @Test
   public void testDerefidxWord0() throws IOException {
      compileSuccessfully("rt/pointers/derefidx-word-0.c");
   }

   @Test
   public void testFragmentVariations() throws IOException {
      compileSuccessfully("rt/optimization/fragment-variations.c");
   }

   // TODO: Fix call parameter type conversion (See SymbolTypeConversion) https://gitlab.com/camelot/kickc/issues/283
   /*
   @Test
   public void testTypePromotionScharParam() throws IOException {
      compileAndCompare("type-promotion-schar-param.c");
   }

   @Test
   public void testTypePromotionBoolParam() throws IOException {
      compileAndCompare("type-promotion-bool-param.c");
   }
   */

   @Test
   public void testTypeInference() throws IOException {
      compileSuccessfully("rt/types/type-inference.c");
   }

   @Test
   public void testMixedArray1() throws IOException {
      compileSuccessfully("rt/arrays/mixed-array-1.c");
   }

   @Test
   public void testMixedArray0() throws IOException {
      compileSuccessfully("rt/arrays/mixed-array-0.c");
   }

   @Test
   public void testInlinePointer2() throws IOException {
      compileSuccessfully("rt/optimization/inline-pointer-2.c");
   }

   @Test
   public void testInlinePointer1() throws IOException {
      compileSuccessfully("rt/optimization/inline-pointer-1.c");
   }

   @Test
   public void testInlinePointer0() throws IOException {
      compileSuccessfully("rt/optimization/inline-pointer-0.c");
   }

   @Test
   public void testToD018Problem() throws IOException {
      compileAndCompare("tod018-problem.c");
   }

   @Test
   public void testHelloWorld0() throws IOException {
      compileSuccessfully("rt/screen/helloworld0.c");
   }

   @Test
   public void testNumberConversion() throws IOException {
      compileSuccessfully("rt/types/number-conversion.c");
   }

   @Test
   public void testNumberType() throws IOException {
      compileSuccessfully("rt/types/number-type.c");
   }

   @Test
   public void testIntegerConversion() throws IOException {
      compileAndCompare("int-conversion.c");
   }

   @Test
   public void testIntegerLiterals() throws IOException {
      compileSuccessfully("rt/constants/int-literals.c");
   }

   @Test
   public void testSimpleLoop() throws IOException {
      compileAndCompare("simple-loop.c");
   }

   @Test
   public void testLiteralCharMinusNumber() throws IOException {
      compileSuccessfully("rt/constants/literal-char-minus-number.c");
   }

   @Test
   public void testPaulNelsenSandboxTernaryError() throws IOException {
      compileSuccessfully("rt/control-flow/sandbox-ternary-error.c");
   }

   @Test
   public void testPointerConst() throws IOException {
      compileSuccessfully("rt/pointers/pointer-const.c");
   }

   @Test
   public void testPointerCast4() throws IOException {
      compileSuccessfully("rt/pointers/pointer-cast-4.c");
   }

   @Test
   public void testPointerCast3() throws IOException {
      compileSuccessfully("rt/pointers/pointer-cast-3.c");
   }

   @Test
   public void testTypeIdPlusByteProblem() throws IOException {
      compileSuccessfully("rt/types/typeid-plus-byte-problem.c");
   }

   @Test
   public void testTypeIdPlusBytes() throws IOException {
      compileSuccessfully("rt/types/typeid-plus-bytes.c");
   }

   @Test
   public void testTypeIdSimple() throws IOException {
      compileSuccessfully("rt/types/typeid-simple.c");
   }

   @Test
   public void testConstIntCastProblem() throws IOException {
      compileSuccessfully("rt/constants/const-int-cast-problem.c");
   }

   @Test
   public void testPointerPlus0() throws IOException {
      compileSuccessfully("rt/pointers/pointer-plus-0.c");
   }

   @Test
   public void testDerefToDerefIdx2() throws IOException {
      compileAndCompare("deref-to-derefidx-2.c");
   }

   @Test
   public void testDerefToDerefIdx() throws IOException {
      compileAndCompare("deref-to-derefidx.c");
   }

   @Test
   public void testSemiStruct1() throws IOException {
      compileAndCompare("semi-struct-1.c");
   }

   @Test
   public void testStrip() throws IOException {
      compileAndCompare("strip.c");
   }

   @Test
   public void testReserveZpGlobalRange() throws IOException {
      compileSuccessfully("rt/zero-page/reserve-zp-global-range.c");
   }

   @Test
   public void testReserveZpGlobal() throws IOException {
      compileSuccessfully("rt/zero-page/reserve-zp-global.c");
   }

   @Test
   public void testReserveZpProcedure4() throws IOException {
      compileSuccessfully("rt/zero-page/reserve-zp-procedure-4.c");
   }

   @Test
   public void testReserveZpProcedure3() throws IOException {
      compileSuccessfully("rt/zero-page/reserve-zp-procedure-3.c");
   }

   @Test
   public void testReserveZpProcedure2() throws IOException {
      compileSuccessfully("rt/zero-page/reserve-zp-procedure-2.c");
   }

   @Test
   public void testReserveZpProcedure1() throws IOException {
      compileSuccessfully("rt/zero-page/reserve-zp-procedure-1.c");
   }

   @Test
   public void testWordPointerCompound() throws IOException {
      compileSuccessfully("rt/pointers/word-pointer-compound.c");
   }

   @Test
   public void testWordPointerMath() throws IOException {
      compileSuccessfully("rt/pointers/word-pointer-math.c");
   }

   @Test
   public void testWordPointerMath1() throws IOException {
      compileSuccessfully("rt/pointers/word-pointer-math-1.c");
   }

   @Test
   public void testWordPointerMath0() throws IOException {
      compileSuccessfully("rt/pointers/word-pointer-math-0.c");
   }

   @Test
   public void testWordPointerIteration() throws IOException {
      compileSuccessfully("rt/pointers/word-pointer-iteration.c");
   }

   @Test
   public void testWordPointerIteration0() throws IOException {
      compileSuccessfully("rt/pointers/word-pointer-iteration-0.c");
   }

   @Test
   public void testWordArray2() throws IOException {
      compileSuccessfully("rt/arrays/word-array-2.c");
   }

   @Test
   public void testWordArray1() throws IOException {
      compileSuccessfully("rt/arrays/word-array-1.c");
   }

   @Test
   public void testWordArray0() throws IOException {
      compileSuccessfully("rt/arrays/word-array-0.c");
   }

   @Test
   public void testSizeofStruct() throws IOException {
      compileSuccessfully("rt/types/sizeof-struct.c");
   }

   @Test
   public void testSizeofArrays() throws IOException {
      compileSuccessfully("rt/types/sizeof-arrays.c");
   }

   @Test
   public void testSizeofExpression() throws IOException {
      compileSuccessfully("rt/types/sizeof-expr.c");
   }

   @Test
   public void testSizeofTypes() throws IOException {
      compileSuccessfully("rt/types/sizeof-types.c");
   }

   @Test
   public void testCommaDeclFor() throws IOException {
      compileSuccessfully("rt/expressions/comma-decl-for.c");
   }

   @Test
   public void testCommaDecl2() throws IOException {
      compileSuccessfully("rt/expressions/comma-decl-2.c");
   }

   @Test
   public void testCommaDecl() throws IOException {
      compileSuccessfully("rt/expressions/comma-decl.c");
   }

   @Test
   public void testCommaExprFor() throws IOException {
      compileSuccessfully("rt/expressions/comma-expr-for.c");
   }

   @Test
   public void testCommaExpr2() throws IOException {
      compileSuccessfully("rt/expressions/comma-expr-2.c");
   }

   @Test
   public void testCommaExpr1() throws IOException {
      compileSuccessfully("rt/expressions/comma-expr-1.c");
   }

   @Test
   public void testForEmptyInit() throws IOException {
      compileSuccessfully("rt/loops/for-empty-init.c");
   }

   @Test
   public void testForEmptyIncrement() throws IOException {
      compileSuccessfully("rt/loops/for-empty-increment.c");
   }

   @Test
   public void testDivide2s() throws IOException {
      compileSuccessfully("rt/arithmetic/divide-2s.c");
   }

   @Test
   public void testMultiply2s() throws IOException {
      compileSuccessfully("rt/arithmetic/multiply-2s.c");
   }

   @Test
   public void testMultiply2sLeft() throws IOException {
      compileSuccessfully("rt/arithmetic/multiply-2s-left.c");
   }

   @Test
   public void testMultiplyNs() throws IOException {
      compileSuccessfully("rt/arithmetic/multiply-ns.c");
   }

   @Test
   public void testPointerCast2() throws IOException {
      compileSuccessfully("rt/pointers/pointer-cast-2.c");
   }

   @Test
   public void testPointerCast() throws IOException {
      compileSuccessfully("rt/pointers/pointer-cast.c");
   }

   @Test
   public void testLiteralStringArray() throws IOException {
      compileSuccessfully("rt/strings/literal-string-array.c");
   }

   @Test
   public void testLiteralWordPointer0() throws IOException {
      compileAndCompare("literal-word-pointer-0.c");
   }

   @Test
   public void testLiteralWordPointer1() throws IOException {
      compileAndCompare("literal-word-pointer-1.c");
   }

   @Test
   public void testLiteralStrings() throws IOException {
      compileSuccessfully("rt/strings/literal-strings.c");
   }

   @Test
   public void testFire() throws IOException {
      compileAndCompare("examples/c64/fire/fire.c");
   }

   @Test
   public void testFont2x2() throws IOException {
      compileAndCompare("examples/c64/font-2x2/font-2x2.c");
   }

   @Test
   public void testCTypes() throws IOException {
      compileAndCompare("c-types.c");
   }

   @Test
   public void testPlus0() throws IOException {
      compileSuccessfully("rt/arithmetic/plus-0.c");
   }

   // TODO: Fix bool auto-conversion type conversion https://gitlab.com/camelot/kickc/issues/199
   /*
   @Test
   public void testBoolNotOperator3() throws IOException {
      compileAndCompare("bool-not-operator-3.c");
   }
   */

   @Test
   public void testTernary4() throws IOException {
      compileSuccessfully("rt/control-flow/ternary-4.c");
   }

   @Test
   public void testBoolNotOperator1() throws IOException {
      compileSuccessfully("rt/conditions/bool-not-operator-1.c");
   }

   @Test
   public void testBoolNotOperator2() throws IOException {
      compileSuccessfully("rt/conditions/bool-not-operator-2.c");
   }

   @Test
   public void testTernary3() throws IOException {
      compileSuccessfully("rt/control-flow/ternary-3.c");
   }

   @Test
   public void testTernary2() throws IOException {
      compileSuccessfully("rt/control-flow/ternary-2.c");
   }

   @Test
   public void testTernary1() throws IOException {
      compileSuccessfully("rt/control-flow/ternary-1.c");
   }

   @Test
   public void testFunctionPointerAdvanced1() throws IOException {
      compileAndCompare("function-pointer-advanced-1.c");
   }

   @Test
   public void testPointerPointer3() throws IOException {
      compileSuccessfully("rt/pointers/pointer-pointer-3.c");
   }

   @Test
   public void testPointerPointer2() throws IOException {
      compileSuccessfully("rt/pointers/pointer-pointer-2.c");
   }

   @Test
   public void testPointerPointer1() throws IOException {
      compileSuccessfully("rt/pointers/pointer-pointer-1.c");
   }

   @Test
   public void testFunctionPointerParamWorkaround() throws IOException {
      compileAndCompare("function-pointer-param-workaround.c");
   }

   @Test
   public void testFunctionPointerParam0() throws IOException {
      compileSuccessfully("rt/functions/function-pointer-param-0.c");
   }

   @Test
   public void testFunctionPointerNoargCall14() throws IOException {
      compileAndCompare("function-pointer-noarg-call-14.c");
   }

   @Test
   public void testFunctionPointerNoargCall13() throws IOException {
      compileAndCompare("function-pointer-noarg-call-13.c");
   }

   @Test
   public void testFunctionPointerNoargCall12() throws IOException {
      compileAndCompare("function-pointer-noarg-call-12.c");
   }

   @Test
   public void testFunctionPointerNoargCall11() throws IOException {
      compileAndCompare("function-pointer-noarg-call-11.c");
   }

   @Test
   public void testFunctionPointerNoargCall10() throws IOException {
      compileAndCompare("function-pointer-noarg-call-10.c");
   }

   @Test
   public void testFunctionPointerNoargCall9() throws IOException {
      compileSuccessfully("rt/functions/function-pointer-noarg-call-9.c");
   }

   @Test
   public void testFunctionPointerNoargCall8() throws IOException {
      compileSuccessfully("rt/functions/function-pointer-noarg-call-8.c");
   }

   @Test
   public void testFunctionPointerNoargCall7() throws IOException {
      compileSuccessfully("rt/functions/function-pointer-noarg-call-7.c");
   }

   @Test
   public void testFunctionPointerNoargCall6() throws IOException {
      compileAndCompare("function-pointer-noarg-call-6.c");
   }

   @Test
   public void testFunctionPointerNoargCall5() throws IOException {
      compileAndCompare("function-pointer-noarg-call-5.c");
   }

   @Test
   public void testFunctionPointerNoargCall4() throws IOException {
      compileAndCompare("function-pointer-noarg-call-4.c");
   }

   @Test
   public void testFunctionPointerNoargCall3() throws IOException {
      compileAndCompare("function-pointer-noarg-call-3.c");
   }

   @Test
   public void testFunctionPointerNoargCall2() throws IOException {
      compileAndCompare("function-pointer-noarg-call-2.c");
   }

   @Test
   public void testFunctionPointerNoargCall() throws IOException {
      compileAndCompare("function-pointer-noarg-call.c");
   }

   @Test
   public void testFunctionPointerReturn3() throws IOException {
      compileAndCompare("function-pointer-return-3.c");
   }

   @Test
   public void testFunctionPointerReturn2() throws IOException {
      compileAndCompare("function-pointer-return-2.c");
   }

   @Test
   public void testFunctionPointerReturn1() throws IOException {
      compileAndCompare("function-pointer-return-1.c");
   }

   @Test
   public void testFunctionPointerReturn0() throws IOException {
      compileAndCompare("function-pointer-return.c");
   }

   @Test
   public void testFunctionPointerNoarg3() throws IOException {
      compileAndCompare("function-pointer-noarg-3.c");
   }

   @Test
   public void testFunctionPointerNoarg2() throws IOException {
      compileAndCompare("function-pointer-noarg-2.c");
   }

   @Test
   public void testFunctionPointerNoarg() throws IOException {
      compileAndCompare("function-pointer-noarg.c");
   }

   @Test
   public void testComparisonRewriting() throws IOException {
      compileSuccessfully("rt/conditions/comparison-rewriting.c");
   }

   @Test
   public void testComparisonRewritingPointer() throws IOException {
      compileAndCompare("comparison-rewriting-pointer.c");
   }

   @Test
   public void testLoopBreakContinue() throws IOException {
      compileSuccessfully("rt/loops/loop-break-continue.c");
   }

   @Test
   public void testLoopForEmptyBody() throws IOException {
      compileSuccessfully("rt/loops/loop-for-empty-body.c");
   }

   @Test
   public void testLoopForContinue() throws IOException {
      compileSuccessfully("rt/loops/loop-for-continue.c");
   }

   @Test
   public void testLoopWhileContinue() throws IOException {
      compileSuccessfully("rt/loops/loop-while-continue.c");
   }

   @Test
   public void testLoopContinue() throws IOException {
      compileSuccessfully("rt/loops/loop-continue.c");
   }

   @Test
   public void testLoopBreakNested() throws IOException {
      compileSuccessfully("rt/loops/loop-break-nested.c");
   }

   @Test
   public void testLoopBreak() throws IOException {
      compileSuccessfully("rt/loops/loop-break.c");
   }

   @Test
   public void testLocalScopeLoops() throws IOException {
      compileSuccessfully("rt/declarations/localscope-loops.c");
   }

   @Test
   public void testLocalScopeSimple() throws IOException {
      compileAndCompare("localscope-simple.c");
   }

   @Test
   public void testIrqLocalVarOverlap() throws IOException {
      compileAndCompare("irq-local-var-overlap-problem.c");
   }

   @Test
   public void testMultiplexerIrq() throws IOException {
      compileAndCompare("multiplexer-irq/simple-multiplexer-irq.c", 10);
   }

   @Test
   public void testIrqVolatileProblem() throws IOException {
      compileAndCompare("irq-volatile-bool-problem.c");
   }

   @Test
   public void testMusicIrq() throws IOException {
      compileAndCompare("examples/c64/music/music_irq.c");
   }

   @Test
   public void testCrunchingExomizer() throws IOException {
      compileAndCompare("examples/c64/crunching/test-exomizer.c");
   }

   @Test
   public void testCrunchingByteboozer() throws IOException {
      compileAndCompare("examples/c64/crunching/test-byteboozer.c");
   }

   @Test
   public void testMusic() throws IOException {
      compileAndCompare("examples/c64/music/music.c");
   }

   @Test
   public void testConstEarlyIdentification() throws IOException {
      compileSuccessfully("rt/constants/const-early-identification.c");
   }

   @Test
   public void testBoolNullPointerException() throws IOException {
      compileAndCompare("bool-nullpointer-exception.c");
   }

   @Test
   public void testSignedWordMinusByte() throws IOException {
      compileAndCompare("test-signed-word-minus-byte.c");
   }

   @Test
   public void testIrqIdxProblem() throws IOException {
      compileAndCompare("irq-idx-problem.c");
   }

   @Test
   public void testInlineKickAsmClobber() throws IOException {
      compileAndCompare("inline-kasm-clobber.c");
   }

   @Test
   public void testInlineKickAsmClobberMem() throws IOException {
      compileAndCompare("inline-kasm-clobbermem.c");
   }


   @Test
   public void testInlineAsmClobberNone() throws IOException {
      compileAndCompare("inline-asm-clobber-none.c");
   }

   @Test
   public void testInlineAsmJsrClobber() throws IOException {
      compileAndCompare("inline-asm-jsr-clobber.c");
   }

   @Test
   public void testComplexConditionalProblem() throws IOException {
      compileAndCompare("complex-conditional-problem.c");
   }

   @Test
   public void testConstSignedPromotion() throws IOException {
      compileSuccessfully("rt/constants/const-signed-promotion.c");
   }

   @Test
   public void testSignedIndexedSubtract() throws IOException {
      compileAndCompare("signed-indexed-subtract.c");
   }

   @Test
   public void testInlineAsmRefScoped() throws IOException {
      compileAndCompare("inline-asm-ref-scoped.c");
   }

   @Test
   public void testInlineAsmRefoutLabel() throws IOException {
      compileAndCompare("inline-asm-label.c");
   }

   @Test
   public void testInlineAsmRefout() throws IOException {
      compileAndCompare("inline-asm-refout.c");
   }

   @Test
   public void testInlineAsmRefoutConst() throws IOException {
      compileAndCompare("inline-asm-refout-const.c");
   }

   @Test
   public void testConstIfProblem() throws IOException {
      compileSuccessfully("rt/constants/const-if-problem.c");
   }

   @Test
   public void testTetrisNullPointer() throws IOException {
      compileAndCompare("tetris-npe.c");
   }

   /*
   @Test
   public void testUnrollCall() throws IOException {
      compileAndCompare("unroll-call.c");
   }
   */


   @Test
   public void testInlineKasmRefout() throws IOException {
      compileAndCompare("inline-kasm-refout.c");
   }

   @Test
   public void testInlineKasmLoop() throws IOException {
      compileAndCompare("inline-kasm-loop.c");
   }

   @Test
   public void testInlineKasmData() throws IOException {
      compileAndCompare("inline-kasm-data.c");
   }

   @Test
   public void testInlineKasmResource2() throws IOException {
      compileAndCompare("inline-kasm-resource-2.c");
   }

   @Test
   public void testInlineKasmResource() throws IOException {
      compileAndCompare("inline-kasm-resource.c");
   }

   @Test
   public void testInlineAsmRefoutVar() throws IOException {
      compileAndCompare("inline-asm-refout-var.c");
   }

   @Test
   public void testInlineAsmOptimized() throws IOException {
      compileAndCompare("inline-asm-optimized.c");
   }

   @Test
   public void testCastNotNeeded4() throws IOException {
      compileSuccessfully("rt/types/cast-not-needed-4.c");
   }

   @Test
   public void testCastNotNeeded3() throws IOException {
      compileSuccessfully("rt/types/cast-not-needed-3.c");
   }

   @Test
   public void testCastNotNeeded2() throws IOException {
      compileSuccessfully("rt/types/cast-not-needed-2.c");
   }

   @Test
   public void testCastNotNeeded() throws IOException {
      compileSuccessfully("rt/types/cast-not-needed.c");
   }

   @Test
   public void testTypeMix() throws IOException {
      compileSuccessfully("rt/types/type-mix.c");
   }

   @Test
   public void testClobberProblem() throws IOException {
      compileSuccessfully("rt/register-allocation/scrollbig-clobber.c");
   }

   @Test
   public void testComparisonsSWord() throws IOException {
      compileAndCompare("test-comparisons-sword.c");
   }

   @Test
   public void testComparisonsWord() throws IOException {
      compileAndCompare("test-comparisons-word.c");
   }

   @Test
   public void testDuplicateLoopProblem() throws IOException {
      compileAndCompare("duplicate-loop-problem.c");
   }

   @Test
   public void testUseUninitialized() throws IOException {
      compileSuccessfully("rt/declarations/useuninitialized.c");
   }

   @Test
   public void testWordFragment1() throws IOException {
      compileAndCompare("wfragment1.c");
   }

   @Test
   public void testTravis1() throws IOException {
      compileAndCompare("travis1.c");
   }

   @Test
   public void testUninitialized() throws IOException {
      compileSuccessfully("rt/declarations/uninitialized.c");
   }

   @Test
   public void testStringConstConsolidationNoRoot() throws IOException {
      compileAndCompare("string-const-consolidation-noroot.c");
   }

   @Test
   public void testStringConstConsolidation() throws IOException {
      compileAndCompare("string-const-consolidation.c");
   }

   @Test
   public void testStringConstConsolidationRoot() throws IOException {
      compileAndCompare("string-const-consolidation-root.c");
   }

   @Test
   public void testCommentsGlobalInit() throws IOException {
      compileSuccessfully("rt/comments/test-comments-global.c");
   }

   @Test
   public void testCommentsBlock() throws IOException {
      compileSuccessfully("rt/comments/test-comments-block.c");
   }

   @Test
   public void testCommentsLoop() throws IOException {
      compileSuccessfully("rt/comments/test-comments-loop.c");
   }

   @Test
   public void testCommentsSingle() throws IOException {
      compileSuccessfully("rt/comments/test-comments-single.c");
   }

   @Test
   public void testCommentsUsage() throws IOException {
      compileSuccessfully("rt/comments/test-comments-usage.c");
   }

   @Test
   public void testBgBlack() throws IOException {
      compileAndCompare("bgblack.c");
   }

   @Test
   public void testScrollUp() throws IOException {
      compileSuccessfully("rt/screen/test-scroll-up.c");
   }

   @Test
   public void testRollSpriteMsb() throws IOException {
      compileAndCompare("roll-sprite-msb.c");
   }

   @Test
   public void testRollVariable() throws IOException {
      compileSuccessfully("rt/arithmetic/roll-variable.c");
   }

   @Test
   public void testWordsizeArrays() throws IOException {
      compileSuccessfully("rt/arrays/test-word-size-arrays.c");
   }

   @Test
   public void testRuntimeUnusedProcedure() throws IOException {
      compileSuccessfully("rt/functions/runtime-unused-procedure.c");
   }


   @Test
   public void testConsolidateConstantProblem() throws IOException {
      compileSuccessfully("rt/constants/consolidate-constant-problem.c");
   }

   @Test
   public void testConsolidateConstantProblem2() throws IOException {
      compileSuccessfully("rt/constants/consolidate-constant-problem-2.c");
   }

   @Test
   public void testConsolidateArrayIndexProblem() throws IOException {
      compileAndCompare("consolidate-array-index-problem.c");
   }

   @Test
   public void testScanDesireProblem() throws IOException {
      compileAndCompare("scan-desire-problem.c");
   }

   @Test
   public void testClobberAProblem() throws IOException {
      compileAndCompare("clobber-a-problem.c");
   }

   @Test
   public void testInterruptVolatileReuseProblem2() throws IOException {
      compileAndCompare("interrupt-volatile-reuse-problem2.c");
   }

   @Test
   public void testInterruptVolatileReuseProblem1() throws IOException {
      compileAndCompare("interrupt-volatile-reuse-problem1.c");
   }

   @Test
   public void testInitVolatiles() throws IOException {
      compileAndCompare("init-volatiles.c");
   }

   @Test
   public void testInterruptVolatileWrite() throws IOException {
      compileAndCompare("test-interrupt-volatile-write.c");
   }

   @Test
   public void testLongbranchInterruptProblem() throws IOException {
      compileAndCompare("longbranch-interrupt-problem.c");
   }

   @Test
   public void testVarInitProblem() throws IOException {
      compileSuccessfully("rt/declarations/var-init-problem.c");
   }

   @Test
   public void testFastMultiply8() throws IOException {
      compileAndCompare("examples/c64/fastmultiply/fastmultiply8.c");
   }

   @Test
   public void test3DPerspective() throws IOException {
      compileAndCompare("examples/c64/3d/perspective.c");
   }

   @Test
   public void testTypeInferenceProblem() throws IOException {
      compileAndCompare("typeinference-problem.c");
   }

   @Test
   public void testInfLoopError() throws IOException {
      compileAndCompare("infloop-error.c");
   }

   @Test
   public void testMinFastMul16() throws IOException {
      compileAndCompare("min-fmul-16.c");
   }

   @Test
   public void testBitwiseNot1() throws IOException {
      compileSuccessfully("rt/arithmetic/bitwise-not-1.c");
   }

   @Test
   public void testBitwiseNot() throws IOException {
      compileSuccessfully("rt/arithmetic/bitwise-not.c");
   }

   @Test
   public void testUnusedBlockProblem() throws IOException {
      compileAndCompare("unusedblockproblem.c");
   }

   @Test
   public void testUnrollScreenFillForDouble() throws IOException {
      compileSuccessfully("rt/optimization/unroll-screenfill-for-double.c");
   }

   @Test
   public void testUnrollScreenFillFor() throws IOException {
      compileSuccessfully("rt/optimization/unroll-screenfill-for.c");
   }

   @Test
   public void testUnrollScreenFillWhile() throws IOException {
      compileSuccessfully("rt/optimization/unroll-screenfill-while.c");
   }

   @Test
   public void testUnrollModifyVar() throws IOException {
      compileSuccessfully("rt/optimization/unroll-loop-modifyvar.c");
   }

   @Test
   public void testUnrollWhileMin() throws IOException {
      compileSuccessfully("rt/optimization/unroll-while-min.c");
   }

   @Test
   public void testUnrollForMin() throws IOException {
      compileSuccessfully("rt/optimization/unroll-for-min.c");
   }

   @Test
   public void testLoop100() throws IOException {
      compileAndCompare("loop100.c");
   }

   @Test
   public void testIrqHardwareClobberJsr() throws IOException {
      compileAndCompare("irq-hardware-clobber-jsr.c");
   }

   @Test
   public void testIrqHardwareClobber() throws IOException {
      compileAndCompare("irq-hardware-clobber.c");
   }

   @Test
   public void testIrqHardwareStack() throws IOException {
      compileAndCompare("irq-hardware-stack.c");
   }

   @Test
   public void testIrqHardware() throws IOException {
      compileAndCompare("irq-hardware.c");
   }

   @Test
   public void testIrqKernel() throws IOException {
      compileAndCompare("irq-kernel.c");
   }

   @Test
   public void testIrqKernelMinimal() throws IOException {
      compileAndCompare("irq-kernel-minimal.c");
   }

   @Test
   public void testIrqPragma() throws IOException {
      compileAndCompare("irq-pragma.c");
   }

   @Test
   public void testIrqHyperscreen() throws IOException {
      compileAndCompare("examples/c64/irq/irq-hyperscreen.c");
   }

   @Test
   public void testIrqRaster() throws IOException {
      compileAndCompare("irq-raster.c");
   }

   @Test
   public void testInterruptVolatile() throws IOException {
      compileAndCompare("test-interrupt-volatile.c");
   }

   @Test
   public void testInterrupt() throws IOException {
      compileAndCompare("test-interrupt.c");
   }

   @Test
   public void testInterruptNoType() throws IOException {
      compileAndCompare("test-interrupt-notype.c");
   }

   @Test
   public void testMultiplexer() throws IOException {
      compileAndCompare("examples/c64/multiplexer/simple-multiplexer.c", 10);
   }

   @Test
   public void testForRangedWords() throws IOException {
      compileSuccessfully("rt/loops/forrangedwords.c");
   }

   @Test
   public void testArrayLengthSymbolicMin() throws IOException {
      compileAndCompare("array-length-symbolic-min.c");
   }

   @Test
   public void testArrayLengthSymbolic() throws IOException {
      compileAndCompare("array-length-symbolic.c");
   }

   @Test
   public void testForRangeSymbolic() throws IOException {
      compileAndCompare("forrangesymbolic.c");
   }

   @Test
   public void testShowLogo() throws IOException {
      compileAndCompare("examples/c64/showlogo/showlogo.c");
   }

   @Test
   public void testKasmPc() throws IOException {
      compileAndCompare("test-kasm-pc.c");
   }

   @Test
   public void testKasm() throws IOException {
      compileAndCompare("test-kasm.c");
   }

   @Test
   public void testInlineFunctionLevel2() throws IOException {
      compileSuccessfully("rt/optimization/inline-function-level2.c");
   }

   @Test
   public void testInlineFunctionPrint() throws IOException {
      compileAndCompare("inline-function-print.c");
   }

   @Test
   public void testInlineFunctionIf() throws IOException {
      compileSuccessfully("rt/optimization/inline-function-if.c");
   }

   @Test
   public void testInlineFunction() throws IOException {
      compileAndCompare("inline-function.c");
   }

   @Test
   public void testInlineFunctionMin() throws IOException {
      compileSuccessfully("rt/optimization/inline-function-min.c");
   }

   @Test
   public void testAssignmentCompound() throws IOException {
      compileAndCompare("assignment-compound.c");
   }

   @Test
   public void testAssignmentChained() throws IOException {
      compileSuccessfully("rt/expressions/assignment-chained.c");
   }

   @Test
   public void testConstMultDiv() throws IOException {
      compileSuccessfully("rt/constants/const-mult-div.c");
   }

   @Test
   public void testDoubleAssignment() throws IOException {
      compileSuccessfully("rt/expressions/double-assignment.c");
   }

   @Test
   public void testConstWordPointer() throws IOException {
      compileSuccessfully("rt/constants/const-word-pointer.c");
   }

   @Test
   public void testConstParam() throws IOException {
      compileSuccessfully("rt/constants/const-param.c");
   }

   @Test
   public void testHelloWorld() throws IOException {
      compileAndCompare("examples/helloworld/helloworld.c");
   }

   @Test
   public void testHelloWorld2() throws IOException {
      compileAndCompare("helloworld2.c");
   }

   @Test
   public void testHelloWorld2Inline() throws IOException {
      compileAndCompare("helloworld2-inline.c");
   }

   @Test
   public void testChessboard() throws IOException {
      compileAndCompare("chessboard.c");
   }

   @Test
   public void testFragmentSynth() throws IOException {
      compileSuccessfully("rt/optimization/fragment-synth.c");
   }

   @Test
   public void testConstPointer() throws IOException {
      compileSuccessfully("rt/constants/const-pointer.c");
   }

   @Test
   public void testVarForwardProblem() throws IOException {
      compileSuccessfully("rt/declarations/var-forward-problem.c");
   }

   @Test
   public void testVarForwardProblem2() throws IOException {
      compileSuccessfully("rt/declarations/var-forward-problem2.c");
   }

   @Test
   public void testInlineString3() throws IOException {
      compileSuccessfully("rt/optimization/inline-string-3.c");
   }

   @Test
   public void testInlineString4() throws IOException {
      compileSuccessfully("rt/optimization/inline-string-4.c");
   }

   @Test
   public void testEmptyBlockError() throws IOException {
      compileAndCompare("emptyblock-error.c");
   }

   @Test
   public void testConstCondition() throws IOException {
      compileSuccessfully("rt/constants/const-condition.c");
   }

   @Test
   public void testBoolConst() throws IOException {
      compileSuccessfully("rt/conditions/bool-const.c");
   }

   @Test
   public void testBoolIfs() throws IOException {
      compileSuccessfully("rt/conditions/bool-ifs.c");
   }

   @Test
   public void testBoolIfsMin() throws IOException {
      compileSuccessfully("rt/conditions/bool-ifs-min.c");
   }

   @Test
   public void testBoolVars() throws IOException {
      compileSuccessfully("rt/conditions/bool-vars.c");
   }

   @Test
   public void testBoolFunction() throws IOException {
      compileSuccessfully("rt/conditions/bool-function.c");
   }

   @Test
   public void testBoolPointer() throws IOException {
      compileSuccessfully("rt/conditions/bool-pointer.c");
   }

   @Test
   public void testC64DtvBlitterMin() throws IOException {
      compileAndCompare("c64dtv-blittermin.c");
   }

   @Test
   public void testC64DtvBlitterBox() throws IOException {
      compileAndCompare("c64dtv-blitter-box.c");
   }

   @Test
   public void testC64Dtv8bppChunkyStretch() throws IOException {
      compileAndCompare("c64dtv-8bppchunkystretch.c");
   }

   @Test
   public void testC64Dtv8bppCharStretch() throws IOException {
      compileAndCompare("c64dtv-8bppcharstretch.c");
   }

   @Test
   public void testInlineString2() throws IOException {
      compileAndCompare("inline-string-2.c");
   }

   @Test
   public void testLoopProblem3() throws IOException {
      compileAndCompare("loop-problem3.c");
   }

   @Test
   public void testLoopProblem2() throws IOException {
      compileAndCompare("loop-problem2.c");
   }

   @Test
   public void testOperatorLoHiProblem1() throws IOException {
      compileSuccessfully("rt/byte-word-operations/operator-lohi-problem-1.c");
   }

   @Test
   public void testOperatorLoHiProblem() throws IOException {
      compileSuccessfully("rt/byte-word-operations/operator-lohi-problem.c");
   }

   @Test
   public void testKeyboardGlitch() throws IOException {
      compileAndCompare("keyboard-glitch.c");
   }

   @Test
   public void testNoromCharset() throws IOException {
      compileAndCompare("norom-charset.c");
   }

   @Test
   public void testKeyboardSpace() throws IOException {
      compileAndCompare("test-keyboard-space.c");
   }

   @Test
   public void testKeyboard() throws IOException {
      compileAndCompare("test-keyboard.c");
   }

   @Test
   public void testCbmKeyboard() throws IOException {
      compileAndCompare("cbm-keyboard.c");
   }

   @Test
   public void testC64DtvColor() throws IOException {
      compileAndCompare("c64dtv-color.c");
   }

   @Test
   public void testCastPrecedenceProblem() throws IOException {
      compileAndCompare("cast-precedence-problem.c");
   }

   @Test
   public void testLoopProblem() throws IOException {
      compileSuccessfully("rt/loops/loop-problem.c");
   }

   @Test
   public void testLoHiConst() throws IOException {
      compileSuccessfully("rt/byte-word-operations/test-lohiconst.c");
   }

   @Test
   public void testSinusGen16() throws IOException {
      compileAndCompare("sinusgen16.c");
   }

   @Test
   public void testLineGen() throws IOException {
      compileAndCompare("linegen.c");
   }

   @Test
   public void testLowHigh() throws IOException {
      compileAndCompare("test-lowhigh.c");
   }

   @Test
   public void testLongJump2() throws IOException {
      compileAndCompare("longjump2.c");
   }

   @Test
   public void testLongJump() throws IOException {
      compileAndCompare("longjump.c");
   }

   @Test
   public void testAddressOf3() throws IOException {
      compileAndCompare("address-of-3.c");
   }

   @Test
   public void testAddressOf2() throws IOException {
      compileSuccessfully("rt/addresses/address-of-2.c");
   }

   @Test
   public void testAddressOf1() throws IOException {
      compileSuccessfully("rt/addresses/address-of-1.c");
   }

   @Test
   public void testAddressOf0() throws IOException {
      compileSuccessfully("rt/addresses/address-of-0.c");
   }

   @Test
   public void testVarExport() throws IOException {
      compileSuccessfully("rt/declarations/var-export.c");
   }

   @Test
   public void testVarRegister() throws IOException {
      compileAndCompare("var-register.c");
   }

   @Test
   public void testVarRegisterNoarg() throws IOException {
      compileSuccessfully("rt/register-allocation/var-register-noarg.c");
   }

   @Test
   public void testVarRegisterZp() throws IOException {
      compileSuccessfully("rt/zero-page/var-register-zp.c");
   }

   @Test
   public void testVarRegisterZp3() throws IOException {
      compileAndCompare("var-register-zp-3.c");
   }

   @Test
   public void testDword() throws IOException {
      compileSuccessfully("rt/arithmetic/dword.c");
   }

   @Test
   public void testCastDeref() throws IOException {
      compileSuccessfully("rt/types/cast-deref.c");
   }

   @Test
   public void testRasterBars() throws IOException {
      compileAndCompare("examples/c64/rasterbars/raster-bars.c");
   }

   @Test
   public void testMemAlignment() throws IOException {
      compileAndCompare("mem-alignment.c");
   }

   @Test
   public void testMultiply16BitConst() throws IOException {
      compileAndCompare("multiply-16bit-const.c");
   }

   @Test
   public void testArraysInitShort() throws IOException {
      compileSuccessfully("rt/arrays/arrays-init-short.c");
   }

   @Test
   public void testArraysInit() throws IOException {
      compileSuccessfully("rt/arrays/arrays-init.c");
   }

   @Test
   public void testTrueInlineWords() throws IOException {
      compileAndCompare("true-inline-words.c");
   }

   @Test
   public void testIncrementInArray() throws IOException {
      compileAndCompare("incrementinarray.c");
   }

   @Test
   public void testForIncrementAssign() throws IOException {
      compileSuccessfully("rt/loops/forincrementassign.c");
   }

   @Test
   public void testConstants() throws IOException {
      compileAndCompare("constants.c");
   }

   @Test
   public void testInlineAssignment() throws IOException {
      compileSuccessfully("rt/optimization/inline-assignment.c");
   }

   @Test
   public void testInlineDWord0() throws IOException {
      compileSuccessfully("rt/optimization/inline-dword-0.c");
   }

   @Test
   public void testInlineWord0() throws IOException {
      compileSuccessfully("rt/optimization/inline-word-0.c");
   }

   @Test
   public void testInlineWord1() throws IOException {
      compileSuccessfully("rt/optimization/inline-word-1.c");
   }

   @Test
   public void testInlineWord2() throws IOException {
      compileSuccessfully("rt/optimization/inline-word-2.c");
   }

   @Test
   public void testInlineWord() throws IOException {
      compileSuccessfully("rt/optimization/inline-word.c");
   }

   @Test
   public void testSignedWords() throws IOException {
      compileAndCompare("signed-words.c");
   }

   @Test
   public void testConstantAbsMin() throws IOException {
      compileSuccessfully("rt/constants/constabsmin.c");
   }

   @Test
   public void testBasicFloats() throws IOException {
      compileAndCompare("sinus-basic.c");
   }

   @Test
   public void testDoubleImport() throws IOException {
      compileAndCompare("double-import.c");
   }

   @Test
   public void testImporting() throws IOException {
      compileSuccessfully("rt/preprocessor/importing.c");
   }

   @Test
   public void testUnusedVars() throws IOException {
      compileAndCompare("unused-vars.c");
   }

   @Test
   public void testFillscreen3() throws IOException {
      compileSuccessfully("rt/screen/fillscreen-3.c");
   }

   @Test
   public void testFillscreen2() throws IOException {
      compileSuccessfully("rt/screen/fillscreen-2.c");
   }

   @Test
   public void testFillscreen1() throws IOException {
      compileSuccessfully("rt/screen/fillscreen-1.c");
   }

   @Test
   public void testLiverangeCallProblem() throws IOException {
      compileSuccessfully("rt/register-allocation/liverange-call-problem.c");
   }

   @Test
   public void testPrintProblem() throws IOException {
      compileSuccessfully("rt/screen/print-problem.c");
   }

   @Test
   public void testPrintMsg() throws IOException {
      compileAndCompare("printmsg.c");
   }

   @Test
   public void testUnusedMethod() throws IOException {
      compileSuccessfully("rt/functions/unused-method.c");
   }

   @Test
   public void testInlineString() throws IOException {
      compileAndCompare("inline-string.c");
   }

   @Test
   public void testLocalString() throws IOException {
      compileSuccessfully("rt/strings/local-string.c");
   }

   @Test
   public void testInlineArrayProblem() throws IOException {
      compileSuccessfully("rt/arrays/inlinearrayproblem.c");
   }

   @Test
   public void testImmZero() throws IOException {
      compileAndCompare("immzero.c");
   }

   @Test
   public void testWordExpr() throws IOException {
      compileAndCompare("wordexpr.c");
   }

   @Test
   public void testZpptr() throws IOException {
      compileAndCompare("zpptr.c");
   }

   @Test
   public void testCasting() throws IOException {
      compileSuccessfully("rt/types/casting.c");
   }

   @Test
   public void testSignedBytes() throws IOException {
      compileSuccessfully("rt/types/signed-bytes.c");
   }

   @Test
   public void testScrollBig() throws IOException {
      compileAndCompare("examples/c64/scrollbig/scrollbig.c");
   }

   @Test
   public void testPtrComplex() throws IOException {
      compileAndCompare("ptr-complex.c");
   }

   @Test
   public void testIncD020() throws IOException {
      compileAndCompare("incd020.c");
   }

   @Test
   public void testIncD0202() throws IOException {
      compileAndCompare("incd020-2.c");
   }

   @Test
   public void testOverlapAllocation2() throws IOException {
      compileSuccessfully("rt/register-allocation/overlap-allocation-2.c");
   }

   @Test
   public void testOverlapAllocation() throws IOException {
      compileSuccessfully("rt/register-allocation/overlap-allocation.c");
   }

   @Test
   public void testBitmapBresenham() throws IOException {
      compileAndCompare("examples/c64/bresenham/bitmap-bresenham.c");
   }

   @Test
   public void testAsmClobber() throws IOException {
      compileAndCompare("inline-asm-clobber.c");
   }

   @Test
   public void testInlineAsm() throws IOException {
      compileAndCompare("inline-asm.c");
   }

   @Test
   public void testChargen() throws IOException {
      compileAndCompare("chargen.c");
   }

   @Test
   public void testBitmapPlotter() throws IOException {
      compileAndCompare("bitmap-plotter.c");
   }

   @Test
   public void testConstIdentification() throws IOException {
      compileAndCompare("const-identification.c");
   }

   @Test
   public void testCallConstParam() throws IOException {
      compileSuccessfully("rt/functions/callconstparam.c");
   }

   @Test
   public void testScrollClobber() throws IOException {
      compileAndCompare("scroll-clobber.c");
   }

   @Test
   public void testHalfscii() throws IOException {
      compileAndCompare("halfscii.c");
   }


   @Test
   public void testScroll() throws IOException {
      compileAndCompare("examples/c64/scroll/scroll.c");
   }

   @Test
   public void testConstantMin() throws IOException {
      compileAndCompare("constantmin.c");
   }

   @Test
   public void testLiveRange10() throws IOException {
      compileSuccessfully("rt/register-allocation/liverange-10.c");
   }

   @Test
   public void testLiveRange9() throws IOException {
      compileSuccessfully("rt/register-allocation/liverange-9.c");
   }

   @Test
   public void testLiveRange8() throws IOException {
      compileSuccessfully("rt/register-allocation/liverange-8.c");
   }

   @Test
   public void testLiveRange7() throws IOException {
      compileSuccessfully("rt/register-allocation/liverange-7.c");
   }

   @Test
   public void testLiveRange6() throws IOException {
      compileSuccessfully("rt/register-allocation/liverange-6.c");
   }

   @Test
   public void testLiveRange5() throws IOException {
      compileAndCompare("liverange-5.c");
   }

   @Test
   public void testLiveRange4() throws IOException {
      compileAndCompare("liverange-4.c");
   }

   @Test
   public void testLiveRange3() throws IOException {
      compileAndCompare("liverange-3.c");
   }

   @Test
   public void testLiveRange2() throws IOException {
      compileAndCompare("liverange-2.c");
   }

   @Test
   public void testLiveRange1() throws IOException {
      compileSuccessfully("rt/register-allocation/liverange-1.c");
   }

   @Test
   public void testLiveRange() throws IOException {
      compileSuccessfully("rt/register-allocation/liverange.c");
   }

   @Test
   public void testZpParamMin() throws IOException {
      compileSuccessfully("rt/zero-page/zpparammin.c");
   }

   @Test
   public void testInMemArray() throws IOException {
      compileSuccessfully("rt/arrays/inmemarray.c");
   }

   @Test
   public void testInMemConstArray() throws IOException {
      compileAndCompare("inmem-const-array.c");
   }

   @Test
   public void testInMemString() throws IOException {
      compileSuccessfully("rt/strings/inmemstring.c");
   }

   @Test
   public void testVoronoi() throws IOException {
      compileAndCompare("voronoi.c");
   }

   @Test
   public void testFlipper() throws IOException {
      compileAndCompare("flipper-rex2.c");
   }

   @Test
   public void testBresenham() throws IOException {
      compileSuccessfully("rt/algorithms/bresenham.c");
   }

   @Test
   public void testBresenhamArr() throws IOException {
      compileSuccessfully("rt/algorithms/bresenhamarr.c");
   }

   @Test
   public void testIterArray() throws IOException {
      compileAndCompare("iterarray.c");
   }

   @Test
   public void testLoopMin() throws IOException {
      compileAndCompare("loopmin.c");
   }

   @Test
   public void testSumMin() throws IOException {
      compileSuccessfully("rt/functions/summin.c");
   }

   @Test
   public void testLoopSplit() throws IOException {
      compileSuccessfully("rt/loops/loopsplit.c");
   }

   @Test
   public void testLoopNest() throws IOException {
      compileSuccessfully("rt/loops/loopnest.c");
   }

   @Test
   public void testLoopNest2() throws IOException {
      compileSuccessfully("rt/loops/loopnest2.c");
   }

   @Test
   public void testLoopNest3() throws IOException {
      compileSuccessfully("rt/loops/loopnest3.c");
   }

   @Test
   public void testFibMem() throws IOException {
      compileAndCompare("fibmem.c");
   }

   @Test
   public void testPtrTest() throws IOException {
      compileSuccessfully("rt/pointers/ptrtest.c");
   }

   @Test
   public void testPtrTestMin() throws IOException {
      compileSuccessfully("rt/pointers/ptrtestmin.c");
   }

   @Test
   public void testUseGlobal() throws IOException {
      compileSuccessfully("rt/declarations/useglobal.c");
   }

   @Test
   public void testModGlobal() throws IOException {
      compileSuccessfully("rt/declarations/modglobal.c");
   }

   @Test
   public void testModGlobalMin() throws IOException {
      compileSuccessfully("rt/declarations/modglobalmin.c");
   }

   @Test
   public void testIfMin() throws IOException {
      compileSuccessfully("rt/conditions/ifmin.c");
   }

   @Test
   public void testLoopWhileMin() throws IOException {
      compileSuccessfully("rt/loops/loop-while-min.c");
   }

   @Test
   public void testLoopMemsetMin() throws IOException {
      compileSuccessfully("rt/loops/loop-memset-min.c");
   }

   @Test
   public void testLoopWhileSideeffect() throws IOException {
      compileSuccessfully("rt/loops/loop-while-sideeffect.c");
   }

   @Test
   public void testLoopForSideeffect() throws IOException {
      compileSuccessfully("rt/loops/loop-for-sideeffect.c");
   }

   @Test
   public void testForClassicMin() throws IOException {
      compileSuccessfully("rt/loops/forclassicmin.c");
   }

   @Test
   public void testForRangeMin() throws IOException {
      compileSuccessfully("rt/loops/forrangemin.c");
   }

   @Test
   public void testTypeTruncate() throws IOException {
      compileSuccessfully("rt/types/type-truncate.c");
   }

   @Test
   public void testConditionTypeMismatch() throws IOException {
      compileSuccessfully("rt/conditions/condition-type-mismatch.c");
   }

   @Test
   public void testIssue594() throws IOException {
      compileAndCompare("issue-594-case.c");
   }

}