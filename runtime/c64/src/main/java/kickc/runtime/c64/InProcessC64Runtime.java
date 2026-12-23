package kickc.runtime.c64;

import kickc.runtime.PrgLoader;

import java.io.IOException;
import java.util.Objects;

/**
 * PAL C64 motherboard without a cartridge. The PLA selects the CPU read source.
 * Writes under ROM go to physical RAM. The VIC uses an independent memory bus.
 */
public final class InProcessC64Runtime extends Mos6510Runtime {
   private C64Roms roms;
   private final byte[] color = new byte[1024];
   private final C64Cia cia1 = new C64Cia();
   private final C64Cia cia2 = new C64Cia();
   private final C64Sid sid = new C64Sid();
   private final C64VicII vic = new C64VicII(this::videoRead, this::colorRead);
   private volatile long keys;
   private volatile int joystick1, joystick2;
   private volatile boolean restore, tapeSense;
   private boolean nmiLow, penLow;

   public InProcessC64Runtime() throws IOException {
      this(C64Roms.discover());
   }

   public InProcessC64Runtime(C64Roms roms) {
      this.roms = Objects.requireNonNull(roms);
      cia1.inputs(() -> matrix() & 255, () -> matrix() >>> 8);
      cia2.inputs(this::serialInputs, () -> 255);
      resetFromVector();
   }

   public C64Cia cia1() { return cia1; }
   public C64Cia cia2() { return cia2; }
   public C64Sid sid() { return sid; }
   public C64VicII vic() { return vic; }

   /**
    * Create an independent machine at this instruction boundary. Only immutable
    * ROM data is shared. The new machine has its own buses and no audio sink.
    */
   public InProcessC64Runtime fork() {
      InProcessC64Runtime copy = new InProcessC64Runtime(roms);
      copy.restore(this);
      return copy;
   }

   /**
    * Restore a paused machine in place. The debugger can reuse a checkpoint
    * without replacing any device, RAM, framebuffer or host callback.
    */
   public void restore(InProcessC64Runtime saved) {
      if(saved == this) return;
      copy6510StateFrom(saved);
      roms = saved.roms;
      System.arraycopy(saved.color, 0, color, 0, color.length);
      cia1.copyStateFrom(saved.cia1);
      cia2.copyStateFrom(saved.cia2);
      sid.copyStateFrom(saved.sid);
      vic.copyStateFrom(saved.vic);
      keys = saved.keys;
      joystick1 = saved.joystick1;
      joystick2 = saved.joystick2;
      restore = saved.restore;
      tapeSense = saved.tapeSense;
      nmiLow = saved.nmiLow;
      penLow = saved.penLow;
   }

   /**
    * Let the stock KERNAL finish its RAM test and reach the editor keyboard
    * wait loop. Inject the PRG into RAM and submit RUN or SYS through BASIC.
    * Firmware retains its own stack, interrupt handlers and return path.
    */
   public PrgLoader.LoadedPrg autostart(byte[] prg, Integer entry) {
      if(entry != null && (entry < 0 || entry > 0xffff))
         throw new IllegalArgumentException("Invalid SYS address");
      long limit = getCycles() + 300L * C64VicII.CYCLES_PER_FRAME;
      while(getProgramCounter() != 0xe5cd || (processorPort() & 2) == 0) {
         if(getCycles() >= limit)
            throw new IllegalStateException("KERNAL did not reach the BASIC input loop within 300 frames");
         step();
      }
      byte[] ram = getMemory();
      PrgLoader.LoadedPrg loaded = PrgLoader.loadToMemory(prg, ram);
      int end = loaded.endAddress() + 1;
      ram[0xae] = (byte)end;
      ram[0xaf] = (byte)(end >>> 8);
      boolean basic = entry == null && loaded.startAddress() == 0x0801;
      if(basic) {
         for(int ptr = 0x2d; ptr <= 0x31; ptr += 2) {
            ram[ptr] = (byte)end;
            ram[ptr + 1] = (byte)(end >>> 8);
         }
      }
      String command = basic ? "RUN\r" : "SYS" + (entry == null ? loaded.startAddress() : entry) + "\r";
      for(int i = 0; i < command.length(); i++) ram[0x277 + i] = (byte)command.charAt(i);
      ram[0xc6] = (byte)command.length();
      return loaded;
   }

   @Override
   public void resetTo(int address) {
      super.resetTo(address);
      vic.reset();
      sid.reset();
      cia1.reset();
      cia2.reset();
      nmiLow = penLow = false;
   }

   @Override
   protected int portInputs() {
      return tapeSense ? 0x07 : 0x17;
   }

   public void setTapeSense(boolean pressed) {
      tapeSense = pressed;
   }

   public void setRestorePressed(boolean pressed) {
      restore = pressed;
   }

   public boolean restorePressed() {
      return restore;
   }

   public synchronized void setKey(int column, int row, boolean pressed) {
      Objects.checkIndex(column, 8);
      Objects.checkIndex(row, 8);
      long bit = 1L << (column * 8 + row);
      keys = pressed ? keys | bit : keys & ~bit;
   }

   /** Bits 0 to 4 indicate pressed up, down, left, right and fire switches. */
   public void setJoystick(int port, int pressed) {
      switch(port) {
         case 1 -> joystick1 = pressed & 31;
         case 2 -> joystick2 = pressed & 31;
         default -> throw new IllegalArgumentException("Expected joystick port 1 or 2");
      }
   }

   // Propagate grounded lines in both directions through closed switches. This
   // also handles reversed scans and ghost keys from multiple simultaneous presses.
   private int matrix() {
      int a = cia1.portA() & ~joystick2;
      int b = cia1.portB() & ~joystick1;
      long switches = keys;
      int before;
      do {
         before = a | (b << 8);
         for(long held = switches; held != 0; held &= held - 1) {
            int index = Long.numberOfTrailingZeros(held);
            int column = 1 << (index / 8);
            int row = 1 << (index % 8);
            if((a & column) == 0) b &= ~row;
            if((b & row) == 0) a &= ~column;
         }
      } while(before != (a | (b << 8)));
      return before;
   }

   // Inverting open-collector drivers feed IEC CLK and DATA back into CIA2.
   private int serialInputs() {
      int driven = cia2.portA() & cia2.peek(2);
      return 255 ^ ((driven & 0x30) << 2);
   }

   /** Inspect the VIC's four-bit color RAM, independent of CPU banking. */
   public int colorRead(int index) {
      return color[index & 1023];
   }

   public int videoRead(int offset) {
      int address = ((~cia2.portA() & 3) << 14) | (offset & 0x3fff);
      if((address & 0x7000) == 0x1000) return roms.chargen(address);
      return getMemory()[address] & 255;
   }

   @Override
   protected int busRead(int address, boolean peek) {
      int port = processorPort();
      if(address >= 0xe000 && (port & 2) != 0) return roms.kernal(address);
      if(address >= 0xa000 && address < 0xc000 && (port & 3) == 3) return roms.basic(address);
      if((address & 0xf000) == 0xd000 && (port & 3) != 0) {
         if((port & 4) == 0) return roms.chargen(address);
         return switch(address >>> 8) {
            case 0xd0, 0xd1, 0xd2, 0xd3 -> peek ? vic.peek(address) : vic.read(address);
            case 0xd4, 0xd5, 0xd6, 0xd7 -> peek ? sid.peek(address) : sid.read(address);
            case 0xd8, 0xd9, 0xda, 0xdb -> 0xf0 | colorRead(address);
            case 0xdc -> peek ? cia1.peek(address) : cia1.read(address);
            case 0xdd -> {
               int data = peek ? cia2.peek(address) : cia2.read(address);
               if(!peek) sampleNmi();
               yield data;
            }
            default -> 255; // unconnected IO1/IO2
         };
      }
      return getMemory()[address] & 255;
   }

   @Override
   protected void busWrite(int address, int value) {
      int port = processorPort();
      if((address & 0xf000) != 0xd000 || (port & 3) == 0 || (port & 4) == 0) {
         getMemory()[address] = (byte)value;
         return;
      }
      switch(address >>> 8) {
         case 0xd0, 0xd1, 0xd2, 0xd3 -> vic.write(address, value);
         case 0xd4, 0xd5, 0xd6, 0xd7 -> sid.write(address, value);
         case 0xd8, 0xd9, 0xda, 0xdb -> color[address & 1023] = (byte)(value & 15);
         case 0xdc -> cia1.write(address, value);
         case 0xdd -> {
            cia2.write(address, value);
            sampleNmi();
         }
      }
   }

   @Override
   protected boolean irqAsserted() {
      return irq();
   }

   /** Live IRQ level, including requests masked by the processor status. */
   public boolean irq() {
      return vic.irq() || cia1.irq();
   }

   /** Live NMI level. Only a new assertion requests CPU service. */
   public boolean nmi() {
      return cia2.irq() || restore;
   }

   private void sampleNmi() {
      boolean low = nmi();
      if(low && !nmiLow) requestNmi();
      nmiLow = low;
   }

   /** Clock the machine for the given number of CPU cycles without executing an instruction. */
   void idle(int cpuCycles) {
      advance(cpuCycles);
   }

   @Override
   protected int clock(int cpuCycles) {
      int stolen = 0;
      while(cpuCycles > 0) {
         if(vic.tick()) stolen++;
         else cpuCycles--;
         cia1.tick();
         cia2.tick();
         sid.tick();
         sampleNmi();
         boolean pen = (cia1.portB() & ~joystick1 & 16) == 0;
         if(pen && !penLow) vic.lightPen();
         penLow = pen;
      }
      return stolen;
   }
}
