package kickc.ic.mmu;

import kickc.ic.C128Mmu;

import java.util.Arrays;

/**
 * MOS 8722, 8502 and Z80 buses, 128 KiB of DRAM. The board supplies memory, I/O and the C64 PLA.
 * @see <a href="https://www.pagetable.com/docs/Commodore%20128%20Programmer%27s%20Reference%20Guide.pdf">Commodore 128 Programmer's Reference Guide, ch. 13, pp. 459-471</a>
 * @see <a href="https://github.com/VICE-Team/svn-mirror/blob/main/vice/src/c128/z80mem.c">VICE Z80 memory and port maps</a>
 * @see <a href="https://sourceforge.net/p/vice-emu/bugs/1835/">C128 RAM bank and page tests in C64 mode</a>
 */
public final class Mos8722 implements C128Mmu {
   public static final class Module implements C128Mmu.Module {
      @Override public String id() { return "mos8722"; }
      @Override public C128Mmu create() { return new Mos8722(); }
   }

   private static final int CR = 0, MCR = 5, RCR = 6, P0L = 7, P0H = 8, P1L = 9, P1H = 10;
   private static final int[] COMMON_SIZE = {1024, 4096, 8192, 16384};
   private final int[] registers = new int[11];
   private int pendingP0H, pendingP1H;
   private boolean columns80;

   private Mos8722() {
      reset();
   }

   @Override public void reset() {
      Arrays.fill(registers, 0);
      registers[MCR] = 0x30; // GAME and EXROM released, Z80 selected until boot handoff.
      registers[P1L] = 1;
      pendingP0H = pendingP1H = 0;
   }

   @Override public void copyStateFrom(C128Mmu chip) {
      if(!(chip instanceof Mos8722 source))
         throw new IllegalArgumentException("Expected a MOS 8722 checkpoint");
      System.arraycopy(source.registers, 0, registers, 0, registers.length);
      pendingP0H = source.pendingP0H;
      pendingP1H = source.pendingP1H;
      columns80 = source.columns80;
   }

   @Override public void set80Columns(boolean pressed) { columns80 = pressed; }

   @Override public boolean c64Mode() { return (registers[MCR] & 0x40) != 0; }

   @Override public boolean z80Selected() { return (registers[MCR] & 1) == 0; }

   @Override public int read(int address) {
      int register = address & 0xff;
      return switch(register) {
         case MCR -> registers[MCR] | (columns80 ? 0 : 0x80);
         case P0H, P1H -> registers[register] | 0xf0;
         case 11 -> 0x20; // Two banks, revision 0.
         default -> register < registers.length ? registers[register] : 0xff;
      };
   }

   @Override public void write(int address, int value) {
      // Selecting C64 mode removes both MMU windows, including the MCR itself.
      if(c64Mode()) return;
      int register = address & 0xff;
      value &= 0xff;
      if(address >= 0xff01 && address <= 0xff04) {
         registers[CR] = registers[register];
         return;
      }
      // The bank nibble is latched separately until the page byte is written.
      switch(register) {
         case MCR -> registers[MCR] = value & 0x7f;
         case P0H -> pendingP0H = value & 15;
         case P1H -> pendingP1H = value & 15;
         case P0L -> {
            registers[P0L] = value;
            registers[P0H] = pendingP0H;
         }
         case P1L -> {
            registers[P1L] = value;
            registers[P1H] = pendingP1H;
         }
         default -> {
            if(register < registers.length) registers[register] = value;
         }
      }
   }

   @Override public Target cpu(int address, boolean write) {
      if(c64Mode()) return Target.RAM;
      return memoryTarget(address, write, false);
   }

   /** The two processors share ROM selection and the always-visible configuration strobes. */
   private Target memoryTarget(int address, boolean write, boolean z80) {
      if(address >= 0xff00 && address <= 0xff04) return Target.MMU;
      int config = registers[CR];
      boolean ioPage = (address & 0xf000) == 0xd000;
      if(ioPage && !z80 && ioEnabled()) return ioTarget(address);
      if(write || address < 0x4000) return Target.RAM;
      if(address < 0x8000) return (config & 2) == 0 ? Target.BASIC : Target.RAM;
      boolean high = address >= 0xc000;
      return switch((config >> (high ? 4 : 2)) & 3) {
         case 0 -> {
            if(!high) yield Target.BASIC;
            if(!ioPage) yield Target.KERNAL;
            yield z80 ? Target.RAM : Target.CHARGEN;
         }
         case 1 -> Target.INTERNAL;
         case 2 -> Target.EXTERNAL;
         default -> Target.RAM;
      };
   }

   private boolean ioEnabled() { return (registers[CR] & 1) == 0; }

   private Target ioTarget(int address) {
      return address >= 0xd500 && address <= 0xd50b && ioEnabled() ? Target.MMU : Target.IO;
   }

   @Override public Mapping z80Memory(int address, boolean write) {
      if(c64Mode()) return new Mapping(Target.RAM, ramAddress(address));
      // Bank zero forces the BIOS into the first 4 KiB, even with ROMs switched out.
      // Writes reach RAM at the translated address underneath the BIOS.
      if(address < 0x1000 && (registers[CR] & 0x40) == 0)
         return new Mapping(write ? Target.RAM : Target.KERNAL, 0xd000 | address);
      if((address & 0xfc00) == 0x1000 && ioEnabled())
         return new Mapping(Target.IO, 0xd800 | (address & 0x3ff));
      Target target = memoryTarget(address, write, true);
      return new Mapping(target, target == Target.RAM ? ramAddress(address, true) : address);
   }

   @Override public Mapping z80Port(int port, boolean write) {
      if(c64Mode()) {
         if((port & 0xf000) == 0xd000) return new Mapping(Target.IO, port);
         return new Mapping(Target.RAM, ramAddress(port));
      }
      // IN/OUT bypass the boot ROM. Full 16-bit ports select the native I/O block.
      if(port < 0x1000 && (registers[CR] & 0x40) == 0)
         return new Mapping(Target.RAM, 0xd000 | port);
      if((port & 0xf000) == 0xd000) return new Mapping(ioTarget(port), port);
      return z80Memory(port, write);
   }

   @Override public int vicBank() { return (registers[RCR] >> 6) & 1; }

   @Override public int ramAddress(int address) {
      return ramAddress(address, false);
   }

   private int ramAddress(int address, boolean z80) {
      int page = address >> 8;
      int bank = (registers[CR] >> 6) & 1;
      // Z80 page pointers operate in bank one only. Bank zero uses the BIOS translation.
      if(z80 && bank == 0) return address;
      if(c64Mode() && page < 2) {
         // Zero page and stack follow the selected RAM bank in C64 mode. The
         // reverse page comparators can still exchange them outside common RAM.
         if((registers[RCR] & 4) == 0 && registers[P1L] == 0) {
            if(page == 0) page = 1;
            else if(registers[P0L] == 1) page = 0;
         }
      } else if(page < 2) {
         int low = page == 0 ? P0L : P1L;
         bank = registers[low + 1] & 1;
         page = registers[low];
      } else if((page == registers[P0L] || page == registers[P1L])
            && (c64Mode() || memoryTarget(address, false, z80) == Target.RAM)) {
         // Swap the displaced RAM page back. Writes under visible ROM stay under ROM.
         if(page == registers[P1L] && bank == (registers[P1H] & 1)) page = 1;
         else if(page == registers[P0L] && bank == (registers[P0H] & 1)) page = 0;
      }
      int rcr = registers[RCR];
      int size = COMMON_SIZE[rcr & 3];
      if(((rcr & 4) != 0 && address < size) || ((rcr & 8) != 0 && address >= 0x10000 - size))
         bank = 0;
      return (bank << 16) | (page << 8) | (address & 0xff);
   }
}
