package kickc.debugger;

/**
 * Instruction-level interface for runtimes. The session owns the target.
 * Inspect it while paused or from the execution thread, never concurrently.
 */
public interface DebugTarget extends DebugState {

   /** Restore the original image, initial registers and cycle count. */
   void reset();

   /** Execute one instruction, including the target's usual termination checks. */
   Step step();

   /** Optional identity of the return-address slot, sampled after a call and
    * before a return. A negative value selects ordinary call-depth tracking. */
   default int returnSlot() { return -1; }

   /** Stable RAM for history diffs. Banked machines can omit volatile I/O reads. */
   default byte[] historyMemory() { return memory(); }

   /** Label an offset within the target's physical history image. */
   default String historyAddress(int offset) {
      return "$" + java.util.HexFormat.of().withUpperCase().toHexDigits((short)offset);
   }

   /** Independent machine for deterministic replay, or null for targets without history. */
   default DebugTarget fork() { return null; }

   /** Copy the exact state of a fork of this target, including any device state. */
   default void restore(DebugTarget saved) {
      throw new UnsupportedOperationException("This target cannot restore checkpoints");
   }

   enum Flow { NORMAL, CALL, RETURN }

   /** A non-null stop reason ends execution. A return may also terminate a program. */
   record Step(Flow flow, String stopReason) {
      public static final Step NORMAL = new Step(Flow.NORMAL, null);
      public static final Step CALL = new Step(Flow.CALL, null);
      public static final Step RETURN = new Step(Flow.RETURN, null);
   }
}
