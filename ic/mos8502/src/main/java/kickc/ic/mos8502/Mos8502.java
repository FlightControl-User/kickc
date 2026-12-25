package kickc.ic.mos8502;

import kickc.ic.cpu.Mos6510Module;

/**
 * HMOS 8502 with seven port lines. The external clock source selects the CPU rate.
 * @see <a href="https://www.devili.iki.fi/pub/Commodore/docs/books/Mapping_the_Commodore_128.pdf#page=14">Mapping the Commodore 128, processor port</a>
 */
public final class Mos8502 extends Mos6510Module {
   public Mos8502() {
      super("8502", 0x7f);
   }
}
