package kickc.runtime;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

/**
 * Standalone 6502 emulator runner.
 * <p>
 * Loads a C64-style PRG file, executes it in the in-process 6502 emulator,
 * and prints the screen content plus a memory-state snapshot (execution stats,
 * zero-page dump, stack dump) to stdout or to an output directory.
 *
 * <pre>
 *   java -jar KickC-Runtime-Core.jar myprogram.prg
 *   java -jar KickC-Runtime-Core.jar --json --dump "Output=2000:2003" --out target/ myprogram.prg
 * </pre>
 */
@Command(
      name        = "java -jar KickC-Runtime-Core.jar",
      mixinStandardHelpOptions = true,
      version     = "KickC-Runtime-Core 1.0",
      description = "Run a C64 PRG file in the in-process 6502 emulator and report screen / memory state."
)
public class Mos6502Runner implements Callable<Integer> {

   // ── CLI parameters ────────────────────────────────────────────────────────

   @Parameters(index = "0", description = "PRG file to execute (C64 load-address + payload format).",
         arity = "0..1")
   private File prgFile;

   @Option(names = {"-n", "--max-instructions"},
         description = "Maximum number of instructions before a TIMEOUT stop (default: ${DEFAULT-VALUE}).",
         defaultValue = "" + RuntimeOptionsDefaults.MAX_INSTRUCTIONS)
   private int maxInstructions;

   @Option(names = {"--clock-speed"},
         description = {
               "Emulated clock speed in KHz.",
               "  0   = run as fast as possible (default: ${DEFAULT-VALUE}).",
               "  985 = PAL C64 (~0.985 MHz).",
               "  1000 = 1 MHz.",
               "Throttling is cycle-exact: the emulator sleeps between instructions to",
               "match the requested speed as measured by the wall clock."
         },
         defaultValue = "" + RuntimeOptionsDefaults.CLOCK_SPEED_KHZ,
         paramLabel = "KHZ")
   private int clockSpeedKhz;

   @Option(names = {"--start"},
         description = "Override the execution start address (hex, $ or 0x prefix optional). " +
                       "Defaults to the PRG load address.",
         paramLabel = "ADDRESS")
   private String startAddressSpec;

   @Option(names = {"-o", "--out"},
         description = "Directory to write output files (.runtime.state, .runtime.result, .runtime.json, .runtime.png). " +
                       "Defaults to the directory of the PRG file.")
   private File outDir;

   @Option(names = "--json",
         description = "Also write execution metrics, dump regions and screen bytes to <name>.runtime.json.")
   private boolean saveJson;

   @Option(names = {"--png"},
         description = "Also save a PNG screen-shot (requires AWT). Default: ${DEFAULT-VALUE}.",
         defaultValue = "" + RuntimeOptionsDefaults.SAVE_PNG)
   private boolean savePng;

   @Option(names = {"--screen"},
         description = "Print the 25-line text screen to stdout. Default: ${DEFAULT-VALUE}.",
         defaultValue = "" + RuntimeOptionsDefaults.PRINT_SCREEN)
   private boolean printScreen;

   @Option(names = {"--state"},
         description = "Print the memory-state (ZP / stack / exec stats) to stdout. Default: ${DEFAULT-VALUE}.",
         defaultValue = "" + RuntimeOptionsDefaults.PRINT_STATE)
   private boolean printState;

   @Option(names = {"--log"},
         description = "Print the instruction trace log to stdout. Default: ${DEFAULT-VALUE}.",
         defaultValue = "" + RuntimeOptionsDefaults.PRINT_LOG)
   private boolean printLog;

   @Option(names = {"--dump"},
         description = {
               "Dump a named memory region into the state file.",
               "Format:  \"Title=$START:$END\"  (addresses hex, $ or 0x prefix optional).",
               "Example: --dump \"Screen RAM=$0400:$07E7\"",
               "May be repeated for multiple regions.",
               "Zero-page and stack are always included unless --no-default-regions is set."
         },
         paramLabel = "\"TITLE=START:END\"")
   private List<String> dumpSpecs = new ArrayList<>();

   @Option(names = {"--no-default-regions"},
         description = "Suppress the automatic zero-page and stack sections from the state file. " +
                       "Default: ${DEFAULT-VALUE}.",
         defaultValue = "" + RuntimeOptionsDefaults.NO_DEFAULT_REGIONS)
   private boolean noDefaultRegions;

   @Option(names = {"--show-screen"},
         description = {
               "Open a live window showing the C64 screen while the PRG runs.",
               "Type in the window for GETIN and CHRIN. Hold Escape for RUN/STOP.",
               "The window repaints at ~50 Hz (one repaint per PAL frame).",
               "Pixel size is set with --screen-scale. Default: ${DEFAULT-VALUE}."
         },
         defaultValue = "" + RuntimeOptionsDefaults.SHOW_SCREEN)
   private boolean showScreen;

   @Option(names = {"--screen-scale"},
         description = {
               "Pixel scale for the live screen window (requires --show-screen).",
               "  1 = single pixel per C64 pixel — full frame 384x270  (default: ${DEFAULT-VALUE})",
               "  2 = double pixel per C64 pixel — full frame 768x540"
         },
         defaultValue = "" + RuntimeOptionsDefaults.SCREEN_SCALE,
         paramLabel = "1|2")
   private int screenScale;

   @Option(names = {"--defaults"},
         description = "Show all default runtime option values and exit.")
   private boolean showDefaults;

   // ── Entry point ───────────────────────────────────────────────────────────

   public static void main(String[] args) {
      int exitCode = new CommandLine(new Mos6502Runner()).execute(args);
      System.exit(exitCode);
   }

   // ── Execution ─────────────────────────────────────────────────────────────

   @Override
   public Integer call() throws IOException {
      // ── --defaults: print defaults and exit ───────────────────────────────
      if(showDefaults) {
         System.out.println(RuntimeOptionsDefaults.describe());
         return 0;
      }

      // Validate input
      if(prgFile == null || !prgFile.exists() || !prgFile.isFile()) {
         System.err.println("Error: PRG file not found: " + prgFile);
         return 2;
      }

      // Resolve output directory
      Path outPath = (outDir != null) ? outDir.toPath() : prgFile.toPath().toAbsolutePath().getParent();
      Files.createDirectories(outPath);
      String baseName = stripExtension(prgFile.getName());

      // ── Load ──────────────────────────────────────────────────────────────
      byte[] prg = Files.readAllBytes(prgFile.toPath());
      InProcess6502Runtime runtime = new InProcess6502Runtime();
      PrgLoader.LoadedPrg loaded  = PrgLoader.loadToMemory(prg, runtime.getMemory());
      runtime.resetTo(loaded.startAddress());
      runtime.enableCbmKernal();

      // Override start address if requested
      int entryPoint = loaded.startAddress();
      if(startAddressSpec != null && !startAddressSpec.isBlank()) {
         try {
            entryPoint = RuntimeReport.parseHex(startAddressSpec.trim(), startAddressSpec);
            runtime.setProgramCounter(entryPoint);
         } catch(IllegalArgumentException e) {
            System.err.println("Error: invalid --start address \"" + startAddressSpec + "\": " + e.getMessage());
            return 2;
         }
      }

      System.out.printf("Loaded  %s  [load=$%04X  end=$%04X  %d bytes]  entry=$%04X%n",
            prgFile.getName(), loaded.startAddress(), loaded.endAddress(),
            loaded.payloadSize(), entryPoint);

      // ── Run ───────────────────────────────────────────────────────────────
      if(clockSpeedKhz > 0) {
         runtime.setClockSpeedKhz(clockSpeedKhz);
         System.out.printf("Speed   %d KHz (%.3f MHz)%n", clockSpeedKhz, clockSpeedKhz / 1000.0);
      } else {
         System.out.println("Speed   unlimited");
      }

      // Enable the rich instruction trace when --log was requested.
      // This captures PC, raw bytes, registers before/after, and all memory reads/writes.
      if(printLog) {
         runtime.setTraceEnabled(true);
      }

      InProcess6502Runtime.ExecutionResult result;
      if(showScreen) {
         System.out.printf("Screen  live window  scale=%d (%s pixel)%n",
               screenScale, screenScale == 1 ? "single" : "double");
         try {
            result = C64ScreenViewer.runInteractive(
                  runtime,
                  maxInstructions,
                  /* frameMillis= */ 20,          // ~50 Hz repaint (PAL frame rate)
                  screenScale,
                  /* autoCloseMs= */ 0,           // wait for user to close in interactive CLI
                  "KickC-Runtime - " + prgFile.getName());
         } catch(InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Execution interrupted.");
            return 1;
         }
      } else {
         result = runtime.runUntilStop(maxInstructions);
      }

      System.out.printf("Stopped  reason=%-20s  pc=$%04X  sp=$%02X  instructions=%d  cycles=%d%n",
            result.stopReason(), result.programCounter(), result.stackPointer(),
            result.executedInstructions(), result.cycles());
      if(result.detail() != null) {
         System.out.println("         " + result.detail());
      }
      System.out.println();

      // ── Optional stdout screen print (screen is always in .runtime.state) ──
      if(printScreen) {
         String screenText = buildScreenLog(runtime.getMemory());
         System.out.println("=== SCREEN ===");
         System.out.print(screenText);
         System.out.println();
      }

      // ── Memory state ──────────────────────────────────────────────────────
      List<RuntimeReport.NamedRegion> regions = buildRegionList(result);
      String state = RuntimeReport.buildStateReport(result, runtime.getMemory(), regions, true);
      if(printState) {
         System.out.println(state);
      }
      Path stateFile = outPath.resolve(baseName + ".runtime.state");
      Files.writeString(stateFile, state);
      System.out.println("Wrote  " + stateFile);

      // ── Result output (.runtime.result) ──────────────────────────────────
      // Keep result generation in the same shared formatter used by tests.
      String runtimeOutput = RuntimeReport.buildResultReport(runtime.getMemory(), regions, true);
      Path outFile = outPath.resolve(baseName + ".runtime.result");
      Files.writeString(outFile, runtimeOutput);
      System.out.println("Wrote  " + outFile);

      if(saveJson) {
         List<RuntimeTestResult.Observation> observations = new ArrayList<>();
         byte[] ram = runtime.getMemory();
         for(RuntimeReport.NamedRegion region : regions) {
            observations.add(RuntimeTestResult.Observation.memory(region.title(), region.start(), ram,
                  region.end() - region.start() + 1));
         }
         observations.add(RuntimeTestResult.Observation.memory("Screen", C64MemoryMap.SCREEN_RAM_START, ram,
               C64MemoryMap.SCREEN_RAM_END - C64MemoryMap.SCREEN_RAM_START + 1));
         RuntimeTestResult report = new RuntimeTestResult(prgFile.getName(), "cli", result,
               loaded.payloadSize(), null, null, observations);
         Path jsonFile = outPath.resolve(baseName + ".runtime.json");
         Files.writeString(jsonFile, report.toJson().toString());
         System.out.println("Wrote  " + jsonFile);
      }

      // ── Instruction trace ─────────────────────────────────────────────────
      java.util.List<String> traceLines = runtime.getTraceLog();
      if(!traceLines.isEmpty()) {
         Path logTrace = outPath.resolve(baseName + ".runtime.trace");
         Files.write(logTrace, traceLines);
         System.out.println("Wrote  " + logTrace + "  (" + traceLines.size() + " instructions)");
         if(printLog) {
            System.out.println("=== INSTRUCTION TRACE ===");
            System.out.println("# PC     BYTES     MNEMONIC         "
                             + " |A=xx X=xx Y=xx SP=xx P=$xx[NV-BDIZC] PC=$xxxx +ncyc"
                             + " |memory accesses");
            traceLines.forEach(System.out::println);
            System.out.println();
         }
      }

      // ── PNG ───────────────────────────────────────────────────────────────
      if(savePng) {
         Path pngFile = outPath.resolve(baseName + ".runtime.png");
         try {
            C64ScreenViewer.saveScreenPng(runtime.getMemory(), pngFile);
            System.out.println("Wrote  " + pngFile);
         } catch(Exception e) {
            System.err.println("Warning: PNG generation failed: " + e.getMessage());
         }
      }

      // Return non-zero if execution did not end normally
      return switch(result.stopReason()) {
         case BRK          -> 0;
         case TIMEOUT      -> {
            System.err.println("Warning: execution timed out after " + maxInstructions + " instructions.");
            yield 1;
         }
         case WAITING_FOR_INPUT -> {
            System.err.println("CHRIN needs keyboard input. Run with --show-screen to type a line.");
            yield 1;
         }
         case UNSUPPORTED_OPCODE, MEMORY_VIOLATION -> {
            System.err.println("Error: " + result.detail());
            yield 3;
         }
         case CYCLE_BUDGET -> 0; // internal — never returned by runUntilStop
      };
   }

   // ── Region helpers ────────────────────────────────────────────────────────

   /** Build the ordered list of regions: defaults first, then user-specified --dump specs. */
   private List<RuntimeReport.NamedRegion> buildRegionList(InProcess6502Runtime.ExecutionResult result) {
      List<RuntimeReport.NamedRegion> list = new ArrayList<>();

      if(!noDefaultRegions) {
         list.add(new RuntimeReport.NamedRegion("Zero Page", C64MemoryMap.ZERO_PAGE_START, C64MemoryMap.ZERO_PAGE_END));
         int liveStack = (result.stackPointer() + 1) & 0xff;
         list.add(new RuntimeReport.NamedRegion(
               "Stack (sp=$" + String.format("%02X", result.stackPointer()) + ")",
               C64MemoryMap.STACK_START + liveStack,
               C64MemoryMap.STACK_END));
      }

      for(String spec : dumpSpecs) {
         try {
            list.add(RuntimeReport.parseRegion(spec));
         } catch(IllegalArgumentException e) {
            System.err.println("Warning: ignoring invalid --dump spec \"" + spec + "\": " + e.getMessage());
         }
      }
      return list;
   }

   // ── Helpers ───────────────────────────────────────────────────────────────

   private static String buildScreenLog(byte[] memory) {
      StringBuilder sb = new StringBuilder();
      for(String row : C64MemoryMap.screenRows(memory)) {
         sb.append(row).append('\n');
      }
      return sb.toString();
   }


   private static String stripExtension(String fileName) {
      int dot = fileName.lastIndexOf('.');
      return (dot > 0) ? fileName.substring(0, dot) : fileName;
   }
}



