package kickc.debugger.c64;

import kickc.debugger.DebugBackend;

import kickc.runtime.c64.InProcessC64Runtime;

import java.util.function.IntUnaryOperator;
import java.util.stream.IntStream;

/** Detached device data. Reads the chips directly, even when I/O is banked out. */
record C64Snapshot(byte[] video, byte[] colors, int bank, int[] vic, int[] sid,
                   int[] cia1, int[] cia2, int mask1, int mask2, int raster, int rasterCompare,
                   int cycle, int flags, int[] samples, long cycles, long frames,
                   boolean irq, boolean nmi, long irqCount, long nmiCount, int irqVector, int nmiVector,
                   int[] envelope, int[] oscillator, int port, int direction, int irqHandler, int nmiHandler)
      implements DebugBackend.Devices {

   int vic(int reg) { return vic[reg & 63]; }
   int sid(int reg) { return sid[reg & 31]; }
   int cia1(int reg) { return cia1[reg & 15]; }
   int cia2(int reg) { return cia2[reg & 15]; }
   int envelope(int voice) { return envelope[voice]; }
   int oscillator(int voice) { return oscillator[voice]; }

   private static int[] values(int count, IntUnaryOperator source) {
      return IntStream.range(0, count).map(source).toArray();
   }

   private static int word(InProcessC64Runtime machine, int address) {
      return machine.peek(address) | machine.peek(address + 1) << 8;
   }

   static C64Snapshot capture(InProcessC64Runtime machine, int[] samples) {
      byte[] video = new byte[16384];
      byte[] colors = new byte[1024];
      for(int i = 0; i < video.length; i++) video[i] = (byte)machine.videoRead(i);
      for(int i = 0; i < colors.length; i++) colors[i] = (byte)machine.colorRead(i);
      var vic = machine.vic();
      var sid = machine.sid();
      var first = machine.cia1();
      var second = machine.cia2();
      return new C64Snapshot(video, colors, (~second.portA() & 3) << 14,
            values(64, vic::peek), values(32, sid::register), values(16, first::peek), values(16, second::peek),
            first.interruptMask(), second.interruptMask(), vic.peek(18) | (vic.peek(17) & 128) << 1,
            vic.rasterCompare(), vic.cycle(), machine.getStatus(), samples.clone(), machine.getCycles(),
            vic.frames(), machine.irq(), machine.nmi(), machine.irqCount(), machine.nmiCount(),
            word(machine, 0xfffe), word(machine, 0xfffa), values(3, sid::envelope), values(3, sid::oscillator),
            machine.processorPort(), machine.peek(0), word(machine, 0x314), word(machine, 0x318));
   }
}
