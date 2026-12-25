package kickc.runtime.plus4;

import java.util.Locale;

/** PAL Commodore 264 family configurations. */
public enum Plus4Model {
   PLUS4("Plus/4", 65536), C16("C16", 16384);

   private final String name;
   private final int size;

   Plus4Model(String name, int size) {
      this.name = name;
      this.size = size;
   }

   public String displayName() { return name; }
   public int ramSize() { return size; }

   public static Plus4Model parse(String model) {
      return switch(model.toLowerCase(Locale.ROOT)) {
         case "plus4", "plus/4", "+4" -> PLUS4;
         case "c16" -> C16;
         default -> throw new IllegalArgumentException("Expected plus4 or c16");
      };
   }
}
