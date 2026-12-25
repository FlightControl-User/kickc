package kickc.ic.vici;

import kickc.ic.VicI;

import java.util.function.IntUnaryOperator;

public final class Mos6560 implements VicI.Module {
   @Override public String id() { return "mos6560"; }
   @Override public VicI create(IntUnaryOperator vicRead, IntUnaryOperator colorRead) {
      return new VicChip(VicI.Standard.NTSC, vicRead, colorRead);
   }
}
