package dk.camelot64.kickciq;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

import static dk.camelot64.kickciq.Ui.*;

/** CPU and VIC address decoders have independent views of the same RAM. */
final class C64Banks extends JPanel {
   private final JLabel port = label("", MINT);
   private final DefaultTableModel rows = new DefaultTableModel(new String[]{"Address", "Read", "Write"}, 0) {
      @Override public boolean isCellEditable(int row, int column) { return false; }
   };

   C64Banks() {
      super(new BorderLayout());
      port.setBorder(new EmptyBorder(6, 8, 6, 8));
      port.setFont(MONO.deriveFont(12f));
      add(port, BorderLayout.NORTH);
      JTable table = new JTable(rows);
      style(table);
      add(scroll(table));
      refresh(null);
   }

   void refresh(C64Snapshot data) {
      rows.setRowCount(0);
      if(data == null) {
         port.setText("Waiting for program");
         return;
      }
      int p = data.port();
      port.setText("$00  $%02X    $01  $%02X    VIC bank %d".formatted(data.direction(), p, data.bank() >>> 14));
      boolean io = (p & 3) != 0 && (p & 4) != 0;
      row("$A000–BFFF", (p & 3) == 3 ? "BASIC ROM" : "RAM", "RAM");
      row("$D000–DFFF", (p & 3) == 0 ? "RAM" : io ? "I/O" : "Character ROM", io ? "I/O" : "RAM");
      row("$E000–FFFF", (p & 2) != 0 ? "KERNAL ROM" : "RAM", "RAM");
      int bank = data.bank(), ptr = data.vic(0x18);
      region("VIC bank", bank, 16384);
      region("Screen", bank + ((ptr & 0xf0) << 6), 1024);
      region("Characters", bank + ((ptr & 14) << 10), 2048);
      region("Bitmap", bank + ((ptr & 8) << 10), 8192);
      if((bank & 0x4000) == 0) region("VIC char ROM", bank + 4096, 4096);
   }

   private void region(String kind, int start, int size) {
      row("$%04X–%04X".formatted(start, start + size - 1), kind, "—");
   }

   private void row(String range, String read, String write) {
      rows.addRow(new Object[]{range, read, write});
   }
}
