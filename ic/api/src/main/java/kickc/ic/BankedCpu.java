package kickc.ic;

/** MOS 6509 bank selection. The board maps both registers in every bank. */
public interface BankedCpu extends ProcessorPort {
   int executionBank();
   int indirectBank();

   /** Bank pins for the current bus transfer. Outside a transfer, the execution bank. */
   int currentBank();

   /** Four-bit bank registers in zero page. $00 selects execution and $01 selects indirect data. */
   int readBank(int register);
   void writeBank(int register, int value);

   @Override default int readPort(int register, int inputs) { return readBank(register); }
   @Override default void writePort(int register, int value) { writeBank(register, value); }
}
