package kickc.debugger.c64;

import kickc.ic.C64Palette;
import kickc.ide.ui.ToolRow;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

import static kickc.debugger.c64.C64GraphicsData.View;
import static kickc.ide.ui.Ui.*;

/** Three independent dockable views of a single stopped VIC-II state. */
final class C64Graphics {
   private C64GraphicsData data;
   private final Sprites sprites = new Sprites();
   private final Patterns bitmap = new Patterns(true);
   private final Patterns characters = new Patterns(false);

   JComponent sprites() { return sprites.panel; }
   JComponent bitmap() { return bitmap; }
   JComponent characters() { return characters; }

   void update(C64Snapshot snapshot) {
      data = snapshot == null ? null : new C64GraphicsData(snapshot);
      sprites.refresh();
      bitmap.refresh();
      characters.refresh();
   }

   private static JPanel bar(Component... children) {
      JPanel panel = new ToolRow(5, 3);
      for(Component child : children) panel.add(child);
      return panel;
   }

   private static JComboBox<String> choices(String hint, String... options) {
      JComboBox<String> combo = new JComboBox<>(options);
      combo.setToolTipText(hint);
      combo.getAccessibleContext().setAccessibleName(hint);
      return combo;
   }

   private static JLabel status() {
      JLabel label = label("Waiting for program", DIM);
      label.setBorder(new EmptyBorder(4, 8, 4, 8));
      onChange(label, () -> label.setFont(MONO.deriveFont(MONO.getSize2D() - 2)));
      return label;
   }

   private static Icon swatch(int color) {
      return icon(C64Palette.get(color), g -> {
         g.fillRect(2, 2, 14, 14);
         g.setColor(MUTED);
         g.drawRect(1, 1, 15, 15);
      });
   }

   private final class Sprites extends AbstractTableModel {
      private final String[] columns = {"No.", "Pattern", "State", "X", "Y", "Data", "Pointer", "Colour", "Mode", "Size", "Priority"};
      private final JPanel panel = new JPanel(new BorderLayout());
      private final JComboBox<String> mode = choices("Sprite decoding", "VIC mode", "Hi-res", "Multicolour");
      private final JComboBox<String> zoom = choices("Sprite zoom", "1×", "2×", "3×", "4×");
      private final JLabel shared1 = label("", TEXT), shared2 = label("", TEXT);
      private final Icon[] previews = new Icon[8];

      Sprites() {
         JTable table = new JTable(this);
         style(table);
         table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
         int[] widths = {40, 64, 54, 46, 46, 68, 109, 72, 106, 71, 108};
         Runnable sizeRows = () -> {
            int scale = zoom.getSelectedIndex() + 1;
            table.setRowHeight(Math.max(21 * scale + 8, table.getFontMetrics(table.getFont()).getHeight() + 6));
            widths[1] = Math.max(64, 24 * scale + 16);
            float factor = Math.max(1, table.getFontMetrics(table.getFont()).charWidth('0') / 8f);
            for(int i = 0; i < widths.length; i++)
               table.getColumnModel().getColumn(i).setPreferredWidth(Math.round(widths[i] * factor));
         };
         onChange(table, sizeRows);
         TableCellRenderer renderer = table.getDefaultRenderer(Object.class);
         table.setDefaultRenderer(Object.class, (t, value, selected, focused, row, col) -> {
            JLabel label = (JLabel) renderer.getTableCellRendererComponent(t, value, selected, focused, row, col);
            label.setIcon(switch(col) {
               case 1 -> previews[row];
               case 7 -> swatch(data.color(0x27 + row));
               default -> null;
            });
            if(col == 1) label.setToolTipText("Sprite " + row + "   " + data.address(data.spriteBase(row)) + "   63 bytes");
            if(col == 2) label.setForeground(data.flag(0x15, row) ? MINT : MUTED);
            return label;
         });
         zoom.addActionListener(e -> {
            sizeRows.run();
            refresh();
         });
         zoom.setSelectedIndex(1);
         mode.addActionListener(e -> refresh());
         panel.add(bar(mode, zoom, shared1, shared2), BorderLayout.NORTH);
         panel.add(scroll(table));
      }

      private boolean multi(int row) {
         return mode.getSelectedIndex() == 0 ? data.flag(0x1c, row) : mode.getSelectedIndex() == 2;
      }

      void refresh() {
         for(int i = 0; i < 8; i++)
            previews[i] = data == null ? null : preview(data.sprite(i, multi(i)), zoom.getSelectedIndex() + 1);
         for(int i = 0; i < 2; i++) {
            JLabel label = i == 0 ? shared1 : shared2;
            label.setText(data == null ? "" : "MC%d $%X".formatted(i + 1, data.color(0x25 + i)));
            label.setIcon(data == null ? null : swatch(data.color(0x25 + i)));
         }
         fireTableDataChanged();
      }

      private Icon preview(BufferedImage image, int scale) {
         int w = 24 * scale, h = 21 * scale;
         BufferedImage tile = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
         Graphics2D g = tile.createGraphics();
         try {
            for(int y = 0; y < h; y += 5) {
               for(int x = 0; x < w; x += 5) {
                  g.setColor(((x + y) / 5 & 1) == 0 ? Color.GRAY : Color.LIGHT_GRAY);
                  g.fillRect(x, y, 5, 5);
               }
            }
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(image, 0, 0, w, h, null);
         } finally {
            g.dispose();
         }
         return new ImageIcon(tile);
      }

      public int getRowCount() { return data == null ? 0 : 8; }
      public int getColumnCount() { return columns.length; }
      public String getColumnName(int col) { return columns[col]; }
      public Object getValueAt(int row, int col) {
         return switch(col) {
            case 0 -> row;
            case 1 -> "";
            case 2 -> data.flag(0x15, row) ? "On" : "Off";
            case 3 -> data.vic(2 * row) + (data.flag(0x10, row) ? 256 : 0);
            case 4 -> data.vic(2 * row + 1);
            case 5 -> data.address(data.spriteBase(row));
            case 6 -> "%s $%02X".formatted(data.address(data.pointer(row)), data.read(data.pointer(row)));
            case 7 -> "$%X".formatted(data.color(0x27 + row));
            case 8 -> multi(row) ? "Multicolour" : "Hi-res";
            case 9 -> (data.flag(0x1d, row) ? 48 : 24) + "×" + (data.flag(0x17, row) ? 42 : 21);
            default -> data.flag(0x1b, row) ? "Behind" : "In front";
         };
      }
   }

   private final class Patterns extends JPanel {
      private final boolean bitmap;
      private final JComboBox<String> view = choices("Character view", "Glyphs", "Screen");
      private final JComboBox<String> mode = choices("Pixel decoding", "VIC mode", "Hi-res", "Multicolour");
      private final JComboBox<String> zoom = choices("Zoom", "Fit", "1×", "2×", "3×", "4×", "5×", "6×", "7×", "8×");
      private final JComboBox<String> base = choices("Pattern address");
      private final JComboBox<String> matrix = choices("Screen matrix address");
      private final JComboBox<String> ink = choices("Glyph preview foreground colour");
      private final JLabel detail = status();
      private final JLabel source = label("Screen", DIM);
      private final JPanel location = bar();
      private final Canvas canvas = new Canvas();
      private C64GraphicsData.Map map;
      private boolean adjusting;

      Patterns(boolean bitmap) {
         super(new BorderLayout());
         this.bitmap = bitmap;
         JPanel controls = new JPanel(new GridLayout(2, 1));
         controls.add(bitmap ? bar(mode, zoom) : bar(view, mode, zoom));
         if(!bitmap) {
            mode.addItem("Extended");
            for(int i = 0; i < 16; i++) ink.addItem("$%X".formatted(i));
            ink.setSelectedIndex(1);
            ink.setRenderer(new DefaultListCellRenderer() {
               @Override public Component getListCellRendererComponent(JList<?> list, Object value, int i, boolean selected, boolean focus) {
                  super.getListCellRendererComponent(list, value, i, selected, focus);
                  setIcon(swatch(i < 0 ? ink.getSelectedIndex() : i));
                  return this;
               }
            });
         }
         location.add(label(bitmap ? "Bitmap" : "Charset", DIM));
         location.add(base);
         location.add(source);
         location.add(bitmap ? matrix : ink);
         controls.add(location);
         add(controls, BorderLayout.NORTH);
         add(scroll(canvas));
         add(detail, BorderLayout.SOUTH);
         for(var box : new JComboBox<?>[]{view, mode, base, matrix, ink})
            box.addActionListener(e -> { if(!adjusting) refresh(); });
         zoom.addActionListener(e -> canvas.resizeImage());
         refresh();
      }

      private void addresses(JComboBox<String> combo, int step, int automatic) {
         String first = data == null ? "VIC" : "VIC " + data.address(automatic);
         if(first.equals(combo.getItemAt(0))) return;
         int selected = Math.max(0, combo.getSelectedIndex());
         combo.removeAllItems();
         combo.addItem(first);
         if(data != null) {
            for(int offset = 0; offset < 0x4000; offset += step) combo.addItem(data.address(offset));
            combo.setSelectedIndex(selected);
         }
      }

      void refresh() {
         boolean glyphs = !bitmap && view.getSelectedIndex() == 0;
         source.setText(glyphs ? "Ink" : "Screen");
         if(location.getComponent(3) != (glyphs ? ink : matrix)) {
            location.remove(3);
            location.add(glyphs ? ink : matrix);
            location.revalidate();
            location.repaint();
         }
         int step = bitmap ? 8192 : 2048;
         int pointer = data == null ? 0 : bitmap ? data.bitmap() : data.charset();
         adjusting = true;
         try {
            addresses(base, step, pointer);
            addresses(matrix, 1024, data == null ? 0 : data.matrix());
         } finally {
            adjusting = false;
         }
         if(data == null) {
            map = null;
            detail.setText("Waiting for program");
         } else {
            int offset = base.getSelectedIndex() == 0 ? pointer : (base.getSelectedIndex() - 1) * step;
            int screen = matrix.getSelectedIndex() == 0 ? data.matrix() : (matrix.getSelectedIndex() - 1) * 1024;
            int decode = mode.getSelectedIndex();
            boolean extended = !bitmap && (decode == 0 ? (data.vic(0x11) & 64) != 0 : decode == 3);
            boolean multi = !extended && (decode == 0 ? (data.vic(0x16) & 16) != 0 : decode == 2);
            map = data.new Map(bitmap ? View.BITMAP : glyphs ? View.GLYPHS : View.SCREEN,
                  offset, screen, ink.getSelectedIndex(), multi, extended);
            detail.setText((extended ? "Extended" : multi ? "Multicolour" : "Hi-res") + "   " + map.describe(0, 0));
         }
         canvas.resizeImage();
      }

      private final class Canvas extends JPanel {
         Canvas() {
            setBackground(BG);
            setToolTipText("Click a pixel to inspect its data");
            setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
            addMouseListener(new MouseAdapter() {
               @Override public void mousePressed(MouseEvent e) {
                  String description = getToolTipText(e);
                  if(description != null) detail.setText(description);
               }
            });
         }

         void resizeImage() {
            int scale = zoom.getSelectedIndex();
            setPreferredSize(map == null ? new Dimension() : new Dimension(map.image.getWidth() * scale, map.image.getHeight() * scale));
            revalidate();
            repaint();
         }

         private Rectangle boundsOfImage() {
            int w = map.image.getWidth(), h = map.image.getHeight();
            double scale = zoom.getSelectedIndex();
            if(scale == 0) scale = Math.min((double) getWidth() / w, (double) getHeight() / h);
            int width = (int) (w * scale), height = (int) (h * scale);
            return new Rectangle((getWidth() - width) / 2, (getHeight() - height) / 2, width, height);
         }

         @Override public String getToolTipText(MouseEvent e) {
            if(map == null) return null;
            Rectangle r = boundsOfImage();
            if(!r.contains(e.getPoint())) return null;
            int x = (e.getX() - r.x) * map.image.getWidth() / r.width;
            int y = (e.getY() - r.y) * map.image.getHeight() / r.height;
            return "(%d,%d)   %s".formatted(x, y, map.describe(x, y));
         }

         @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if(map == null) return;
            Rectangle r = boundsOfImage();
            ((Graphics2D) g).setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(map.image, r.x, r.y, r.width, r.height, null);
         }
      }
   }
}
