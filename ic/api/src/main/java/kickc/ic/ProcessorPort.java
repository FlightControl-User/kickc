package kickc.ic;

/** On-chip registers exposed at CPU addresses $0000 and $0001. */
public interface ProcessorPort {
   /** Read a register without side effects, sampling the input levels supplied by the board. */
   int readPort(int register, int inputs);

   /** Update a port register or, on the 6509, a bank selection register. */
   void writePort(int register, int value);
}
