package kickc.debugger.c128;

import kickc.debugger.DebugBackend;
import kickc.debugger.c64.C64Snapshot;
import kickc.ic.C128Mmu;
import kickc.runtime.c128.InProcessC128Runtime;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.stream.IntStream;

/** Everything the C128 inspectors need, detached on the emulation thread. */
record C128Snapshot(C64Snapshot pal, BufferedImage vicImage, BufferedImage vdcImage,
                    int[] mmu, int vicBank, List<Region> regions, byte[] bank0, byte[] bank1,
                    int[] vdc, int status, long vdcFrames, byte[] vram, boolean editor80,
                    boolean z80Active, Z80Processor z80, List<Region> ports, int portBC, boolean c64Mode)
      implements DebugBackend.Devices {

   record Secondary(BufferedImage image, boolean c64Mode) implements DebugBackend.Devices {}

   record Region(int first, int last, C128Mmu.Target read, C128Mmu.Target write,
                 int physical, int source, int firstByte) {}

   @FunctionalInterface
   private interface Decoder {
      C128Mmu.Mapping map(int address, boolean write);
   }

   static C128Snapshot capture(InProcessC128Runtime machine, int[] samples) {
      return capture(machine, samples, copy(machine.vic().image()), copy(machine.vdc().image()));
   }

   static C128Snapshot capture(InProcessC128Runtime machine, int[] samples, BufferedImage vicImage, BufferedImage vdcImage) {
      var mmu = machine.mmu();
      var vdc = machine.vdc();
      var z80 = new Z80Processor(machine.z80());
      boolean c64 = machine.c64Mode();
      boolean active = machine.z80Active();
      var pal = c64 ? C64Snapshot.capture(machine, samples, mmu.vicBank(), mmu::ramAddress)
            : C64Snapshot.capture(machine, samples, mmu.vicBank());
      // MCR can select the Z80 even when the 8502 would use the C64 PLA.
      boolean usePla = c64 && !active;
      List<Region> memory = active ? regions(0, mmu::z80Memory, machine::peekZ80) : usePla ? List.of()
            : regions(2, (address, write) -> {
               var target = mmu.cpu(address, write);
               return new C128Mmu.Mapping(target, target == C128Mmu.Target.RAM ? mmu.ramAddress(address) : address);
            }, machine::peek);
      byte[] vram = new byte[16384];
      for(int i = 0; i < vram.length; i++) vram[i] = (byte)vdc.peekVram(i);
      return new C128Snapshot(pal, vicImage, vdcImage,
            IntStream.range(0xd500, 0xd50c).map(mmu::read).toArray(), mmu.vicBank(), memory,
            machine.bank(0).clone(), machine.bank(1).clone(),
            IntStream.range(0, 37).map(vdc::register).toArray(), vdc.peek(0), vdc.frames(), vram,
            !c64 && !active && (machine.peek(0xd7) & 0x80) != 0, active, z80,
            usePla ? List.of() : regions(0, mmu::z80Port, machine::peekPort),
            usePla ? 0 : machine.peekPort(z80.bc()), c64);
   }

   private static BufferedImage copy(BufferedImage source) {
      return new BufferedImage(source.getColorModel(), source.copyData(null), source.isAlphaPremultiplied(), null);
   }

   /** Ask the installed MMU about each page. Split the two sub-page register windows.
    * The 8502 handles its own two port registers before the MMU sees the bus. */
   private static List<Region> regions(int first, Decoder decoder, IntUnaryOperator peek) {
      var result = new ArrayList<Region>();
      while(first < 0x10000) {
         var read = decoder.map(first, false);
         var write = decoder.map(first, true);
         int next = first;
         do {
            next = switch(next) {
               case 0xd500 -> 0xd50c;
               case 0xff00 -> 0xff05;
               default -> (next | 255) + 1;
            };
         } while(next < 0x10000 && contiguous(read, decoder.map(next, false), next - first)
               && contiguous(write, decoder.map(next, true), next - first));
         result.add(new Region(first, next - 1, read.target(), write.target(),
               write.address(), read.address(), peek.applyAsInt(first)));
         first = next;
      }
      return List.copyOf(result);
   }

   private static boolean contiguous(C128Mmu.Mapping start, C128Mmu.Mapping next, int distance) {
      return next.target() == start.target() && next.address() == start.address() + distance;
   }

   int vdcAddress(int high) {
      return vdc[high] << 8 | vdc[high + 1];
   }

   int fontAddress() {
      return (vdc[28] & (vdc[9] < 16 ? 0xe0 : 0xc0)) << 8;
   }
}
