package dk.camelot64.kickc.test.runtime;

import dk.camelot64.kickc.runtime.*;
import dk.camelot64.cpufamily6502.CpuAddressingMode;
import dk.camelot64.cpufamily6502.CpuOpcode;
import dk.camelot64.cpufamily6502.cpus.Cpu6502Official;
import kickass.KickAssembler65CE02;
import kickass.nonasm.c64.CharToPetsciiConverter;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TestInProcess6502Runtime {

   @Test
   public void testSmokeProgramWritesHelloToScreen() throws IOException {
      String asm = """
            *=$1000
            start:
              ldx #$00
            loop:
              lda message,x
              sta $0400,x
              inx
              cpx #$05
              bne loop
              brk
            message:
              .byte $48,$45,$4c,$4c,$4f
            """;

      Path tempDir = Files.createTempDirectory("kickc-runtime-smoke-");
      try {
         Path prgFile = assembleToPrg(asm, tempDir, "runtime-smoke");
         byte[] prg = Files.readAllBytes(prgFile);

         InProcess6502Runtime runtime = new InProcess6502Runtime();
         PrgLoader.LoadedPrg loadedPrg = PrgLoader.loadToMemory(prg, runtime.getMemory());
         runtime.resetTo(loadedPrg.startAddress());

         InProcess6502Runtime.ExecutionResult result = runtime.runUntilStop(10_000);
         saveResultScreen("testSmokeProgramWritesHelloToScreen", runtime.getMemory());
         assertEquals(InProcess6502Runtime.StopReason.BRK, result.stopReason(), result.detail());

         byte[] memory = runtime.getMemory();
         assertEquals(0x0400, C64MemoryMap.SCREEN_BASE_ADDRESS);
         assertEquals(0x0400, C64MemoryMap.SCREEN_RAM_START);
         assertEquals(40, C64MemoryMap.SCREEN_WIDTH);
         assertEquals(25, C64MemoryMap.SCREEN_HEIGHT);

         String[] rows = C64MemoryMap.screenRows(memory);
         assertEquals(25, rows.length, "Screen must expose 25 rows");
         for(int row = 0; row < rows.length; row++) {
            assertEquals(40, rows[row].length(), "Row " + row + " must be 40 characters");
         }

         // screenRows uses the PETSCII lowercase character set for $41..$5A.
         String expectedRow0 = "hello" + ".".repeat(35);
         assertEquals(expectedRow0, rows[0], "Unexpected full row-0 screen content");
         String expectedEmptyRow = ".".repeat(40);
         for(int row = 1; row < rows.length; row++) {
            assertEquals(expectedEmptyRow, rows[row], "Unexpected content in row " + row);
         }

         // Keep byte-level assertions for exact address-level verification.
         assertEquals(0x48, memory[C64MemoryMap.SCREEN_RAM_START] & 0xff);
         assertEquals(0x45, memory[C64MemoryMap.SCREEN_RAM_START + 1] & 0xff);
         assertEquals(0x4c, memory[C64MemoryMap.SCREEN_RAM_START + 2] & 0xff);
         assertEquals(0x4c, memory[C64MemoryMap.SCREEN_RAM_START + 3] & 0xff);
         assertEquals(0x4f, memory[C64MemoryMap.SCREEN_RAM_START + 4] & 0xff);
      } finally {
         deleteRecursively(tempDir);
      }
   }

   @Test
   public void testTimeoutOnInfiniteLoop() throws IOException {
      String asm = """
            *=$1000
            start:
              jmp start
            """;

      Path tempDir = Files.createTempDirectory("kickc-runtime-timeout-");
      try {
         Path prgFile = assembleToPrg(asm, tempDir, "runtime-timeout");
         byte[] prg = Files.readAllBytes(prgFile);

         InProcess6502Runtime runtime = new InProcess6502Runtime();
         PrgLoader.LoadedPrg loadedPrg = PrgLoader.loadToMemory(prg, runtime.getMemory());
         runtime.resetTo(loadedPrg.startAddress());

         InProcess6502Runtime.ExecutionResult result = runtime.runUntilStop(500);
         saveResultScreen("testTimeoutOnInfiniteLoop", runtime.getMemory());
         assertEquals(InProcess6502Runtime.StopReason.TIMEOUT, result.stopReason());
         assertTrue(result.executedInstructions() >= 500);
      } finally {
         deleteRecursively(tempDir);
      }
   }

   @Test
   public void testProgramWritesAll256CharactersToScreen() throws IOException {
      Path tempDir = Files.createTempDirectory("kickc-runtime-allchars-");
      try {
         Path prgFile = assembleToPrg(all256CharsAsm(), tempDir, "runtime-allchars");
         byte[] prg = Files.readAllBytes(prgFile);

         InProcess6502Runtime runtime = new InProcess6502Runtime();
         PrgLoader.LoadedPrg loadedPrg = PrgLoader.loadToMemory(prg, runtime.getMemory());
         runtime.resetTo(loadedPrg.startAddress());

         InProcess6502Runtime.ExecutionResult result = runtime.runUntilStop(30_000);
         saveResultScreen("testProgramWritesAll256CharactersToScreen", runtime.getMemory());
         assertEquals(InProcess6502Runtime.StopReason.BRK, result.stopReason(), result.detail());

         byte[] memory = runtime.getMemory();
         for(int i = 0; i < 256; i++) {
            assertEquals(i, memory[C64MemoryMap.SCREEN_RAM_START + i] & 0xff, "Unexpected screen code at index " + i);
            assertEquals(0x01, memory[C64MemoryMap.COLOR_RAM_START + i] & 0x0f, "Unexpected color at index " + i);
         }
      } finally {
         deleteRecursively(tempDir);
      }
   }

   @Test
   public void testInteractiveCharScreenViewer() throws Exception {
      Assumptions.assumeTrue(Boolean.getBoolean("kickc.runtime.interactive"),
            "Set -Dkickc.runtime.interactive=true to enable interactive viewer test");
      Assumptions.assumeTrue(!GraphicsEnvironment.isHeadless(), "Interactive viewer requires a graphics environment");

      String asm = """
            *=$1000
            start:
              lda #$06
              sta $d021
              lda #$0e
              sta $d020
              ldx #$00
            nextchar:
              lda message,x
              sta $0400,x
              lda #$01
              sta $d800,x
              jsr delay
              inx
              cpx #$0c
              bne nextchar
              brk

            delay:
              ldy #$00
            d1:
              lda #$ff
            d2:
              sec
              sbc #$01
              bne d2
              iny
              cpy #$08
              bne d1
              rts

            message:
              .byte $48,$45,$4c,$4c,$4f,$20,$4b,$49,$43,$4b,$43,$21
            """;

      Path tempDir = Files.createTempDirectory("kickc-runtime-interactive-");
      try {
         Path prgFile = assembleToPrg(asm, tempDir, "runtime-interactive");
         byte[] prg = Files.readAllBytes(prgFile);

         InProcess6502Runtime runtime = new InProcess6502Runtime();
         PrgLoader.LoadedPrg loadedPrg = PrgLoader.loadToMemory(prg, runtime.getMemory());
         runtime.resetTo(loadedPrg.startAddress());

         InProcess6502Runtime.ExecutionResult result = C64ScreenViewer.runInteractive(
               runtime,
               500_000,
               16,
               3,
               /* autoCloseMs= */ 0,
               "KickC Runtime Interactive C64 Screen [" + C64Charset.getActiveCharsetSource() + "]"
         );

         saveResultScreen("testInteractiveCharScreenViewer", runtime.getMemory());
         assertEquals(InProcess6502Runtime.StopReason.BRK, result.stopReason(), result.detail());
      } finally {
         deleteRecursively(tempDir);
      }
   }

   @Test
   public void testInteractiveAll256CharactersScreenViewer() throws Exception {
      Assumptions.assumeTrue(Boolean.getBoolean("kickc.runtime.interactive"),
            "Set -Dkickc.runtime.interactive=true to enable interactive viewer test");
      Assumptions.assumeTrue(!GraphicsEnvironment.isHeadless(), "Interactive viewer requires a graphics environment");

      Path tempDir = Files.createTempDirectory("kickc-runtime-interactive-allchars-");
      try {
         Path prgFile = assembleToPrg(all256CharsAsm(), tempDir, "runtime-interactive-allchars");
         byte[] prg = Files.readAllBytes(prgFile);

         InProcess6502Runtime runtime = new InProcess6502Runtime();
         PrgLoader.LoadedPrg loadedPrg = PrgLoader.loadToMemory(prg, runtime.getMemory());
         runtime.resetTo(loadedPrg.startAddress());

         InProcess6502Runtime.ExecutionResult result = C64ScreenViewer.runInteractive(
               runtime,
               100_000,
               16,
               3,
               /* autoCloseMs= */ 0,
               "KickC Runtime Interactive C64 Screen - All 256 Characters [" + C64Charset.getActiveCharsetSource() + "]"
         );

         saveResultScreen("testInteractiveAll256CharactersScreenViewer", runtime.getMemory());
         assertEquals(InProcess6502Runtime.StopReason.BRK, result.stopReason(), result.detail());
      } finally {
         deleteRecursively(tempDir);
      }
   }

   @Test
   public void testAllOfficialOpcodesExecuteOneStepWithoutUnsupportedOpcode() {
      for(CpuOpcode opcode : Cpu6502Official.INSTANCE.getAllOpcodes()) {
         InProcess6502Runtime runtime = new InProcess6502Runtime();
         runtime.resetTo(0x1000);
         configureSingleStepFixture(runtime, opcode, 0x1000);

         try {
            runtime.step();
         } catch(UnsupportedOperationException e) {
            throw new AssertionError(
                  String.format("Opcode %s/%s ($%02X) should be implemented", opcode.getMnemonic(), opcode.getAddressingMode().getName(), opcode.getOpcode()[0]),
                  e);
         }
      }
   }

   @Test
   public void testBrkUsesVectorAndRtiReturnsWhenBreakStopModeDisabled() {
      InProcess6502Runtime runtime = new InProcess6502Runtime();
      runtime.setBreakStopsExecution(false);
      runtime.resetTo(0x1000);

      byte[] memory = runtime.getMemory();
      memory[0x1000] = 0x00; // BRK
      memory[0x2000] = 0x40; // RTI
      poke16(memory, C64MemoryMap.VECTOR_IRQ_BRK, 0x2000);

      runtime.step();
      assertEquals(0x2000, runtime.getProgramCounter(), "BRK must vector through IRQ/BRK vector when BRK-stop mode is disabled");
      assertEquals(0xfc, runtime.getStackPointer(), "BRK must push PC and status");
      assertEquals(0x10, memory[0x01ff] & 0xff, "High byte of return PC must be pushed first");
      assertEquals(0x02, memory[0x01fe] & 0xff, "BRK must push PC+2 as return address");
      assertTrue((memory[0x01fd] & 0x10) != 0, "BRK must push status with break flag set");

      runtime.step();
      assertEquals(0x1002, runtime.getProgramCounter(), "RTI must restore PC after BRK");
   }

   @Test
   public void testIrqHonorsSeiAndTriggersAfterCliOnNextInstructionBoundary() {
      InProcess6502Runtime runtime = new InProcess6502Runtime();
      runtime.resetTo(0x1000);

      byte[] memory = runtime.getMemory();
      memory[0x1000] = 0x78; // SEI
      memory[0x1001] = 0x58; // CLI
      memory[0x1002] = (byte) 0xea; // NOP
      memory[0x2000] = (byte) 0xea; // NOP
      memory[0x2001] = 0x40; // RTI
      poke16(memory, C64MemoryMap.VECTOR_IRQ_BRK, 0x2000);

      runtime.step();
      runtime.requestIrq();

      runtime.step();
      assertEquals(0x1002, runtime.getProgramCounter(), "Pending IRQ must not interrupt CLI itself while I was still set at instruction start");

      runtime.step();
      assertEquals(0x2001, runtime.getProgramCounter(), "IRQ must trigger on the next instruction boundary after CLI clears I and execute the first ISR instruction");

      runtime.step();
      assertEquals(0x1002, runtime.getProgramCounter(), "RTI must return to the interrupted instruction");
   }

   @Test
   public void testNmiIgnoresInterruptDisableFlag() {
      InProcess6502Runtime runtime = new InProcess6502Runtime();
      runtime.resetTo(0x1000);

      byte[] memory = runtime.getMemory();
      memory[0x1000] = 0x78; // SEI
      memory[0x1001] = (byte) 0xea; // NOP
      memory[0x2000] = (byte) 0xea; // NOP
      memory[0x2001] = 0x40; // RTI
      poke16(memory, C64MemoryMap.VECTOR_NMI, 0x2000);

      runtime.step();
      runtime.requestNmi();

      runtime.step();
      assertEquals(0x2001, runtime.getProgramCounter(), "NMI must trigger even while I is set and execute the first ISR instruction");

      runtime.step();
      assertEquals(0x1001, runtime.getProgramCounter(), "RTI must return to the interrupted instruction after NMI");
   }

   @Test
   public void testReturnToEntryStub() {
      InProcess6502Runtime runtime = new InProcess6502Runtime();
      byte[] memory = runtime.getMemory();
      memory[0x0801] = 0x20; // JSR $1000
      poke16(memory, 0x0802, 0x1000);
      memory[0x1000] = 0x60; // RTS
      runtime.resetTo(0x0801);

      var result = runtime.runUntilStop(2);
      assertTrue(result.returnedTo(0x0804), result::toString);
      assertFalse(result.returnedTo(0x0805));

      runtime.resetTo(0x0801);
      assertEquals(InProcess6502Runtime.StopReason.CYCLE_BUDGET, runtime.runUntilStopOrCycles(2, 6).stopReason());
      assertTrue(runtime.runUntilStopOrCycles(1, 12).returnedTo(0x0804));
   }

   @Test
   public void testBrkAtMatchingPcWithCleanStackIsNotAReturn() {
      InProcess6502Runtime runtime = new InProcess6502Runtime();
      runtime.resetTo(0x0803);
      runtime.getMemory()[0x0803] = 0x00;
      var result = runtime.runUntilStop(1);
      assertEquals(0x0804, result.programCounter());
      assertEquals(0xff, result.stackPointer());
      assertFalse(result.returnedTo(0x0804));
   }

   @Test
   public void testBrkStopModeCountsSevenCycles() {
      InProcess6502Runtime runtime = new InProcess6502Runtime();
      runtime.resetTo(0x1000);
      runtime.getMemory()[0x1000] = 0x00;

      InProcess6502Runtime.ExecutionResult result = runtime.runUntilStop(10);

      assertEquals(InProcess6502Runtime.StopReason.BRK, result.stopReason());
      assertEquals(7L, result.cycles(), "BRK stop mode should count a real 6502 BRK timing of 7 cycles");
      assertEquals(7L, runtime.getCycles(), "Runtime cycle counter should match the result snapshot");
   }

   @Test
   public void testLdaAbsoluteXAddsPageCrossPenalty() {
      InProcess6502Runtime noCross = new InProcess6502Runtime();
      noCross.resetTo(0x1000);
      noCross.setX(0x0f);
      byte[] memoryNoCross = noCross.getMemory();
      memoryNoCross[0x1000] = (byte) 0xbd; // LDA abs,X
      poke16(memoryNoCross, 0x1001, 0x2000);
      memoryNoCross[0x200f] = 0x44;
      noCross.step();
      assertEquals(4L, noCross.getCycles(), "LDA abs,X should use 4 cycles when no page is crossed");

      InProcess6502Runtime cross = new InProcess6502Runtime();
      cross.resetTo(0x1000);
      cross.setX(0x01);
      byte[] memoryCross = cross.getMemory();
      memoryCross[0x1000] = (byte) 0xbd; // LDA abs,X
      poke16(memoryCross, 0x1001, 0x20ff);
      memoryCross[0x2100] = 0x55;
      cross.step();
      assertEquals(5L, cross.getCycles(), "LDA abs,X should use 5 cycles when the indexed read crosses a page");
   }

   @Test
   public void testBranchCyclePenalties() {
      InProcess6502Runtime notTaken = new InProcess6502Runtime();
      notTaken.resetTo(0x1000);
      notTaken.setStatus(0x02); // Z=1 so BNE is not taken
      notTaken.getMemory()[0x1000] = (byte) 0xd0; // BNE
      notTaken.getMemory()[0x1001] = 0x02;
      notTaken.step();
      assertEquals(2L, notTaken.getCycles(), "Untaken branch must cost 2 cycles");

      InProcess6502Runtime takenSamePage = new InProcess6502Runtime();
      takenSamePage.resetTo(0x1000);
      takenSamePage.setStatus(0x00); // Z=0 so BNE is taken
      takenSamePage.getMemory()[0x1000] = (byte) 0xd0; // BNE
      takenSamePage.getMemory()[0x1001] = 0x02;
      takenSamePage.step();
      assertEquals(3L, takenSamePage.getCycles(), "Taken branch on same page must cost 3 cycles");

      InProcess6502Runtime takenCrossPage = new InProcess6502Runtime();
      takenCrossPage.resetTo(0x10fd);
      takenCrossPage.setStatus(0x00); // Z=0 so BNE is taken
      takenCrossPage.getMemory()[0x10fd] = (byte) 0xd0; // BNE
      takenCrossPage.getMemory()[0x10fe] = 0x02;
      takenCrossPage.step();
      assertEquals(4L, takenCrossPage.getCycles(), "Taken branch crossing a page must cost 4 cycles");
   }

   @Test
   public void testBrkAndRtiCycles() {
      InProcess6502Runtime runtime = new InProcess6502Runtime();
      runtime.setBreakStopsExecution(false);
      runtime.resetTo(0x1000);

      byte[] memory = runtime.getMemory();
      memory[0x1000] = 0x00; // BRK
      memory[0x2000] = 0x40; // RTI
      poke16(memory, C64MemoryMap.VECTOR_IRQ_BRK, 0x2000);

      runtime.step();
      assertEquals(7L, runtime.getCycles(), "BRK must cost 7 cycles");

      runtime.step();
      assertEquals(13L, runtime.getCycles(), "RTI must add 6 cycles after BRK");
   }

   @Test
   public void testIrqEntryAddsSevenCyclesBeforeFirstIsrInstruction() {
      InProcess6502Runtime runtime = new InProcess6502Runtime();
      runtime.resetTo(0x1000);

      byte[] memory = runtime.getMemory();
      memory[0x1000] = (byte) 0xea; // NOP (mainline, should not execute before IRQ)
      memory[0x2000] = (byte) 0xea; // NOP in ISR
      poke16(memory, C64MemoryMap.VECTOR_IRQ_BRK, 0x2000);

      runtime.requestIrq();
      runtime.step();

      assertEquals(0x2001, runtime.getProgramCounter(), "IRQ should vector to ISR and execute the first ISR instruction in the same step");
      assertEquals(9L, runtime.getCycles(), "IRQ entry (7) plus ISR NOP (2) should total 9 cycles");
   }

   private static String all256CharsAsm() {
      return """
            *=$1000
            start:
              lda #$06
              sta $d021
              lda #$0e
              sta $d020
              ldx #$00
            loop:
              txa
              sta $0400,x
              lda #$01
              sta $d800,x
              inx
              bne loop
              brk
            """;
   }

   private static void configureSingleStepFixture(InProcess6502Runtime runtime, CpuOpcode opcode, int startAddress) {
      byte[] memory = runtime.getMemory();
      int opcodeByte = opcode.getOpcode()[0] & 0xff;
      CpuAddressingMode mode = opcode.getAddressingMode();
      String mnemonic = opcode.getMnemonic();

      memory[startAddress] = (byte) opcodeByte;

      if(CpuAddressingMode.IMM.equals(mode)) {
         memory[startAddress + 1] = 0x12;
         return;
      }
      if(CpuAddressingMode.ZP.equals(mode) || CpuAddressingMode.ZPX.equals(mode) || CpuAddressingMode.ZPY.equals(mode)) {
         memory[startAddress + 1] = 0x40;
         memory[0x0040] = 0x34;
         return;
      }
      if(CpuAddressingMode.ABS.equals(mode) || CpuAddressingMode.ABX.equals(mode) || CpuAddressingMode.ABY.equals(mode)) {
         poke16(memory, startAddress + 1, 0x2340);
         memory[0x2340] = 0x34;
         return;
      }
      if(CpuAddressingMode.IZX.equals(mode) || CpuAddressingMode.IZY.equals(mode)) {
         memory[startAddress + 1] = 0x40;
         poke16(memory, 0x0040, 0x2340);
         memory[0x2340] = 0x34;
         return;
      }
      if(CpuAddressingMode.IND.equals(mode)) {
         poke16(memory, startAddress + 1, 0x2340);
         poke16(memory, 0x2340, 0x3456);
         return;
      }
      if(CpuAddressingMode.REL.equals(mode)) {
         memory[startAddress + 1] = 0x02;
         return;
      }
      if(!CpuAddressingMode.NON.equals(mode)) {
         throw new IllegalArgumentException("Unsupported fixture addressing mode for test: " + mode.getName());
      }

      switch(mnemonic) {
         case "brk":
            runtime.setBreakStopsExecution(false);
            poke16(memory, C64MemoryMap.VECTOR_IRQ_BRK, 0x2000);
            memory[0x2000] = (byte) 0xea;
            break;
         case "jsr":
            poke16(memory, startAddress + 1, 0x2000);
            break;
         case "jmp":
            // NON is never used by official JMP, kept for completeness.
            break;
         case "pla":
            runtime.setStackPointer(0xfe);
            memory[0x01ff] = 0x7f;
            break;
         case "plp":
            runtime.setStackPointer(0xfe);
            memory[0x01ff] = 0x43;
            break;
         case "rti":
            runtime.setStackPointer(0xfc);
            memory[0x01fd] = 0x22;
            memory[0x01fe] = 0x34;
            memory[0x01ff] = 0x12;
            break;
         case "rts":
            runtime.setStackPointer(0xfd);
            memory[0x01fe] = 0x34;
            memory[0x01ff] = 0x12;
            break;
         default:
            // Implied/accumulator instruction with no extra fixture needed.
            break;
      }
   }

   private static void poke16(byte[] memory, int address, int value) {
      memory[address & 0xffff] = (byte) (value & 0xff);
      memory[(address + 1) & 0xffff] = (byte) ((value >> 8) & 0xff);
   }

   private Path assembleToPrg(String asm, Path tempDir, String baseName) throws IOException {
      Path asmFile = tempDir.resolve(baseName + ".asm");
      Path prgFile = tempDir.resolve(baseName + ".prg");
      Files.writeString(asmFile, asm, StandardCharsets.US_ASCII);

      ByteArrayOutputStream kickAssOut = new ByteArrayOutputStream();
      PrintStream originalOut = System.out;
      System.setOut(new PrintStream(kickAssOut));
      int result;
      try {
         CharToPetsciiConverter.setCurrentEncoding("screencode_mixed");
         result = KickAssembler65CE02.main2(new String[]{asmFile.toAbsolutePath().toString(), "-o", prgFile.toAbsolutePath().toString()});
      } finally {
         System.setOut(originalOut);
      }

      assertEquals(0, result, "KickAssembler failed: " + kickAssOut);
      return prgFile;
   }

    public static void saveResultScreen(String testName, byte[] memory) throws IOException {
      Path outputDir = Path.of("target", "surefire-reports", "runtime-screens");
      Files.createDirectories(outputDir);
      Path outputFile = outputDir.resolve(testName + ".png");
      C64ScreenViewer.saveScreenPng(memory, outputFile);
      System.out.println("Saved runtime screen PNG: " + outputFile.toAbsolutePath());
   }

   @Test
   public void testInstructionTrace() throws IOException {
      // LDX #$00 / loop: LDA message,x / STA $0400,x / INX / CPX #$05 / BNE loop / BRK / .byte HELLO
      String asm = """
            *=$1000
            start:
              ldx #$00
            loop:
              lda message,x
              sta $0400,x
              inx
              cpx #$05
              bne loop
              brk
            message:
              .byte $48,$45,$4c,$4c,$4f
            """;

      Path tempDir = Files.createTempDirectory("kickc-runtime-trace-");
      try {
         Path prgFile = assembleToPrg(asm, tempDir, "runtime-trace");
         byte[] prg = Files.readAllBytes(prgFile);

         InProcess6502Runtime runtime = new InProcess6502Runtime();
         PrgLoader.LoadedPrg loadedPrg = PrgLoader.loadToMemory(prg, runtime.getMemory());
         runtime.resetTo(loadedPrg.startAddress());
         runtime.setTraceEnabled(true);

         InProcess6502Runtime.ExecutionResult result = runtime.runUntilStop(10_000);
         assertEquals(InProcess6502Runtime.StopReason.BRK, result.stopReason(), result.detail());

         java.util.List<String> trace = runtime.getTraceLog();
         assertTrue(trace.size() > 0, "Trace must not be empty");

         // Print the trace for manual inspection
         System.out.println("=== INSTRUCTION TRACE ===");
         System.out.println("# PC     BYTES     MNEMONIC          |A=xx X=xx Y=xx SP=xx P=$xx[NV-BDIZC] PC=$xxxx +ncyc  |memory");
         trace.forEach(System.out::println);
         System.out.println("=== END (" + trace.size() + " instructions) ===");

         // Verify first instruction: LDX #$00  at $1000
         String first = trace.get(0);
         assertTrue(first.startsWith("$1000"), "First instruction must be at $1000, got: " + first);
         assertTrue(first.contains("A2 00"), "LDX #$00 raw bytes must be A2 00, got: " + first);
         assertTrue(first.contains("LDX #$00"), "Must contain LDX #$00, got: " + first);
         // No PRE section, no POST label — just registers directly after the | separator
         // LDX #$00 uses IMM addressing — the operand byte is an *instruction* byte,
         // already shown in the raw-bytes column (A2 00), so it is NOT traced as a data read.
         // Verify post-state: PC advanced to $1002 in 2 cycles.
         assertTrue(first.contains("PC=$1002"), "Must show PC=$1002, got: " + first);
         assertTrue(first.contains("+2cyc"),    "Must show +2cyc, got: " + first);
         assertTrue(first.contains("|none"),    "No data-memory reads for LDX #imm, got: " + first);

         // Verify a STA instruction (should show a WRITE)
         boolean foundWrite = trace.stream().anyMatch(l -> l.contains("STA") && l.contains("W:$0400="));
         assertTrue(foundWrite, "Should find a STA to screen RAM ($0400) in trace");

         // Save trace to surefire-reports for inspection
         Path outputDir = Path.of("target", "surefire-reports", "runtime-screens");
         Files.createDirectories(outputDir);
         Files.write(outputDir.resolve("testInstructionTrace.runtime.trace"), trace);
         saveResultScreen("testInstructionTrace", runtime.getMemory());

      } finally {
         deleteRecursively(tempDir);
      }
   }

   private static void deleteRecursively(Path dir) throws IOException {
      if(dir == null || !Files.exists(dir)) {
         return;
      }
      try(Stream<Path> paths = Files.walk(dir)) {
         paths.sorted(Comparator.reverseOrder())
               .forEach(path -> {
                  try {
                     Files.deleteIfExists(path);
                  } catch(IOException ignored) {
                  }
               });
      }
   }
}















