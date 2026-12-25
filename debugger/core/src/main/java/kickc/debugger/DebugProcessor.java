package kickc.debugger;

import kickc.runtime.RuntimeCpu;
import kickc.debugger.Disassembler.Instruction;

import java.util.ArrayList;
import java.util.List;

/**
 * Instruction decoding and register layout for a debug state. Implementations
 * carrying additional register values must be immutable for detached stops.
 */
public interface DebugProcessor {
   record Register(String name, int value, boolean word) {}

   List<Register> registers(DebugState state);
   String flagNames();
   String flagDescription();
   Instruction decode(DebugState state, int pc);
   default boolean bigEndian() { return false; }

   default Register register(DebugState state, String name) {
      for(var reg : registers(state)) if(reg.name().equals(name)) return reg;
      throw new IllegalArgumentException("Unknown register");
   }

   DebugProcessor MOS = new DebugProcessor() {
      @Override public String flagNames() { return "NV-BDIZC"; }
      @Override public String flagDescription() {
         return "Negative, overflow, unused, break, decimal, interrupt disable, zero, carry.";
      }

      /** Conditional breakpoints read a single register on every instruction. */
      @Override public Register register(DebugState state, String name) {
         int value = switch(name) {
            case "PC" -> state.pc();
            case "A" -> state.a();
            case "X" -> state.x();
            case "Y" -> state.y();
            case "Z" -> {
               if(!state.cpu().instructionSet().hasRegisterZ()) throw new IllegalArgumentException("Unknown register");
               yield state.z();
            }
            case "SP" -> state.sp();
            case "P" -> state.flags();
            default -> throw new IllegalArgumentException("Unknown register");
         };
         return new Register(name, value, name.equals("PC"));
      }

      @Override public List<Register> registers(DebugState state) {
         List<Register> result = new ArrayList<>(7);
         for(String name : List.of("PC", "A", "X", "Y", "SP", "P")) result.add(register(state, name));
         if(state.cpu().instructionSet().hasRegisterZ()) result.add(4, register(state, "Z"));
         return result;
      }

      @Override public Instruction decode(DebugState state, int pc) {
         var op = state.cpu().decode(pc, state::peek);
         return new Instruction(op == null ? 1 : op.getBytes(), RuntimeCpu.disassemble(op, pc, state::peek));
      }
   };
}
