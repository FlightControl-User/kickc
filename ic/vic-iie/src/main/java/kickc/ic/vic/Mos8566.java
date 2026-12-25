package kickc.ic.vic;

import kickc.ic.C64VicII;

import java.util.function.IntUnaryOperator;

/**
 * PAL VIC-IIe with three keyboard outputs and CPU clock control.
 * @see <a href="https://www.pagetable.com/docs/Commodore%20128%20Programmer%27s%20Reference%20Guide.pdf#page=599">Commodore 128 Programmer's Reference Guide, VIC-IIe registers</a>
 */
public final class Mos8566 extends PalVicII {
   public static final class Module implements C64VicII.Module {
      @Override public String id() { return "mos8566"; }
      @Override public C64VicII create(IntUnaryOperator vicRead, IntUnaryOperator colorRead) {
         return new Mos8566(vicRead, colorRead);
      }
   }

   private Mos8566(IntUnaryOperator vicRead, IntUnaryOperator colorRead) {
      super(vicRead, colorRead);
      registers[0x2f] = 7;
   }

   @Override protected PalVicII newChip(IntUnaryOperator vicRead, IntUnaryOperator colorRead) {
      return new Mos8566(vicRead, colorRead);
   }

   @Override public void reset() {
      super.reset();
      registers[0x2f] = 7;
   }

   @Override public int peek(int register) {
      return switch(register & 63) {
         case 0x2f -> registers[0x2f] | 0xf8;
         case 0x30 -> registers[0x30] | 0xfc;
         default -> super.peek(register);
      };
   }

   @Override public void write(int register, int value) {
      switch(register & 63) {
         case 0x2f -> registers[0x2f] = value & 7;
         case 0x30 -> registers[0x30] = value & 3;
         default -> super.write(register, value);
      }
   }

   @Override protected boolean fastClock() {
      return (registers[0x30] & 1) != 0;
   }

   @Override protected boolean blankDisplay() {
      // Approximate invalid video during FAST and the TEST mode as border color.
      return registers[0x30] != 0;
   }
}
