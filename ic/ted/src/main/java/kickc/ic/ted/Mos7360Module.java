package kickc.ic.ted;

import kickc.ic.Ted;

import java.util.function.IntUnaryOperator;

public final class Mos7360Module implements Ted.Module {
   @Override public String id() { return "mos7360"; }
   @Override public Ted create(Ted.Memory memory, IntUnaryOperator keyboard) {
      return new Mos7360(memory, keyboard);
   }
}
