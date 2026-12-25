package kickc.runtime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import javax.json.Json;
import javax.swing.JMenu;
import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static kickc.runtime.InProcess6502Runtime.StopReason.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class TestRuntimeCpuSelection {
   @Test
   void lookupReusesEachDescriptorForCanonicalNamesAndAliases() {
      var cpus = RuntimeCpu.available();
      assertThrows(UnsupportedOperationException.class, cpus::clear);
      assertSame(RuntimeCpu.parse("6502"), RuntimeCpu.defaultCpu());
      for(var cpu : cpus) {
         assertSame(cpu, RuntimeCpu.parse(cpu.id().toUpperCase(Locale.ROOT)));
         for(String alias : cpu.module().aliases())
            assertSame(cpu, RuntimeCpu.parse(alias.toUpperCase(Locale.ROOT)));
      }
   }

   @Test
   void commandLineAdvertisesAndAcceptsEachCpu() {
      var command = new CommandLine(new Mos6502Runner());
      String help = command.getUsageMessage().toLowerCase(Locale.ROOT);
      for(RuntimeCpu cpu : RuntimeCpu.available()) {
         assertTrue(help.contains(cpu.id().toLowerCase(Locale.ROOT)), help);
         assertEquals(cpu, command.parseArgs("--cpu", cpu.id()).matchedOptionValue("--cpu", null));
      }
      assertEquals(RuntimeCpu.parse("wdc65c02"), command.parseArgs("-cpu", "65C02").matchedOptionValue("--cpu", null));
      assertThrows(CommandLine.ParameterException.class, () -> command.parseArgs("--cpu", "bogus"));
      assertTrue(RuntimeOptionsDefaults.describe().contains(RuntimeCpu.defaultCpu().id()));
   }

   @Test
   void liveWindowWithoutProgramStaysIdleAndWritesNoReports(@TempDir Path directory) {
      assumeFalse(GraphicsEnvironment.isHeadless());
      var reports = directory.resolve("reports");
      String property = "kickc.runtime.interactive.autoclose.ms";
      String previous = System.setProperty(property, "100");
      try {
         int exit = new CommandLine(new Mos6502Runner()).execute("--show-screen", "--out", reports.toString());
         assertEquals(0, exit);
         assertFalse(Files.exists(reports));
      } finally {
         if(previous == null) System.clearProperty(property);
         else System.setProperty(property, previous);
      }
   }

   @Test
   void missingProgramIsStillAnErrorOutsideIdleMode(@TempDir Path directory) {
      assertEquals(2, new CommandLine(new Mos6502Runner()).execute());
      assertEquals(2, new CommandLine(new Mos6502Runner()).execute("--show-screen", directory.resolve("missing.prg").toString()));
   }

   @Test
   void commandLineExecutesWithSelectedInstructionSet(@TempDir Path directory) throws IOException {
      byte[] prg = { 1, 8, 0x1a, (byte) 0x8d, 0, 4, 0 }; // WDC INC A, STA $0400, BRK
      Path input = Files.write(directory.resolve("inc.prg"), prg);
      int exit = new CommandLine(new Mos6502Runner()).execute("--cpu", "wdc65c02", "--json",
            "--no-default-regions", "--screen=false", "--state=false", input.toString());
      assertEquals(0, exit);
      try(var stream = Files.newInputStream(directory.resolve("inc.runtime.json"));
          var reader = Json.createReader(stream)) {
         String screen = reader.readObject().getJsonArray("observations").getJsonObject(0).getString("actual");
         assertTrue(screen.startsWith("01 "));
      }
   }

   @Test
   void flatScreenStartsWithSpacesBeforeLoadingTheProgram() {
      var runtime = new InProcess6502Runtime();
      assertEquals(0, runtime.peek(0x03ff));
      for(int cell = 0x0400; cell <= 0x07e7; cell++)
         assertEquals(0x20, runtime.peek(cell));
      assertEquals(0, runtime.peek(0x07e8));

      byte[] prg = { 0, 4, (byte)0xa9, 42, 0 }; // LDA #42, BRK at $0400
      var loaded = PrgLoader.loadToMemory(prg, runtime.getMemory());
      runtime.resetTo(loaded.startAddress());
      assertEquals(BRK, runtime.runUntilStop(2).stopReason());
      assertEquals(42, runtime.getAccumulator());
      assertEquals(0x20, runtime.peek(0x0403));
   }

   @Test
   void menuRestartsTheOriginalProgramDuringAndAfterExecution() throws Exception {
      var mos = RuntimeCpu.parse("mos6502");
      var wdc = RuntimeCpu.parse("wdc65c02");
      var cpus = RuntimeCpu.available();
      var runtime = new InProcess6502Runtime(mos);
      byte[] prg = { 1, 8, 0, (byte) 0xe6, 0x40, 0x1a, 0 }; // BRK, INC $40, INC A (WDC only), BRK
      PrgLoader.loadToMemory(prg, runtime.getMemory());
      runtime.resetTo(0x0802); // --start override
      runtime.setTraceEnabled(true);
      var run = new C64ScreenViewer.InteractiveRun(runtime, 3);
      assertEquals(CYCLE_BUDGET, run.execute(1));
      assertEquals(1, runtime.peek(0x40));
      SwingUtilities.invokeAndWait(() -> {
         JMenu menu = run.cpuMenu();
         assertEquals("Load CPU JAR…", menu.getItem(cpus.size() + 1).getText());
         for(int i = 0; i < cpus.size(); i++) {
            var cpu = cpus.get(i);
            var item = menu.getItem(i);
            assertEquals(cpu.id(), item.getText());
            assertEquals(cpu == mos, item.isSelected());
         }
         menu.getItem(cpus.indexOf(wdc)).doClick(0);
         assertFalse(menu.getItem(cpus.indexOf(mos)).isSelected());
         assertEquals(mos, runtime.getCpu());
      });
      assertEquals(BRK, run.execute(100));
      assertEquals(wdc, runtime.getCpu());
      assertEquals(1, runtime.peek(0x40));
      assertEquals(1, runtime.getAccumulator());
      assertEquals(3, run.result().executedInstructions());
      assertEquals(2, runtime.getTraceLog().size());

      SwingUtilities.invokeAndWait(() -> run.cpuMenu().getItem(cpus.indexOf(mos)).doClick(0));
      assertEquals(UNSUPPORTED_OPCODE, run.execute(100));
      assertEquals(1, runtime.peek(0x40));
      assertEquals(0, runtime.getAccumulator());
   }
}
