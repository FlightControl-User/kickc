package kickc.debugger.c64;

import kickc.ide.ui.Ui;

import kickc.runtime.c64.C64Audio;
import kickc.ic.C64Sid;
import kickc.ic.C64VicII;

import javax.swing.*;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.util.Locale;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.function.IntUnaryOperator;

import static kickc.ide.ui.Ui.*;

/** Separate dockable views. Painters only see data detached from the emulation thread. */
final class C64Monitors {
   private final Scope scope = new Scope();
   private final Grid voices = new Grid(9, "SID 6581", "Voice 1", "Voice 2", "Voice 3");
   private final Grid mixer = new Grid(1, "Volume", "Filter", "Cutoff", "Resonance");
   private final Grid cpu;
   private final Grid sources = new Grid(3, "Source", "Pending", "Enabled");
   private final Grid timers = new Grid(4, "Timer", "Counter", "Mode", "Clock", "Control");
   private final Raster raster = new Raster();
   private final PlaybackBar playback;
   private final JPanel sound = new JPanel(new BorderLayout());
   private final JComponent interrupts;

   C64Monitors(C64Audio.Controls controls) {
      this(controls, "6510");
   }

   C64Monitors(C64Audio.Controls controls, String processor) {
      cpu = new Grid(2, processor, "Line", "Vector", "CPU mask", "KERNAL", "Entries");
      interrupts = view(cpu, raster, sources, timers);
      playback = new PlaybackBar(controls);
      sound.add(playback, BorderLayout.NORTH);
      sound.add(view(scope, voices, mixer), BorderLayout.CENTER);
      cpu.widths(50, 82, 69, 84, 75, 88);
      sources.widths(94, 177, 177);
      timers.widths(85, 77, 116, 95, 75);
      update(null);
   }

   JComponent sound() { return sound; }
   JComponent interrupts() { return interrupts; }

   private static JComponent view(JComponent... parts) {
      Box rows = Box.createVerticalBox();
      for(JComponent part : parts) {
         if(part instanceof Grid grid)
            rows.add(grid.getTableHeader());
         rows.add(part);
      }
      JPanel page = new JPanel(new BorderLayout());
      page.setBackground(BG);
      page.add(rows, BorderLayout.NORTH);
      return scroll(page);
   }

   void update(C64Snapshot data) {
      playback.refresh();
      scope.update(data == null ? new int[0] : data.samples());
      raster.data = data;
      raster.setToolTipText(data == null ? null : "Machine cycles   " + data.cycles());
      raster.repaint();
      if(data == null) {
         for(Grid grid : new Grid[]{voices, mixer, cpu, sources, timers})
            for(int r = 0; r < grid.getRowCount(); r++)
               for(int c = 0; c < grid.getColumnCount(); c++)
                  grid.put(r, c, null);
         return;
      }
      updateSound(data);
      updateInterrupts(data);
   }

   private static String bits(int value, String... names) {
      StringJoiner text = new StringJoiner(" ").setEmptyValue("—");
      for(int bit = 0; bit < names.length; bit++)
         if((value & (1 << bit)) != 0) text.add(names[bit]);
      return text.toString();
   }

   private void updateSound(C64Snapshot data) {
      int mode = data.sid(0x18), routing = data.sid(0x17);
      int cutoff = (data.sid(0x16) << 3) | (data.sid(0x15) & 7);
      mixer.row(0, (mode & 15) + " / 15", bits(mode >> 4, "LP", "BP", "HP"),
            "$%03X".formatted(cutoff), (routing >> 4) + " / 15");
      String[] fields = {"Envelope", "Waveform", "Frequency", "Pulse width", "ADSR", "Gate", "Control", "Oscillator", "Output"};
      for(int i = 0; i < fields.length; i++) voices.put(i, 0, fields[i]);
      for(int voice = 0; voice < 3; voice++) {
         int base = voice * 7, column = voice + 1;
         int freq = data.sid(base) | (data.sid(base + 1) << 8);
         int width = data.sid(base + 2) | ((data.sid(base + 3) & 15) << 8);
         int control = data.sid(base + 4), ad = data.sid(base + 5), sr = data.sid(base + 6);
         voices.put(0, column, data.envelope(voice));
         voices.put(1, column, bits(control >> 4, "Tri", "Saw", "Pulse", "Noise"));
         String hz = String.format(Locale.ROOT, "%.2f Hz", freq * (C64Sid.CLOCK_HZ / 16777216.0));
         voices.put(2, column, new Reading(hz, "$%04X  Frequency  $%04X".formatted(0xd400 + base, freq), TEXT));
         voices.put(3, column, "$%03X".formatted(width));
         voices.put(4, column, "%d %d %d %d".formatted(ad >> 4, ad & 15, sr >> 4, sr & 15));
         boolean gate = (control & 1) != 0;
         voices.put(5, column, new Reading(gate ? "Open" : "Closed", "$%04X  Control  $%02X".formatted(0xd404 + base, control),
               gate ? MINT : DIM));
         voices.put(6, column, bits(control >> 1, "Sync", "Ring", "Test"));
         voices.put(7, column, "$%03X".formatted(data.oscillator(voice)));
         boolean filter = (routing & (1 << voice)) != 0;
         voices.put(8, column, filter ? "Filter" : voice == 2 && (mode & 128) != 0 ? "Muted" : "Direct");
      }
   }

   private void updateInterrupts(C64Snapshot data) {
      cpu.row(0, "IRQ", line(data.irq()), "$%04X".formatted(data.irqVector()),
            (data.flags() & 4) != 0 ? "Masked" : "Enabled",
            new Reading("$%04X".formatted(data.irqHandler()), "KERNAL IRQ vector at $0314", TEXT), data.irqCount());
      cpu.row(1, "NMI", line(data.nmi()), "$%04X".formatted(data.nmiVector()), "—",
            new Reading("$%04X".formatted(data.nmiHandler()), "KERNAL NMI vector at $0318", TEXT), data.nmiCount());
      String[] vic = {"Raster", "Spr/BG", "Spr/Spr", "Pen"};
      String[] cia = {"TA", "TB", "TOD", "SDR", "FLAG"};
      source(0, "VIC-II", 0xd019, data.vic(0x19), data.vic(0x1a) & 15, vic);
      source(1, "CIA 1", 0xdc0d, data.cia1(13), data.mask1(), cia);
      source(2, "CIA 2", 0xdd0d, data.cia2(13), data.mask2(), cia);
      timerPair(0, data::cia1);
      timerPair(2, data::cia2);
   }

   private static Reading line(boolean active) {
      return new Reading(active ? "Asserted" : "Idle", active ? "Low" : "High", active ? GOLD : DIM);
   }

   private void source(int row, String name, int register, int flags, int mask, String[] names) {
      String active = bits(flags, names), enabled = bits(mask, names);
      sources.row(row, new Reading(name, "$%04X".formatted(register), BLUE),
            new Reading("$%02X ".formatted(flags) + active, active, (flags & 128) != 0 ? GOLD : DIM),
            "$%02X ".formatted(mask) + enabled);
   }

   private void timerPair(int row, IntUnaryOperator cia) {
      for(int timer = 0; timer < 2; timer++) {
         int reg = 4 + timer * 2;
         int counter = cia.applyAsInt(reg) | (cia.applyAsInt(reg + 1) << 8);
         int control = cia.applyAsInt(14 + timer);
         String mode = (control & 1) == 0 ? "Stopped" : (control & 8) != 0 ? "One-shot" : "Continuous";
         String clock = switch((control >> 5) & (timer == 0 ? 1 : 3)) {
            case 0 -> "Phi2";
            case 1 -> "CNT";
            case 2 -> "Timer A";
            default -> "TA + CNT";
         };
         String name = (row == 0 ? "CIA 1 " : "CIA 2 ") + (timer == 0 ? "A" : "B");
         timers.row(row + timer, name, "$%04X".formatted(counter), mode, clock, "$%02X".formatted(control));
      }
   }

   private record Reading(String text, String hint, Color color) {
      @Override public String toString() { return text; }
   }

   private static final class Grid extends JTable {
      Grid(int rows, String... headers) {
         super(new Object[rows][headers.length], headers);
         Ui.style(this);
         onChange(this, () -> {
            setFont(MONO.deriveFont(MONO.getSize2D() - 2));
            FontMetrics metrics = getFontMetrics(getFont());
            setRowHeight(Math.max(22, metrics.getHeight() + 5));
            setPreferredSize(new Dimension(Math.max(448, 64 * metrics.charWidth('0')), rows * getRowHeight()));
         });
      }

      @Override public boolean isCellEditable(int row, int col) { return false; }

      void widths(int... widths) {
         for(int i = 0; i < widths.length; i++) getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
      }

      void row(int row, Object... values) {
         for(int col = 0; col < values.length; col++) put(row, col, values[col]);
      }

      void put(int row, int col, Object value) {
         if(!Objects.equals(value, getValueAt(row, col))) setValueAt(value, row, col);
      }

      @Override public Component prepareRenderer(TableCellRenderer renderer, int row, int col) {
         JComponent component = (JComponent) super.prepareRenderer(renderer, row, col);
         if(getValueAt(row, col) instanceof Reading reading) {
            component.setForeground(reading.color());
            component.setToolTipText(reading.hint());
         }
         return component;
      }

      @Override protected void paintComponent(Graphics g) {
         super.paintComponent(g);
         // The envelope row holds unsigned eight-bit DAC levels.
         for(int col = 1; col < getColumnCount(); col++) {
            if(!(getValueAt(0, col) instanceof Integer level)) continue;
            Rectangle cell = getCellRect(0, col, true);
            int x = 16 + getFontMetrics(getFont()).stringWidth("255");
            int y = cell.y + (cell.height - 5) / 2;
            int width = Math.max(0, cell.width - x - 9);
            g.setColor(EDGE);
            g.fillRect(cell.x + x, y, width, 5);
            g.setColor(MINT);
            g.fillRect(cell.x + x, y, width * level / 255, 5);
         }
      }
   }

   /** Host volume stays separate from the SID volume register and the raw trace. */
   private static final class PlaybackBar extends JPanel {
      private final C64Audio.Controls controls;
      private final JButton mute;
      private final JSlider volume = new JSlider(0, 100, 100);
      private final JLabel level = label("100%", MINT);
      private final JLabel warning = label("Audio unavailable", GOLD);

      PlaybackBar(C64Audio.Controls controls) {
         super(new BorderLayout(8, 2));
         this.controls = controls;
         setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 9));
         mute = button(Ui.action("Unmute", null, () -> {
            controls.setMuted(!controls.muted());
            refresh();
         }));
         mute.setFocusable(true);
         JLabel caption = label("Volume", TEXT);
         caption.setLabelFor(volume);
         volume.setOpaque(false);
         volume.setToolTipText("Playback volume only. The SID registers and waveform stay unchanged.");
         volume.getAccessibleContext().setAccessibleName("Playback volume");
         volume.addChangeListener(e -> {
            if(volume.getValue() != controls.volume()) controls.setVolume(volume.getValue());
            level.setText(volume.getValue() + "%");
         });
         level.setHorizontalAlignment(SwingConstants.RIGHT);
         onChange(this, () -> {
            FontMetrics metrics = getFontMetrics(FONT);
            level.setPreferredSize(new Dimension(metrics.stringWidth("100%"), metrics.getHeight()));
            Insets insets = mute.getInsets();
            mute.setPreferredSize(new Dimension(metrics.stringWidth("Unmute") + insets.left + insets.right,
                  metrics.getHeight() + insets.top + insets.bottom));
         });
         JPanel left = new JPanel(new BorderLayout(8, 0));
         left.add(mute, BorderLayout.WEST);
         left.add(caption, BorderLayout.CENTER);
         add(left, BorderLayout.WEST);
         add(volume, BorderLayout.CENTER);
         add(level, BorderLayout.EAST);
         add(warning, BorderLayout.SOUTH);
      }

      void refresh() {
         boolean muted = controls.muted();
         mute.setText(muted ? "Unmute" : "Mute");
         mute.setToolTipText(muted ? "Unmute SID playback" : "Mute SID playback");
         mute.putClientProperty("primary", muted ? true : null);
         level.setForeground(muted ? DIM : MINT);
         volume.setValue(controls.volume());
         String error = controls.error();
         warning.setToolTipText(error);
         warning.setVisible(error != null);
      }
   }

   private static final class Scope extends JPanel {
      private int[] samples = {};
      private String caption;

      Scope() {
         onChange(this, () -> setPreferredSize(new Dimension(
               Math.max(448, getFontMetrics(FONT).stringWidth("Mono   44.1 kHz     12345 samples   123.4 ms     Peak 32768") + 20), 98)));
         setBackground(BG);
         setToolTipText("");
      }

      void update(int[] samples) {
         this.samples = samples;
         int peak = 0;
         for(int value : samples) peak = Math.max(peak, Math.abs(value));
         caption = String.format(Locale.ROOT, "Mono   %.1f kHz     %d samples   %.1f ms     Peak %d",
               C64Sid.SAMPLE_RATE / 1000.0, samples.length, samples.length * 1000.0 / C64Sid.SAMPLE_RATE, peak);
         repaint();
      }

      @Override public String getToolTipText(MouseEvent e) {
         int width = getWidth() - 20;
         if(samples.length == 0 || e.getX() < 10 || e.getX() > width + 10 || width <= 0) return null;
         int sample = (int) Math.round((samples.length - 1.0) * (e.getX() - 10) / width);
         return "Sample " + sample + "   " + samples[sample];
      }

      @Override protected void paintComponent(Graphics graphics) {
         super.paintComponent(graphics);
         Graphics2D g = (Graphics2D) graphics.create();
         textAntialiasing(g);
         g.setColor(DIM);
         g.setFont(FONT);
         g.drawString(caption, 9, 4 + g.getFontMetrics().getAscent());
         int width = getWidth() - 20, top = 9 + g.getFontMetrics().getHeight(), bottom = getHeight() - 8;
         g.setColor(EDGE);
         for(int x = 0; x <= 8; x++) g.drawLine(10 + width * x / 8, top, 10 + width * x / 8, bottom);
         for(int y = 0; y <= 4; y++) g.drawLine(10, top + (bottom - top) * y / 4, width + 10, top + (bottom - top) * y / 4);
         g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
         g.setColor(MINT);
         Path2D trace = new Path2D.Float();
         for(int i = 0; i < samples.length; i++) {
            double x = 10 + (double) i * width / Math.max(1, samples.length - 1);
            double y = top + (32768 - samples[i]) * (bottom - top) / 65536.0;
            if(i == 0) trace.moveTo(x, y);
            else trace.lineTo(x, y);
         }
         if(samples.length == 1) trace.lineTo(11, trace.getCurrentPoint().getY());
         g.draw(trace);
         g.dispose();
      }
   }

   private static final class Raster extends JPanel {
      C64Snapshot data;

      Raster() {
         setBackground(BG);
         onChange(this, () -> setPreferredSize(new Dimension(
               Math.max(448, getFontMetrics(FONT).stringWidth("Raster 311   Cycle 63    Compare 511    Frame 12345678") + 20),
               getFontMetrics(FONT).getHeight() + 31)));
      }

      @Override protected void paintComponent(Graphics graphics) {
         super.paintComponent(graphics);
         if(data == null) return;
         Graphics2D g = (Graphics2D) graphics.create();
         textAntialiasing(g);
         g.setFont(FONT);
         FontMetrics metrics = g.getFontMetrics();
         int y = 6 + metrics.getAscent(), bar = 14 + metrics.getHeight();
         int x = 9 + metrics.stringWidth("Raster 311   Cycle 63    ");
         g.setColor(MINT);
         g.drawString("Raster " + data.raster() + "   Cycle " + data.cycle(), 9, y);
         g.setColor(GOLD);
         g.drawString("Compare " + data.rasterCompare(), x, y);
         g.setColor(DIM);
         g.drawString("Frame " + data.frames(), x + metrics.stringWidth("Compare 511    "), y);
         int width = getWidth() - 20;
         g.setColor(EDGE);
         g.fillRect(10, bar, width, 5);
         g.setColor(MINT);
         g.fillRect(10, bar, 1 + (width - 1) * data.raster() / (C64VicII.LINES_PER_FRAME - 1), 5);
         if(data.rasterCompare() < C64VicII.LINES_PER_FRAME) {
            g.setColor(GOLD);
            int marker = 10 + (width - 1) * data.rasterCompare() / (C64VicII.LINES_PER_FRAME - 1);
            g.fillRect(marker - 1, bar - 4, 3, 13);
         }
         g.dispose();
      }
   }
}
