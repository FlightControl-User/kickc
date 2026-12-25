package kickc.debugger.pet;

import kickc.debugger.DebugBackend;
import kickc.runtime.pet.InProcessPetRuntime;
import kickc.runtime.pet.PetModel;
import kickc.runtime.pet.SuperPet6809;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.stream.IntStream;

import static kickc.runtime.pet.PetModel.*;

/** Detached stop and frame data. Inspect the adapters directly even when expansion RAM hides I/O. */
record PetSnapshot(PetModel model, long frames, int cyclesPerFrame, int rasterHeight,
                   int videoStart, boolean enabled, boolean lowerCase, int row, int queuedKeys,
                   boolean irq, long irqCount, int irqVector, int nmiVector, int irqHandler,
                   boolean pia1Irq, boolean pia2Irq, boolean viaIrq,
                   int[] pia1, int[] pia2, int[] via, List<Bank> banks, boolean waterloo) implements DebugBackend.Devices {
   record Bank(int first, int last, String read, String write) {}

   int via(int reg) { return via[reg & 15]; }

   private static int[] values(int count, IntUnaryOperator source) {
      return IntStream.range(0, count).map(source).toArray();
   }

   private static int word(InProcessPetRuntime machine, int address) {
      return machine.peek(address) | machine.peek(address + 1) << 8;
   }

   static PetSnapshot capture(InProcessPetRuntime machine) {
      return capture(machine, null);
   }

   static PetSnapshot capture(SuperPet6809 machine) {
      return capture(machine.board(), machine);
   }

   private static int vector(SuperPet6809 machine, int address) {
      return machine.peek(address) << 8 | machine.peek(address + 1);
   }

   private static PetSnapshot capture(InProcessPetRuntime machine, SuperPet6809 sp) {
      boolean original = machine.model() == PET2001;
      var first = machine.pia1();
      var second = machine.pia2();
      var via = machine.via();
      return new PetSnapshot(machine.model(), machine.frames(), machine.cyclesPerFrame(), machine.rasterHeight(),
            machine.crtc() == null ? 0 : machine.crtc().startAddress(), machine.displayEnabled(), machine.lowerCase(),
            first.portA() & 15, sp == null ? machine.peek(original ? 0x020d : 0x009e) : -1,
            machine.irq(), sp == null ? machine.irqCount() : sp.interrupts(),
            sp == null ? word(machine, 0xfffe) : vector(sp, 0xfff8),
            sp == null ? word(machine, 0xfffa) : vector(sp, 0xfffc),
            sp == null ? word(machine, original ? 0x0219 : 0x0090) : vector(sp, 0xfff6),
            first.irq(), second.irq(), via.irq(),
            values(4, first::peek), values(4, second::peek), values(16, via::peek), banks(machine, sp != null), sp != null);
   }

   private static List<Bank> banks(InProcessPetRuntime machine, boolean waterloo) {
      var model = machine.model();
      List<Bank> rows = new ArrayList<>();
      rows.add(new Bank(0, model.ramSize() - 1, "Main RAM", "Main RAM"));
      if(model.ramSize() < 0x8000) rows.add(new Bank(model.ramSize(), 0x7fff, "Unmapped", "—"));
      if(model.columns() == 40) {
         rows.add(new Bank(0x8000, 0x83ff, "Screen", "Screen"));
         rows.add(new Bank(0x8400, model == PET2001 ? 0x8fff : 0x87ff, "Screen mirror", "Screen mirror"));
      } else {
         bank(rows, machine, 0x8000, 0x87ff, "Screen", "Screen");
      }
      if(model == PET8296) bank(rows, machine, 0x8800, 0x8fff, "Video RAM", "Video RAM");
      else if(model != PET2001) bank(rows, machine, 0x8800, 0x8fff, "Unmapped", "—");
      bank(rows, machine, 0x9000, 0x9fff, "Unmapped", "—");
      if(waterloo) {
         rows.add(new Bank(0xa000, 0xe7ff, "Waterloo ROM", "—"));
         rows.add(new Bank(0xe800, 0xe8ff, "I/O", "I/O"));
         rows.add(new Bank(0xe900, 0xefef, "Unmapped", "—"));
         rows.add(new Bank(0xeff0, 0xeff3, "ACIA", "ACIA"));
         rows.add(new Bank(0xeff4, 0xeff7, "Unmapped", "—"));
         rows.add(new Bank(0xeff8, 0xefff, "Unmapped", "Bank control"));
         rows.add(new Bank(0xf000, 0xffff, "Waterloo ROM", "—"));
         return List.copyOf(rows);
      }
      bank(rows, machine, 0xa000, model.basicStart() - 1, "Unmapped", "—");
      if(model.basicStart() == 0xb000) bank(rows, machine, 0xb000, 0xbfff, "BASIC ROM", "—");
      bank(rows, machine, 0xc000, 0xdfff, "BASIC ROM", "—");
      bank(rows, machine, 0xe000, 0xe7ff, "Editor ROM", "—");
      bank(rows, machine, 0xe800, 0xe8ff, "I/O", "I/O");
      bank(rows, machine, 0xe900, model == SUPERPET ? 0xeff7 : 0xefff, "Unmapped", "—");
      if(model == SUPERPET) rows.add(new Bank(0xeff8, 0xefff, "Unmapped", "Bank control"));
      if(model == PET8096 || model == PET8296) {
         bank(rows, machine, 0xf000, 0xffef, "KERNAL ROM", "—");
         rows.add(new Bank(0xfff0, 0xfff0, rows.getLast().read(), "Bank control"));
         bank(rows, machine, 0xfff1, 0xffff, "KERNAL ROM", "—");
      } else bank(rows, machine, 0xf000, 0xffff, "KERNAL ROM", "—");
      return List.copyOf(rows);
   }

   private static void bank(List<Bank> rows, InProcessPetRuntime machine, int first, int last, String read, String write) {
      int offset = machine.expansionOffset(first);
      if(offset >= 0) {
         int size = machine.model() == SUPERPET ? 4096 : 16384;
         read = "Bank " + (offset / size);
         write = machine.expansionWritable(first) ? read : "Protected";
      }
      rows.add(new Bank(first, last, read, write));
   }
}
