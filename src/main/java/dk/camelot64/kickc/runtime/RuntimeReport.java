package dk.camelot64.kickc.runtime;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared logic for building the human-readable, diffable runtime state report
 * that is written to {@code .runtime.state} files.
 * <p>
 * Used by both {@link Mos6502Runner} (CLI) and {@code TestRuntime} (JUnit) so
 * that the format is guaranteed to be identical in both paths.
 */
public final class RuntimeReport {

   private RuntimeReport() {}

   // ── NamedRegion ───────────────────────────────────────────────────────────

   /**
    * A named memory region to include in the state dump.
    *
    * @param title human-readable label used as a section header
    * @param start first address (inclusive)
    * @param end   last  address (inclusive)
    */
   public record NamedRegion(String title, int start, int end) {
      /** Section header line, e.g. {@code === Screen RAM ($0400-$07E7) ===} */
      public String header() {
         return String.format("=== %s ($%04X-$%04X) ===", title, start, end);
      }
   }

   // ── Default regions ───────────────────────────────────────────────────────

   /**
    * Returns the two default regions included in every state report unless
    * suppressed: zero page and the live portion of the stack.
    */
   public static List<NamedRegion> defaultRegions(InProcess6502Runtime.ExecutionResult result) {
      List<NamedRegion> list = new ArrayList<>();
      list.add(new NamedRegion(
            "Zero Page",
            C64MemoryMap.ZERO_PAGE_START,
            C64MemoryMap.ZERO_PAGE_END));
      int liveStack = (result.stackPointer() + 1) & 0xff;
      list.add(new NamedRegion(
            String.format("Stack (sp=$%02X)", result.stackPointer()),
            C64MemoryMap.STACK_START + liveStack,
            C64MemoryMap.STACK_END));
      return list;
   }

   // ── State report ─────────────────────────────────────────────────────────

   /**
    * Build the full state report string.
    * <p>
    * Format:
    * <pre>
    * === EXECUTION ===
    * instructions : 165
    * cycles       : 527
    * stop         : BRK
    * pc           : $0C2A
    * sp           : $FF (stack clean)
    *
    * === Zero Page ($0000-$00FF) ===
    * 0000:  00 00 10 0E C0 1E ...  ................
    *
    * === Stack (sp=$FF) ($0100-$01FF) ===
    * (empty)
    *
    * === Screen row 0 ($0400-$0427) ===
    * 0400:  48 45 4C 4C 4F ...     HELLO ...
    * </pre>
    *
    * @param result  execution result from {@link InProcess6502Runtime#runUntilStop}
    * @param memory  the full 64 KB memory array after execution
    * @param regions ordered list of regions to dump (see {@link #defaultRegions})
    */
   public static String buildStateReport(
         InProcess6502Runtime.ExecutionResult result,
         byte[] memory,
         List<NamedRegion> regions) {
      return buildStateReport(result, memory, regions, true);
   }

   /**
    * Build the full state report string.
    *
    * @param includeScreen when true append a final decoded 25x40 screen section
    */
   public static String buildStateReport(
         InProcess6502Runtime.ExecutionResult result,
         byte[] memory,
         List<NamedRegion> regions,
         boolean includeScreen) {

      StringBuilder sb = new StringBuilder();

      // ── Execution stats ────────────────────────────────────────────────
      sb.append("=== EXECUTION ===\n");
      sb.append(String.format("instructions : %d%n",    result.executedInstructions()));
      sb.append(String.format("cycles       : %d%n",    result.cycles()));
      sb.append(String.format("stop         : %s%n",    result.stopReason()));
      sb.append(String.format("pc           : $%04X%n", result.programCounter()));
      sb.append(String.format("sp           : $%02X (%s)%n",
            result.stackPointer(),
            result.stackPointer() == 0xff ? "stack clean" : "stack not empty!"));
      if(result.detail() != null)
         sb.append(String.format("detail       : %s%n", result.detail()));

      // ── Memory regions ─────────────────────────────────────────────────
      for(NamedRegion region : regions) {
         sb.append('\n').append(region.header()).append('\n');
         if(region.start() > region.end()) {
            sb.append("(empty)\n");
         } else {
            sb.append(C64MemoryMap.hexDump(memory, region.start(), region.end()));
         }
      }

      if(includeScreen) {
         sb.append(String.format("%n=== Screen ($%04X-$%04X) ===%n",
               C64MemoryMap.SCREEN_RAM_START,
               C64MemoryMap.SCREEN_RAM_END));
         String[] rows = C64MemoryMap.screenRows(memory);
         for(int i = 0; i < rows.length; i++) {
            sb.append(String.format("%2d: %s%n", i, rows[i]));
         }
      }

      return sb.toString();
   }

   /**
    * Build a strict result report containing selected memory regions as hex dumps.
    * Intended for pass/fail artifact comparison (.runtime.result).
    *
    * @param memory           the full 64 KB memory array after execution
    * @param resultRegions    ordered list of result regions to dump
    * @param includeScreenHex when true append full screen RAM as hex dump
    * @return formatted result report text
    */
   public static String buildResultReport(
         byte[] memory,
         List<NamedRegion> resultRegions,
         boolean includeScreenHex) {
      StringBuilder sb = new StringBuilder();

      for(NamedRegion region : resultRegions) {
         sb.append(region.header()).append('\n');
         if(region.start() > region.end()) {
            sb.append("(empty)\n");
         } else {
            sb.append(C64MemoryMap.hexDump(memory, region.start(), region.end()));
         }
         sb.append('\n');
      }

      if(includeScreenHex) {
         NamedRegion screen = new NamedRegion(
               "Screen Hex",
               C64MemoryMap.SCREEN_RAM_START,
               C64MemoryMap.SCREEN_RAM_END);
         sb.append(screen.header()).append('\n');
         sb.append(C64MemoryMap.hexDump(memory, screen.start(), screen.end()));
      }

      return sb.toString();
   }

   // ── Spec parser ───────────────────────────────────────────────────────────

   /**
    * Parse a region spec of the form {@code "Title=$START:$END"}.
    * <ul>
    *   <li>Title is everything before the last {@code =}.</li>
    *   <li>START and END are hex addresses; {@code $} or {@code 0x} prefix is optional.</li>
    *   <li>The separator between addresses is {@code :}.</li>
    * </ul>
    * Examples:
    * <pre>
    *   "Screen RAM=$0400:$07E7"
    *   "ZP=0000:00FF"
    *   "Custom=0x0C00:0x0CFF"
    * </pre>
    *
    * @throws IllegalArgumentException if the spec cannot be parsed
    */
   public static NamedRegion parseRegion(String spec) {
      int eq = spec.lastIndexOf('=');
      if(eq < 1)
         throw new IllegalArgumentException("missing '=' between title and address range in: " + spec);
      String title = spec.substring(0, eq).trim();
      if(title.isEmpty())
         throw new IllegalArgumentException("title must not be empty in: " + spec);
      String range  = spec.substring(eq + 1).trim();
      int    colon  = range.indexOf(':');
      if(colon < 0)
         throw new IllegalArgumentException("missing ':' between start and end address in: " + spec);
      int start = parseHex(range.substring(0, colon).trim(), spec);
      int end   = parseHex(range.substring(colon + 1).trim(), spec);
      if(start < 0 || start > 0xffff)
         throw new IllegalArgumentException("start address out of range in: " + spec);
      if(end < 0 || end > 0xffff)
         throw new IllegalArgumentException("end address out of range in: " + spec);
      if(end < start)
         throw new IllegalArgumentException("end address is before start address in: " + spec);
      return new NamedRegion(title, start, end);
   }

   /** Parse a hex address with optional {@code $} or {@code 0x} / {@code 0X} prefix. */
   public static int parseHex(String s, String context) {
      if(s.isEmpty())
         throw new IllegalArgumentException("empty address in: " + context);
      String digits = s.startsWith("$")                          ? s.substring(1)
                    : s.startsWith("0x") || s.startsWith("0X")  ? s.substring(2)
                    : s;
      try {
         return Integer.parseUnsignedInt(digits, 16);
      } catch(NumberFormatException e) {
         throw new IllegalArgumentException("invalid hex address \"" + s + "\" in: " + context);
      }
   }
}

