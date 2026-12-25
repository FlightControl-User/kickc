package kickc.ic.mos6510;

import kickc.ic.cpu.Mos6510Module;

/** NMOS 6510 with a six-pin parallel I/O port. */
public final class Mos6510 extends Mos6510Module {
   public Mos6510() {
      super("6510", 0x3f);
   }
}
