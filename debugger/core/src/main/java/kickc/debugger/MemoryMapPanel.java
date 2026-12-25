package kickc.debugger;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import java.util.function.IntConsumer;

import static kickc.ide.ui.Ui.*;

/** One tile per 256-byte page. Changes compare consecutive stops, never live target memory. */
final class MemoryMapPanel extends JPanel {
   private enum Region {
      ZERO("Zero page", PURPLE), STACK("Stack", GOLD), SCREEN("Screen", BLUE),
      CODE("Code", MINT), DATA("Data", tone(0xF59C63, 0xC05212)),
      RAM("Other RAM", MUTED), EMPTY("All zero", EDGE);

      final String title;
      final Color color;
      Region(String title, Color color) {
         this.title = title;
         this.color = color;
      }
   }

   private final Region[] regions = new Region[256];
   private final boolean[] mixed = new boolean[256];
   private final int[] nonzero = new int[256], changed = new int[256];
   private final IntConsumer jump;
   private DebugBackend.Stop state;
   private int hover = -1;
   private Font address, axis;
   private int gridTop, baseline;

   MemoryMapPanel(IntConsumer jump) {
      this.jump = jump;
      setBackground(BG);
      setPreferredSize(new Dimension(520, 280));
      setMinimumSize(new Dimension(220, 145));
      onChange(this, () -> {
         address = MONO.deriveFont(Font.BOLD, MONO.getSize2D() - 1);
         axis = MONO.deriveFont(Math.max(9, MONO.getSize2D() - 3));
         baseline = 5 + Math.max(getFontMetrics(address).getAscent(), getFontMetrics(FONT).getAscent());
         gridTop = Math.max(43, baseline + getFontMetrics(address).getDescent() + getFontMetrics(axis).getHeight() + 5);
      });
      setToolTipText("Select a page to inspect its bytes");
      MouseAdapter mouse = new MouseAdapter() {
         @Override public void mouseMoved(MouseEvent e) { highlight(pageAt(e)); }
         @Override public void mouseExited(MouseEvent e) { highlight(-1); }
         @Override public void mouseClicked(MouseEvent e) {
            int page = pageAt(e);
            if(page >= 0 && SwingUtilities.isLeftMouseButton(e)) jump.accept(page << 8);
         }
      };
      addMouseListener(mouse);
      addMouseMotionListener(mouse);
   }

   void reset() {
      state = null;
      highlight(-1);
      repaint();
   }

   void refresh(DebugBackend.Stop snapshot, DebugMap map) {
      if(snapshot == state) return;
      byte[] before = state == null ? null : state.memory();
      byte[] now = snapshot.memory();
      Arrays.fill(nonzero, 0);
      Arrays.fill(changed, 0);
      for(int page = 0; page < 256; page++) {
         boolean code = false, data = false;
         int start = page << 8;
         for(int i = start; i < start + 256; i++) {
            if(now[i] != 0) nonzero[page]++;
            if(before != null && now[i] != before[i]) changed[page]++;
            if(map.isData(i)) data = true;
            else if(map.assembly(i) != null) code = true;
         }
         regions[page] = switch(page) {
            case 0 -> Region.ZERO;
            case 1 -> Region.STACK;
            case 4, 5, 6, 7 -> Region.SCREEN;
            default -> code ? Region.CODE : data ? Region.DATA : nonzero[page] > 0 ? Region.RAM : Region.EMPTY;
         };
         mixed[page] = regions[page] == Region.CODE && data;
      }
      state = snapshot;
      repaint();
   }

   private void highlight(int page) {
      if(hover == page) return;
      hover = page;
      setCursor(Cursor.getPredefinedCursor(page < 0 ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
      repaint();
   }

   private static String range(int page) { return "$%02X00–$%02XFF".formatted(page, page); }
   private String description(int page) { return mixed[page] ? "Code + data" : regions[page].title; }

   @Override public String getToolTipText(MouseEvent e) {
      int page = pageAt(e);
      if(page < 0) return null;
      String pc = page == (state.pc() >>> 8) ? "   PC $%04X".formatted(state.pc()) : "";
      return range(page) + "   " + description(page) + pc + "   " + nonzero[page] + " nonzero   "
            + changed[page] + " changed   ·   Click to inspect";
   }

   Rectangle grid() {
      int legend = (getWidth() < 360 ? 94 : 122) + 5 * Math.max(0, FONT.getSize() - 13);
      return new Rectangle(24, gridTop, getWidth() - legend - 24, getHeight() - gridTop - 8);
   }

   private int pageAt(MouseEvent e) {
      Rectangle r = grid();
      if(state == null || !r.contains(e.getPoint())) return -1;
      // Invert the same rounded-down cell boundaries used when painting an unevenly sized grid.
      int row = ((e.getY() - r.y + 1) * 16 - 1) / r.height;
      int col = ((e.getX() - r.x + 1) * 16 - 1) / r.width;
      return row * 16 + col;
   }

   @Override protected void paintComponent(Graphics graphics) {
      super.paintComponent(graphics);
      Rectangle r = grid();
      if(r.width < 48 || r.height < 48) return;
      Graphics2D g = (Graphics2D)graphics.create();
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      textAntialiasing(g);
      g.setColor(DIM);
      g.setFont(FONT);
      if(state == null) {
         g.drawString("Open a program to inspect memory", 12, baseline);
         g.dispose();
         return;
      }
      int pcPage = state.pc() >>> 8;
      int active = hover < 0 ? pcPage : hover;
      g.setFont(address);
      g.setColor(TEXT);
      g.drawString(range(active), 10, baseline);
      int start = 25 + g.getFontMetrics().stringWidth(range(active));
      g.setFont(FONT);
      g.setColor(DIM);
      String detail = description(active);
      String counts = detail + "    ·    " + nonzero[active] + " nonzero    ·    " + changed[active] + " changed";
      if(start + g.getFontMetrics().stringWidth(counts) < getWidth()) detail = counts;
      if(start + g.getFontMetrics().stringWidth(detail) < getWidth()) g.drawString(detail, start, baseline);

      g.setFont(axis);
      int width = g.getFontMetrics().charWidth('0'), height = g.getFontMetrics().getHeight();
      int offset = (g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2;
      int columns = Math.ceilDiv(16 * (width + 2), r.width), rows = Math.ceilDiv(16 * height, r.height);
      for(int n = 0; n < 16; n++) {
         String digit = "0123456789ABCDEF".substring(n, n + 1);
         if(n % columns == 0)
            g.drawString(digit, r.x + r.width * (2 * n + 1) / 32 - width / 2, r.y - 5);
         if(n % rows == 0)
            g.drawString(digit, 12 - width / 2, r.y + r.height * (2 * n + 1) / 32 + offset);
      }
      int gap = Math.min(r.width, r.height) >= 160 ? 3 : 2;
      for(int page = 0; page < 256; page++) {
         int col = page % 16, row = page / 16;
         int x = r.x + col * r.width / 16, y = r.y + row * r.height / 16;
         int w = r.x + (col + 1) * r.width / 16 - x - gap;
         int h = r.y + (row + 1) * r.height / 16 - y - gap;
         g.setColor(regions[page].color);
         g.fillRoundRect(x, y, w, h, 4, 4);
         if(mixed[page]) {
            g.setColor(Region.DATA.color);
            g.fillRoundRect(x + w / 2, y, w - w / 2, h, 4, 4);
         }
         if(changed[page] > 0) {
            g.setColor(RED);
            g.fillRect(x, y + h - 2, w, 2);
         }
         if(page == pcPage) dot(g, x + w / 2, y + h / 2);
         if(page == hover) {
            g.setColor(TEXT);
            g.drawRoundRect(x - 1, y - 1, w + 1, h + 1, 4, 4);
         }
      }
      legend(g, r.x + r.width + 10);
      g.dispose();
   }

   private static void dot(Graphics2D g, int x, int y) {
      g.setColor(BG);
      g.fillOval(x - 4, y - 4, 8, 8);
      g.setColor(TEXT);
      g.fillOval(x - 2, y - 2, 4, 4);
   }

   private void legend(Graphics2D g, int x) {
      int step = Math.min(30, (getHeight() - baseline - 10) / 9);
      int y = baseline + 10 + step / 2;
      g.setFont(FONT.deriveFont(Math.max(9f, Math.min(FONT.getSize2D() - 1, step * 0.75f))));
      int offset = (g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2;
      for(Region region : Region.values()) {
         g.setColor(region.color);
         g.fillRoundRect(x, y - 5, 10, 10, 3, 3);
         g.setColor(DIM);
         g.drawString(region.title, x + 17, y + offset);
         y += step;
      }
      g.setColor(RED);
      g.fillRect(x, y, 10, 2);
      g.drawString("Changed", x + 17, y + offset);
      dot(g, x + 5, y + step);
      g.drawString("PC $%04X".formatted(state.pc()), x + 17, y + step + offset);
   }
}
