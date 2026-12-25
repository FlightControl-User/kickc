package kickc.ide.machine;

import kickc.NumberParser;
import kickc.ide.machine.LinkerScript.Directive;
import kickc.ide.ui.ToolRow;
import kickc.ide.ui.Ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static kickc.ide.ui.Ui.*;

/** Preview the constraints in the script. Only assembly can determine the size of emitted code. */
final class LinkerMap extends JPanel {
   private static final int LAST = 0xffff;
   private int rowHeight, details, axis, tickWidth;
   private final List<Placement> rows = new ArrayList<>();
   private final Set<String> issues = new LinkedHashSet<>();
   private final BitSet reserved = new BitSet(256);
   private final Canvas body = new Canvas(false);

   private record Placement(String name, String detail, Integer start, Integer min, Integer max, boolean fill) {}

   LinkerMap() {
      super(new BorderLayout());
      setPreferredSize(new Dimension(760, 185));
      var pane = scroll(body);
      pane.setColumnHeaderView(new Canvas(true));
      Ui.onChange(pane, () -> {
         FontMetrics metrics = getFontMetrics(FONT);
         rowHeight = Math.max(23, metrics.getHeight() + 6);
         details = Math.max(134, metrics.stringWidth("Zero page ×256") + 24);
         tickWidth = metrics.stringWidth("$FFFF") + 12;
         axis = details + Math.max(222, metrics.stringWidth("Placement / limits") + tickWidth);
         pane.getVerticalScrollBar().setUnitIncrement(rowHeight);
         body.revalidate();
         pane.getColumnHeader().getView().revalidate();
      });
      add(pane);
      JPanel key = new ToolRow(4, 2);
      key.add(new JLabel("Start", icon(MINT, g -> g.fillOval(4, 4, 9, 9)), SwingConstants.LEFT));
      key.add(new JLabel("Placement limits", icon(BLUE, g -> g.fillRect(1, 7, 16, 4)), SwingConstants.LEFT));
      key.add(new JLabel("Reserved zero page ($00–$FF)", icon(GOLD, g -> g.fillRect(3, 5, 12, 8)), SwingConstants.LEFT));
      key.add(label("Actual sizes depend on the build", MUTED));
      // Fractional display scaling can round a label's measured width below its painted width.
      Ui.onChange(key, () -> {
         for(Component item : key.getComponents()) {
            item.setFont(FONT);
            item.setPreferredSize(null);
            Dimension size = item.getPreferredSize();
            item.setPreferredSize(new Dimension(size.width + 12, size.height));
         }
      });
      add(key, BorderLayout.SOUTH);
   }

   List<String> warnings() { return List.copyOf(issues); }

   private static Long literal(String expression, String startAddress) {
      if(expression == null) return null;
      String text = expression.strip();
      if(text.equals("%P")) text = startAddress;
      if(text == null || text.isBlank()) return null;
      try {
         return NumberParser.parseLiteral(text.strip()).longValue();
      } catch(NumberFormatException ex) {
         return null;  // A Kick Assembler expression can depend on symbols outside this file.
      }
   }

   static Integer address(String expression, String startAddress) {
      Long n = literal(expression, startAddress);
      return n != null && n >= 0 && n <= LAST ? n.intValue() : null;
   }

   static Integer alignedStart(Directive segment, String startAddress) {
      Integer start = address(segment.get("start"), startAddress);
      if(!segment.has("align")) return start;
      return align(start, address(segment.get("align"), startAddress));
   }

   private static Integer align(Integer start, Integer boundary) {
      if(start == null || boundary == null || boundary == 0) return null;
      int aligned = (start + boundary - 1) / boundary * boundary;
      return aligned > LAST ? null : aligned;
   }

   private Integer read(Directive segment, String key, String startAddress) {
      String value = segment.get(key);
      Long n = literal(value, startAddress);
      if(n != null && (n < 0 || n > LAST))
         issues.add(segment.name() + " " + key + " falls outside $0000–$FFFF (" + value + ").");
      if(value.equals("%P") && n == null)
         issues.add(segment.name() + " uses %P without a valid machine start address.");
      return n != null && n >= 0 && n <= LAST ? n.intValue() : null;
   }

   void update(LinkerScript script, String startAddress, List<String> reservedZeroPage) {
      rows.clear();
      reserved.clear();
      issues.clear();
      for(String entry : reservedZeroPage) {
         String[] ends = entry.split("\\.\\.", 2);
         Integer lo = address(ends[0], null), hi = address(ends[ends.length - 1], null);
         if(lo == null || hi == null || hi > 255 || lo > hi)
            issues.add("Invalid zero-page reservation " + entry + ".");
         else reserved.set(lo, hi + 1);
      }
      if(!reserved.isEmpty()) rows.add(new Placement("Zero page ×256", String.join(", ", reservedZeroPage), null, null, null, false));

      Map<String, Placement> placements = new LinkedHashMap<>();
      Map<String, String> after = new LinkedHashMap<>();
      List<Directive> groups = new ArrayList<>(script.outputs());
      for(Directive segment : script.segments()) {
         String name = segment.name();
         Integer start = read(segment, "start", startAddress);
         if(segment.has("align")) {
            Integer boundary = read(segment, "align", startAddress);
            Integer aligned = align(start, boundary);
            if(boundary != null && boundary == 0)
               issues.add(name + " alignment must be positive.");
            else if(start != null && boundary != null && aligned == null)
               issues.add(name + " alignment moves its start beyond $FFFF.");
            start = aligned;
         }
         Integer min = read(segment, "min", startAddress);
         Integer max = read(segment, "max", startAddress);
         String reference = segment.get("startAfter");
         String members = segment.get("segments");
         if(!reference.isBlank()) after.put(name, reference);
         if(!members.isBlank()) groups.add(segment);
         if(min != null && max != null && min > max)
            issues.add(name + " has a minimum above its maximum.");
         if(start != null && (min != null && start < min || max != null && start > max))
            issues.add(name + " starts outside its placement limits at " + hex(start) + ".");
         if(!reference.isBlank() && !segment.get("start").isBlank())
            issues.add(name + " specifies both start and startAfter.");

         String detail = start != null ? hex(start) : segment.get("start");
         if(!reference.isBlank()) detail = "After " + reference;
         if(start == null && segment.has("align")) detail += " align " + segment.get("align");
         if(segment.has("min") || segment.has("max"))
            detail += "  [" + bound(segment.get("min"), min) + "–" + bound(segment.get("max"), max) + "]";
         if(detail.isBlank()) detail = members.isBlank() ? "Set by assembler" : members;
         var row = new Placement(name, detail.strip(), start, min, max, segment.has("fill") && !"false".equals(segment.get("fill")));
         rows.add(row);
         if(placements.put(name, row) != null) issues.add("Duplicate segment " + name + ".");
      }
      for(String name : after.keySet()) {
         String next = after.get(name);
         if(!placements.containsKey(next)) issues.add(name + " starts after missing segment " + next + ".");
         Set<String> chain = new HashSet<>();
         for(String current = name; current != null; current = after.get(current)) {
            if(!chain.add(current)) {
               issues.add("Circular startAfter reference involving " + current + ".");
               break;
            }
         }
      }

      // Separate output files can map identically addressed ROM banks or independent CPU and PPU spaces.
      for(Directive group : groups) {
         List<Placement> siblings = new ArrayList<>();
         for(String member : group.get("segments").split(",")) {
            String name = member.strip();
            if(name.isEmpty()) continue;
            Placement row = placements.get(name);
            if(row != null) siblings.add(row);
            else issues.add((group.name().isBlank() ? "Output " + group.get("name") : group.name())
                  + " references missing segment " + name + ".");
         }
         checkOverlap(siblings);
      }
      if(groups.isEmpty()) checkOverlap(List.copyOf(placements.values()));
      body.revalidate();
      body.repaint();
   }

   private void checkOverlap(List<Placement> siblings) {
      for(Placement a : siblings) {
         if(a.start() == null) continue;
         for(Placement b : siblings) {
            if(b == a || b.start() == null) continue;
            if(a.start().equals(b.start()) && a.name().compareTo(b.name()) < 0)
               issues.add(a.name() + " and " + b.name() + " share the start address " + hex(a.start()) + ".");
            else if(a.max() != null && b.start() > a.start() && b.start() <= a.max()) {
               if(a.fill())
                  issues.add(b.name() + " overlaps the filled range of " + a.name() + " at " + hex(b.start()) + ".");
               else
                  issues.add(a.name() + " may overlap " + b.name() + " at " + hex(b.start()) + ".");
            }
         }
      }
   }

   private static String hex(int n) { return "$%04X".formatted(n); }

   private static String bound(String expression, Integer value) {
      return value != null ? hex(value) : expression.isBlank() ? "…" : expression;
   }

   private final class Canvas extends JComponent {
      private final boolean header;

      Canvas(boolean header) {
         this.header = header;
         setOpaque(true);
         if(!header) setToolTipText("");
      }

      @Override public Dimension getPreferredSize() {
         return new Dimension(Math.max(600, axis + 5 * tickWidth), rowHeight * (header ? 1 : Math.max(1, rows.size())));
      }

      @Override public String getToolTipText(MouseEvent e) {
         int i = e.getY() / rowHeight;
         return i >= rows.size() ? null : rows.get(i).name() + "   " + rows.get(i).detail();
      }

      @Override protected void paintComponent(Graphics g) {
         Ui.textAntialiasing(g);
         int width = getWidth() - axis - tickWidth / 2;
         g.setFont(FONT);
         int baseline = (rowHeight + g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2;
         g.setColor(header ? HEADER : BG);
         g.fillRect(0, 0, getWidth(), getHeight());
         if(header) {
            g.setColor(DIM);
            g.drawString("Segment", 10, baseline);
            g.drawString("Placement / limits", details, baseline);
            for(int i = 0; i <= 4; i++) {
               String text = hex(Math.min(i * 0x4000, LAST));
               g.drawString(text, axis + i * width / 4 - g.getFontMetrics().stringWidth(text) / 2, baseline);
            }
            return;
         }
         if(rows.isEmpty()) {
            g.setColor(MUTED);
            g.drawString("No segment definitions", 10, baseline);
         }
         for(int i = 0; i < rows.size(); i++) {
            int y = i * rowHeight + rowHeight / 2;
            Placement row = rows.get(i);
            boolean zp = i == 0 && !reserved.isEmpty();
            column(g, row.name(), 10, i * rowHeight + baseline, details - 6, zp ? GOLD : TEXT);
            column(g, row.detail(), details, i * rowHeight + baseline, axis - 20, DIM);
            g.setColor(EDGE);
            g.fillRect(axis, y - 1, width, 2);
            for(int j = 0; j <= 4; j++) g.drawLine(axis + j * width / 4, y - 6, axis + j * width / 4, y + 6);
            if(zp) {
               g.setColor(GOLD);
               for(int bit = reserved.nextSetBit(0); bit >= 0; bit = reserved.nextSetBit(bit + 1))
                  g.fillRect(axis + bit * width / 256, y - 4, (width + 255) / 256, 8);
            } else {
               if(row.min() != null || row.max() != null) {
                  int low = row.min() != null ? row.min() : row.start() == null ? 0 : row.start();
                  int high = row.max() == null ? LAST : row.max();
                  g.setColor(BLUE);
                  if(high >= low) g.fillRect(axis + low * width / LAST, y - 2, Math.max(2, (high - low) * width / LAST), 4);
               }
               if(row.start() != null) {
                  g.setColor(MINT);
                  g.fillOval(axis + row.start() * width / LAST - 4, y - 4, 9, 9);
               }
            }
         }
      }

      private void column(Graphics g, String value, int x, int y, int end, Color color) {
         String text = SwingUtilities.layoutCompoundLabel(this, g.getFontMetrics(), value, null,
               SwingConstants.CENTER, SwingConstants.LEFT, SwingConstants.CENTER, SwingConstants.RIGHT,
               new Rectangle(end - x, rowHeight), new Rectangle(), new Rectangle(), 0);
         g.setColor(color);
         g.drawString(text, x, y);
      }
   }
}
