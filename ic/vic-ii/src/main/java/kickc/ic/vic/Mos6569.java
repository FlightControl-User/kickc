package kickc.ic.vic;

import kickc.ic.C64VicII;

import java.util.function.IntUnaryOperator;

/** PAL VIC-II. */
public final class Mos6569 extends PalVicII {
   public static final class Module implements C64VicII.Module {
      @Override public String id() { return "mos6569"; }
      @Override public C64VicII create(IntUnaryOperator vicRead, IntUnaryOperator colorRead) {
         return new Mos6569(vicRead, colorRead);
      }
   }

   private Mos6569(IntUnaryOperator vicRead, IntUnaryOperator colorRead) {
      super(vicRead, colorRead);
   }

   @Override protected PalVicII newChip(IntUnaryOperator vicRead, IntUnaryOperator colorRead) {
      return new Mos6569(vicRead, colorRead);
   }
}
