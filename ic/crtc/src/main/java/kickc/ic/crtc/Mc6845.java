package kickc.ic.crtc;

import kickc.ic.Crtc;

import java.util.Arrays;

/** MC6845 timing for non-interlaced character displays. The board owns the frame clock. */
final class Mc6845 implements Crtc {
   private static final int[] MASK = {
         255, 255, 255, 15, 127, 31, 127, 127, 3, 31, 127, 31, 63, 255, 63, 255
   };
   private final int[] registers = new int[18];
   private int index;

   @Override public void reset() {
      Arrays.fill(registers, 0);
      index = 0;
   }

   @Override public void write(int address, int value) {
      if((address & 1) == 0) index = value & 31;
      else if(index < MASK.length) registers[index] = value & MASK[index];
   }

   @Override public int read(int address) {
      // Only cursor and light pen addresses are readable on the original MC6845.
      return (address & 1) != 0 && index >= 14 && index <= 17 ? registers[index] : 0;
   }

   @Override public int startAddress() { return registers[12] << 8 | registers[13]; }
   @Override public int rasterHeight() { return registers[9] + 1; }
   @Override public int displayedColumns() { return registers[1]; }
   @Override public int displayedRows() { return registers[6]; }
   private int lines() { return (registers[4] + 1) * rasterHeight() + registers[5]; }
   @Override public int clocksPerFrame() { return (registers[0] + 1) * lines(); }

   @Override public boolean vsync(int clock) {
      int offset = clock / (registers[0] + 1) - registers[7] * rasterHeight();
      return offset >= 0 && offset < 16;
   }

   @Override public void copyStateFrom(Crtc source) {
      var other = (Mc6845)source;
      System.arraycopy(other.registers, 0, registers, 0, registers.length);
      index = other.index;
   }
}
