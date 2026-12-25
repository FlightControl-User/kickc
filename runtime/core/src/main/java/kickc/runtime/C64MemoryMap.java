package kickc.runtime;

/**
 * Minimal C64 memory layout constants used by the in-process test runtime.
 */
public final class C64MemoryMap {

   public static final int MEMORY_SIZE = 0x10000;
   public static final int ZERO_PAGE_START = 0x0000;
   public static final int ZERO_PAGE_END = 0x00ff;
   public static final int STACK_START = 0x0100;
   public static final int STACK_END = 0x01ff;

   public static final int SCREEN_BASE_ADDRESS = 0x0400;
   public static final int SCREEN_RAM_START = SCREEN_BASE_ADDRESS;
   public static final int SCREEN_WIDTH = 40;
   public static final int SCREEN_HEIGHT = 25;
   public static final int SCREEN_RAM_SIZE = SCREEN_WIDTH * SCREEN_HEIGHT;
   public static final int SCREEN_RAM_END = SCREEN_RAM_START + SCREEN_RAM_SIZE - 1;

   public static final int COLOR_RAM_START = 0xd800;
   public static final int COLOR_RAM_SIZE = SCREEN_RAM_SIZE;
   public static final int COLOR_RAM_END = COLOR_RAM_START + COLOR_RAM_SIZE - 1;

   public static final int VIC_BORDER_COLOR = 0xd020;
   public static final int VIC_BACKGROUND_COLOR_0 = 0xd021;

   public static final int VECTOR_NMI = 0xfffa;
   public static final int VECTOR_RESET = 0xfffc;
   public static final int VECTOR_IRQ_BRK = 0xfffe;

   private C64MemoryMap() {
   }

   public static String screenLine(byte[] memory, int row) {
      if(row < 0 || row >= SCREEN_HEIGHT) {
         throw new IllegalArgumentException("Row outside screen bounds: " + row);
      }
      int start = SCREEN_RAM_START + (row * SCREEN_WIDTH);
      StringBuilder line = new StringBuilder(SCREEN_WIDTH);
      for(int i = 0; i < SCREEN_WIDTH; i++) {
         // Screen RAM bit 7 selects reverse video, including the DOS directory title.
         int value = memory[(start + i) & 0xffff] & 0x7f;
         char c = decodePetsciiLowCaps(value);
         line.append(c == 0 ? '.' : c);
      }
      return line.toString();
   }

   public static String[] screenRows(byte[] memory) {
      String[] rows = new String[SCREEN_HEIGHT];
      for(int row = 0; row < SCREEN_HEIGHT; row++) {
         rows[row] = screenLine(memory, row);
      }
      return rows;
   }

   public static int screenAddress(int row, int col) {
      validateRowCol(row, col);
      return SCREEN_RAM_START + (row * SCREEN_WIDTH) + col;
   }

   public static int colorAddress(int row, int col) {
      validateRowCol(row, col);
      return COLOR_RAM_START + (row * SCREEN_WIDTH) + col;
   }

   private static void validateRowCol(int row, int col) {
      if(row < 0 || row >= SCREEN_HEIGHT) {
         throw new IllegalArgumentException("Row outside screen bounds: " + row);
      }
      if(col < 0 || col >= SCREEN_WIDTH) {
         throw new IllegalArgumentException("Column outside screen bounds: " + col);
      }
   }

   /**
    * Returns a 16-bytes-per-line hex+ASCII dump of {@code memory[start..end]} (inclusive).
    * Lines that are entirely zero are omitted to keep the output concise.
    */
   public static String hexDump(byte[] memory, int start, int end) {
      StringBuilder sb = new StringBuilder();
      for(int addr = start; addr <= end; addr += 16) {
         int lineEnd = Math.min(addr + 15, end);
         boolean allZero = true;
         for(int i = addr; i <= lineEnd; i++) {
            if((memory[i & 0xffff] & 0xff) != 0) {
               allZero = false;
               break;
            }
         }
         if(allZero) continue;
         sb.append(String.format("%04X:", addr));
         for(int i = addr; i <= lineEnd; i++) {
            if((i - addr) % 8 == 0) sb.append(' ');
            sb.append(String.format(" %02X", memory[i & 0xffff] & 0xff));
         }
         // PETSCII low-caps text column (matches screen/state dump style)
         sb.append("  ");
         for(int i = addr; i <= lineEnd; i++) {
            int b = memory[i & 0xffff] & 0xff;
            char c = decodePetsciiLowCaps(b);
            sb.append(c == 0 ? '.' : c);
         }
         sb.append('\n');
      }
      return sb.length() == 0 ? "(all zero)\n" : sb.toString();
   }

   /** Decode a byte as readable text using PETSCII low-caps assumptions. */
   public static char decodePetsciiLowCaps(int value) {
      int v = value & 0xff;

      // C64 screen-code letters often stored in screen RAM.
      if(v >= 1 && v <= 26) {
         return (char) ('a' + (v - 1));
      }

      // Normalize shifted PETSCII by clearing bit 7.
      int base = (v >= 0x80) ? (v - 0x80) : v;

      // PETSCII lowercase charset assumption: alphabetic ranges are swapped vs ASCII.
      if(base >= 0x41 && base <= 0x5A) {
         return (char) ('a' + (base - 0x41));
      }
      if(base >= 0x61 && base <= 0x7A) {
         return (char) ('A' + (base - 0x61));
      }

      if(base >= 0x20 && base <= 0x7E) {
         return (char) base;
      }
      return 0;
   }

   /** Hex dump of zero page ($0000–$00FF), non-zero lines only. */
   public static String zeroPageDump(byte[] memory) {
      return hexDump(memory, ZERO_PAGE_START, ZERO_PAGE_END);
   }

   /**
    * Hex dump of the live portion of the stack ($0100+sp+1 … $01FF).
    * If SP==$FF the stack is empty.
    */
   public static String stackDump(byte[] memory, int sp) {
      int liveStart = (sp + 1) & 0xff;
      if(liveStart > 0xff) return "(empty)\n";
      return hexDump(memory, STACK_START + liveStart, STACK_END);
   }
}




