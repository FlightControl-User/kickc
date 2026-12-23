package kickc.ide.ui;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.UIResource;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicBorders;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicSplitPaneUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/** Shared Swing palette, compact controls and vector toolbar icons. */
public final class Ui {
   private Ui() {}

   private static boolean light;
   public static final Color BG = tone(0x10151F, 0xFFFFFF), PANEL = tone(0x18202D, 0xEFF3F9), EDGE = tone(0x2C394D, 0xCCD5E3);
   public static final Color HEADER = tone(0x1D2D2D, 0xDFEAE8), ACTIVE_TAB = tone(0x324548, 0xFFFFFF);
   static final Color DIVIDER = tone(0x30353B, 0xC6CED6);
   public static final Color TEXT = tone(0xE2E9F4, 0x152338), DIM = tone(0xABBDD5, 0x3D506C), MUTED = tone(0x95A9C3, 0x526581);
   public static final Color MINT = tone(0x58E1C0, 0x006959), BLUE = tone(0x80BEFF, 0x125BA9), GOLD = tone(0xFFD17D, 0x874400);
   public static final Color RED = tone(0xFF758A, 0xBF2845), PURPLE = tone(0xC4A5FF, 0x703CB6), SELECT = tone(0x253D5D, 0xDCEBFA);

   /** Palette references stay valid on detached views and custom painters when the theme changes. */
   public static Color tone(int darkRgb, int lightRgb) {
      return new Color(darkRgb) {
         @Override public int getRGB() { return 0xff000000 | (light ? lightRgb : darkRgb); }
      };
   }

   public static void light(boolean enabled) {
      light = enabled;
      for(Window window : Window.getWindows()) window.repaint();
   }

   // AWT falls back to Dialog on systems without Segoe UI.
   public static final Font FONT = new Font("Segoe UI", Font.PLAIN, 13);
   public static final Font MONO = CodeFont.regular(14);

   // Swing inherits the desktop's text smoothing when available. Use the same hint
   // for the hand-painted code, gutters and memory map, including off-screen renders.
   private static Object textHint() {
      Object hint = UIManager.get(RenderingHints.KEY_TEXT_ANTIALIASING);
      return hint == null || hint == RenderingHints.VALUE_TEXT_ANTIALIAS_DEFAULT || hint == RenderingHints.VALUE_TEXT_ANTIALIAS_OFF
            ? RenderingHints.VALUE_TEXT_ANTIALIAS_ON : hint;
   }

   public static void textAntialiasing(Graphics g) {
      ((Graphics2D)g).setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, textHint());
   }

   public static void theme() {
      UIManager.put("swing.boldMetal", false);
      UIManager.put(RenderingHints.KEY_TEXT_ANTIALIASING, textHint());
      for(String key : new String[]{"Button", "ToggleButton", "Label", "MenuBar", "Menu", "MenuItem", "CheckBox", "CheckBoxMenuItem", "RadioButtonMenuItem",
            "PopupMenu", "TextField", "ToolTip", "List", "ComboBox", "Panel", "Table", "TableHeader",
            "TabbedPane", "ScrollPane", "OptionPane", "SplitPane", "Viewport", "FileChooser", "TextArea"}) {
         UIManager.put(key + ".background", PANEL);
         UIManager.put(key + ".foreground", TEXT);
         UIManager.put(key + ".font", new FontUIResource(FONT));
         UIManager.put(key + ".selectionBackground", SELECT);
         UIManager.put(key + ".selectionForeground", TEXT);
         UIManager.put(key + ".disabledForeground", MUTED);
         UIManager.put(key + ".acceleratorForeground", DIM);
         UIManager.put(key + ".acceleratorSelectionForeground", MINT);
      }
      UIManager.put("OptionPane.messageForeground", TEXT);
      UIManager.put("TextField.caretForeground", MINT);
      controlDefaults();
      UIManager.put("SplitPaneUI", BasicSplitPaneUI.class.getName());
      UIManager.put("SplitPane.background", DIVIDER);
      UIManager.put("SplitPaneDivider.border", new EmptyBorder(0, 0, 0, 0));
      UIManager.put("TabbedPaneUI", FlatTabsUI.class.getName());
      UIManager.put("TabbedPane.tabAreaBackground", PANEL);
      UIManager.put("TabbedPane.shadow", PANEL);
      UIManager.put("TabbedPane.tabInsets", new Insets(2, 10, 2, 10));
      UIManager.put("TabbedPane.tabAreaInsets", new Insets(0, 0, 0, 0));
      UIManager.put("TabbedPane.selectedTabPadInsets", new Insets(0, 0, 0, 0));
      UIManager.put("TabbedPane.contentBorderInsets", new Insets(0, 0, 0, 0));
      UIManager.put("TabbedPane.labelShift", 0);
      UIManager.put("TabbedPane.selectedLabelShift", 0);
      UIManager.put("MenuBar.gradient", null);
      UIManager.put("control", PANEL);
      UIManager.put("text", BG);
      UIManager.put("PopupMenu.border", BorderFactory.createLineBorder(EDGE));
      UIManager.put("ToolTip.border", new EmptyBorder(6, 9, 6, 9));
      UIManager.put("MenuBar.border", new EmptyBorder(2, 8, 2, 8));
      ToolTipManager.sharedInstance().setInitialDelay(300);
   }

   // Swing dialogs create their own controls. Metal also paints bevels inside combo boxes and scrollbars.
   private static void controlDefaults() {
      Border outline = new EmptyBorder(1, 1, 1, 1) {
         @Override public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            g.setColor(c.hasFocus() ? MINT : c instanceof JButton b && b.isDefaultButton() ? BLUE : EDGE);
            g.drawRect(x, y, width - 1, height - 1);
         }
      };
      Border button = BorderFactory.createCompoundBorder(outline,
            BorderFactory.createCompoundBorder(new EmptyBorder(2, 2, 2, 2), new BasicBorders.MarginBorder()));
      for(String key : new String[]{"Button", "ToggleButton"}) {
         UIManager.put(key + ".border", button);
         UIManager.put(key + ".select", SELECT);
         UIManager.put(key + ".focus", MINT);
      }
      UIManager.put("TextField.border", BorderFactory.createCompoundBorder(outline, new EmptyBorder(3, 6, 3, 6)));
      UIManager.put("TextField.background", BG);
      UIManager.put("ComboBoxUI", BasicComboBoxUI.class.getName());
      UIManager.put("ComboBox.border", outline);
      UIManager.put("ComboBox.padding", new Insets(3, 4, 3, 4));
      UIManager.put("ComboBox.buttonBackground", EDGE);
      UIManager.put("ComboBox.buttonDarkShadow", DIM);
      UIManager.put("ScrollPane.border", outline);
      UIManager.put("ScrollBarUI", ScrollBarUI.class.getName());
      UIManager.put("ScrollBar.width", 11);
      UIManager.put("ScrollBar.track", BG);
      UIManager.put("ScrollBar.trackHighlight", SELECT);
      UIManager.put("ScrollBar.thumb", tone(0x506580, 0x9EADC1));
   }

   public static JLabel label(String text, Color color) {
      JLabel label = new JLabel(text);
      label.setForeground(color);
      return label;
   }

   public static JTextField field(String hint, int columns) {
      JTextField field = new JTextField(columns);
      field.setFont(MONO);
      field.setBackground(BG);
      field.setToolTipText(hint);
      field.putClientProperty("JTextField.placeholderText", hint);
      field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(EDGE), new EmptyBorder(4, 7, 4, 7)));
      return field;
   }

   public static Action action(String name, String key, Runnable task) {
      Action action = new AbstractAction(name) {
         @Override public void actionPerformed(ActionEvent e) { task.run(); }
      };
      if(key != null) action.putValue(Action.ACCELERATOR_KEY, KeyStroke.getKeyStroke(key));
      return action;
   }

   public static JButton button(Action action) {
      JButton button = new JButton(action) {
         @Override protected void paintComponent(Graphics g) {
            boolean primary = getClientProperty("primary") != null && isEnabled();
            setForeground(primary ? BG : TEXT);
            g.setColor(primary ? MINT : getModel().isRollover() && isEnabled() ? SELECT : getBackground());
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            super.paintComponent(g);
         }
      };
      button.setContentAreaFilled(false);
      button.setBorder(new EmptyBorder(6, 9, 6, 9));
      button.setFocusable(false);
      button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
      Object key = action.getValue(Action.ACCELERATOR_KEY);
      button.setToolTipText(action.getValue(Action.NAME) + (key == null ? "" : "   " + key.toString().replace("pressed ", "")));
      return button;
   }

   public static JScrollPane scroll(JComponent component) {
      JScrollPane pane = new JScrollPane(component);
      pane.setBorder(BorderFactory.createEmptyBorder());
      pane.getViewport().setBackground(BG);
      pane.getVerticalScrollBar().setUnitIncrement(20);
      pane.getHorizontalScrollBar().setUnitIncrement(20);
      return pane;
   }

   /** Keep Swing's tab layout and keyboard navigation without its raised tab and content frames. */
   public static final class FlatTabsUI extends BasicTabbedPaneUI {
      private static final Color SELECTED = tone(0x303D50, 0xFFFFFF);

      public static ComponentUI createUI(JComponent c) { return new FlatTabsUI(); }

      @Override protected JButton createScrollButton(int direction) {
         // JTabbedPane treats a button without UIResource as another document.
         class Arrow extends BasicArrowButton implements UIResource {
            Arrow(int side) {
               super(side, PANEL, MUTED, DIM, PANEL);
               setBorder(new EmptyBorder(0, 0, 0, 0));
            }
            @Override public Dimension getPreferredSize() { return new Dimension(22, 24); }
         }
         return new Arrow(direction);
      }

      @Override protected void paintTabBackground(Graphics g, int placement, int index, int x, int y, int w, int h, boolean selected) {
         g.setColor(selected ? SELECTED : tabPane.getBackgroundAt(index));
         g.fillRect(x, y, w, h);
      }

      @Override protected void paintTabBorder(Graphics g, int placement, int index, int x, int y, int w, int h, boolean selected) {}
      @Override protected void paintContentBorder(Graphics g, int placement, int selected) {}

      @Override protected void paintFocusIndicator(Graphics g, int placement, Rectangle[] tabs, int index,
                                                    Rectangle icon, Rectangle text, boolean selected) {
         if(tabPane.hasFocus() && index == getFocusIndex()) {
            g.setColor(DIM);
            g.drawLine(text.x, text.y + text.height, text.x + text.width, text.y + text.height);
         }
      }
   }

   public static final class ScrollBarUI extends BasicScrollBarUI {
      public static ComponentUI createUI(JComponent c) { return new ScrollBarUI(); }

      @Override protected JButton createDecreaseButton(int direction) { return zero(); }
      @Override protected JButton createIncreaseButton(int direction) { return zero(); }
      private JButton zero() {
         JButton button = new JButton();
         button.setPreferredSize(new Dimension());
         return button;
      }

      @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
         if(r.isEmpty() || !c.isEnabled()) return;
         g.setColor(isDragging || isThumbRollover() ? MUTED : thumbColor);
         g.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 7, 7);
      }
   }

   public static void style(JTable table) {
      table.setFont(MONO.deriveFont(13f));
      table.setBackground(BG);
      table.setShowGrid(false);
      table.setIntercellSpacing(new Dimension(0, 0));
      table.setRowHeight(25);
      table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
      table.getTableHeader().setReorderingAllowed(false);
      table.getTableHeader().setPreferredSize(new Dimension(0, 26));
      DefaultTableCellRenderer header = new DefaultTableCellRenderer() {
         @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus, int row, int column) {
            super.getTableCellRendererComponent(t, value, false, false, row, column);
            setFont(FONT.deriveFont(12f));
            setBorder(new EmptyBorder(0, 8, 0, 0));
            return this;
         }
      };
      header.setForeground(DIM);
      header.setBackground(PANEL);
      table.getTableHeader().setDefaultRenderer(header);
      table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
         @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus, int row, int column) {
            super.getTableCellRendererComponent(t, value, selected, false, row, column);
            setBorder(new EmptyBorder(0, 8, 0, 3));
            setBackground(selected ? SELECT : row % 2 == 0 ? BG : tone(0x131A26, 0xF5F8FC));
            setForeground(column == 0 ? BLUE : column == 1 ? MINT : TEXT);
            setToolTipText(value == null ? null : value.toString());
            return this;
         }
      });
   }

   public static BufferedImage mark() {
      BufferedImage icon = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
      Graphics2D g = icon.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g.setColor(MINT);
      g.fillRoundRect(0, 0, 64, 64, 16, 16);
      g.setColor(BG);
      g.setStroke(new BasicStroke(7));
      g.drawLine(18, 12, 18, 52);
      g.drawPolyline(new int[]{46, 26, 46}, new int[]{14, 32, 50}, 3);
      g.dispose();
      return icon;
   }

   public static Icon icon(Color color, Consumer<Graphics2D> painter) {
      return new Icon() {
         public int getIconWidth() { return 18; }
         public int getIconHeight() { return 18; }
         public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D)graphics.create(x, y, 18, 18);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(c.isEnabled() ? color : MUTED);
            g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            painter.accept(g);
            g.dispose();
         }
      };
   }

   public static void restoreBounds(Window window, String bounds) {
      if(bounds == null || window == null) return;
      try {
         int[] d = java.util.Arrays.stream(bounds.split(",")).mapToInt(Integer::parseInt).toArray();
         if(d.length != 4 || d[2] < 160 || d[3] < 100) return;
         for(GraphicsDevice device : GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices()) {
            Rectangle screen = device.getDefaultConfiguration().getBounds();
            if(screen.contains(d[0] + 40, d[1] + 12)) {
               window.setBounds(d[0], d[1], Math.min(d[2], screen.width), Math.min(d[3], screen.height));
               window.validate();
               return;
            }
         }
      } catch(NumberFormatException ignored) { }
   }
}
