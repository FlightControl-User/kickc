package kickc.runtime;

import java.util.Objects;

/** Eight active-low column and row wires with a switch at each intersection. */
public final class SwitchMatrix {
   private volatile long keys;

   public synchronized void setKey(int column, int row, boolean pressed) {
      Objects.checkIndex(column, 8);
      Objects.checkIndex(row, 8);
      long bit = 1L << (column * 8 + row);
      keys = pressed ? keys | bit : keys & ~bit;
   }

   public void copyStateFrom(SwitchMatrix saved) {
      keys = saved.keys;
   }

   /** Resolve both ports after grounding through closed switches. Returns
    * column pins in bits 0..7 and row pins in bits 8..15. Propagation in both
    * directions also handles reversed scans and ghost keys. */
   public int pins(int columns, int rows) {
      long switches = keys;
      int before;
      do {
         before = columns | (rows << 8);
         for(long held = switches; held != 0; held &= held - 1) {
            int index = Long.numberOfTrailingZeros(held);
            int column = 1 << (index / 8);
            int row = 1 << (index % 8);
            if((columns & column) == 0) rows &= ~row;
            if((rows & row) == 0) columns &= ~column;
         }
      } while(before != (columns | (rows << 8)));
      return before;
   }
}
