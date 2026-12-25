package kickc.debugger.c64;

import kickc.debugger.DebugBackend;
import kickc.ide.ui.Ui;
import kickc.runtime.c64.C64Audio;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Graphics;
import java.util.ArrayList;
import java.util.List;

/** Dockable inspectors. All register reads are made by the emulation thread at snapshot time. */
public abstract class PalMonitors<T extends PalMonitors.Snapshot> {
   public interface Snapshot extends DebugBackend.Devices {
      int[] samples();
   }

   protected abstract void hardware(T data);
   protected abstract void banks(T data);
   protected abstract void sound(T data);

   protected final Grid hardware = new Grid("Device", "Signal", "Value");
   protected final Grid banks = new Grid("Address", "Read", "Write");
   protected final Grid mixer;
   private final JPanel sound = new JPanel(new BorderLayout());
   private final Scope scope;
   private final C64Audio.Controls playback;
   private final JCheckBox mute = new JCheckBox("Mute");
   private final JSlider volume = new JSlider(0, 100);
   private final JLabel level = Ui.label("", Ui.MINT);

   protected PalMonitors(String chip, C64Audio.Controls playback) {
      mixer = new Grid(chip + " sound", "Register", "Value");
      scope = new Scope(chip);
      this.playback = playback;
      mute.addActionListener(event -> playback.setMuted(mute.isSelected()));
      volume.getAccessibleContext().setAccessibleName("Playback volume");
      volume.addChangeListener(event -> {
         playback.setVolume(volume.getValue());
         level.setText(playback.volume() + "%");
      });
      var controls = new JPanel(new BorderLayout(6, 0));
      controls.setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 9));
      controls.add(mute, BorderLayout.WEST);
      controls.add(volume, BorderLayout.CENTER);
      controls.add(level, BorderLayout.EAST);
      var header = new JPanel(new BorderLayout());
      header.add(controls, BorderLayout.NORTH);
      header.add(scope, BorderLayout.CENTER);
      sound.add(header, BorderLayout.NORTH);
      sound.add(mixer.view, BorderLayout.CENTER);
      update(null);
   }

   public final JComponent hardware() { return hardware.view; }
   public final JComponent banks() { return banks.view; }
   public final JComponent sound() { return sound; }

   public final void update(T data) {
      hardware.rows.clear();
      banks.rows.clear();
      mixer.rows.clear();
      mute.setSelected(playback.muted());
      volume.setValue(playback.volume());
      level.setText(playback.error() == null ? playback.volume() + "%" : "Audio unavailable");
      level.setToolTipText(playback.error());
      scope.samples = data == null ? new int[0] : data.samples();
      scope.repaint();
      if(data != null) {
         hardware(data);
         banks(data);
         sound(data);
      }
      hardware.fireTableDataChanged();
      banks.fireTableDataChanged();
      mixer.fireTableDataChanged();
   }

   protected static String word(int value) { return "$%04X".formatted(value); }
   protected static String pair(int a, int b) { return "$%02X / $%02X".formatted(a, b); }

   /** Host volume and mute leave the sampled chip signal unchanged. */
   private static final class Scope extends JPanel {
      private int[] samples = {};

      Scope(String chip) {
         setPreferredSize(new Dimension(320, 80));
         setBackground(Ui.BG);
         setToolTipText(chip + " output before playback volume and mute");
      }

      @Override protected void paintComponent(Graphics g) {
         super.paintComponent(g);
         int mid = getHeight() / 2;
         g.setColor(Ui.EDGE);
         g.drawLine(0, mid, getWidth(), mid);
         g.setColor(Ui.MINT);
         for(int i = 1; i < samples.length; i++) {
            g.drawLine((i - 1) * (getWidth() - 1) / (samples.length - 1), mid - samples[i - 1] * mid / 32768,
                  i * (getWidth() - 1) / (samples.length - 1), mid - samples[i] * mid / 32768);
         }
      }
   }

   protected static final class Grid extends AbstractTableModel {
      final List<String[]> rows = new ArrayList<>();
      final String[] headers;
      final JScrollPane view;

      Grid(String... headers) {
         this.headers = headers;
         JTable table = new JTable(this);
         Ui.style(table);
         table.getColumnModel().getColumn(0).setPreferredWidth(112);
         table.getColumnModel().getColumn(1).setPreferredWidth(164);
         table.getColumnModel().getColumn(2).setPreferredWidth(180);
         view = Ui.scroll(table);
      }

      public void row(String... values) { rows.add(values); }
      @Override public int getRowCount() { return rows.size(); }
      @Override public int getColumnCount() { return headers.length; }
      @Override public String getColumnName(int column) { return headers[column]; }
      @Override public String getValueAt(int row, int column) { return rows.get(row)[column]; }
   }
}
