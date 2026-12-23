package kickc.debugger;

import kickc.ide.ui.Docking;
import kickc.ide.ui.Ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.IntStream;

import static kickc.debugger.SwingTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

/** Exercise the inspectors at the opening stop without advancing the target. */
final class EightQueensViews {
   static void check(Workbench ui, Path directory) throws Exception {
      assertTrue(SwingUtilities.isEventDispatchThread());
      var opening = ui.state();
      Path original = directory.resolve("original.kiq");
      ui.save(original);
      try {
         fonts(ui);
         watches(ui);
         memory(ui);
         settings(ui, directory.resolve("inspectors.kiq"));
         assertSame(opening, ui.state());
      } finally {
         ui.restore(original);
         menu(ui, "Watches");
         menu(ui, "C source");
      }
   }

   private static void fonts(Workbench ui) {
      assertEquals(13, ui.menu().getMenu(0).getFont().getSize());
      var listings = components(ui).filter(CodeView.class::isInstance).map(CodeView.class::cast).toList();
      assertEquals(2, listings.size());
      for(CodeView listing : listings) {
         var code = components(listing).filter(JList.class::isInstance).findFirst().orElseThrow();
         assertEquals(14, code.getFont().getSize());
         if(Ui.class.getResource("/fonts/JetBrainsMono-Regular.ttf") != null)
            assertEquals("JetBrains Mono", code.getFont().getFamily());
         assertEquals(code.getFont().deriveFont(13f), table(ui, "Watch").getFont());
      }
   }

   private static void watches(Workbench ui) {
      JTable watch = table(ui, "Watch");
      assertEquals("Storage", watch.getColumnName(4));
      assertEquals("Scope", watch.getColumnName(5));
      assertTrue(filter(ui, "Locals").isSelected());
      assertTrue(filter(ui, "Parameters").isSelected());
      assertTrue(IntStream.range(0, watch.getRowCount()).noneMatch(i -> "Pinned".equals(watch.getValueAt(i, 5))));
      menu(ui, "Variables");
      JTable variables = table(ui, "Variable");
      visible(ui, variables);
      int row = IntStream.range(0, variables.getRowCount())
            .filter(i -> "count".equals(variables.getValueAt(i, 0))).findFirst().orElseThrow();
      variables.dispatchEvent(click(variables, 5, row * variables.getRowHeight() + 2, 2));
      visible(ui, watch);
      for(int col = 0; col < 3; col++)
         assertEquals(variables.getValueAt(row, col), watch.getValueAt(watch.getSelectedRow(), col));
      menu(ui, "Add watch");
      JTextField input = field(watch);
      input.setText("%PC");
      input.postActionEvent();
      int added = watch.getSelectedRow();
      assertEquals("%PC", watch.getValueAt(added, 0));
      assertEquals("PC", watch.getValueAt(added, 2));
      assertTrue(watch.getValueAt(added, 1).toString().endsWith(Disassembler.hex(ui.state().pc())));
   }

   private static AbstractButton filter(Workbench ui, String name) {
      return components(ui).filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast)
            .filter(b -> name.equals(b.getText())).findFirst().orElseThrow();
   }

   /** Pinned rows come first, even when both automatic groups are visible. */
   static List<String> names(Workbench ui) {
      JTable watch = table(ui, "Watch");
      var names = IntStream.range(0, watch.getRowCount()).mapToObj(i -> watch.getValueAt(i, 0).toString()).toList();
      assertEquals(names.size(), names.stream().distinct().count(), "Duplicate watch in " + names);
      assertEquals(List.of("board[1]", "count"), names.stream().limit(2).toList());
      for(int i = 0; i < 2; i++) assertEquals("Pinned", watch.getValueAt(i, 5));
      return names;
   }

   /** The inline diff() parameters are visible alongside the enclosing legal() frame. */
   static void filters(Workbench ui) {
      menu(ui, "Watches");
      AbstractButton locals = filter(ui, "Locals");
      AbstractButton parameters = filter(ui, "Parameters");
      visible(ui, locals);
      visible(ui, parameters);
      var both = names(ui);
      locals.doClick(0);
      var arguments = names(ui);
      assertFalse(arguments.contains("legal.i"));
      assertTrue(arguments.containsAll(List.of("legal.row", "legal.column", "diff.a", "diff.b")));
      parameters.doClick(0);
      assertEquals(List.of("board[1]", "count"), names(ui));
      locals.doClick(0);
      var variables = names(ui);
      assertEquals(List.of("board[1]", "count", "legal.i"), variables);
      parameters.doClick(0);
      assertEquals(both, names(ui));

      // Pinning a parameter promotes its existing row. Removing the pin restores it.
      JTable watch = table(ui, "Watch");
      JTextField input = field(watch);
      input.setText("legal.column");
      input.postActionEvent();
      assertEquals("legal.column", names(ui).get(2));
      assertEquals("Pinned", watch.getValueAt(2, 5));
      watch.setRowSelectionInterval(2, 2);
      watch.getActionMap().get("remove").actionPerformed(null);
      assertEquals(both, names(ui));
      assertEquals("Parameter", watch.getValueAt(both.indexOf("legal.column"), 5));
   }

   private static void memory(Workbench ui) {
      menu(ui, "Memory map");
      var map = (MemoryMapPanel)components(ui).filter(MemoryMapPanel.class::isInstance).findFirst().orElseThrow();
      visible(ui, map);
      Dimension size = map.getSize();
      map.setSize(map.getPreferredSize());
      var screen = click(map, 125, 48, 1);
      assertTrue(map.getToolTipText(screen).contains("Screen"));
      map.dispatchEvent(screen);
      map.setSize(size);
      JTable bytes = table(ui, "Address");
      visible(ui, bytes);
      assertEquals("$0400", bytes.getValueAt(bytes.getSelectedRow(), 0));
      int pc = ui.state().pc();
      JTextField input = field(bytes);
      input.setText(Disassembler.hex(pc));
      input.postActionEvent();
      assertEquals(pc / 8, bytes.getSelectedRow());
      assertEquals(1 + pc % 8, bytes.getSelectedColumn());
      assertEquals("%02X".formatted(ui.state().memory()[pc]), bytes.getValueAt(pc / 8, 1 + pc % 8));
   }

   private static void settings(Workbench ui, Path path) throws Exception {
      var docks = (Docking)components(ui).filter(Docking.class::isInstance).findFirst().orElseThrow();
      var map = components(ui).filter(MemoryMapPanel.class::isInstance).findFirst().orElseThrow();
      Container home = map.getParent();
      docks.move("Memory map", Docking.Slot.CPU);
      Container moved = map.getParent();
      assertNotSame(home, moved);
      docks.hideView("Output");
      menu(ui, "Light");
      int light = map.getBackground().getRGB();
      AbstractButton locals = filter(ui, "Locals");
      AbstractButton parameters = filter(ui, "Parameters");
      locals.doClick(0);
      parameters.doClick(0);
      choose(ui, "Save settings…", path);

      locals.doClick(0);
      parameters.doClick(0);
      menu(ui, "Dark");
      assertNotEquals(light, map.getBackground().getRGB());
      menu(ui, "Reset layout");
      assertSame(home, map.getParent());
      assertTrue(docks.visible("Output"));
      JTable watch = table(ui, "Watch");
      assertEquals("%PC", watch.getValueAt(1, 0));
      watch.setRowSelectionInterval(1, 1);
      watch.getActionMap().get("remove").actionPerformed(null);
      assertTrue(IntStream.range(0, watch.getRowCount()).noneMatch(i -> "%PC".equals(watch.getValueAt(i, 0))));

      choose(ui, "Load settings…", path);
      assertFalse(locals.isSelected());
      assertFalse(parameters.isSelected());
      assertEquals("%PC", watch.getValueAt(1, 0));
      assertEquals(light, map.getBackground().getRGB());
      assertSame(moved, map.getParent());
      visible(ui, map);
      assertFalse(docks.visible("Output"));
      menu(ui, "Output");
      visible(ui, components(ui).filter(JTextArea.class::isInstance).findFirst().orElseThrow());
   }

   private static JTextField field(JTable table) {
      Container panel = SwingUtilities.getAncestorOfClass(JScrollPane.class, table).getParent();
      return components(panel).filter(JTextField.class::isInstance).map(JTextField.class::cast).findFirst().orElseThrow();
   }

   private static MouseEvent click(Component view, int x, int y, int count) {
      return new MouseEvent(view, MouseEvent.MOUSE_CLICKED, 0, 0, x, y, count, false, MouseEvent.BUTTON1);
   }

   // Offscreen tests have no native window, so check the entire chain of selected cards.
   private static void visible(Workbench ui, Component view) {
      for(Component c = view; c != ui; c = c.getParent()) {
         assertNotNull(c);
         assertTrue(c.isVisible(), c.getClass().getName());
      }
   }
}
