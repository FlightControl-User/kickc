package kickc.test;

import kickc.runtime.InProcess6502Runtime;
import kickc.runtime.PrgLoader;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestRtKernal extends TestRuntimeBase {
   @BeforeAll
   public static void setUp() {
      initRuntimeTestOutput("testrtkernal");
   }

   @AfterAll
   public static void tearDown() {
      cleanupRuntimeTestOutput();
   }

   private InProcess6502Runtime load(String source) throws Exception {
      var compiled = compileRuntimeProgram(CompilerTestSources.DIRECTORY + "kernal/" + source, new RuntimeOptions());
      var cpu = new InProcess6502Runtime(compiled.cpu());
      var prg = PrgLoader.loadToMemory(Files.readAllBytes(compiled.prgFile().toPath()), cpu.getMemory());
      cpu.resetTo(prg.startAddress());
      cpu.enableCbmKernal();
      return cpu;
   }

   private static void runToReturn(InProcess6502Runtime cpu) {
      int afterJsr = cpu.getProgramCounter() + 3;
      var result = cpu.runUntilStop(10000);
      assertTrue(result.returnedTo(afterJsr), result::toString);
   }

   @Test
   void clearingHomesBothCursorsAndPollingLeavesInputForGetin() throws Exception {
      var cpu = load("kbhit.c");
      byte[] ram = cpu.getMemory();
      cpu.enqueueKey(0x41);
      Arrays.fill(ram, 0x400, 0x400 + 1000, (byte) 0x55);
      ram[0xd6] = 12; // BASIC's cursor row must not affect RT conio.
      ram[0xdc00] = 42;
      ram[0xdc01] = (byte) 0xff;

      runToReturn(cpu);
      assertArrayEquals(new byte[]{1, 1, 0x41, 0, 0, 0}, Arrays.copyOfRange(ram, 0x400, 0x406));
      assertEquals(0x20, ram[0x400 + 3 * 40 + 2]);
      assertEquals(0x20, ram[0x400 + 999]);
      assertEquals(5, ram[0xd800 + 999]);
      assertEquals(42, ram[0xdc00]);
   }

   @Test
   void cbmHeaderSupportsClockScreenStopAndVirtualDisk() throws Exception {
      var cpu = load("kernal-io.c");
      cpu.setStopPressed(true);
      runToReturn(cpu);

      byte[] ram = cpu.getMemory();
      assertArrayEquals(new byte[]{25, 40}, Arrays.copyOfRange(ram, 0x400, 0x402), "SCREEN");
      assertArrayEquals(new byte[]{0x56, 0x34, 0x12, 0}, Arrays.copyOfRange(ram, 0x402, 0x406), "clock");
      assertEquals(1, ram[0x406], "STOP");
      assertArrayEquals(new byte[]{0x41, 0x42, 0x40}, Arrays.copyOfRange(ram, 0x407, 0x40a), "file bytes and EOI");
      assertEquals(3, ram[0x40a], "file closed by CLALL");
      assertEquals(0, ram[0x40b], "SAVE");
      assertEquals(0, ram[0x40c], "OPEN for writing");
      assertEquals(0, ram[0x40d], "OPEN for reading");
      assertArrayEquals(new byte[]{2, 5}, Arrays.copyOfRange(ram, 0x40e, 0x410), "LOAD end address");
      assertEquals(4, ram[0x410], "missing file on OPEN");
      assertArrayEquals(new byte[]{0, 0}, Arrays.copyOfRange(ram, 0x411, 0x413), "missing file on LOAD");
      assertArrayEquals(new byte[]{9, 17}, Arrays.copyOfRange(ram, 0x413, 0x415), "PLOT row and column");
      assertArrayEquals(new byte[]{0x41, 0x42}, Arrays.copyOfRange(ram, 0x500, 0x502), "relocated PRG");
   }

   @Test
   void cbmLoadUsesMountedPrgAddressAndVerifyLeavesRamIntact() throws Exception {
      var cpu = load("kernal-load.c");
      cpu.mountFile(8, "image", new byte[]{0, 0x20, 0x41, 0x42});
      byte[] ram = cpu.getMemory();
      ram[0x500] = 7;
      ram[0x501] = 8;
      runToReturn(cpu);

      assertArrayEquals(new byte[]{2, 0x20}, Arrays.copyOfRange(ram, 0x400, 0x402), "LOAD end address");
      assertArrayEquals(new byte[]{2, 5}, Arrays.copyOfRange(ram, 0x402, 0x404), "VERIFY end address");
      assertEquals(0x50, ram[0x404], "verify mismatch and EOI");
      assertArrayEquals(new byte[]{0x41, 0x42}, Arrays.copyOfRange(ram, 0x2000, 0x2002));
      assertArrayEquals(new byte[]{7, 8}, Arrays.copyOfRange(ram, 0x500, 0x502));
   }
}
