package dk.camelot64.kickc.runtime;

import java.util.BitSet;
import java.util.Objects;

/**
 * Write protection for one execution starting with an empty 6502 stack.
 * Ordinary stores are forbidden unless explicitly allowed. Guards and code
 * protection take precedence over writable ranges. Host-side PRG loading and
 * initialization are outside the emulated bus and are never counted.
 */
public final class RuntimeMemoryMonitor {
   private static final int SIZE = 1 << 16;
   private final BitSet writable = new BitSet(SIZE);
   private final BitSet code = new BitSet(SIZE);
   private final BitSet guards = new BitSet(SIZE);
   private final BitSet required = new BitSet(SIZE);
   private final BitSet written = new BitSet(SIZE);
   private final int[] counts = new int[SIZE];
   private final boolean[] returnBytes = new boolean[256];
   private int stackLimit = 256;
   private int depth, peak, pushes, pops;
   private long writes;
   private Violation failure;
   private boolean fragmentScratch;
   private boolean stackParameters;

   /** Stack-call routines store results in slots pushed by their caller. */
   public RuntimeMemoryMonitor allowStackParameters() {
      stackParameters = true;
      return this;
   }

   public RuntimeMemoryMonitor allow(int start, int count) {
      range(writable, start, count);
      return this;
   }

   /** Require a real CPU store to every byte, even if it already holds the right value. */
   public RuntimeMemoryMonitor requireWrites(int start, int count) {
      range(required, start, count);
      return allow(start, count);
   }

   public RuntimeMemoryMonitor guard(int start, int count) {
      range(guards, start, count);
      return this;
   }

   public RuntimeMemoryMonitor protectCode(int start, int count) {
      range(code, start, count);
      return this;
   }

   /** KickC fragments use reserved $FC..$FF for spills and indirect addressing. */
   public RuntimeMemoryMonitor allowFragmentScratch() {
      fragmentScratch = true;
      return this;
   }

   public RuntimeMemoryMonitor limitStack(int bytes) {
      if (bytes < 0 || bytes > 256) throw new IllegalArgumentException("Stack budget must be 0..256");
      stackLimit = bytes;
      return this;
   }

   private static void range(BitSet set, int start, int count) {
      Objects.checkFromIndexSize(start, count, SIZE);
      if (count == 0) throw new IllegalArgumentException("Empty memory range");
      set.set(start, start + count);
   }

   public int writeCount(int address) {
      return counts[address];
   }

   /** Called before the store, including stores that do not change the byte. */
   void write(int pc, int opcode, int address, int oldValue, int value, boolean push, boolean returnByte) {
      String reason = null;
      if (code.get(address)) reason = "protected code";
      else if (guards.get(address)) reason = "guard";
      else if (push) {
         if (depth >= stackLimit) reason = "stack overflow (limit " + stackLimit + ")";
         else {
            returnBytes[depth++] = returnByte;
            peak = Math.max(peak, depth);
            pushes++;
         }
      } else if (address >= 0x100 && address < 0x200) {
         int slot = 0x1ff - address;
         if (!stackParameters || slot >= depth || returnBytes[slot]) reason = "direct stack write";
      }
      else if (!writable.get(address) && !isScratchStore(pc, opcode, address))
         reason = address < 0x100 ? "unallocated zero page" : "undeclared output";

      if (reason != null)
         throw fail(pc, address, oldValue, value, "%s write at $%04X ($%02X -> $%02X)"
               .formatted(reason, address, oldValue, value));
      if (counts[address]++ == 0) written.set(address);
      writes++;
   }

   private boolean isScratchStore(int pc, int opcode, int address) {
      // Only direct stores in linked code. An indirect pointer into reserved ZP is still a fault.
      return fragmentScratch && code.get(pc) && (
            (address == 0xfe || address == 0xff) && (opcode == 0x85 || opcode == 0x86 || opcode == 0x84)
            || (address == 0xfc || address == 0xfd) && opcode == 0x85
            // Multi-page fills advance the high byte of an initialized scratch pointer.
            || address == 0xff && opcode == 0xe6 && written.get(0xfe) && written.get(0xff));
   }

   void pop(int pc, int address, boolean returnByte) {
      if (depth == 0) throw fail(pc, address, null, null, "stack underflow");
      if (returnBytes[depth - 1] != returnByte)
         throw fail(pc, address, null, null, "stack return address and data mixed");
      depth--;
      pops++;
   }

   void changeStackPointer(int pc) {
      throw fail(pc, null, null, null, "direct stack pointer assignment");
   }

   private Fault fail(int pc, Integer address, Integer before, Integer attempted, String reason) {
      if (failure == null)
         failure = new Violation(pc, address, before, attempted, "PC=$%04X %s".formatted(pc, reason));
      return new Fault(failure);
   }

   /** Raised by single-step execution. The run methods convert this to MEMORY_VIOLATION. */
   public static final class Fault extends RuntimeException {
      private final Violation violation;
      private Fault(Violation violation) {
         super(violation.message());
         this.violation = violation;
      }
      public Violation violation() { return violation; }
   }

   public record Violation(int pc, Integer address, Integer previousValue, Integer attemptedValue, String message) {}

   public record Summary(long writes, int distinctWrites, int stackDepth, int maxStackDepth, int stackLimit,
                         int pushes, int pops, int guardBytes, int requiredBytes, int missingBytes,
                         Integer firstMissingWrite, Violation fault) {
      public String violation() { return fault == null ? null : fault.message(); }
   }

   public Summary summary() {
      BitSet missing = (BitSet) required.clone();
      missing.andNot(written);
      return new Summary(writes, written.cardinality(), depth, peak, stackLimit, pushes, pops,
            guards.cardinality(), required.cardinality(), missing.cardinality(),
            missing.isEmpty() ? null : missing.nextSetBit(0), failure);
   }
}
