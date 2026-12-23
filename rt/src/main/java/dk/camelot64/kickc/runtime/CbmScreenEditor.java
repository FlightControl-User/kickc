package dk.camelot64.kickc.runtime;

import static dk.camelot64.kickc.runtime.C64MemoryMap.*;

/** CHROUT and PLOT for RT's fixed 40-column display. Only visible cells live in RAM. */
final class CbmScreenEditor {
   /** Keep display writes visible to RT's memory monitor and trace. */
   @FunctionalInterface
   interface Store {
      void write(int address, int value);
   }

   /** PETSCII colour controls in C64 palette order. */
   private static final int[] COLORS = {
         0x90, 0x05, 0x1c, 0x9f, 0x9c, 0x1e, 0x1f, 0x9e,
         0x81, 0x95, 0x96, 0x97, 0x98, 0x99, 0x9a, 0x9b
   };

   private int cursor;
   private int color = 14; // Light blue
   private boolean reverse;
   private boolean endOfLine;

   CbmScreenEditor() {
   }

   CbmScreenEditor(CbmScreenEditor other) {
      cursor = other.cursor;
      color = other.color;
      reverse = other.reverse;
      endOfLine = other.endOfLine;
   }

   int row() {
      return cursor / SCREEN_WIDTH;
   }

   int column() {
      return cursor % SCREEN_WIDTH;
   }

   void position(int row, int column) {
      endOfLine = false;
      cursor = Math.max(0, Math.min(row, SCREEN_HEIGHT - 1)) * SCREEN_WIDTH
            + Math.max(0, Math.min(column, SCREEN_WIDTH - 1));
   }

   void clear(int textColor, Store store) {
      color = textColor & 0x0f;
      reverse = false;
      endOfLine = false;
      clearFrom(store, 0);
      cursor = 0;
   }

   /** Device 3 reads the displayed row as PETSCII, followed by RETURN. */
   int read(byte[] memory) {
      if(endOfLine) {
         endOfLine = false;
         return 0x0d;
      }
      int code = memory[SCREEN_RAM_START + cursor] & 0x7f;
      cursor = (cursor + 1) % SCREEN_RAM_SIZE;
      endOfLine = column() == 0;
      if(code < 0x20) return code + 0x40;
      if(code < 0x40) return code;
      if(code < 0x60) return code + 0x80;
      return code + 0x40;
   }

   void write(byte[] memory, int petscii, Store store) {
      endOfLine = false;
      int c = petscii & 0xff;
      if((c & 0x7f) >= 0x20) {
         put(store, cursor, screenCode(c) | (reverse ? 0x80 : 0));
         cursor++;
      } else {
         switch(c) {
            case 0x0d, 0x8d -> { // Return
               cursor += SCREEN_WIDTH - column();
               reverse = false;
            }
            case 0x11 -> cursor += SCREEN_WIDTH; // Down
            case 0x91 -> { // Up
               if(row() > 0) cursor -= SCREEN_WIDTH;
            }
            case 0x1d -> cursor++; // Right
            case 0x9d -> cursor = Math.max(0, cursor - 1); // Left
            case 0x12 -> reverse = true;
            case 0x92 -> reverse = false;
            case 0x13 -> cursor = 0; // Home
            case 0x93 -> { // Clear and home
               clear(color, store);
            }
            case 0x14 -> { // Delete the preceding character
               if(cursor > 0) {
                  cursor--;
                  int last = cursor + SCREEN_WIDTH - column() - 1;
                  for(int i = cursor; i < last; i++)
                     copy(memory, store, i + 1, i);
                  put(store, last, 0x20);
               }
            }
            case 0x94 -> { // Insert a space
               for(int i = cursor + SCREEN_WIDTH - column() - 1; i > cursor; i--)
                  copy(memory, store, i - 1, i);
               put(store, cursor, 0x20);
            }
            default -> {
               for(int i = 0; i < COLORS.length; i++) {
                  if(c == COLORS[i]) {
                     color = i;
                     break;
                  }
               }
            }
         }
      }
      if(cursor >= SCREEN_RAM_SIZE) {
         cursor -= SCREEN_WIDTH;
         for(int i = SCREEN_WIDTH; i < SCREEN_RAM_SIZE; i++)
            copy(memory, store, i, i - SCREEN_WIDTH);
         clearFrom(store, SCREEN_RAM_SIZE - SCREEN_WIDTH);
      }
   }

   /** Map printable PETSCII ranges to non-reversed screen codes. */
   private static int screenCode(int c) {
      if(c < 0x40) return c;
      if(c < 0x60) return c - 0x40;
      if(c < 0x80) return c - 0x20;
      if(c < 0xc0) return c - 0x40;
      if(c == 0xff) return 0x5e;
      return c - 0x80;
   }

   private void put(Store store, int index, int code) {
      store.write(SCREEN_RAM_START + index, code);
      store.write(COLOR_RAM_START + index, color);
   }

   private static void copy(byte[] memory, Store store, int from, int to) {
      store.write(SCREEN_RAM_START + to, memory[SCREEN_RAM_START + from] & 0xff);
      store.write(COLOR_RAM_START + to, memory[COLOR_RAM_START + from] & 0xff);
   }

   private void clearFrom(Store store, int offset) {
      for(int i = offset; i < SCREEN_RAM_SIZE; i++)
         put(store, i, 0x20);
   }
}
