package kickc.ide.machine;

import org.junit.jupiter.api.Test;

import javax.json.Json;
import javax.json.JsonObject;
import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class TestMachineTables {
   @Test
   void retainsTypesAndMissingKeys() throws Exception {
      SwingUtilities.invokeAndWait(() -> {
         JsonObject empty = Json.createObjectBuilder().build();
         assertEquals(empty, values(new MachineTables(empty)));
         var source = Json.createObjectBuilder()
               .add("defines", Json.createObjectBuilder().add("BORDER", 1).add("TITLE", "1").add("FLAG", false))
               .add("zp_reserve", Json.createArrayBuilder().add("0x10..0x20").add(255))
               .build();
         var tables = new MachineTables(source);
         assertEquals(source, values(tables));
         var tabs = new JTabbedPane();
         tables.addTabs(tabs);
         var page = tabs.getComponentAt(1);
         table(page).setRowSelectionInterval(0, 0);
         button(page, "Remove").doClick(0);
         table(page).editCellAt(0, 0);
         assertEquals(255, values(tables).getJsonArray("zp_reserve").getInt(0));
         for(String key : new String[]{"defines", "zp_reserve"}) {
            var invalid = Json.createObjectBuilder().add(key, "INVALID").build();
            var error = assertThrows(IllegalArgumentException.class, () -> new MachineTables(invalid));
            assertTrue(error.getMessage().contains(key));
         }
      });
   }

   @Test
   void addsEditsValidatesAndRemovesEntries() throws Exception {
      SwingUtilities.invokeAndWait(() -> {
         var tables = new MachineTables(Json.createObjectBuilder().build());
         var tabs = new JTabbedPane();
         tables.addTabs(tabs);
         var defines = tabs.getComponentAt(0);
         var page = tabs.getComponentAt(1);
         var macros = table(defines);
         button(defines, "Add").doClick(0);
         ((JTextField)macros.getEditorComponent()).setText("DEBUG");
         assertEquals(1, values(tables).getJsonObject("defines").getInt("DEBUG"));
         macros.setValueAt("hello", 0, 1);
         assertThrows(IllegalArgumentException.class, () -> values(tables));
         macros.setValueAt("Text", 0, 2);
         assertEquals("hello", values(tables).getJsonObject("defines").getString("DEBUG"));
         button(defines, "Add").doClick(0);
         ((JTextField)macros.getEditorComponent()).setText("DEBUG");
         assertThrows(IllegalArgumentException.class, () -> values(tables));
         button(defines, "Remove").doClick(0);
         button(page, "Add").doClick(0);
         ((JTextField)table(page).getEditorComponent()).setText("0xfc..0xff");
         assertEquals("0xfc..0xff", values(tables).getJsonArray("zp_reserve").getString(0));
      });
   }

   private static JsonObject values(MachineTables tables) {
      var result = Json.createObjectBuilder();
      tables.apply(result);
      return result.build();
   }

   private static JTable table(Component panel) {
      return components(panel).filter(JTable.class::isInstance).map(JTable.class::cast).findFirst().orElseThrow();
   }

   private static JButton button(Component panel, String text) {
      return components(panel).filter(c -> c instanceof JButton b && text.equals(b.getText()))
            .map(JButton.class::cast).findFirst().orElseThrow();
   }

   private static Stream<Component> components(Component c) {
      return c instanceof Container p ? Stream.concat(Stream.of(c), Arrays.stream(p.getComponents()).flatMap(TestMachineTables::components))
            : Stream.of(c);
   }
}
