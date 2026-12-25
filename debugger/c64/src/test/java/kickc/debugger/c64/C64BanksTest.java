package kickc.debugger.c64;

import kickc.ic.C64Pla;
import kickc.runtime.c64.C64Chips;
import kickc.runtime.c64.C64Roms;
import kickc.runtime.c64.InProcessC64Runtime;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class C64BanksTest {
   private static InProcessC64Runtime board(C64Chips chips) {
      var board = new InProcessC64Runtime(new C64Roms(new byte[8192], new byte[8192], new byte[4096]), chips);
      board.write(0, 7);
      board.write(1, 7);
      return board;
   }

   private static JTable table(C64Banks banks) {
      return Arrays.stream(banks.getComponents()).filter(JScrollPane.class::isInstance)
            .map(c -> (JTable)((JScrollPane)c).getViewport().getView()).findFirst().orElseThrow();
   }

   private static void row(JTable table, String range, String read, String write) {
      for(int row = 0; row < table.getRowCount(); row++) {
         if(!range.equals(table.getValueAt(row, 0))) continue;
         assertEquals(read, table.getValueAt(row, 1));
         assertEquals(write, table.getValueAt(row, 2));
         return;
      }
      fail("Missing region " + range);
   }

   @Test void detachedPlaMapReflectsThePortAtCaptureTime() throws Exception {
      var machine = board(C64Chips.pal());
      var visible = C64Snapshot.capture(machine, new int[0]);
      machine.write(1, 3);
      var characters = C64Snapshot.capture(machine, new int[0]);
      machine.write(1, 0);
      var ram = C64Snapshot.capture(machine, new int[0]);
      SwingUtilities.invokeAndWait(() -> {
         var banks = new C64Banks();
         var table = table(banks);
         banks.refresh(visible);
         row(table, "$A000–BFFF", "BASIC ROM", "RAM");
         row(table, "$D000–DFFF", "I/O", "I/O");
         row(table, "$E000–FFFF", "KERNAL ROM", "RAM");
         assertFalse(table.isCellEditable(0, 1));
         banks.refresh(characters);
         row(table, "$D000–DFFF", "Character ROM", "RAM");
         banks.refresh(ram);
         row(table, "$D000–DFFF", "RAM", "RAM");
         banks.refresh(null);
         assertEquals(0, table.getRowCount());
      });
   }

   @Test void bothDecodersUseTheInstalledPlaBeforePublishingToSwing() throws Exception {
      var chips = C64Chips.pal();
      var pla = new C64Pla() {
         @Override public String id() { return "test-ram"; }
         @Override public Target cpu(int address, int port, boolean write) {
            assertFalse(SwingUtilities.isEventDispatchThread());
            return Target.RAM;
         }
         @Override public Target vic(int address) {
            assertFalse(SwingUtilities.isEventDispatchThread());
            return Target.RAM;
         }
      };
      var machine = board(new C64Chips(chips.cpu(), chips.vic(), chips.cia1(), chips.cia2(), chips.sid(), pla));
      var data = C64Snapshot.capture(machine, new int[0]);
      assertFalse(data.vicCharRom());
      SwingUtilities.invokeAndWait(() -> {
         var banks = new C64Banks();
         banks.refresh(data);
         row(table(banks), "$A000–BFFF", "RAM", "RAM");
         row(table(banks), "$D000–DFFF", "RAM", "RAM");
      });
   }
}
