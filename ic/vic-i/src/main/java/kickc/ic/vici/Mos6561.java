package kickc.ic.vici;

import kickc.ic.VicI;

import java.util.function.IntUnaryOperator;

public final class Mos6561 implements VicI.Module {
   @Override public String id() { return "mos6561"; }
   @Override public VicI create(IntUnaryOperator vicRead, IntUnaryOperator colorRead) {
      return new VicChip(VicI.Standard.PAL, vicRead, colorRead);
   }
}
