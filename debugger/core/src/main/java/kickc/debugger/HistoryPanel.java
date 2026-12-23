package kickc.debugger;

import kickc.ide.ui.Ui;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.LongConsumer;

import static kickc.ide.ui.Ui.*;

/** Selecting a row previews the old watches. Only Restore changes the machine. */
final class HistoryPanel extends JPanel {
   private List<DebugBackend.Trace> rows = List.of();
   private DebugMap map = DebugMap.empty();
   private final JLabel values = label("Select an instruction to preview watches", DIM);
   private final AbstractTableModel model = new AbstractTableModel() {
      private final String[] names = {"Step", "PC", "C source", "Changes"};
      public int getRowCount() { return rows.size(); }
      public int getColumnCount() { return names.length; }
      public String getColumnName(int col) { return names[col]; }
      public Object getValueAt(int row, int col) {
         var item = rows.get(row);
         var loc = map.source(item.pc());
         return switch(col) {
            case 0 -> item.id();
            case 1 -> Disassembler.hex(item.pc());
            case 2 -> loc == null ? "–" : loc.file().getFileName() + ":" + loc.line();
            default -> item.changes();
         };
      }
   };
   private final JTable table = new JTable(model);
   private final JButton restore;

   HistoryPanel(LongConsumer preview, LongConsumer rewind) {
      super(new BorderLayout());
      style(table);
      table.getColumnModel().getColumn(2).setPreferredWidth(145);
      table.getColumnModel().getColumn(3).setPreferredWidth(190);
      add(scroll(table));
      JPanel bar = new JPanel(new BorderLayout(6, 0));
      restore = button(Ui.action("Restore", null, () -> {
         if(selected() != null) rewind.accept(selected().id());
      }));
      restore.setEnabled(false);
      table.getSelectionModel().addListSelectionListener(e -> {
         if(e.getValueIsAdjusting()) return;
         restore.setEnabled(selected() != null);
         if(selected() != null) preview.accept(selected().id());
      });
      table.addMouseListener(new MouseAdapter() {
         @Override public void mouseClicked(MouseEvent e) {
            if(e.getClickCount() == 2 && table.rowAtPoint(e.getPoint()) >= 0) restore.doClick();
         }
      });
      bar.add(values);
      bar.add(restore, BorderLayout.EAST);
      bar.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 5));
      add(bar, BorderLayout.SOUTH);
   }

   private DebugBackend.Trace selected() {
      int row = table.getSelectedRow();
      return row < 0 || row >= rows.size() ? null : rows.get(row);
   }

   void refresh(List<DebugBackend.Trace> entries, DebugMap map) {
      this.map = map;
      rows = entries;
      model.fireTableDataChanged();
      values.setText(entries.size() + " instructions   ·   Select a row to preview watches");
      values.setToolTipText(null);
   }

   void preview(long id, String text) {
      if(selected() != null && selected().id() == id) {
         values.setText(text);
         values.setToolTipText(text);
      }
   }
}
