package kickc.ic;

/** Instruction-stepped Z80. The board owns the memory and I/O address spaces. */
public interface Z80 {
   interface Module extends IcModule {
      Z80 create(Bus bus);
   }

   interface Bus {
      int read(int address);
      void write(int address, int value);
      int in(int port);
      void out(int port, int value);
      /** Data bus on interrupt acknowledge, normally pulled high without a vector source. */
      default int acknowledge() { return 0xff; }
   }

   void reset();
   /** Restore the CPU, retaining this instance's bus connections. */
   void copyStateFrom(Z80 saved);
   /** Execute one instruction, interrupt entry, or HALT refresh. Returns elapsed T states. */
   int step();

   int pc();
   int sp();
   int af();
   int bc();
   int de();
   int hl();
   int ix();
   int iy();
   int af2();
   int bc2();
   int de2();
   int hl2();
   int i();
   int r();
   int im();
   boolean iff1();
   boolean iff2();
   boolean halted();

   void pc(int value);
   void sp(int value);
   void af(int value);
   void bc(int value);
   void de(int value);
   void hl(int value);

   /** Level-sensitive INT input. */
   void irq(boolean asserted);
   /** Latch a falling edge on NMI. */
   void nmi();
   /** True if the most recent step accepted an interrupt. */
   boolean interruptTaken();
}
