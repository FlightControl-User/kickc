package kickc.debugger.pet;

import kickc.debugger.DebugProcessor;
import kickc.debugger.DebugState;
import kickc.debugger.DebugTarget;
import kickc.debugger.Disassembler.Instruction;
import kickc.runtime.pet.Mc6809Disassembler;
import kickc.runtime.pet.SuperPet6809;
import kickc.runtime.pet.WaterlooRoms;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Debug the 6809 from the reset vector or the entry of a native program. */
final class SuperPetTarget extends PetBoardTarget {
   private final SuperPet6809 machine;
   private final SuperPet6809 entryState;

   SuperPetTarget(Path program, Integer entry, WaterlooRoms roms, BooleanSupplier audio) throws IOException {
      this(new SuperPet6809(roms), program, entry, audio);
   }

   private SuperPetTarget(SuperPet6809 machine, Path program, Integer entry, BooleanSupplier audio) throws IOException {
      super(machine.board(), audio);
      this.machine = machine;
      if(program != null) machine.load(program, entry);
      entryState = machine.fork();
   }

   private SuperPetTarget(SuperPet6809 machine, SuperPet6809 entryState) {
      super(machine.board(), () -> false);
      this.machine = machine;
      this.entryState = entryState;
   }

   @Override public SuperPetTarget fork() { return new SuperPetTarget(machine.fork(), entryState); }

   @Override public void restore(DebugTarget saved) {
      if(!(saved instanceof SuperPetTarget other) || other.entryState != entryState)
         throw new IllegalArgumentException("Expected a checkpoint of this program");
      machine.restore(other.machine);
      visible = null;
   }

   @Override public void reset() {
      machine.restore(entryState);
      visible = null;
   }

   @Override public Step step() {
      visible = null;
      var flow = Mc6809Disassembler.flow(pc(), this::peek);
      machine.step();
      if(machine.cpu().interruptTaken()) return Step.CALL;
      if(machine.cpu().waiting()) return Step.NORMAL;
      return switch(flow) {
         case CALL -> Step.CALL;
         case RETURN -> Step.RETURN;
         case NORMAL -> Step.NORMAL;
      };
   }

   @Override public String entryDescription() {
      return "SuperPET 6809 at $%04X".formatted(entryState.cpu().pc());
   }

   @Override public int pc() { return machine.cpu().pc(); }
   @Override public int a() { return machine.cpu().a(); }
   @Override public int x() { return machine.cpu().x(); }
   @Override public int y() { return machine.cpu().y(); }
   @Override public int sp() { return machine.cpu().s(); }
   @Override public int flags() { return machine.cpu().cc(); }
   @Override public long cycles() { return machine.cycles(); }
   @Override public int peek(int address) { return machine.peek(address); }
   @Override public PetSnapshot devices() { return PetSnapshot.capture(machine); }

   @Override public DebugProcessor processor() {
      var cpu = machine.cpu();
      return new Registers(cpu.b(), cpu.u(), cpu.dp());
   }

   private record Registers(int b, int u, int dp) implements DebugProcessor {
      @Override public boolean bigEndian() { return true; }
      @Override public String flagNames() { return "EFHINZVC"; }
      @Override public String flagDescription() {
         return "Entire state, FIRQ mask, half carry, IRQ mask, negative, zero, overflow, carry.";
      }

      @Override public List<Register> registers(DebugState state) {
         return List.of("PC", "A", "B", "D", "X", "Y", "U", "S", "DP", "CC").stream()
               .map(name -> register(state, name)).toList();
      }

      @Override public Register register(DebugState state, String name) {
         return switch(name) {
            case "PC" -> new Register(name, state.pc(), true);
            case "A" -> new Register(name, state.a(), false);
            case "B" -> new Register(name, b, false);
            case "D" -> new Register(name, state.a() << 8 | b, true);
            case "X" -> new Register(name, state.x(), true);
            case "Y" -> new Register(name, state.y(), true);
            case "U" -> new Register(name, u, true);
            case "S", "SP" -> new Register(name, state.sp(), true);
            case "DP" -> new Register(name, dp, false);
            case "CC" -> new Register(name, state.flags(), false);
            default -> throw new IllegalArgumentException("Unknown register");
         };
      }

      @Override public Instruction decode(DebugState state, int pc) {
         var instruction = Mc6809Disassembler.decode(pc, state::peek);
         return new Instruction(instruction.length(), instruction.text());
      }
   }
}
