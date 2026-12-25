package kickc.runtime;

/**
 * Central source-of-truth for all default values used by the in-process 6502 runtime.
 * <p>
 * Every component that runs code through {@link InProcess6502Runtime} reads its defaults
 * from this class so that changes only need to be made in one place:
 * <ul>
 *   <li>{@link Mos6502Runner} (CLI) — uses the constants as {@code defaultValue} in its
 *       picocli {@code @Option} annotations and displays them via {@code ${DEFAULT-VALUE}}
 *       in its help text.</li>
 *   <li>{@code TestRuntime.RuntimeOptions} (JUnit) — initialises its fields from these
 *       constants so that every test starts with the same defaults.</li>
 * </ul>
 *
 * <p>Call {@link #describe()} to obtain a human-readable summary of all defaults,
 * e.g. for display in a help menu or interactive prompt:
 * <pre>
 *   System.out.println(RuntimeOptionsDefaults.describe());
 * </pre>
 */
public final class RuntimeOptionsDefaults {

   private RuntimeOptionsDefaults() { /* utility class */ }

   // ── Emulator ──────────────────────────────────────────────────────────────

   /**
    * Target clock speed in KHz.
    * {@code 0} means run as fast as possible (no throttling).
    * A real NMOS 6502 / PAL C64 runs at ~985 KHz; NTSC at ~1023 KHz.
    */
   public static final int CLOCK_SPEED_KHZ = 0;

   /**
    * Maximum number of instructions the emulator may execute before it raises a
    * {@link InProcess6502Runtime.StopReason#TIMEOUT} stop.
    */
   public static final int MAX_INSTRUCTIONS = 100_000_000;

   // ── Test-framework options ────────────────────────────────────────────────

   /**
    * Whether to allow undocumented / illegal NMOS 6502 opcodes.
    * {@code true} targets {@code MOS6502X} (rtx.tgt); {@code false} targets
    * {@code MOS6502} (rt.tgt).
    */
   public static final boolean ILLEGAL_OPCODES = false;

   // ── Live screen display ───────────────────────────────────────────────────

   /**
    * Whether to open a live Swing window showing the C64 screen while the PRG runs.
    * The window repaints at ~50 Hz (one repaint per PAL frame) in a background thread.
    */
   public static final boolean SHOW_SCREEN = false;

   /**
    * Pixel scale for the live screen window.
    * <ul>
    *   <li>1 = single pixel per C64 pixel — inner area 320×200, full frame 384×270</li>
    *   <li>2 = double pixel per C64 pixel — inner area 640×400, full frame 768×540</li>
    * </ul>
    */
   public static final int SCREEN_SCALE = 1;

   /**
    * Milliseconds to keep the screen window open after execution finishes before
    * auto-closing it.  {@code 0} means wait indefinitely for the user to close
    * the window manually (interactive use).  In the test framework the default is
    * {@value} ms so that the test suite can continue to the next test automatically.
    */
   public static final int AUTO_CLOSE_MS = 2000;

   // ── Mos6502Runner output options ──────────────────────────────────────────

   /** Whether to save a PNG screen-shot after execution. */
   public static final boolean SAVE_PNG = false;

   /** Whether to print the 25-row text screen to stdout. */
   public static final boolean PRINT_SCREEN = true;

   /** Whether to print the memory-state report (ZP / stack / extra regions) to stdout. */
   public static final boolean PRINT_STATE = true;

   /** Whether to print the full instruction trace log to stdout. */
   public static final boolean PRINT_LOG = false;

   /**
    * Whether to enable the rich per-instruction trace (PC, raw bytes, registers
    * before/after, memory reads and writes).  Disabled by default because it adds
    * overhead and produces large files for long-running programs.
    */
   public static final boolean TRACE_OFF = false;
   public static final boolean TRACE_ON = true;

   /** Whether to suppress the automatic zero-page and stack sections from the state report. */
   public static final boolean NO_DEFAULT_REGIONS = false;

   // ── Human-readable summary ────────────────────────────────────────────────

   /**
    * Returns a formatted, human-readable summary of all defaults suitable for display
    * in a help menu or interactive prompt.
    *
    * <pre>
    * === Runtime defaults ===
    *   cpu                : mos6502
    *   clock-speed-khz    : 0 (unlimited)
    *   max-instructions   : 100000000
    *   show-screen        : false
    *   screen-scale       : 1
    *   save-png           : false
    *   print-screen       : true
    *   print-state        : true
    *   print-log          : false
    *   no-default-regions : false
    * </pre>
    */
   public static String describe() {
      RuntimeCpu cpu = RuntimeCpu.preferred();
      String clockDesc = CLOCK_SPEED_KHZ == 0
            ? "0 (unlimited)"
            : CLOCK_SPEED_KHZ + " KHz";
      return String.join(System.lineSeparator(),
            "=== Runtime defaults ===",
            "  cpu                : " + (cpu == null ? "none installed" : cpu.id()),
            "  clock-speed-khz    : " + clockDesc,
            "  max-instructions   : " + MAX_INSTRUCTIONS,
            "  show-screen        : " + SHOW_SCREEN,
            "  screen-scale       : " + SCREEN_SCALE + " (" + (SCREEN_SCALE == 1 ? "single" : "double") + " pixel)",
            "  save-png           : " + SAVE_PNG,
            "  print-screen       : " + PRINT_SCREEN,
            "  print-state        : " + PRINT_STATE,
            "  print-log          : " + PRINT_LOG,
            "  no-default-regions : " + NO_DEFAULT_REGIONS
      );
   }
}

