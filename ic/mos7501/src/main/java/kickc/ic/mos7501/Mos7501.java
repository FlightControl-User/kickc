package kickc.ic.mos7501;

import kickc.ic.cpu.Mos6510Module;

import java.util.List;

/** The 7501 and its HMOS revision, the 8501, have no bit 5 in either port register. */
public final class Mos7501 extends Mos6510Module {
   public Mos7501() {
      super("7501", 0xdf, 0xdf);
   }

   @Override public List<String> aliases() { return List.of("7501", "mos8501", "8501"); }
}
