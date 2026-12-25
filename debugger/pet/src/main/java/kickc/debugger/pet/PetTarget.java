package kickc.debugger.pet;

import kickc.debugger.DebugTarget;
import kickc.debugger.BasicSysCall;
import kickc.runtime.RuntimeCpu;
import kickc.runtime.pet.InProcessPetRuntime;
import kickc.runtime.pet.PetRoms;

import java.io.IOException;
import java.nio.file.Path;
import java.util.function.BooleanSupplier;

/** A PRG entered through the PET editor, with its BASIC stack and interrupt vectors intact. */
final class PetTarget extends PetBoardTarget {
   private final InProcessPetRuntime entryState;
   private final BasicSysCall call;

   PetTarget(Path program, Integer entry, PetRoms roms) throws IOException {
      this(program, entry, roms, () -> false);
   }

   PetTarget(Path program, Integer entry, PetRoms roms, BooleanSupplier audio) throws IOException {
      super(new InProcessPetRuntime(roms), audio);
      call = BasicSysCall.enter(board, board::autostart, program, entry, 0x0401, 100L * board.cyclesPerFrame());
      entryState = board.fork();
   }

   private PetTarget(PetTarget source) {
      super(source.board.fork(), () -> false);
      entryState = source.entryState;
      call = source.call;
   }

   @Override public PetTarget fork() { return new PetTarget(this); }

   @Override public void restore(DebugTarget saved) {
      if(!(saved instanceof PetTarget other) || other.entryState != entryState)
         throw new IllegalArgumentException("Expected a checkpoint of this program");
      board.restore(other.board);
      visible = null;
   }

   @Override public void reset() {
      board.restore(entryState);
      visible = null;
   }

   @Override public Step step() {
      visible = null;
      return call.step(board);
   }

   @Override public String entryDescription() {
      return "%s SYS $%04X".formatted(board.model().id(), entryState.getProgramCounter());
   }

   @Override public int pc() { return board.getProgramCounter(); }
   @Override public int a() { return board.getAccumulator(); }
   @Override public int x() { return board.getX(); }
   @Override public int y() { return board.getY(); }
   @Override public RuntimeCpu cpu() { return board.getCpu(); }
   @Override public int sp() { return board.getStackPointer(); }
   @Override public int flags() { return board.getStatus(); }
   @Override public long cycles() { return board.getCycles(); }
   @Override public int peek(int address) { return board.peek(address); }
}
