package kickc.runtime.c64;

import kickc.ic.C64Cia;
import kickc.ic.C64Pla;
import kickc.ic.C64Sid;
import kickc.ic.C64VicII;
import kickc.runtime.PalCommodoreRuntime;
import kickc.runtime.PrgLoader;
import kickc.runtime.RuntimeCpu;

import java.util.Objects;

/**
 * C64 wiring shared by the standalone board and the C128 compatibility mode.
 * The PLA selects CPU and VIC devices independently. Boards with an MMU
 * translate the RAM accesses after device selection.
 */
public abstract class C64Board extends PalCommodoreRuntime {
   private final C64Pla pla;
   private C64Roms roms;

   protected C64Board(RuntimeCpu cpu, C64VicII.Module video, C64Cia.Module first,
                      C64Cia.Module second, C64Sid.Module sound, int colorSize, C64Pla pla) {
      super(cpu, video, first, second, sound, colorSize);
      this.pla = Objects.requireNonNull(pla);
   }

   public final C64Pla c64Pla() { return pla; }
   protected final void setC64Roms(C64Roms roms) { this.roms = roms; }
   protected final boolean hasC64Roms() { return roms != null; }

   /** A native C128 can run without the C64 ROM set until it changes mode. */
   protected final C64Roms c64Roms() {
      if(roms == null)
         throw new IllegalStateException("C64 mode needs BASIC, KERNAL and chargen. Set C64_ROM_DIR to the C64 ROM directory.");
      return roms;
   }

   protected final void restoreC64Board(C64Board saved) {
      if(pla.getClass() != saved.pla.getClass())
         throw new IllegalArgumentException("Checkpoint uses a different PLA");
      restoreBoard(saved);
      roms = saved.roms;
   }

   /** Physical RAM address, with the bank number above the low sixteen bits. */
   protected int c64RamAddress(int address) { return address; }
   protected byte[] c64RamBank(int bank) { return getMemory(); }
   protected int c64VicBank() { return 0; }

   private void ramWrite(int address, int value) {
      int physical = c64RamAddress(address);
      c64RamBank(physical >>> 16)[physical & 0xffff] = (byte)value;
   }

   @Override protected int busRead(int address, boolean peek) {
      return switch(pla.cpu(address, processorPort(), false)) {
         case RAM -> {
            int physical = c64RamAddress(address);
            yield c64RamBank(physical >>> 16)[physical & 0xffff] & 255;
         }
         case BASIC -> c64Roms().basic(address);
         case KERNAL -> c64Roms().kernal(address);
         case CHARGEN -> c64Roms().chargen(address);
         case IO -> readIo(address, peek);
      };
   }

   @Override protected void busWrite(int address, int value) {
      if(pla.cpu(address, processorPort(), true) == C64Pla.Target.IO)
         writeIo(address, value);
      else ramWrite(address, value);
   }

   @Override public int colorRead(int index) {
      return color[index & 1023];
   }

   @Override public int videoRead(int offset) {
      int address = ((~cia2.portA() & 3) << 14) | (offset & 0x3fff);
      if(pla.vic(address) == C64Pla.Target.CHARGEN) return c64Roms().chargen(address);
      return c64RamBank(c64VicBank())[address] & 255;
   }

   /**
    * Let the stock KERNAL finish its RAM test and reach the editor keyboard
    * wait loop. Inject the PRG into RAM and submit RUN or SYS through BASIC.
    * Firmware retains its own stack, interrupt handlers and return path.
    */
   @Override public PrgLoader.LoadedPrg autostart(byte[] prg, Integer entry) {
      if(entry != null && (entry < 0 || entry > 0xffff))
         throw new IllegalArgumentException("Invalid SYS address");
      long limit = getCycles() + 300L * C64VicII.CYCLES_PER_FRAME;
      while(getProgramCounter() != 0xe5cd || (processorPort() & 2) == 0) {
         if(getCycles() >= limit)
            throw new IllegalStateException("KERNAL did not reach the BASIC input loop within 300 frames");
         step();
      }
      // Load under ROM and I/O, respecting RAM relocation and common areas.
      byte[] image = new byte[65536];
      PrgLoader.LoadedPrg loaded = PrgLoader.loadToMemory(prg, image);
      for(int addr = loaded.startAddress(); addr <= loaded.endAddress(); addr++) ramWrite(addr, image[addr]);
      PrgLoader.submitBasicV2(loaded, entry, 0x0801, this::ramWrite);
      return loaded;
   }
}
