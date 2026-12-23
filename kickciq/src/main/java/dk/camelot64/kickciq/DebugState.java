package dk.camelot64.kickciq;

/** Side-effect-free inspection of a stopped 6502 machine. */
public interface DebugState {
   int pc();
   int a();
   int x();
   int y();
   int sp();
   int flags();
   long cycles();

   /** Current CPU-visible address space, 64 KiB. Read-only by contract. */
   byte[] memory();

   /** Single side-effect-free read for watch conditions on banked machines. */
   default int peek(int address) { return memory()[address & 0xffff] & 255; }
}
