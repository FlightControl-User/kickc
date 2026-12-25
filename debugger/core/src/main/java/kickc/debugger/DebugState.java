package kickc.debugger;

import kickc.runtime.RuntimeCpu;

/** Side-effect-free inspection of a stopped machine. */
public interface DebugState {
   int pc();
   int a();
   int x();
   int y();
   default int z() { return 0; }
   default RuntimeCpu cpu() { return RuntimeCpu.defaultCpu(); }
   default DebugProcessor processor() { return DebugProcessor.MOS; }
   int sp();
   int flags();
   long cycles();

   /** Current CPU-visible address space, 64 KiB. Read-only by contract. */
   byte[] memory();

   /** Single side-effect-free read for watch conditions on banked machines. */
   default int peek(int address) { return memory()[address & 0xffff] & 255; }
}
