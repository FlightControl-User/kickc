package kickc.runtime.pet;

import kickc.runtime.InProcess6502Runtime.ExecutionResult;
import kickc.runtime.InProcess6502Runtime.StopReason;

import java.io.IOException;
import java.nio.file.Path;

/**
 * SuperPET with the processor switch set to 6809. The 6502 is held off the bus.
 * The 6809 sees Waterloo ROM and uses the PET's RAM, video, keyboard, PIAs, VIA
 * and banked expansion. Device time advances at each instruction boundary.
 */
public final class SuperPet6809 implements Mc6809.Bus {
   public static final String ID = "superpet-6809";
   private final WaterlooRoms roms;
   private final InProcessPetRuntime board;
   private final Mc6809 cpu;
   private long cycles, interrupts;
   private int command, control;

   public SuperPet6809(WaterlooRoms roms) {
      this(roms, new InProcessPetRuntime(roms.pet()));
   }

   private SuperPet6809(WaterlooRoms roms, InProcessPetRuntime board) {
      this.roms = roms;
      this.board = board;
      cpu = new Mc6809(this);
      cpu.reset();
   }

   public InProcessPetRuntime board() { return board; }
   public Mc6809 cpu() { return cpu; }
   public long cycles() { return cycles; }
   public long interrupts() { return interrupts; }

   @Override public int read(int address) { return read(address & 65535, false); }
   public int peek(int address) { return read(address & 65535, true); }

   private int read(int address, boolean peek) {
      if(address < 0xa000 || (address & 0xff00) == 0xe800) return board.busRead(address, peek);
      // 6551 with no external serial peer. No received data, transmitter empty.
      return switch(address) {
         case 0xeff0 -> 0;
         case 0xeff1 -> 0x10;
         case 0xeff2 -> command;
         case 0xeff3 -> control;
         default -> roms.peek(address);
      };
   }

   @Override public void write(int address, int value) {
      address &= 0xffff;
      value &= 255;
      switch(address) {
         case 0xeff1 -> command &= 0xe0;
         case 0xeff2 -> command = value;
         case 0xeff3 -> control = value;
         default -> board.busWrite(address, value);
      }
   }

   public void step() {
      cpu.irq(board.irq());
      int elapsed = cpu.step();
      if(cpu.interruptTaken()) interrupts++;
      cycles += elapsed;
      for(int tick = 0; tick < elapsed; tick++) board.tickDevices();
   }

   public ExecutionResult runFrames(int count) {
      if(count < 1) throw new IllegalArgumentException("Expected a positive frame count");
      long limit = board.frames() + count;
      int steps = 0;
      do {
         step();
         if(steps < Integer.MAX_VALUE) steps++;
      } while(board.frames() < limit);
      return new ExecutionResult(StopReason.CYCLE_BUDGET, steps, cpu.pc(), cpu.s(), cycles, null);
   }

   /** Native programs enter directly with a descending system stack at the top of main RAM. */
   public void load(Path path, Integer entry) throws IOException {
      int start = Mc6809Program.load(path, entry, board.getMemory());
      cpu.s(0x8000);
      cpu.pc(start);
   }

   public SuperPet6809 fork() {
      var copy = new SuperPet6809(roms, board.fork());
      copy.copyProcessor(this);
      return copy;
   }

   public void restore(SuperPet6809 saved) {
      if(saved.roms != roms) throw new IllegalArgumentException("Expected the same SuperPET ROMs");
      board.restore(saved.board);
      copyProcessor(saved);
   }

   private void copyProcessor(SuperPet6809 saved) {
      cpu.restore(saved.cpu);
      cycles = saved.cycles;
      interrupts = saved.interrupts;
      control = saved.control;
      command = saved.command;
   }
}
