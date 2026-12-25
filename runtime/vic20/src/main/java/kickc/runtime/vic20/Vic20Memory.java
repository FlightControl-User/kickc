package kickc.runtime.vic20;

import java.util.Locale;
import java.util.StringJoiner;

/** Cartridge RAM enables. Bit n selects block n. Block 0 fills only the 3 KiB hole in internal RAM. */
public record Vic20Memory(int mask) {
   public static final Vic20Memory NONE = new Vic20Memory(0);
   public static final Vic20Memory ALL = new Vic20Memory(0x2f);

   public Vic20Memory {
      if((mask & ~0x2f) != 0) throw new IllegalArgumentException("Expected VIC-20 blocks 0, 1, 2, 3 or 5");
   }

   public boolean hasBlock(int block) {
      return block >= 0 && block <= 5 && (mask & (1 << block)) != 0;
   }

   /** CPU RAM only. Color RAM, device registers and ROMs have separate chip selects. */
   public boolean contains(int address) {
      if(address < 0 || address >= 0xc000) return false;
      if(address < 0x2000) return address < 0x0400 || address >= 0x1000 || hasBlock(0);
      return hasBlock(address >>> 13);
   }

   public int ramSize() {
      return 5120 + (mask & 1) * 3072 + Integer.bitCount(mask >>> 1) * 8192;
   }

   public String blocks() {
      var blocks = new StringJoiner(",");
      for(int n = 0; n <= 5; n++) if(hasBlock(n)) blocks.add(Integer.toString(n));
      return blocks.toString();
   }

   public String id() {
      return switch(mask) {
         case 0 -> "none";
         case 1 -> "3k";
         case 2 -> "8k";
         case 6 -> "16k";
         case 14 -> "24k";
         case 46 -> "32k";
         case 47 -> "35k";
         default -> "b" + blocks().replace(",", "");
      };
   }

   public static Vic20Memory parse(String value) {
      String name = value.strip().toLowerCase(Locale.ROOT);
      return switch(name) {
         case "none", "unexpanded", "0k" -> NONE;
         case "3k" -> new Vic20Memory(1);
         case "8k" -> new Vic20Memory(2);
         case "11k" -> new Vic20Memory(3);
         case "16k" -> new Vic20Memory(6);
         case "19k" -> new Vic20Memory(7);
         case "24k" -> new Vic20Memory(14);
         case "27k" -> new Vic20Memory(15);
         case "32k" -> new Vic20Memory(46);
         case "35k", "all" -> ALL;
         default -> {
            if(!name.matches("b[01235]+|[01235](,[01235])*"))
               throw new IllegalArgumentException("Expected none, 3k, 8k, 16k, 24k, 32k, 35k or blocks such as 0,1,5");
            int mask = 0;
            for(char ch : name.toCharArray()) {
               if(ch == 'b' || ch == ',') continue;
               int bit = 1 << (ch - '0');
               if((mask & bit) != 0) throw new IllegalArgumentException("Repeated expansion block " + ch);
               mask |= bit;
            }
            yield new Vic20Memory(mask);
         }
      };
   }
}
