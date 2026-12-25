package kickc.debugger.plus4;

import kickc.ide.ui.Ui;
import kickc.runtime.c64.C64Audio;
import kickc.runtime.plus4.InProcessPlus4Runtime;
import kickc.runtime.plus4.Plus4Model;
import kickc.runtime.plus4.Plus4Roms;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.util.stream.Stream;

import static kickc.runtime.plus4.Plus4Model.*;
import static org.junit.jupiter.api.Assertions.*;

class Plus4MonitorsTest {
   private static InProcessPlus4Runtime machine(Plus4Model model) {
      return new InProcessPlus4Runtime(model, new Plus4Roms(
            new byte[16384], new byte[16384], new byte[16384], new byte[16384]));
   }

   private static Stream<Component> children(Container parent) {
      return Stream.of(parent.getComponents()).flatMap(c -> c instanceof Container child
            ? Stream.concat(Stream.of(c), children(child)) : Stream.of(c));
   }

   private static <T> T find(Container parent, Class<T> type) {
      return children(parent).filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
   }

   private static String value(JTable table, int keyColumn, String key, int valueColumn) {
      for(int row = 0; row < table.getRowCount(); row++)
         if(key.equals(table.getValueAt(row, keyColumn))) return table.getValueAt(row, valueColumn).toString();
      throw new AssertionError("Missing row " + key);
   }

   @ParameterizedTest @EnumSource(Plus4Model.class)
   void mappingsShowBankChangesAndWritesBeneathRom(Plus4Model model) throws Exception {
      var board = machine(model);
      board.write(0xfdd4, 0); // BASIC low, function high.
      var rom = Plus4Snapshot.capture(board);
      board.write(0xff3f, 0);
      var ram = Plus4Snapshot.capture(board);
      board.write(0xfdd0, 0);
      board.write(0xff3e, 0);

      SwingUtilities.invokeAndWait(() -> {
         Ui.theme();
         var monitors = new Plus4Monitors(new C64Audio.Controls());
         var banks = find(monitors.banks(), JTable.class);
         monitors.update(rom);
         assertEquals("BASIC ROM", value(banks, 0, "$8000–$BFFF", 1));
         assertEquals(model == C16 ? "Unmapped" : "Function high slot", value(banks, 0, "$C000–$FBFF", 1));
         assertEquals("KERNAL ROM", value(banks, 0, "$FC00–$FCFF", 1));
         assertEquals(model == C16 ? "RAM mirror $3C00" : "RAM", value(banks, 0, "$FC00–$FCFF", 2));
         monitors.update(ram);
         assertEquals(model == C16 ? "RAM mirror $0000" : "RAM", value(banks, 0, "$C000–$FBFF", 1));
         assertEquals("TED", value(banks, 0, "$FF00–$FF1F", 1));
         assertEquals("ROM / RAM select", value(banks, 0, "$FF3E–$FF3F", 2));
         assertFalse(banks.isCellEditable(0, 1));
         monitors.update(null);
         assertEquals(0, banks.getRowCount());
      });
   }

   @Test void inspectionPreservesIrqAndShowsDetachedTedAndAudioState() throws Exception {
      var board = machine(PLUS4);
      board.write(0xff00, 1);
      board.write(0xff01, 0);
      board.write(0xff0a, 9);
      board.tick();
      board.tick();
      assertTrue(board.irq());
      board.write(0xff0b, 6);
      board.write(0xff14, 8);
      board.write(0xff0e, 0x41);
      board.write(0xff0f, 0x82);
      board.write(0xff10, 2);
      board.write(0xff11, 0x57);
      board.write(0xff12, 1);
      long cycles = board.getCycles();
      int[] samples = {150, -800, 200};
      var data = Plus4Snapshot.capture(board, samples);
      assertEquals(cycles, board.getCycles());
      assertTrue(board.irq());
      board.write(0xff09, 8);
      board.write(0xff14, 16);
      board.write(0xff11, 0);
      samples[0] = 0;
      assertEquals(150, data.samples()[0]);
      assertFalse(board.irq());

      SwingUtilities.invokeAndWait(() -> {
         Ui.theme();
         var controls = new C64Audio.Controls();
         var monitors = new Plus4Monitors(controls);
         var hardware = find(monitors.hardware(), JTable.class);
         var mixer = find(monitors.sound(), JTable.class);
         monitors.update(data);
         assertEquals("T1", value(hardware, 1, "$FF09 pending", 2));
         assertEquals("262", value(hardware, 1, "Raster compare", 2));
         assertEquals("$0C00 / $0800", value(hardware, 1, "Screen / attributes", 2));
         assertEquals("$141 Square", value(mixer, 0, "Channel 1", 2));
         assertEquals("$282 Noise", value(mixer, 0, "Channel 2", 2));
         find(monitors.sound(), JCheckBox.class).doClick();
         find(monitors.sound(), JSlider.class).setValue(35);
         assertTrue(controls.muted());
         assertEquals(35, controls.volume());
         assertEquals("7 / 8", value(mixer, 0, "Volume", 2));
         monitors.update(null);
         assertEquals(0, hardware.getRowCount());
         assertEquals(0, mixer.getRowCount());
      });
   }
}
