package kickc.ide.machine;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static kickc.ide.ui.Ui.*;

/** A table is a view over the source text. Editing a cell replaces only its attribute. */
final class LinkerTable extends AbstractTableModel {
   private static final String[] SEGMENTS = {"Segment", "Start", "After", "Min", "Max", "Size limit", "Align", "Contains"};
   private static final String[] FIELDS = {"", "start", "startAfter", "min", "max", "size", "align", "segments"};
   private static final String[] OUTPUTS = {"Filename", "Format", "Segments"};
   private static final String[] FILE_FIELDS = {"name", "type", "segments"};

   private final boolean segments;
   private final Supplier<String> start;
   private final Consumer<String> edit;
   private final JTable table;
   private LinkerScript script;
   private List<LinkerScript.Directive> rows = List.of();

   LinkerTable(boolean segments, Supplier<String> start, Consumer<String> edit) {
      this.segments = segments;
      this.start = start;
      this.edit = edit;
      table = new JTable(this);
      table.setName(segments ? "Segments" : "Output files");
      style(table);
      table.putClientProperty("terminateEditOnFocusLost", true);
      table.setDefaultEditor(Object.class, new DefaultCellEditor(field("Edit value", 12)));
      int[] widths = segments ? new int[]{128, 78, 84, 66, 66, 85, 65, 200} : new int[]{190, 110, 390};
      for(int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
      if(!segments) {
         var types = new JComboBox<>(new String[]{"prg", "bin"});
         types.setEditable(true);
         table.getColumnModel().getColumn(1).setCellEditor(new DefaultCellEditor(types));
      }
   }

   JPanel panel(JComponent hint) {
      JPanel view = new JPanel(new BorderLayout(0, 5));
      view.add(scroll(table));
      JPanel tools = new JPanel(new BorderLayout());
      JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
      actions.add(button(action(segments ? "Add segment" : "Add output", null, this::add)));
      Action remove = action("Remove", null, () -> {
         finish();
         int index = table.getSelectedRow();
         if(index >= 0) edit.accept(script.remove(rows.get(index)));
      });
      remove.setEnabled(false);
      table.getSelectionModel().addListSelectionListener(e -> remove.setEnabled(table.getSelectedRow() >= 0));
      actions.add(button(remove));
      tools.add(actions, BorderLayout.WEST);
      tools.add(hint);
      view.add(tools, BorderLayout.SOUTH);
      return view;
   }

   void finish() {
      if(table.isEditing()) table.getCellEditor().stopCellEditing();
   }

   void show(LinkerScript script) {
      this.script = script;
      rows = segments ? script.segments() : script.outputs();
      fireTableDataChanged();
   }

   private void add() {
      finish();
      String name = JOptionPane.showInputDialog(table, segments ? "Segment name" : "Output filename");
      if(name == null) return;
      try {
         edit.accept(segments ? script.addSegment(name.strip()) : script.addOutput(name.strip()));
         int index = rows.size() - 1;
         table.changeSelection(index, 1, false, false);
         table.scrollRectToVisible(table.getCellRect(index, 1, true));
      } catch(IllegalArgumentException ex) {
         invalid(ex);
      }
   }

   @Override public int getRowCount() { return rows.size(); }
   @Override public int getColumnCount() { return segments ? SEGMENTS.length : OUTPUTS.length; }
   @Override public String getColumnName(int col) { return (segments ? SEGMENTS : OUTPUTS)[col]; }
   @Override public boolean isCellEditable(int row, int col) {
      return !segments || col != 0 && (col != 5 || address(rows.get(row)) != null);
   }

   private Integer address(LinkerScript.Directive segment) {
      return LinkerMap.alignedStart(segment, start.get());
   }

   @Override public String getValueAt(int row, int col) {
      var d = rows.get(row);
      if(!segments) return d.get(FILE_FIELDS[col]);
      if(col == 0) return d.name();
      if(col != 5) return d.get(FIELDS[col]);
      Integer from = address(d);
      Integer max = LinkerMap.address(d.get("max"), start.get());
      return from != null && max != null && from <= max ? String.valueOf(max - from + 1) : "";
   }

   @Override public void setValueAt(Object value, int row, int col) {
      String text = value.toString().strip();
      if(!isCellEditable(row, col) || getValueAt(row, col).equals(text)) return;
      var d = rows.get(row);
      String key = (segments ? FIELDS : FILE_FIELDS)[col];
      try {
         if(key.equals("size")) {
            // Kick Assembler uses an inclusive maximum, not a byte count.
            key = "max";
            if(!text.isEmpty()) {
               int from = address(d);
               int bytes = Integer.parseInt(text);
               if(bytes <= 0 || bytes > 65536 - from)
                  throw new IllegalArgumentException("The segment must fit between its start and $ffff.");
               text = "$%04x".formatted(from + bytes - 1);
            }
         }
         edit.accept(script.set(d, key, text));
         if(row < rows.size()) table.changeSelection(row, col, false, false);
      } catch(NumberFormatException ex) {
         invalid(new IllegalArgumentException("Enter a size limit in decimal bytes."));
      } catch(IllegalArgumentException ex) {
         invalid(ex);
      }
   }

   private void invalid(IllegalArgumentException ex) {
      JOptionPane.showMessageDialog(table, ex.getMessage(), "Layout", JOptionPane.WARNING_MESSAGE);
   }
}
