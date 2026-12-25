package kickc.ide.ui;

import kickc.ide.ui.Appearance.Ink;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.*;
import java.util.EnumMap;
import java.util.UUID;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.*;

class TestAppearance {
   private static Appearance custom() {
      var defaults = Appearance.defaults(false);
      var dark = new EnumMap<>(defaults.darkColors());
      var light = new EnumMap<>(defaults.lightColors());
      dark.put(Ink.PANEL, new Color(0x171C21));
      light.put(Ink.PANEL, new Color(0xFAFAFA));
      return new Appearance(true, Appearance.CODE.deriveFont(18f), new Font(Font.MONOSPACED, Font.PLAIN, 23),
            new Font(Font.SANS_SERIF, Font.PLAIN, 16), 15, dark, light);
   }

   @Test void savesBothPalettesAndFallsBackForUnavailableFonts() throws Exception {
      Preferences prefs = Preferences.userNodeForPackage(TestAppearance.class).node(UUID.randomUUID().toString());
      try {
         Appearance chosen = custom();
         chosen.save(prefs);
         assertEquals(chosen, Appearance.load(prefs));
         prefs.put("editor", "missing font family");
         prefs.put("debug", Font.SANS_SERIF);
         prefs.putInt("padding", -100);
         prefs.putInt("info.size", 10000);
         Appearance loaded = Appearance.load(prefs);
         assertEquals(chosen.editor(), loaded.editor());
         assertTrue(Appearance.fixedWidth(loaded.debug()));
         assertEquals(0, loaded.padding());
         assertEquals(Appearance.MAX_INFO, loaded.info().getSize());
      } finally {
         prefs.removeNode();
      }
   }

   @Test void editingIsLocalUntilAccepted() throws Exception {
      SwingUtilities.invokeAndWait(() -> {
         Ui.theme();
         var original = Ui.EDITOR;
         var rgb = Ui.PANEL.getRGB();
         AppearancePanel panel = new AppearancePanel(custom());
         assertEquals(custom(), panel.value());
         var mode = (JComboBox<?>)((JPanel)panel.getComponent(0)).getComponent(1);
         mode.setSelectedIndex(0);
         assertEquals(custom().withLight(false), panel.value());
         panel.load(Appearance.defaults(true));
         assertEquals(Appearance.defaults(true), panel.value());
         assertEquals(original, Ui.EDITOR);
         assertEquals(rgb, Ui.PANEL.getRGB());
      });
   }

   @Test void openControlsAndDockedViewsTrackAppearance() throws Exception {
      SwingUtilities.invokeAndWait(() -> {
         Ui.theme();
         var initial = Appearance.load(Preferences.userNodeForPackage(Ui.class));
         try {
            var docks = new Docking("Appearance");
            var table = new JTable(1, 1);
            Ui.style(table);
            var info = new JTable(1, 1);
            Ui.styleInfo(info);
            docks.addView("Data", Docking.Slot.ASM, table);
            var field = Ui.field("Address", 4);
            var background = field.getBackground();
            Appearance chosen = custom();
            Ui.apply(chosen);
            assertEquals(chosen.debug(), table.getFont());
            assertEquals(chosen.info(), info.getFont());
            assertTrue(table.getRowHeight() >= table.getFontMetrics(table.getFont()).getHeight());
            assertEquals(chosen.debug(), field.getFont());
            assertEquals(chosen.editor(), Ui.EDITOR);
            assertEquals(new Insets(15, 15, 15, 15), table.getParent().getInsets());
            assertEquals(chosen.color(Ink.PANEL), Ui.PANEL);
            Ui.apply(chosen.withLight(false));
            assertEquals(chosen.darkColors().get(Ink.PANEL), Ui.PANEL);
            assertEquals(chosen.darkColors().get(Ink.BACKGROUND), background);
         } finally {
            Ui.apply(initial);
         }
      });
   }
}
