package kickc.debugger.c64;

import kickc.debugger.DebugBackend;
import kickc.ic.C64Pla;
import kickc.runtime.PalCommodoreRuntime;
import kickc.runtime.c64.C64Board;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.stream.IntStream;

/** Detached device data. Reads the chips directly, even when I/O is banked out. */
public record C64Snapshot(byte[] video, byte[] colors, int bank, int[] vic, int[] sid,
                   int[] cia1, int[] cia2, int mask1, int mask2, int raster, int rasterCompare,
                   int cycle, int flags, int[] samples, long cycles, long frames,
                   boolean irq, boolean nmi, long irqCount, long nmiCount, int irqVector, int nmiVector,
                   int[] envelope, int[] oscillator, int port, int direction, int irqHandler, int nmiHandler,
                   List<PlaRegion> plaRegions, boolean vicCharRom)
      implements DebugBackend.Devices {

   /** Logical CPU window and the physical RAM backing it, including writes through ROM. */
   public record PlaRegion(int first, int last, C64Pla.Target read, C64Pla.Target write, int physical) {}

   int vic(int reg) { return vic[reg & 63]; }
   int sid(int reg) { return sid[reg & 31]; }
   int cia1(int reg) { return cia1[reg & 15]; }
   int cia2(int reg) { return cia2[reg & 15]; }
   int envelope(int voice) { return envelope[voice]; }
   int oscillator(int voice) { return oscillator[voice]; }

   private static int[] values(int count, IntUnaryOperator source) {
      return IntStream.range(0, count).map(source).toArray();
   }

   private static int word(PalCommodoreRuntime machine, int address) {
      return machine.peek(address) | machine.peek(address + 1) << 8;
   }

   public static C64Snapshot capture(C64Board machine, int[] samples) {
      return capture(machine, samples, 0, IntUnaryOperator.identity());
   }

   /** Native PAL machine with no C64 PLA in the active address decoder. */
   public static C64Snapshot capture(PalCommodoreRuntime machine, int[] samples, int ramBank) {
      return capture(machine, samples, ramBank, null, null);
   }

   /** C64 address decoding, optionally backed by a C128 MMU. */
   public static C64Snapshot capture(C64Board machine, int[] samples, int ramBank, IntUnaryOperator ramAddress) {
      return capture(machine, samples, ramBank, machine.c64Pla(), ramAddress);
   }

   private static C64Snapshot capture(PalCommodoreRuntime machine, int[] samples, int ramBank,
                                      C64Pla pla, IntUnaryOperator ramAddress) {
      byte[] video = new byte[16384];
      byte[] colors = new byte[1024];
      for(int i = 0; i < video.length; i++) video[i] = (byte)machine.videoRead(i);
      for(int i = 0; i < colors.length; i++) colors[i] = (byte)machine.colorRead(i);
      var vic = machine.vic();
      var sid = machine.sid();
      var first = machine.cia1();
      var second = machine.cia2();
      int bank = (~second.portA() & 3) << 14;
      int port = machine.processorPort();
      return new C64Snapshot(video, colors, ramBank << 16 | bank,
            values(64, vic::peek), values(32, sid::register), values(16, first::peek), values(16, second::peek),
            first.interruptMask(), second.interruptMask(), vic.peek(18) | (vic.peek(17) & 128) << 1,
            vic.rasterCompare(), vic.cycle(), machine.getStatus(), samples.clone(), machine.getCycles(),
            vic.frames(), machine.irq(), machine.nmi(), machine.irqCount(), machine.nmiCount(),
            word(machine, 0xfffe), word(machine, 0xfffa), values(3, sid::envelope), values(3, sid::oscillator),
            port, machine.peek(0), word(machine, 0x314), word(machine, 0x318),
            pla == null ? List.of() : regions(pla, port, ramAddress),
            pla != null && pla.vic(bank + 0x1000) == C64Pla.Target.CHARGEN);
   }

   private static List<PlaRegion> regions(C64Pla pla, int port, IntUnaryOperator ramAddress) {
      List<PlaRegion> rows = new ArrayList<>();
      // Keep the familiar ROM windows visible even when the CPU selects all RAM.
      int first = 2;
      for(int limit : new int[]{0xa000, 0xc000, 0xd000, 0xe000, 0x10000}) {
         while(first < limit) {
            var read = pla.cpu(first, port, false);
            var write = pla.cpu(first, port, true);
            int physical = ramAddress.applyAsInt(first);
            int next = (first | 255) + 1;
            while(next < limit && pla.cpu(next, port, false) == read && pla.cpu(next, port, true) == write
                  && (write != C64Pla.Target.RAM || ramAddress.applyAsInt(next) == physical + next - first))
               next += 256;
            rows.add(new PlaRegion(first, next - 1, read, write, physical));
            first = next;
         }
      }
      return List.copyOf(rows);
   }
}
