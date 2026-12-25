package kickc.ic;

/** Stateless C64 memory selection with no cartridge installed. */
public interface C64Pla extends IcModule {
   enum Target { RAM, BASIC, KERNAL, CHARGEN, IO }

   /** Decode a 16-bit CPU address using the effective LORAM, HIRAM and CHAREN pin levels. */
   Target cpu(int address, int port, boolean write);

   /** Decode the physical 16-bit address after the board applies the VIC bank lines. */
   Target vic(int address);
}
