package dk.camelot64.kickc.runtime;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static dk.camelot64.kickc.runtime.C64MemoryMap.*;
import static org.junit.jupiter.api.Assertions.*;

class TestCbmScreenEditor {
   private final CbmScreenEditor editor = new CbmScreenEditor();
   private final byte[] memory = new byte[MEMORY_SIZE];
   private final CbmScreenEditor.Store store = (address, value) -> {
      assertTrue(address >= SCREEN_RAM_START && address <= SCREEN_RAM_END
            || address >= COLOR_RAM_START && address <= COLOR_RAM_END);
      memory[address] = (byte) value;
   };

   private void write(int... codes) {
      for(int code : codes)
         editor.write(memory, code, store);
   }

   @Test
   void convertsPrintableRangesAndReverseVideo() {
      write(' ', '?', '@', 'A', 0x5f, 0x60, 0x7f, 0xa0, 0xbf, 0xc1, 0xe0, 0xfe, 0xff);
      assertArrayEquals(new byte[]{32, 63, 0, 1, 31, 64, 95, 96, 127, 65, 96, 126, 94},
            Arrays.copyOfRange(memory, SCREEN_RAM_START, SCREEN_RAM_START + 13));
      write(0x12, 'A', 0x92, 'B', 0x12, 0x0d, 'C');
      assertEquals(0x81, memory[screenAddress(0, 13)] & 0xff);
      assertEquals(2, memory[screenAddress(0, 14)]);
      assertEquals(3, memory[screenAddress(1, 0)]);
      assertEquals(14, memory[colorAddress(1, 0)]);
   }

   @Test
   void clearOnlyChangesVisibleCells() {
      byte[] expected = new byte[MEMORY_SIZE];
      Arrays.fill(expected, (byte) 0x5a);
      Arrays.fill(memory, (byte) 0x5a);
      Arrays.fill(expected, SCREEN_RAM_START, SCREEN_RAM_END + 1, (byte) 0x20);
      Arrays.fill(expected, COLOR_RAM_START, COLOR_RAM_END + 1, (byte) 2);
      write('A', 0x1c, 0x93);
      assertArrayEquals(expected, memory);
      assertEquals(0, editor.row());
      assertEquals(0, editor.column());
   }

   @Test
   void copyPreservesCursorAndAttributesIndependently() {
      editor.position(8, 12);
      write(0x11, 0x1d, 0x9b, 0x12);
      CbmScreenEditor copy = new CbmScreenEditor(editor);
      write(0x91, 0x9d, 0x05, 0x92, 'A', 0x13);
      copy.write(memory, 'B', store);
      assertEquals(1, memory[screenAddress(8, 12)]);
      assertEquals(1, memory[colorAddress(8, 12)]);
      assertEquals(0x82, memory[screenAddress(9, 13)] & 0xff);
      assertEquals(15, memory[colorAddress(9, 13)]);
      assertEquals(0, editor.row());
      assertEquals(0, editor.column());
      assertEquals(14, copy.column());
   }

   @Test
   void wrapsAndScrollsDirectlyWrittenCellsAndTheirColors() {
      memory[screenAddress(1, 7)] = 27;
      memory[colorAddress(1, 7)] = 5;
      editor.position(255, 255);
      write(0x1f, 'X');
      assertEquals(27, memory[screenAddress(0, 7)]);
      assertEquals(5, memory[colorAddress(0, 7)]);
      assertEquals(24, memory[screenAddress(23, 39)]);
      assertEquals(6, memory[colorAddress(23, 39)]);
      assertEquals(32, memory[screenAddress(24, 39)]);
      assertEquals(6, memory[colorAddress(24, 39)]);
      assertEquals(24, editor.row());
      assertEquals(0, editor.column());
   }

   @Test
   void insertAndDeleteMoveScreenCodesAndColorsTogether() {
      write(0x14, 'A', 0x1e, 'B', 0x9d, 0x05, 0x94);
      assertEquals(32, memory[screenAddress(0, 1)]);
      assertEquals(1, memory[colorAddress(0, 1)]);
      assertEquals(2, memory[screenAddress(0, 2)]);
      assertEquals(5, memory[colorAddress(0, 2)]);
      write(0x1d, 0x14);
      assertEquals(1, editor.column());
      assertEquals(2, memory[screenAddress(0, 1)]);
      assertEquals(5, memory[colorAddress(0, 1)]);
      assertEquals(32, memory[screenAddress(0, 39)]);
   }
}
