package kickc.ide.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.ArrayList;
import static kickc.ide.ui.Ui.*;

/** Independent tab groups in resizable splits. Each view is a single component, even when detached. */
public final class Docking extends JPanel {
   public enum Slot {
      SOURCE("Top left"), ASM("Top middle"), DISPLAY("Top right"),
      INSPECT("Bottom left"), STACK("Bottom middle"), CPU("Bottom right");
      final String title;
      Slot(String title) { this.title = title; }
   }

   private final Map<Slot, Group> groups = new LinkedHashMap<>();
   private final Map<String, View> views = new LinkedHashMap<>();
   private final ArrayList<JSplitPane> splits = new ArrayList<>();
   public enum Layout { DEBUG, EDIT }
   public interface FocusableView { void focusCode(); }

   private final String product;

   private static void pad(JComponent panel) {
      onChange(panel, () -> {
         int p = padding();
         panel.setBorder(new EmptyBorder(p, p, p, p));
      });
   }

   public Docking(String product) {
      this(product, Layout.DEBUG);
   }

   public Docking(String product, Layout layout) {
      super(new BorderLayout());
      this.product = product;
      setBackground(DIVIDER);
      for(Slot slot : Slot.values()) groups.put(slot, new Group());
      if(layout == Layout.EDIT) {
         groups.remove(Slot.STACK);
         groups.remove(Slot.CPU);
         var editor = split(JSplitPane.HORIZONTAL_SPLIT, groups.get(Slot.SOURCE), groups.get(Slot.ASM), 0.23);
         var top = split(JSplitPane.HORIZONTAL_SPLIT, editor, groups.get(Slot.DISPLAY), 0.82);
         add(split(JSplitPane.VERTICAL_SPLIT, top, groups.get(Slot.INSPECT), 0.76));
      } else {
         var top = row(Slot.SOURCE, Slot.ASM, Slot.DISPLAY, 0.51);
         var bottom = row(Slot.INSPECT, Slot.STACK, Slot.CPU, 0.61);
         add(split(JSplitPane.VERTICAL_SPLIT, top, bottom, 0.65));
      }
   }

   private JPanel row(Slot first, Slot second, Slot third, double fraction) {
      JPanel panel = new JPanel(new BorderLayout());
      panel.add(split(JSplitPane.HORIZONTAL_SPLIT, split(JSplitPane.HORIZONTAL_SPLIT,
            groups.get(first), groups.get(second), fraction), groups.get(third), 0.70));
      panel.setMinimumSize(new Dimension(0, 0));
      return panel;
   }

   private JSplitPane split(int orientation, Component left, Component right, double fraction) {
      JSplitPane pane = new JSplitPane(orientation, true, left, right) {
         private boolean positioned;
         @Override public void doLayout() {
            if(!positioned && getWidth() > 0 && getHeight() > 0) {
               setDividerLocation(fraction);
               positioned = true;
            }
            super.doLayout();
         }
      };
      pane.setBorder(null);
      pane.setMinimumSize(new Dimension(0, 0));
      pane.setResizeWeight(fraction);
      pane.setDividerSize(5);
      splits.add(pane);
      return pane;
   }

   public void addView(String name, Slot slot, JComponent content) {
      View view = new View(name, slot, content);
      views.put(name, view);
      boolean empty = groups.get(slot).tabs.getComponentCount() == 0;
      view.dock(slot, empty);
   }

   public void showView(String name) { views.get(name).show(); }
   public void removeView(String name) {
      View view = views.remove(name);
      if(view != null) view.remove();
   }
   public void displayName(String id, String name) {
      View view = views.get(id);
      view.title.setText(name);
      if(view.floating != null) view.floating.setTitle(name + "  ·  " + product);
   }
   public boolean isDetachedWindow(Window window) {
      return views.values().stream().anyMatch(view -> view.floating == window);
   }
   public void move(String name, Slot slot) { views.get(name).dock(slot, true); }
   public void hideView(String name) { views.get(name).remove(); }
   public boolean visible(String name) { return views.get(name).content.getParent() != null; }

   public JMenu menu() {
      JMenu menu = new JMenu("Window");
      populate(menu);
      return menu;
   }

   public void populate(JMenu menu) {
      menu.removeAll();
      for(View view : views.values()) menu.add(Ui.action(view.title.getText(), null, view::show));
      menu.addSeparator();
      menu.add(Ui.action("Reset layout", null, this::reset));
   }

   public void reset() {
      views.values().forEach(View::remove);
      for(View view : views.values()) view.dock(view.home, groups.get(view.home).tabs.getComponentCount() == 0);
      for(JSplitPane pane : splits) pane.setDividerLocation(pane.getResizeWeight());
   }

   public void save(Properties p) {
      for(View v : views.values()) {
         String key = "view." + v.name;
         p.setProperty(key, v.slot.name());
         if(v.floating != null) {
            Rectangle r = v.floating.getBounds();
            p.setProperty(key + ".float", r.x + "," + r.y + "," + r.width + "," + r.height);
         } else if(!visible(v.name)) p.setProperty(key + ".hidden", "true");
         else p.setProperty(key + ".order", Integer.toString(groups.get(v.slot).tabs.getComponentZOrder(v.title)));
      }
      groups.forEach((slot, group) -> {
         if(group.selected != null) p.setProperty("active." + slot, group.selected.name);
      });
      for(int i = 0; i < splits.size(); i++) {
         JSplitPane pane = splits.get(i);
         int size = pane.getOrientation() == JSplitPane.HORIZONTAL_SPLIT ? pane.getWidth() : pane.getHeight();
         if(size > pane.getDividerSize())
            p.setProperty("split." + i, Double.toString((double)pane.getDividerLocation() / (size - pane.getDividerSize())));
      }
   }

   public void restore(Properties p) {
      views.values().forEach(View::remove);
      var ordered = new ArrayList<>(views.values());
      ordered.sort(java.util.Comparator.comparingInt(v -> {
         try { return Integer.parseInt(p.getProperty("view." + v.name + ".order", "100")); }
         catch(NumberFormatException e) { return 100; }
      }));
      for(View v : ordered) {
         String key = "view." + v.name;
         try { v.slot = Slot.valueOf(p.getProperty(key, v.home.name())); }
         catch(IllegalArgumentException ex) { v.slot = v.home; }
         if(!groups.containsKey(v.slot)) v.slot = v.home;
         if(Boolean.parseBoolean(p.getProperty(key + ".hidden"))) continue;
         v.dock(v.slot, groups.get(v.slot).selected == null);
         if(p.containsKey(key + ".float") && !GraphicsEnvironment.isHeadless()) {
            v.detach(null);
            Ui.restoreBounds(v.floating, p.getProperty(key + ".float"));
         }
      }
      groups.forEach((slot, group) -> {
         View v = views.get(p.getProperty("active." + slot));
         if(v != null && v.content.getParent() == group.cards) group.select(v);
      });
      for(int i = splits.size() - 1; i >= 0; i--) {
         JSplitPane pane = splits.get(i);
         double ratio = pane.getResizeWeight();
         try { ratio = Double.parseDouble(p.getProperty("split." + i, "")); }
         catch(NumberFormatException ignored) { }
         pane.setDividerLocation(ratio >= 0 && ratio <= 1 ? ratio : pane.getResizeWeight());
         pane.doLayout();
      }
   }

   private final class Group extends JPanel {
      final JPanel tabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
      final JPanel cards = new JPanel(new CardLayout());
      final JPopupMenu overflow = new JPopupMenu();
      View selected;

      Group() {
         super(new BorderLayout());
         setMinimumSize(new Dimension(120, 80));
         JPanel header = new JPanel(new BorderLayout());
         header.setBackground(HEADER);
         tabs.setOpaque(false);
         header.add(tabs);
         JButton options = button(Ui.action("…", null, () -> {}));
         options.setBackground(HEADER);
         options.setBorder(new EmptyBorder(4, 9, 4, 9));
         options.setToolTipText("Move, detach or close this view");
         options.addActionListener(event -> {
            overflow.removeAll();
            for(View view : views.values())
               if(view.content.getParent() == cards) overflow.add(Ui.action(view.title.getText(), null, view::show));
            if(selected != null) {
               overflow.addSeparator();
               selected.options(overflow);
               overflow.show(options, 0, options.getHeight());
            }
         });
         header.add(options, BorderLayout.EAST);
         add(header, BorderLayout.NORTH);
         JLabel empty = label("Drop a tab here", MUTED);
         empty.setHorizontalAlignment(SwingConstants.CENTER);
         cards.add(empty, "empty");
         cards.setBackground(BG);
         pad(cards);
         add(cards);
      }

      void select(View view) {
         selected = view;
         ((CardLayout)cards.getLayout()).show(cards, view == null ? "empty" : view.name);
         for(Component tab : tabs.getComponents()) {
            boolean active = view != null && tab == view.title;
            tab.setForeground(active ? MINT : DIM);
            tab.setBackground(active ? ACTIVE_TAB : HEADER);
         }
         revalidate();
         repaint();
      }
   }

   private final class View {
      final String name;
      final Slot home;
      final JComponent content;
      final JLabel title;
      Slot slot;
      JDialog floating;

      View(String name, Slot home, JComponent content) {
         this.name = name;
         this.home = this.slot = home;
         this.content = content;
         title = label(name, DIM);
         title.setOpaque(true);
         title.setBorder(new EmptyBorder(4, 10, 4, 10));
         onChange(title, () -> title.setFont(FONT.deriveFont(Font.BOLD)));
         title.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
         title.setToolTipText("Drag to dock • Double-click to detach • Right-click for options");
         MouseAdapter mouse = new MouseAdapter() {
            Point start;
            @Override public void mousePressed(MouseEvent e) {
               View.this.show();
               if(SwingUtilities.isRightMouseButton(e)) {
                  JPopupMenu popup = new JPopupMenu();
                  options(popup);
                  popup.show(title, e.getX(), e.getY());
               } else if(e.getClickCount() == 2) {
                  detach(null);
               } else start = e.getLocationOnScreen();
            }
            @Override public void mouseReleased(MouseEvent e) {
               if(start == null) return;
               Point end = e.getLocationOnScreen();
               double distance = start.distance(end);
               start = null;
               if(distance < 10) return;
               Point point = new Point(end);
               SwingUtilities.convertPointFromScreen(point, Docking.this);
               for(var item : groups.entrySet()) {
                  Group group = item.getValue();
                  if(group.contains(SwingUtilities.convertPoint(Docking.this, point, group))) {
                     dock(item.getKey(), true);
                     return;
                  }
               }
               if(!Docking.this.contains(point)) detach(end);
            }
         };
         title.addMouseListener(mouse);
      }

      void options(JPopupMenu popup) {
         JMenu move = new JMenu("Dock in");
         for(Slot destination : groups.keySet())
            move.add(Ui.action(destination.title, null, () -> dock(destination, true)));
         popup.add(move);
         popup.add(Ui.action("Detach", null, () -> detach(null)));
         popup.add(Ui.action("Close view", null, this::remove));
      }

      void show() {
         if(floating != null) floating.toFront();
         else if(content.getParent() == null) dock(slot, true);
         else groups.get(slot).select(this);
         if(content instanceof FocusableView view) view.focusCode();
      }

      void remove() {
         if(floating != null) {
            floating.getContentPane().remove(content);
            floating.dispose();
            floating = null;
         } else {
            Group group = groups.get(slot);
            group.cards.remove(content);
            group.tabs.remove(title);
            if(group.selected == this)
               group.select(views.values().stream().filter(v -> v.content.getParent() == group.cards).findFirst().orElse(null));
            group.revalidate();
            group.repaint();
         }
      }

      void dock(Slot destination, boolean activate) {
         // Hidden views weren't part of a window when its default font changed.
         if(content.getParent() == null) Ui.refreshFonts(content);
         remove();
         slot = destination;
         Group group = groups.get(slot);
         group.tabs.add(title);
         group.cards.add(content, name);
         group.select(activate ? this : group.selected);
      }

      void detach(Point location) {
         remove();
         floating = new JDialog(SwingUtilities.getWindowAncestor(Docking.this), title.getText() + "  ·  " + product);
         pad(floating.getRootPane());
         floating.add(content);
         content.setVisible(true);
         floating.add(button(Ui.action("Dock in " + slot.title, null, () -> dock(slot, true))), BorderLayout.SOUTH);
         floating.setSize(610, 470);
         if(location == null) floating.setLocationRelativeTo(Docking.this);
         else floating.setLocation(location.x - 40, location.y - 20);
         floating.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
         floating.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { dock(slot, true); }
         });
         floating.setVisible(true);
      }
   }
}
