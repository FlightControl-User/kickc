package kickc.debugger;

import kickc.ide.ui.Docking;
import kickc.ide.ui.Ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static kickc.ide.ui.Ui.*;

/** Source or assembler listing. The selection is independent of the current instruction. */
final class CodeView extends JPanel implements Docking.FocusableView {
   private record Document(Path path) {
      @Override public String toString() { return path == null ? "Disassembly" : path.getFileName().toString(); }
   }
   private record Row(int line, List<Integer> addresses, String text) {}

   private static final Document RAW = new Document(null);
   private static final int ROW_HEIGHT = 22, PAD = 9;
   private static final Color CURRENT = Ui.tone(0x393326, 0xFFEAC1);
   private static final Set<String> KEYWORDS = Set.of("if", "else", "return", "for", "while", "break", "do",
         "switch", "case", "default", "continue", "goto", "asm", "sizeof", "true", "false");
   private static final Set<String> TYPES = Set.of("int", "void", "char", "long", "short", "signed", "unsigned",
         "const", "volatile", "extern", "static", "typedef", "struct", "union", "enum", "inline", "bool", "byte",
         "word", "dword", "uint8_t", "uint16_t", "uint32_t", "int8_t", "int16_t", "int32_t");
   private static final Pattern TOKEN = Pattern.compile(
         "//.*|/\\*.*?(?:\\*/|$)|\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*'|\\$[\\da-fA-F]+|%[01]+|[#.]?\\w+|\\S");

   private final boolean assembly;
   private final Runnable activated;
   private final JComboBox<Document> files = new JComboBox<>();
   private final JCheckBox comments = new JCheckBox("Comments");
   private final JList<Row> listing;
   private final Gutter gutter = new Gutter();
   private final int cell = getFontMetrics(MONO).charWidth('0');
   private final JLabel empty = label("", DIM);
   private final JScrollPane scroll;
   private DebugMap map = DebugMap.empty();
   private Document document;
   private Set<Integer> stops = Set.of();
   private int pc = -1;
   private byte[] memory;
   private IntFunction<String> entryNames = address -> null;
   private boolean navigating, preferRaw;

   CodeView(boolean assembly, Consumer<List<Integer>> toggleBreakpoints, Function<String, String> tooltip,
            Consumer<String> watch, Runnable activated) {
      super(new BorderLayout());
      this.assembly = assembly;
      this.activated = activated;
      setBackground(BG);
      setMinimumSize(new Dimension(90, 65));
      files.setPreferredSize(new Dimension(100, 30));
      files.setBackground(PANEL);
      files.setForeground(assembly ? PURPLE : MINT);
      files.addActionListener(e -> {
         if(navigating || files.getSelectedItem() == null) return;
         activated.run();
         preferRaw = RAW.equals(files.getSelectedItem());
         showDocument((Document) files.getSelectedItem(), pc);
      });
      JPanel heading = new JPanel(new BorderLayout());
      heading.add(files);
      if(assembly) {
         comments.setForeground(DIM);
         comments.setBackground(PANEL);
         comments.setToolTipText("Show compiler comments and original source locations");
         comments.addActionListener(e -> {
            activated.run();
            Document selected = document;
            if(selected == null || selected.equals(RAW)) return;
            document = null;
            showDocument(selected, pc);
         });
         heading.add(comments, BorderLayout.EAST);
      }
      add(heading, BorderLayout.NORTH);

      listing = new JList<>() {
         @Override public String getToolTipText(MouseEvent e) {
            String id = identifier(e);
            return id == null ? null : tooltip.apply(id);
         }
      };
      listing.setFont(MONO);
      listing.setBackground(BG);
      listing.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
      listing.setFixedCellHeight(ROW_HEIGHT);
      listing.setCellRenderer(new CodeLine());
      ToolTipManager.sharedInstance().registerComponent(listing);
      listing.addListSelectionListener(e -> {
         gutter.repaint();
         if(!navigating && !e.getValueIsAdjusting()) activated.run();
      });
      FocusAdapter focus = new FocusAdapter() {
         @Override public void focusGained(FocusEvent e) { activated.run(); }
      };
      listing.addFocusListener(focus);
      files.addFocusListener(focus);
      comments.addFocusListener(focus);
      listing.addMouseListener(new MouseAdapter() {
         @Override public void mouseClicked(MouseEvent e) {
            if(SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 2) {
               String id = identifier(e);
               if(id != null) watch.accept(id);
            }
         }
      });
      gutter.addMouseListener(new MouseAdapter() {
         @Override public void mousePressed(MouseEvent e) {
            int row = e.getY() / ROW_HEIGHT;
            if(!SwingUtilities.isLeftMouseButton(e) || row >= listing.getModel().getSize()) return;
            focusCode();
            listing.setSelectedIndex(row);
            if(!selectedAddresses().isEmpty()) toggleBreakpoints.accept(selectedAddresses());
         }
      });
      scroll = Ui.scroll(listing);
      scroll.setRowHeaderView(gutter);
      scroll.getRowHeader().setBackground(BG);
      add(scroll, BorderLayout.CENTER);
      empty.setHorizontalAlignment(SwingConstants.CENTER);
      empty.setBorder(new EmptyBorder(10, 8, 10, 8));
   }

   @Override public void focusCode() {
      activated.run();
      listing.requestFocusInWindow();
   }

   void load(DebugMap map) {
      this.map = map;
      preferRaw = false;
      pc = -1;
      memory = null;
      document = null;
      stops = Set.of();
      navigating = true;
      files.removeAllItems();
      listing.setListData(new Row[0]);
      for(Path path : assembly ? map.assemblies() : map.sources()) files.addItem(new Document(path));
      navigating = false;
      if(files.getItemCount() > 0) showDocument(files.getItemAt(0), pc);
      else placeholder(assembly ? "Open a PRG to inspect assembly" : "Open a PRG to inspect C source");
   }

   void entryNames(IntFunction<String> names) { entryNames = names; }

   private void placeholder(String message) {
      files.setVisible(false);
      comments.setVisible(false);
      remove(scroll);
      empty.setText(message);
      add(empty, BorderLayout.CENTER);
      revalidate();
      repaint();
   }

   void refresh(int pc, byte[] memory, Set<Integer> breakpoints) {
      this.pc = pc;
      if(assembly && this.memory == null) {
         navigating = true;
         files.addItem(RAW);
         navigating = false;
      }
      this.memory = memory;
      if(!assembly && files.getItemCount() == 0) placeholder("Build with -g for C source mapping");
      reveal(pc);
      breakpoints(breakpoints);
   }

   void breakpoints(Set<Integer> breakpoints) {
      stops = breakpoints;
      gutter.repaint();
      listing.repaint();
   }

   List<Integer> selectedAddresses() {
      Row row = listing.getSelectedValue();
      return row == null ? List.of() : row.addresses();
   }

   void reveal(int address) {
      var location = assembly ? map.assembly(address) : map.source(address);
      if(assembly && memory != null && (preferRaw || location == null)) showDocument(RAW, address);
      else if(location != null) showDocument(new Document(location.file()), address);
      else {
         navigating = true;
         listing.clearSelection();
         navigating = false;
      }
   }

   private void showDocument(Document file, int address) {
      navigating = true;
      try {
         boolean changed = !file.equals(document);
         if(changed) {
            remove(empty);
            if(scroll.getParent() == null) add(scroll, BorderLayout.CENTER);
            files.setVisible(true);
            comments.setVisible(assembly && !file.equals(RAW));
            files.setSelectedItem(file);
            files.setToolTipText(file.path() == null ? "Decode instructions in RAM" : file.path().toString());
         }
         if(changed || file.equals(RAW)) {
            List<Row> rows = file.equals(RAW) ? disassemble(address) : read(file.path());
            document = file;
            listing.setListData(rows.toArray(Row[]::new));
            int width = rows.stream().mapToInt(row -> row.text().length()).max().orElse(0);
            listing.setFixedCellWidth(width * cell + 2 * PAD);
            gutter.setPreferredSize(new Dimension((assembly ? 12 : 6) * cell + PAD, ROW_HEIGHT * rows.size()));
            if(changed) scroll.getViewport().setViewPosition(new Point());
            revalidate();
         }
         int index = indexOf(address);
         if(index >= 0) {
            listing.setSelectedIndex(index);
            // Scroll vertically only, leaving horizontal context intact.
            Rectangle visible = listing.getVisibleRect();
            visible.y = Math.max(0, index * ROW_HEIGHT - visible.height / 3);
            visible.height = Math.max(ROW_HEIGHT, visible.height);
            listing.scrollRectToVisible(visible);
         }
      } finally {
         navigating = false;
      }
   }

   private List<Row> read(Path path) {
      List<Row> rows = new ArrayList<>();
      int number = 0;
      for(String line : map.lines(path)) {
         number++;
         if(assembly && line.stripLeading().startsWith("// @kickc")) continue;
         if(assembly && !comments.isSelected() && (line.isBlank() || line.stripLeading().startsWith("//"))) continue;
         var location = new DebugMap.Location(path, number);
         rows.add(new Row(number, map.addresses(location), line.replace("\t", "    ")));
      }
      return rows;
   }

   private List<Row> disassemble(int address) {
      // Start on a known instruction boundary. Keep recent instructions in view when stepping.
      int index = RAW.equals(document) ? indexOf(address) : -1;
      int cursor = index < 0 ? address : listing.getModel().getElementAt(Math.max(0, index - 8)).addresses().get(0);
      List<Row> rows = new ArrayList<>();
      for(int i = 0; i < 96; i++) {
         String entry = entryNames.apply(cursor);
         if(entry != null) {
            rows.add(new Row(0, List.of(cursor), "           " + entry + "  // RT call"));
            cursor = (cursor + 1) & 65535;
            continue;
         }
         int length = Disassembler.length(memory, cursor);
         StringBuilder bytes = new StringBuilder();
         for(int j = 0; j < length; j++) bytes.append("%02X ".formatted(memory[(cursor + j) & 65535]));
         String text = "%-11s%s".formatted(bytes, Disassembler.decode(memory, cursor));
         rows.add(new Row(0, List.of(cursor), text));
         cursor = (cursor + length) & 65535;
      }
      return rows;
   }

   private int indexOf(int address) {
      if(address < 0) return -1;
      var location = assembly ? map.assembly(address) : map.source(address);
      boolean raw = RAW.equals(document);
      if(!raw && (location == null || !location.file().equals(document.path()))) return -1;
      for(int i = 0; i < listing.getModel().getSize(); i++) {
         Row row = listing.getModel().getElementAt(i);
         if(raw ? row.addresses().get(0) == address : row.line() == location.line()) return i;
      }
      return -1;
   }

   private boolean current(Row row) {
      if(row.line() == 0) return row.addresses().get(0) == pc;
      var location = assembly ? map.assembly(pc) : map.source(pc);
      return location != null && location.file().equals(document.path()) && location.line() == row.line();
   }

   private String identifier(MouseEvent event) {
      if(assembly || event.getX() < PAD) return null;
      int index = event.getY() / ROW_HEIGHT;
      if(index >= listing.getModel().getSize()) return null;
      int col = (event.getX() - PAD) / cell;
      Matcher tokens = TOKEN.matcher(listing.getModel().getElementAt(index).text());
      while(tokens.find() && tokens.start() <= col) {
         String name = tokens.group();
         if(col < tokens.end() && Character.isJavaIdentifierStart(name.charAt(0)) && !name.startsWith("$")
               && !KEYWORDS.contains(name) && !TYPES.contains(name)) return name;
      }
      return null;
   }

   /** Pinned to the viewport while long source lines scroll horizontally. */
   private final class Gutter extends JComponent {
      Gutter() { setToolTipText("Click an executable line to toggle its breakpoint"); }

      @Override protected void paintComponent(Graphics g) {
         Ui.textAntialiasing(g);
         Rectangle clip = g.getClipBounds();
         g.setFont(MONO.deriveFont(12f));
         int end = Math.min(listing.getModel().getSize(), 1 + (clip.y + clip.height) / ROW_HEIGHT);
         for(int i = clip.y / ROW_HEIGHT; i < end; i++) {
            Row row = listing.getModel().getElementAt(i);
            int y = i * ROW_HEIGHT;
            boolean here = current(row);
            g.setColor(here ? CURRENT : listing.isSelectedIndex(i) ? SELECT : BG);
            g.fillRect(0, y, getWidth(), ROW_HEIGHT);
            if(row.addresses().stream().anyMatch(stops::contains)) {
               g.setColor(RED);
               g.fillOval(4, y + 6, 10, 10);
            }
            if(here) {
               g.setColor(GOLD);
               g.fillPolygon(new int[]{17, 25, 17}, new int[]{y + 5, y + 11, y + 17}, 3);
            }
            String number = row.line() == 0 ? "" : Integer.toString(row.line());
            if(assembly && !row.addresses().isEmpty()) number += " " + Disassembler.hex(row.addresses().get(0));
            g.setColor(here ? GOLD : row.addresses().isEmpty() ? MUTED : assembly ? BLUE : DIM);
            g.drawString(number, getWidth() - 5 - g.getFontMetrics().stringWidth(number), y + 15);
         }
         g.setColor(EDGE);
         g.drawLine(getWidth() - 1, clip.y, getWidth() - 1, clip.y + clip.height);
      }
   }

   private final class CodeLine extends JComponent implements ListCellRenderer<Row> {
      private Row row;
      private boolean selected;
      @Override public Component getListCellRendererComponent(JList<? extends Row> list, Row row, int i,
                                                               boolean selected, boolean focus) {
         this.row = row;
         this.selected = selected;
         return this;
      }

      @Override protected void paintComponent(Graphics g) {
         Ui.textAntialiasing(g);
         g.setColor(current(row) ? CURRENT : selected ? SELECT : BG);
         g.fillRect(0, 0, getWidth(), getHeight());
         g.setFont(MONO);
         Matcher tokens = TOKEN.matcher(row.text());
         int first = row.line() == 0 ? 11 : row.text().length() - row.text().stripLeading().length();
         while(tokens.find()) {
            String token = tokens.group();
            char lead = token.charAt(0);
            Color color = TEXT;
            if(row.line() == 0 && tokens.start() < first) color = DIM;
            else if(token.startsWith("//") || token.startsWith("/*")) color = MUTED;
            else if(lead == '"' || lead == '\'') color = MINT;
            else if(lead == '$' || lead == '%' || Character.isDigit(lead)) color = GOLD;
            else if(assembly && tokens.start() == first) color = row.text().startsWith(":", tokens.end()) ? MINT : PURPLE;
            else if(TYPES.contains(token) || lead == '#') color = BLUE;
            else if(KEYWORDS.contains(token)) color = PURPLE;
            else if(row.text().startsWith("(", tokens.end())) color = MINT;
            g.setColor(color);
            g.drawString(token, PAD + tokens.start() * cell, 16);
         }
      }
   }
}
