package kickc.debugger;

/** Decode RAM directly, including programs built without source maps. */
public final class Disassembler {
   public record Instruction(int length, String text) {}
   private Disassembler() {}
   static String hex(int address) {
      return String.format("$%04X", address & 65535);
   }

   static Instruction decode(DebugState state, int pc) {
      return state.processor().decode(state, pc);
   }
}
