package kickc.ic;

/** Machine services used by one CPU. Addresses wrap at 16 bits and data at 8 bits. */
public interface CpuBus {
   /** Fetch an instruction byte without recording a data access in the trace. */
   int fetch(int address);
   int read(int address);
   void write(int address, int value);

   /** Distinguish return addresses from ordinary stack data for the memory monitor. */
   void push(int address, int value, boolean returnByte);
   int pop(int address, boolean returnByte);
   void changingStackPointer();
   boolean monitored();
   boolean emulateDummyWrites();

   /** Charge extra cycles, e.g. for taken branches and interrupt handling. */
   void advance(int cycles);
}
