package kickc.debugger.c64;

import kickc.ic.C64Pla;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

import static kickc.ide.ui.Ui.*;

/** CPU and VIC address decoders have independent views of the same RAM. */
public final class C64Banks extends JPanel {
   private final JLabel port = label("", MINT);
   private final DefaultTableModel rows = new DefaultTableModel(new String[]{"Address", "Read", "Write"}, 0) {
      @Override public boolean isCellEditable(int row, int column) { return false; }
   };

   public C64Banks() {
      super(new BorderLayout());
      port.setBorder(new EmptyBorder(6, 8, 6, 8));
      onChange(port, () -> port.setFont(MONO.deriveFont(MONO.getSize2D() - 2)));
      add(port, BorderLayout.NORTH);
      JTable table = new JTable(rows);
      style(table);
      add(scroll(table));
      refresh(null);
   }

   public void refresh(C64Snapshot data) {
      rows.setRowCount(0);
      if(data == null) {
         port.setText("Waiting for program");
         return;
      }
      port.setText("$00  $%02X    $01  $%02X    VIC bank %d".formatted(
            data.direction(), data.port(), (data.bank() >>> 14) & 3));
      row("$0000–0001", "CPU port", "CPU port");
      for(var window : data.plaRegions())
         row("$%04X–%04X".formatted(window.first(), window.last()),
               target(window.read(), window), target(window.write(), window));
      int bank = data.bank(), ptr = data.vic(0x18);
      region("VIC bank", bank, 16384);
      region("Screen", bank + ((ptr & 0xf0) << 6), 1024);
      region("Characters", bank + ((ptr & 14) << 10), 2048);
      region("Bitmap", bank + ((ptr & 8) << 10), 8192);
      if(data.vicCharRom()) region("VIC char ROM", bank + 4096, 4096);
   }

   private static String target(C64Pla.Target target, C64Snapshot.PlaRegion window) {
      return switch(target) {
         case BASIC -> "BASIC ROM";
         case KERNAL -> "KERNAL ROM";
         case CHARGEN -> "Character ROM";
         case IO -> "I/O";
         case RAM -> window.first() == window.physical() ? "RAM" :
               "RAM %d  $%04X".formatted(window.physical() >>> 16, window.physical() & 0xffff);
      };
   }

   private void region(String kind, int start, int size) {
      row("$%04X–%04X".formatted(start, start + size - 1), kind, "—");
   }

   private void row(String range, String read, String write) {
      rows.addRow(new Object[]{range, read, write});
   }
}
