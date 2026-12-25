package kickc.ic;

/** Stateless chip factory discovered by its typed service interface. */
public interface IcModule {
   /** Stable model identifier, independent of the chip's location on a board. */
   String id();
}
