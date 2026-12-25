package kickc.debugger.pet;

import kickc.ide.ui.Ui;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/** Swing views refreshed from a detached board snapshot. */
final class PetMonitors {
   private final Grid hardware = new Grid("Device", "Signal", "Value");
   private final Grid banks = new Grid("Address", "Read", "Write");

   JComponent hardware() { return hardware.view; }
   JComponent banks() { return banks.view; }

   void update(PetSnapshot data) {
      hardware.rows.clear();
      banks.rows.clear();
      if(data != null) {
         String cpu = data.waterloo() ? "6809" : "6502";
         hardware.row(cpu, "IRQ", line(data.irq()) + " · " + data.irqCount() + " entries");
         hardware.row(cpu, "IRQ / NMI vectors", word(data.irqVector()) + " / " + word(data.nmiVector()));
         if(data.waterloo()) {
            hardware.row(cpu, "FIRQ vector", word(data.irqHandler()));
            hardware.row("Keyboard", "Row", Integer.toString(data.row()));
         } else {
            hardware.row("KERNAL", "IRQ handler", word(data.irqHandler()));
            hardware.row("Keyboard", "Row / buffered keys", data.row() + " / " + data.queuedKeys());
         }
         pia("PIA 1", data.pia1(), data.pia1Irq());
         pia("PIA 2", data.pia2(), data.pia2Irq());
         hardware.row("VIA", "IRQ / flags / enable", line(data.viaIrq()) + " · " + pair(data.via(13), data.via(14) & 127));
         hardware.row("VIA", "Timer 1 / Timer 2", word(data.via(4) | data.via(5) << 8) + " / "
               + word(data.via(8) | data.via(9) << 8));
         hardware.row("VIA", "Ports A / B", pair(data.via(1), data.via(0)));
         hardware.row("VIA", "ACR / PCR", pair(data.via(11), data.via(12)));
         hardware.row("Display", "Frame / clocks", data.frames() + " / " + data.cyclesPerFrame());
         hardware.row("Display", "Character set", !data.enabled() ? "Blanked" :
               (data.videoStart() & 0x2000) != 0 && data.model() == kickc.runtime.pet.PetModel.SUPERPET ?
                     (data.lowerCase() ? "APL" : "ASCII") : data.lowerCase() ? "Mixed case" : "Graphics");
         if(data.model().crtc()) {
            hardware.row("6845", "Start register", word(data.videoStart()));
            hardware.row("6845", "Lines per character", Integer.toString(data.rasterHeight()));
         }
         for(var bank : data.banks()) {
            String address = word(bank.first());
            if(bank.first() != bank.last()) address += "–" + word(bank.last());
            banks.row(address, bank.read(), bank.write());
         }
      }
      hardware.fireTableDataChanged();
      banks.fireTableDataChanged();
   }

   private void pia(String name, int[] registers, boolean irq) {
      hardware.row(name, "IRQ / CRA / CRB", line(irq) + " · " + pair(registers[1], registers[3]));
      String a = (registers[1] & 4) == 0 ? "DDRA" : "Port A";
      String b = (registers[3] & 4) == 0 ? "DDRB" : "Port B";
      hardware.row(name, a + " / " + b, pair(registers[0], registers[2]));
   }

   private static String line(boolean irq) { return irq ? "Active" : "Idle"; }
   private static String word(int value) { return "$%04X".formatted(value); }
   private static String pair(int a, int b) { return "$%02X / $%02X".formatted(a, b); }

   private static final class Grid extends AbstractTableModel {
      final List<String[]> rows = new ArrayList<>();
      final String[] headers;
      final JScrollPane view;

      Grid(String... headers) {
         this.headers = headers;
         JTable table = new JTable(this);
         Ui.style(table);
         table.getColumnModel().getColumn(0).setPreferredWidth(100);
         table.getColumnModel().getColumn(1).setPreferredWidth(160);
         table.getColumnModel().getColumn(2).setPreferredWidth(170);
         view = Ui.scroll(table);
      }

      void row(String... values) { rows.add(values); }
      @Override public int getRowCount() { return rows.size(); }
      @Override public int getColumnCount() { return headers.length; }
      @Override public String getColumnName(int column) { return headers[column]; }
      @Override public String getValueAt(int row, int column) { return rows.get(row)[column]; }
   }
}
