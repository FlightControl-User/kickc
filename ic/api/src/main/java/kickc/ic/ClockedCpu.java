package kickc.ic;

import kickc.cpu.CpuOpcode;

/**
 * Optional cycle interface of a CPU module. One tick is one machine clock,
 * including cycles when another chip drives the bus. No extra CpuBus.advance()
 * calls are made. The machine is responsible for clocking its other chips.
 */
public interface ClockedCpu {
   enum Event {
      /** A read was held by RDY, or AEC disconnected the CPU from the bus. */
      STALLED,
      /** The CPU latched a new opcode. */
      FETCH,
      RUNNING,
      /** The CPU finished a program instruction, including a software BRK. */
      INSTRUCTION,
      /** A hardware sequence just loaded the program counter from the vector. */
      RESET, IRQ, NMI
   }

   /** RDY and AEC are active high. IRQ and NMI are true when asserted. */
   Event tick(boolean ready, boolean aec, boolean irq, boolean nmi);

   /** Begin a cold reset. The caller clocks the CPU until it signals RESET. */
   void beginReset();

   boolean atInstructionBoundary();
   CpuOpcode currentOpcode();

   /** Includes an interrupt sequence already underway, up to vector fetch. */
   boolean interruptPending();

   /** Inject a host-requested interrupt at an instruction boundary. */
   void requestInterrupt(boolean nmi);
}
