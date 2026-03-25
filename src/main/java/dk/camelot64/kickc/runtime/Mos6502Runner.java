package dk.camelot64.kickc.runtime;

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
 *   java -jar mos6502runner.jar myprogram.prg
 *   java -jar mos6502runner.jar --max-instructions 200000 --out target/ myprogram.prg
 * </pre>
 */
@Command(
      name        = "mos6502runner",
      mixinStandardHelpOptions = true,
      version     = "mos6502runner 1.0",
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
         description = "Directory to write output files (.runtime.state, .runtime.result, .runtime.png). " +
                       "Defaults to the directory of the PRG file.")
   private File outDir;

   @Option(names = {"--vs"},
         description = "Path to VICE symbol file (.vs). Defaults to <prg-basename>.vs next to PRG.")
   private File vsFile;

   @Option(names = {"--watch-file"},
         description = "Path to runtime.watch file. If omitted, all non-internal symbols are dumped as type uchar.")
   private File watchFile;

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
      Path outPath = (outDir != null) ? outDir.toPath() : prgFile.getParentFile().toPath();
      Files.createDirectories(outPath);
      String baseName = stripExtension(prgFile.getName());

      // ── Load ──────────────────────────────────────────────────────────────
      byte[] prg = Files.readAllBytes(prgFile.toPath());
      InProcess6502Runtime runtime = new InProcess6502Runtime();
      PrgLoader.LoadedPrg loaded  = PrgLoader.loadToMemory(prg, runtime.getMemory());
      runtime.resetTo(loaded.startAddress());

      // Override start address if requested
      int entryPoint = loaded.startAddress();
      if(startAddressSpec != null && !startAddressSpec.isBlank()) {
         try {
            entryPoint = parseHex(startAddressSpec.trim(), startAddressSpec);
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
                  "mos6502runner: " + prgFile.getName());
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

      // ── Symbol output (.runtime.result) ──────────────────────────────────
      Path resolvedVsPath = (vsFile != null)
            ? vsFile.toPath()
            : prgFile.toPath().resolveSibling(baseName + ".vs");
      VsSymbolTable symbolTable = VsSymbolTable.parse(resolvedVsPath);

      List<RuntimeWatchFile.Entry> watchEntries;
      if(watchFile != null) {
         List<RuntimeWatchFile.Entry> parsed = RuntimeWatchFile.parseWatchFile(watchFile.toPath());
         watchEntries = new ArrayList<>(parsed.size());
         for(RuntimeWatchFile.Entry entry : parsed) {
            watchEntries.add(entry.withAddress(symbolTable.addressRelaxed(entry.name())));
         }
      } else {
         watchEntries = new ArrayList<>();
         for(java.util.Map.Entry<String, Integer> sym : symbolTable.dataCandidates()) {
            watchEntries.add(new RuntimeWatchFile.Entry(sym.getKey(), RuntimeWatchFile.WatchType.UCHAR, sym.getValue()));
         }
      }

      List<RuntimeWatchFile.Entry> resolvedEntries =
            RuntimeWatchFile.resolveStructRegions(watchEntries, runtime.getMemory());
      String runtimeOutput = RuntimeWatchFile.buildOutput(resolvedEntries, runtime.getMemory());
      Path outFile = outPath.resolve(baseName + ".runtime.result");
      Files.writeString(outFile, runtimeOutput);
      System.out.println("Wrote  " + outFile);

      if(watchFile != null) {
         String refWatch = Files.readString(watchFile.toPath());
         String diff = compareWatchLines(watchFile.getPath(), outFile.toString(), refWatch, runtimeOutput);
         if(!diff.isEmpty()) {
            System.err.println("DIFF runtime.result vs runtime.watch:\n" + diff);
            return 4;
         }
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
         case UNSUPPORTED_OPCODE -> {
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
            list.add(parseRegion(spec));
         } catch(IllegalArgumentException e) {
            System.err.println("Warning: ignoring invalid --dump spec \"" + spec + "\": " + e.getMessage());
         }
      }
      return list;
   }

   /**
    * Parse a region spec of the form {@code "Title=$START:$END"}.
    * <ul>
    *   <li>Title is everything before the last {@code =}.</li>
    *   <li>START and END are hex addresses; leading {@code $} or {@code 0x} is optional.</li>
    *   <li>Separator between addresses is {@code :}.</li>
    * </ul>
    *
    * @throws IllegalArgumentException if the spec cannot be parsed
    */
   static RuntimeReport.NamedRegion parseRegion(String spec) {
      int eq = spec.lastIndexOf('=');
      if(eq < 1) throw new IllegalArgumentException("missing '=' separator between title and address range");
      String title = spec.substring(0, eq).trim();
      String range = spec.substring(eq + 1).trim();
      int colon = range.indexOf(':');
      if(colon < 0) throw new IllegalArgumentException("missing ':' separator between start and end address");
      int start = parseHex(range.substring(0, colon).trim(), spec);
      int end   = parseHex(range.substring(colon + 1).trim(), spec);
      if(start < 0 || start > 0xffff) throw new IllegalArgumentException("start address out of range: " + start);
      if(end   < 0 || end   > 0xffff) throw new IllegalArgumentException("end address out of range: "   + end);
      if(end < start)                 throw new IllegalArgumentException("end address is before start address");
      if(title.isEmpty())             throw new IllegalArgumentException("title must not be empty");
      return new RuntimeReport.NamedRegion(title, start, end);
   }

   /** Parse a hex address string with optional {@code $} or {@code 0x} prefix. */
   private static int parseHex(String s, String spec) {
      if(s.isEmpty()) throw new IllegalArgumentException("empty address in spec: " + spec);
      String digits = s.startsWith("$")  ? s.substring(1)
                    : s.startsWith("0x") || s.startsWith("0X") ? s.substring(2)
                    : s;
      try {
         return Integer.parseUnsignedInt(digits, 16);
      } catch(NumberFormatException e) {
         throw new IllegalArgumentException("invalid hex address \"" + s + "\" in spec: " + spec);
      }
   }

   // ── Helpers ───────────────────────────────────────────────────────────────

   private static String buildScreenLog(byte[] memory) {
      StringBuilder sb = new StringBuilder();
      for(String row : C64MemoryMap.screenRows(memory)) {
         sb.append(row).append('\n');
      }
      return sb.toString();
   }

   /**
    * Compare runtime.result against runtime.watch.
    * Address-only differences are warnings; any data difference returns a diff.
    */
   static String compareWatchLines(String refLabel, String actLabel,
                                   String refText, String actText) {
      String[] refLines = refText.split("\n", -1);
      String[] actLines = actText.split("\n", -1);

      StringBuilder failDiff = new StringBuilder();
      boolean anyDataDiff = false;

      int maxLines = Math.max(refLines.length, actLines.length);
      for(int i = 0; i < maxLines; i++) {
         String refLine = i < refLines.length ? refLines[i] : "";
         String actLine = i < actLines.length ? actLines[i] : "";
         if(refLine.equals(actLine)) continue;
         if(refLine.isBlank() && actLine.isBlank()) continue;

         String refNormalized = normalizeWatchTypeAliases(refLine);
         String actNormalized = normalizeWatchTypeAliases(actLine);
         if(refNormalized.equals(actNormalized)) continue;

         int rc = refLine.indexOf(':');
         int ac = actLine.indexOf(':');
         if(rc > 0 && ac > 0
               && normalizeWatchTypeAliases(refLine.substring(rc)).equals(normalizeWatchTypeAliases(actLine.substring(ac)))) {
            String refAddr = refLine.substring(0, rc).trim();
            String actAddr = actLine.substring(0, ac).trim();
            String symName = actLine.substring(ac + 1).trim().split("\\s+")[0];
            System.out.println("WARNING: address changed for '" + symName
                  + "': ref=$" + refAddr + " act=$" + actAddr);
            continue;
         }

         anyDataDiff = true;
         failDiff.append('-').append(refLine).append('\n');
         failDiff.append('+').append(actLine).append('\n');
      }

      if(!anyDataDiff) return "";
      return "--- " + refLabel + "\n"
            + "+++ " + actLabel + "\n"
            + failDiff;
   }

   private static String normalizeWatchTypeAliases(String line) {
      return line.replace("(byte)", "(uchar)")
            .replace("(char)", "(uchar)");
   }

   private static String stripExtension(String fileName) {
      int dot = fileName.lastIndexOf('.');
      return (dot > 0) ? fileName.substring(0, dot) : fileName;
   }
}



