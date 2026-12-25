package kickc.ic;

/** C128 memory management for a two-bank motherboard. */
public interface C128Mmu {
   interface Module extends IcModule {
      C128Mmu create();
   }

   /** KERNAL includes the screen editor and Z80 BIOS. INTERNAL and EXTERNAL select function ROMs. */
   enum Target { RAM, BASIC, KERNAL, CHARGEN, INTERNAL, EXTERNAL, IO, MMU }

   /** The RAM address is physical (17 bits). Other addresses select a ROM or device on the board. */
   record Mapping(Target target, int address) {}

   /** Reset clears C64 mode and selects the Z80, with the boot ROM at $0000. */
   void reset();
   void copyStateFrom(C128Mmu source);

   /** Position of the latching 40/80 DISPLAY key. Survives reset. */
   void set80Columns(boolean pressed);

   /** $D505 bit 6 latches compatibility mode until reset. The board then decodes ROM and I/O using its C64 PLA. */
   boolean c64Mode();

   /** Decode the 8502 bus. C64 mode passes RAM through to the board's PLA. */
   Target cpu(int address, boolean write);

   /** Translate an 8502 RAM access to a 17-bit physical address. */
   int ramAddress(int address);

   /** Processor selection at $D505 bit 0. Either processor can change it before the mode latch closes. */
   boolean z80Selected();

   /** Decode a 16-bit Z80 memory transfer, including boot ROM and color RAM aliases. */
   Mapping z80Memory(int address, boolean write);

   /** Decode a Z80 IN or OUT transfer using all sixteen port address lines. */
   Mapping z80Port(int port, boolean write);

   /** Independent 64 KiB bank for VIC accesses, before CIA bank selection. */
   int vicBank();

   /** Inspect an internal register, including when neither MMU window is visible on the bus. */
   int read(int address);
   /** Write a selected MMU register or load strobe. The chip ignores writes in C64 mode. */
   void write(int address, int value);
}
