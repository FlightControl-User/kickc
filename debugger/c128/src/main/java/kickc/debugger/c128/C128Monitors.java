package kickc.debugger.c128;

import kickc.debugger.c64.C64Banks;
import kickc.ic.C128Mmu;
import kickc.ide.ui.ToolRow;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

import static kickc.ide.ui.Ui.*;

/** Native memory and RGBI views. All navigation stays within the detached snapshot. */
final class C128Monitors {
   private static final String[] MMU = {
         "Configuration", "Preset 1", "Preset 2", "Preset 3", "Preset 4", "Mode", "RAM configuration",
         "Zero page", "Zero page bank", "Stack page", "Stack bank", "Version"
   };
   private static final String[] VDC = {
         "Horizontal total", "Columns", "Horizontal sync", "Sync widths", "Vertical total", "Vertical adjust",
         "Rows", "Vertical sync", "Interlace", "Character height", "Cursor mode / start", "Cursor end",
         "Screen high", "Screen low", "Cursor high", "Cursor low", "Light pen row", "Light pen column",
         "Update high", "Update low", "Attributes high", "Attributes low", "Character width", "Visible lines",
         "Vertical scroll / copy", "Horizontal scroll / mode", "Colors", "Row increment", "Font / RAM type",
         "Underline", "Block count", "Data", "Source high", "Source low", "Blanking start", "Blanking end",
         "DRAM refresh"
   };

   private final Grid map = new Grid("Address", "Read", "Write", "First byte");
   private final C64Banks c64 = new C64Banks();
   private final Grid ports = new Grid("Port", "IN", "OUT", "First byte");
   private final Grid mmu = new Grid("MMU", "Hex", "Register");
   private final Grid display = new Grid("VDC", "Value", "Source");
   private final Grid registers = new Grid("Index", "Hex", "Register");
   private final Memory bank0 = new Memory("Bank 0");
   private final Memory bank1 = new Memory("Bank 1");
   private final Memory vram = new Memory("VRAM");
   private final JLabel cpu = label("", MINT), vic = label("", BLUE);
   private final JLabel port = label("", MINT);
   private final JLabel mode = label("", MINT), transfer = label("", DIM);
   private final JTabbedPane banks = new JTabbedPane(), video = new JTabbedPane();
   private final JPanel io = new JPanel(new BorderLayout());
   private final JPanel bankView = view(cpu, vic, banks), vdcView = view(mode, transfer, video);
   private C128Snapshot snapshot;

   C128Monitors() {
      banks.addTab("CPU map", map.view);
      banks.addTab("MMU", mmu.view);
      banks.addTab("Bank 0", bank0.view);
      banks.addTab("Bank 1", bank1.view);
      var summary = new ToolRow(10, 6);
      summary.add(port);
      io.add(summary, BorderLayout.NORTH);
      io.add(ports.view);
      banks.addTab("Z80 ports", io);
      video.addTab("Display", display.view);
      video.addTab("Registers", registers.view);
      video.addTab("VRAM", vram.view);
      jump("Screen", s -> s.vdcAddress(12));
      jump("Attributes", s -> s.vdcAddress(20));
      jump("Font", C128Snapshot::fontAddress);
      jump("Update", s -> s.vdcAddress(18));
      update(null);
   }

   private static JPanel view(JLabel first, JLabel second, JTabbedPane tabs) {
      var panel = new JPanel(new BorderLayout());
      var summary = new ToolRow(10, 6);
      summary.add(first);
      summary.add(second);
      panel.add(summary, BorderLayout.NORTH);
      panel.add(tabs);
      return panel;
   }

   private void jump(String name, ToIntFunction<C128Snapshot> address) {
      vram.tools.add(button(action(name, null, () -> {
         if(snapshot != null) vram.go(address.applyAsInt(snapshot) & 0x3fff);
      })));
   }

   JComponent banks() { return bankView; }
   JComponent vdc() { return vdcView; }

   void update(C128Snapshot data) {
      boolean compatibility = data != null && data.c64Mode();
      boolean usePla = compatibility && !data.z80Active();
      if(compatibility != (snapshot != null && snapshot.c64Mode()))
         banks.setTitleAt(1, compatibility ? "MMU (hidden)" : "MMU");
      if(usePla != (banks.getComponentAt(0) == c64)) {
         banks.setComponentAt(0, usePla ? c64 : map.view);
         banks.setTitleAt(0, usePla ? "C64 map" : "CPU map");
         int portTab = banks.indexOfComponent(io);
         if(usePla && banks.getSelectedIndex() == portTab) banks.setSelectedIndex(0);
         banks.setEnabledAt(portTab, !usePla);
      }
      snapshot = data;
      c64.refresh(usePla ? data.pal() : null);
      var grids = List.of(map, ports, mmu, display, registers);
      for(var grid : grids) grid.rows.clear();
      if(data == null) {
         cpu.setText("Waiting for program");
         port.setText("");
         mode.setText("Waiting for program");
         vic.setText("");
         transfer.setText("");
      } else {
         updateBanks(data);
         updateVideo(data);
      }
      for(var grid : grids) grid.fireTableDataChanged();
      bank0.update(data == null ? null : data.bank0());
      bank1.update(data == null ? null : data.bank1());
      vram.update(data == null ? null : data.vram());
   }

   private void updateBanks(C128Snapshot data) {
      int[] m = data.mmu();
      for(int i = 0; i < MMU.length; i++) mmu.row(word(0xd500 + i), hex(m[i]), MMU[i]);
      if(data.c64Mode() && !data.z80Active()) {
         cpu.setText("8502   C64 mode");
         vic.setText("VIC RAM bank " + data.vicBank());
         port.setText("");
         return;
      }
      String active = data.z80Active() ? (data.z80().halted() ? "Z80   HALT" : "Z80")
            : "8502   %d MHz".formatted(1 + (data.pal().vic()[0x30] & 1));
      if(data.c64Mode()) active += "   C64 mode";
      cpu.setText("%s   CR $%02X   Bank %d".formatted(active, m[0], m[0] >> 6 & 1));
      vic.setText("VIC bank %d   $%04X".formatted(data.vicBank(), data.pal().bank() & 0xffff));
      if(!data.z80Active()) map.row("$0000–0001", "8502 port", "8502 port", hex(data.pal().direction()));
      regions(map, data.regions());
      port.setText("BC %s    IN (C) %s".formatted(word(data.z80().bc()), hex(data.portBC())));
      regions(ports, data.ports());
   }

   private static void regions(Grid grid, List<C128Snapshot.Region> regions) {
      for(var region : regions)
         grid.row("$%04X–%04X".formatted(region.first(), region.last()),
               target(region.read(), region.source(), region.first()),
               target(region.write(), region.physical(), region.first()), hex(region.firstByte()));
   }

   private static String target(C128Mmu.Target target, int address, int cpuAddress) {
      return switch(target) {
         case RAM -> "RAM %d  $%04X".formatted(address >>> 16, address & 0xffff);
         case IO -> address == cpuAddress ? "I/O" : "I/O " + word(address);
         case KERNAL -> address == cpuAddress ? "KERNAL" : "BIOS " + word(address);
         case INTERNAL, EXTERNAL -> target.name() + " ROM";
         default -> target.name();
      };
   }

   private void updateVideo(C128Snapshot data) {
      int[] v = data.vdc();
      boolean ready = (data.status() & 128) != 0;
      mode.setText("8563   %s   %d × %d cells".formatted((v[25] & 128) == 0 ? "Text" : "Bitmap", v[1], v[6]));
      transfer.setText((ready ? "Ready" : "Busy") + "   Frame " + data.vdcFrames());
      transfer.setForeground(ready ? DIM : GOLD);
      display.row("Status", hex(data.status()), "$D600");
      display.row("Raster", (data.status() & 32) == 0 ? "Display" : "Vertical blank", "$D600");
      display.row("Screen", word(data.vdcAddress(12)), "R12 / R13");
      display.row("Stride", (v[1] + v[27]) + " bytes", "R1 + R27");
      display.row("Attributes", (v[25] & 64) == 0 ? "Disabled" : word(data.vdcAddress(20)), "R20 / R21");
      display.row("Font", word(data.fontAddress()), "R28");
      display.row("Cursor", word(data.vdcAddress(14)), "R14 / R15");
      display.row("Update", word(data.vdcAddress(18)), "R18 / R19");
      display.row("Copy source", word(data.vdcAddress(32)), "R32 / R33");
      display.row("Block mode", (v[24] & 128) == 0 ? "Fill" : "Copy", "R24");
      if(!data.z80Active() && !data.c64Mode())
         display.row("Editor", data.editor80() ? "80 columns" : "40 columns", "$00D7");
      display.row("Display key", (data.mmu()[5] & 128) == 0 ? "80 columns" : "40 columns",
            data.c64Mode() ? "Hidden MMU" : "$D505");
      for(int i = 0; i < VDC.length; i++) registers.row("R" + i, hex(v[i]), VDC[i]);
   }

   private static String word(int value) { return "$%04X".formatted(value); }
   private static String hex(int value) { return "$%02X".formatted(value); }

   private static final class Grid extends AbstractTableModel {
      final List<String[]> rows = new ArrayList<>();
      final String[] headers;
      final JScrollPane view;

      Grid(String... headers) {
         this.headers = headers;
         JTable table = new JTable(this);
         style(table);
         if(headers.length == 4) {
            table.getColumnModel().getColumn(0).setPreferredWidth(110);
            table.getColumnModel().getColumn(1).setPreferredWidth(120);
         }
         table.getColumnModel().getColumn(2).setPreferredWidth(120);
         view = scroll(table);
      }

      void row(String... values) { rows.add(values); }
      @Override public int getRowCount() { return rows.size(); }
      @Override public int getColumnCount() { return headers.length; }
      @Override public String getColumnName(int column) { return headers[column]; }
      @Override public String getValueAt(int row, int column) { return rows.get(row)[column]; }
   }

   /** Resolve only visible cells, keeping the current byte selected across stops. */
   private static final class Memory extends AbstractTableModel {
      final JPanel view = new JPanel(new BorderLayout());
      final ToolRow tools = new ToolRow(4, 4);
      private final JTextField address = field("Address in hex", 6);
      private final JTable bytes;
      private final String name;
      private byte[] memory;

      Memory(String name) {
         this.name = name;
         bytes = new JTable(this);
         style(bytes);
         bytes.setCellSelectionEnabled(true);
         bytes.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
         onChange(bytes, () -> {
            int digit = bytes.getFontMetrics(bytes.getFont()).charWidth('0');
            for(int col = 0; col <= 8; col++)
               bytes.getColumnModel().getColumn(col).setPreferredWidth(
                     col == 0 ? Math.max(75, 5 * digit + 16) : Math.max(38, 2 * digit + 16));
         });
         address.setText("$0000");
         address.getAccessibleContext().setAccessibleName(name + " address");
         address.addActionListener(e -> {
            if(memory == null) return;
            try {
               int value = Integer.parseInt(address.getText().strip().replaceFirst("^(?:[$]|0[xX])", ""), 16);
               if(value >= 0 && value < memory.length) {
                  go(value);
                  return;
               }
            } catch(NumberFormatException ignored) { }
            address.setForeground(RED);
            address.setToolTipText("Enter $0000 through " + word(memory.length - 1));
            address.selectAll();
         });
         tools.add(address);
         tools.add(button(action("Go", null, address::postActionEvent)));
         view.add(tools, BorderLayout.NORTH);
         view.add(scroll(bytes));
      }

      void update(byte[] data) {
         boolean resized = memory == null || data == null;
         memory = data;
         if(resized) fireTableDataChanged();
         else fireTableRowsUpdated(0, getRowCount() - 1);
      }

      void go(int value) {
         address.setForeground(TEXT);
         address.setToolTipText("Address in hex");
         address.setText(word(value));
         int row = value / 8, column = 1 + value % 8;
         bytes.changeSelection(row, column, false, false);
         bytes.scrollRectToVisible(bytes.getCellRect(row, column, true));
      }

      @Override public int getRowCount() { return memory == null ? 0 : memory.length / 8; }
      @Override public int getColumnCount() { return 9; }
      @Override public String getColumnName(int column) { return column == 0 ? name : "+" + (column - 1); }
      @Override public String getValueAt(int row, int column) {
         return column == 0 ? word(row * 8) : "%02X".formatted(memory[row * 8 + column - 1]);
      }
   }
}
