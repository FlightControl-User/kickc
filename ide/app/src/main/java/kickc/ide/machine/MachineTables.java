package kickc.ide.machine;

import javax.json.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.HashSet;

import static kickc.ide.ui.Ui.*;

/** Project target preprocessor macros and addresses the zero-page allocator must leave free. */
final class MachineTables {
   private static final String NUMBER = "Number", TEXT_VALUE = "Text", BOOLEAN = "Boolean";
   private final JsonObject source;
   private final JTable defines = table("Defines", "Macro", "Value", "Type");
   private final JTable reserved = table("Zero page", "Address or inclusive range");

   /** Keep the original value with its row, even when earlier rows are removed. */
   private record Initial(JsonValue value) {
      @Override public String toString() {
         return value instanceof JsonString s ? s.getString() : value.toString();
      }

      String type() {
         return switch(value.getValueType()) {
            case NUMBER -> NUMBER;
            case STRING -> TEXT_VALUE;
            case FALSE, TRUE -> BOOLEAN;
            default -> value.getValueType().name();
         };
      }
   }

   MachineTables(JsonObject source) {
      this.source = source;
      var types = new JComboBox<>(new String[]{NUMBER, TEXT_VALUE, BOOLEAN});
      defines.getColumnModel().getColumn(2).setCellEditor(new DefaultCellEditor(types));
      if(source.containsKey("defines")) {
         if(!(source.get("defines") instanceof JsonObject macros))
            throw new IllegalArgumentException("Expected a JSON object of macro names and values for defines.");
         macros.forEach((name, value) -> {
            Initial initial = new Initial(value);
            model(defines).addRow(new Object[]{name, initial, initial.type()});
         });
      }
      if(source.containsKey("zp_reserve")) {
         if(!(source.get("zp_reserve") instanceof JsonArray addresses))
            throw new IllegalArgumentException("Expected a JSON array of addresses or ranges for zp_reserve.");
         for(JsonValue value : addresses)
            model(reserved).addRow(new Object[]{new Initial(value)});
      }
   }

   void addTabs(JTabbedPane tabs) {
      tabs.addTab("Defines", panel(defines, "Define macros before compilation. Enter text without quotes.", "", "1", NUMBER));
      tabs.addTab("Zero page", panel(reserved, "Reserve a byte (0x01) or a range (0xfc..0xff) from compiler allocation.", ""));
   }

   private static JTable table(String name, String... columns) {
      JTable table = new JTable(new DefaultTableModel(columns, 0) {
         @Override public void setValueAt(Object value, int row, int column) {
            // Merely visiting a cell must not convert an original numeric address into a string.
            if(getValueAt(row, column) instanceof Initial original && original.toString().equals(value)) return;
            super.setValueAt(value, row, column);
         }
      });
      table.setName(name);
      styleInfo(table);
      table.setPreferredScrollableViewportSize(new Dimension(430, 175));
      table.putClientProperty("terminateEditOnFocusLost", true);
      table.setDefaultEditor(Object.class, valueEditor());
      return table;
   }

   static DefaultCellEditor valueEditor() {
      var input = new JTextField(12);
      input.setToolTipText("Edit value");
      onChange(input, () -> input.setFont(FONT));
      return new DefaultCellEditor(input);
   }

   private static DefaultTableModel model(JTable table) {
      return (DefaultTableModel)table.getModel();
   }

   private static JPanel panel(JTable table, String help, Object... defaults) {
      JPanel panel = new JPanel(new BorderLayout(0, 8));
      panel.setBorder(new EmptyBorder(10, 10, 6, 10));
      panel.add(label(help, DIM), BorderLayout.NORTH);
      panel.add(scroll(table));
      JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
      tools.add(button(action("Add", null, () -> {
         finishEditing(table);
         int row = table.getRowCount();
         model(table).addRow(defaults);
         table.changeSelection(row, 0, false, false);
         if(table.editCellAt(row, 0)) table.getEditorComponent().requestFocusInWindow();
      })));
      Action remove = action("Remove", null, () -> {
         if(table.isEditing()) table.getCellEditor().cancelCellEditing();
         model(table).removeRow(table.getSelectedRow());
      });
      remove.setEnabled(false);
      table.getSelectionModel().addListSelectionListener(e -> remove.setEnabled(table.getSelectedRow() >= 0));
      tools.add(button(remove));
      panel.add(tools, BorderLayout.SOUTH);
      return panel;
   }

   private static void finishEditing(JTable table) {
      if(table.isEditing()) table.getCellEditor().stopCellEditing();
   }

   java.util.List<String> reservedAddresses() {
      finishEditing(reserved);
      var addresses = new java.util.ArrayList<String>();
      for(int row = 0; row < reserved.getRowCount(); row++)
         addresses.add(reserved.getValueAt(row, 0).toString().strip());
      return addresses;
   }

   void apply(JsonObjectBuilder result) {
      finishEditing(defines);
      finishEditing(reserved);
      var macros = Json.createObjectBuilder();
      var names = new HashSet<String>();
      for(int row = 0; row < defines.getRowCount(); row++) {
         String name = defines.getValueAt(row, 0).toString().strip();
         if(name.isEmpty()) throw new IllegalArgumentException("Enter a macro name on row " + (row + 1) + ".");
         if(!names.add(name)) throw new IllegalArgumentException("Duplicate macro " + name + ".");
         macros.add(name, macro(name, defines.getValueAt(row, 1), defines.getValueAt(row, 2).toString()));
      }
      var addresses = Json.createArrayBuilder();
      for(int row = 0; row < reserved.getRowCount(); row++) {
         Object cell = reserved.getValueAt(row, 0);
         if(cell instanceof Initial original) addresses.add(original.value());
         else addresses.add(cell.toString().strip());
      }
      if(source.containsKey("defines") || defines.getRowCount() > 0) result.add("defines", macros);
      if(source.containsKey("zp_reserve") || reserved.getRowCount() > 0) result.add("zp_reserve", addresses);
   }

   private static JsonValue macro(String name, Object cell, String type) {
      if(cell instanceof Initial original && type.equals(original.type())) return original.value();
      String text = cell.toString();
      if(TEXT_VALUE.equals(type)) return Json.createValue(text);
      if(BOOLEAN.equals(type)) {
         if("true".equalsIgnoreCase(text.strip())) return JsonValue.TRUE;
         if("false".equalsIgnoreCase(text.strip())) return JsonValue.FALSE;
         throw new IllegalArgumentException("Enter true or false for " + name + ".");
      }
      try {
         return Json.createValue(new BigDecimal(text.strip()));
      } catch(NumberFormatException ex) {
         throw new IllegalArgumentException("Enter a decimal number for " + name + " or change its type.");
      }
   }
}
