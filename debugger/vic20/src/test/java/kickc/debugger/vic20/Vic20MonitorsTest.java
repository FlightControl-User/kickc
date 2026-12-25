package kickc.debugger.vic20;

import kickc.ide.ui.Ui;
import kickc.runtime.c64.C64Audio;
import kickc.runtime.vic20.Vic20Model;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class Vic20MonitorsTest {
   private static Stream<Component> children(Container parent) {
      return Stream.of(parent.getComponents()).flatMap(c -> c instanceof Container child
            ? Stream.concat(Stream.of(c), children(child)) : Stream.of(c));
   }

   private static <T> T find(Container parent, Class<T> type) {
      return children(parent).filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
   }

   private static String value(JTable table, int column, String key, int index) {
      for(int row = 0; row < table.getRowCount(); row++)
         if(key.equals(table.getValueAt(row, column))) return table.getValueAt(row, index).toString();
      throw new AssertionError("Missing row " + key);
   }

   @Test void inspectNonContiguousRamAndDevicesWithoutAcknowledgingVias() throws Exception {
      var board = Vic20TargetTest.board(Vic20Model.parse("vic20_b05_ntsc"), 0);
      var target = new Vic20Target(null, null, board, null);
      board.write(0x9002, 0x96);
      board.write(0x9003, 0x2e);
      board.write(0x9005, 0xf0);
      board.write(0x900a, 0xca);
      board.write(0x900e, 0x4c);
      for(var via : new kickc.ic.Via[]{board.via1(), board.via2()}) {
         via.write(14, 0x82);
         via.setCA1(true);
         via.setCA1(false);
         assertTrue(via.irq());
      }
      long cycles = board.getCycles();
      var data = target.devices();
      var visible = target.memory();
      assertEquals(cycles, board.getCycles());
      assertTrue(board.via1().irq());
      assertTrue(board.via2().irq());
      board.read(0x9111);
      board.read(0x9121);
      assertFalse(board.via1().irq());
      assertFalse(board.via2().irq());
      assertEquals(2, visible[0x911d] & 2);
      assertEquals(2, data.via2()[13] & 2);
      board.write(0x900a, 0);
      board.write(0x900e, 0);

      SwingUtilities.invokeAndWait(() -> {
         Ui.theme();
         var controls = new C64Audio.Controls();
         var monitors = new Vic20Monitors(controls);
         monitors.update(data);
         var banks = find(monitors.banks(), JTable.class);
         assertEquals("RAM +3 KiB", value(banks, 0, "$0400–$0FFF", 1));
         assertEquals("Open bus", value(banks, 0, "$2000–$3FFF", 1));
         assertEquals("RAM BLK5", value(banks, 0, "$A000–$BFFF", 2));
         assertFalse(banks.isCellEditable(0, 1));
         var hardware = find(monitors.hardware(), JTable.class);
         assertEquals("$1E00 / $9600", value(hardware, 1, "Screen / color RAM", 2));
         assertEquals("22 × 23", value(hardware, 1, "Columns × rows", 2));
         assertEquals("CA1", value(hardware, 1, "Enabled", 2));
         var sound = find(monitors.sound(), JTable.class);
         assertEquals("$CA On", value(sound, 0, "Low", 2));
         assertEquals("12 / 15", value(sound, 0, "Volume", 2));
         find(monitors.sound(), JCheckBox.class).doClick(0);
         find(monitors.sound(), JSlider.class).setValue(35);
         assertTrue(controls.muted());
         assertEquals(35, controls.volume());
         monitors.update(null);
         assertEquals(0, hardware.getRowCount());
         assertEquals(0, banks.getRowCount());
         assertEquals(0, sound.getRowCount());
      });
   }
}
