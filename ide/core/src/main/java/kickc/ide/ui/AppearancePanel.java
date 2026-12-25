package kickc.ide.ui;

import kickc.ide.ui.Appearance.Ink;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.EnumMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import static kickc.ide.ui.Appearance.*;

/** Stages changes locally. Switching modes edits the other palette without losing work. */
final class AppearancePanel extends JPanel {
   private static final String[] families = families();
   private static final String[] fixed = java.util.Arrays.stream(families)
         .filter(name -> fixedWidth(font(name, 14))).toArray(String[]::new);

   private static String[] families() {
      var names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
      java.util.Collections.addAll(names, GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
      names.add(CODE.getFamily());
      return names.toArray(String[]::new);
   }

   private final JComboBox<String> mode = new JComboBox<>(new String[]{"Dark", "Light"});
   private final JComboBox<Integer> padding = numbers(0, MAX_PADDING);
   private final FontRow editor = new FontRow(fixed, MAX_CODE);
   private final FontRow debug = new FontRow(fixed, MAX_CODE);
   private final FontRow info = new FontRow(families, MAX_INFO);
   private final EnumMap<Ink, JButton> buttons = new EnumMap<>(Ink.class);
   private final EnumMap<Ink, Color> dark = new EnumMap<>(Ink.class), light = new EnumMap<>(Ink.class);
   private final JPanel preview = new JPanel(new BorderLayout());

   static void open(Component owner, Appearance current, Consumer<Appearance> accept) {
      var dialog = new JDialog(owner instanceof Window w ? w : SwingUtilities.getWindowAncestor(owner),
            "Appearance", Dialog.ModalityType.APPLICATION_MODAL);
      dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
      var panel = new AppearancePanel(current);
      JButton reset = new JButton("Restore defaults");
      reset.addActionListener(e -> panel.load(defaults(panel.isLight())));
      JButton cancel = new JButton("Cancel");
      cancel.addActionListener(e -> dialog.dispose());
      JButton save = new JButton("Save");
      save.addActionListener(e -> {
         dialog.dispose();
         accept.accept(panel.value());
      });
      var actions = new JPanel(new BorderLayout());
      actions.add(reset, BorderLayout.WEST);
      actions.add(row(cancel, save), BorderLayout.EAST);
      panel.add(actions, BorderLayout.SOUTH);
      dialog.setContentPane(panel);
      dialog.getRootPane().setDefaultButton(save);
      dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(), KeyStroke.getKeyStroke("ESCAPE"),
            JComponent.WHEN_IN_FOCUSED_WINDOW);
      dialog.pack();
      Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
      if(dialog.getHeight() > screen.height || dialog.getWidth() > screen.width) {
         dialog.setContentPane(Ui.scroll(panel));
         dialog.setSize(Math.min(screen.width, dialog.getWidth() + 16), Math.min(screen.height, dialog.getHeight()));
      }
      dialog.setLocationRelativeTo(owner);
      dialog.setVisible(true);
   }

   AppearancePanel(Appearance current) {
      super(new BorderLayout(0, 14));
      setBorder(new EmptyBorder(16, 18, 16, 18));
      mode.getAccessibleContext().setAccessibleName("Color mode");
      add(row(new JLabel("Color mode"), mode), BorderLayout.NORTH);
      var tabs = new JTabbedPane();
      tabs.addTab("Fonts", fonts());
      tabs.addTab("Panels", panels());
      var center = new JPanel(new BorderLayout(0, 14));
      center.add(tabs, BorderLayout.NORTH);
      // Reserve space for changing the font sizes and padding without moving Save and Cancel.
      var sampleArea = new JPanel(new GridBagLayout());
      sampleArea.setPreferredSize(new Dimension(490, 218));
      var bounds = new GridBagConstraints();
      bounds.fill = GridBagConstraints.HORIZONTAL;
      bounds.weightx = 1;
      sampleArea.add(preview, bounds);
      center.add(sampleArea);
      add(center);

      load(current);
      mode.addActionListener(e -> update());
      padding.addActionListener(e -> update());
      for(FontRow row : new FontRow[]{editor, debug, info}) {
         row.family.addActionListener(e -> update());
         row.size.addActionListener(e -> update());
      }
   }

   private static JPanel row(Component... components) {
      var panel = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
      for(Component c : components) panel.add(c);
      return panel;
   }

   private static JComboBox<Integer> numbers(int min, int max) {
      return new JComboBox<>(IntStream.rangeClosed(min, max).boxed().toArray(Integer[]::new));
   }

   private static final class FontRow {
      final JComboBox<String> family;
      final JComboBox<Integer> size;

      FontRow(String[] names, int max) {
         family = new JComboBox<>(names);
         family.setPrototypeDisplayValue("JetBrains Mono ExtraBold  ");
         size = numbers(MIN_SIZE, max);
      }

      void addTo(JPanel titles, JPanel fields, String label) {
         family.getAccessibleContext().setAccessibleName(label + " font");
         size.getAccessibleContext().setAccessibleName(label + " size");
         titles.add(new JLabel(label));
         var controls = new JPanel(new BorderLayout(8, 0));
         controls.add(family);
         controls.add(row(size, new JLabel("pt")), BorderLayout.EAST);
         fields.add(controls);
      }

      Font get() { return font((String)family.getSelectedItem(), (int)size.getSelectedItem()); }
      void set(Font font) {
         family.setSelectedItem(font.getFamily());
         size.setSelectedItem(font.getSize());
      }
   }

   private JPanel fonts() {
      var titles = new JPanel(new GridLayout(0, 1, 0, 10));
      var fields = new JPanel(new GridLayout(0, 1, 0, 10));
      editor.addTo(titles, fields, "Editor");
      debug.addTo(titles, fields, "Debugger");
      info.addTo(titles, fields, "Information");
      var form = new JPanel(new BorderLayout(8, 12));
      form.setBorder(new EmptyBorder(14, 8, 0, 8));
      var rows = new JPanel(new BorderLayout(8, 0));
      rows.add(titles, BorderLayout.WEST);
      rows.add(fields);
      form.add(rows, BorderLayout.NORTH);
      var tips = new JPanel(new GridLayout(0, 1, 0, 4));
      tips.add(Ui.label("Editor and debugger fonts are fixed-width to align code and values.", Ui.DIM));
      tips.add(Ui.label("Information covers menus, labels and build messages.", Ui.DIM));
      form.add(tips, BorderLayout.SOUTH);
      return form;
   }

   private JPanel panels() {
      var form = new JPanel(new BorderLayout(0, 12));
      form.setBorder(new EmptyBorder(14, 8, 0, 8));
      var colors = new JPanel(new GridLayout(0, 4, 12, 6));
      for(Ink ink : Ink.values()) {
         JButton button = new JButton();
         button.setHorizontalAlignment(SwingConstants.LEADING);
         button.getAccessibleContext().setAccessibleName(ink.label + " color");
         button.addActionListener(e -> {
            Color choice = JColorChooser.showDialog(this, ink.label, palette().get(ink), false);
            if(choice != null) {
               palette().put(ink, choice);
               update();
            }
         });
         buttons.put(ink, button);
         colors.add(new JLabel(ink.label));
         colors.add(button);
      }
      form.add(colors);
      padding.getAccessibleContext().setAccessibleName("Panel padding");
      form.add(row(new JLabel("Panel padding"), padding, new JLabel("px  ·  Both modes")), BorderLayout.SOUTH);
      return form;
   }

   private boolean isLight() { return mode.getSelectedIndex() == 1; }
   private EnumMap<Ink, Color> palette() { return isLight() ? light : dark; }

   void load(Appearance settings) {
      dark.putAll(settings.darkColors());
      light.putAll(settings.lightColors());
      mode.setSelectedIndex(settings.light() ? 1 : 0);
      editor.set(settings.editor());
      debug.set(settings.debug());
      info.set(settings.info());
      padding.setSelectedItem(settings.padding());
      update();
   }

   Appearance value() {
      return new Appearance(isLight(), editor.get(), debug.get(), info.get(),
            (int)padding.getSelectedItem(), dark, light);
   }

   private void update() {
      Appearance a = value();
      buttons.forEach((ink, button) -> {
         Color color = a.color(ink);
         button.setText("#%06X".formatted(color.getRGB() & 0xFFFFFF));
         button.setIcon(Ui.icon(color, g -> {
            g.fillRoundRect(1, 1, 16, 16, 4, 4);
            g.setColor(Ui.DIM);
            g.drawRoundRect(1, 1, 16, 16, 4, 4);
         }));
      });
      preview.removeAll();
      preview.setBackground(a.color(Ink.PANEL));
      preview.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(a.color(Ink.EDGE)),
            BorderFactory.createMatteBorder(0, 0, 4, 0, a.color(Ink.DIVIDER))));
      JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
      header.setBackground(a.color(Ink.HEADER));
      header.add(sample("Preview", a.info().deriveFont(Font.BOLD), a.color(Ink.ACCENT), a.color(Ink.ACTIVE)));
      header.add(sample("main.c", a.info(), a.color(Ink.DIM), a.color(Ink.HEADER)));
      preview.add(header, BorderLayout.NORTH);
      var content = new JPanel(new GridLayout(0, 1));
      content.setBackground(a.color(Ink.BACKGROUND));
      int p = a.padding();
      content.setBorder(new EmptyBorder(p, p, p, p));
      content.add(sample("byte count = 42;", a.editor(), a.color(Ink.TEXT), a.color(Ink.BACKGROUND)));
      content.add(sample("$0810   A9 2A   lda #$2A", a.debug(), a.color(Ink.TEXT), a.color(Ink.SELECT)));
      preview.add(content);
      preview.add(sample("Build complete", a.info(), a.color(Ink.TEXT), a.color(Ink.PANEL)), BorderLayout.SOUTH);
      preview.revalidate();
      preview.repaint();
   }

   private static JLabel sample(String text, Font font, Color foreground, Color background) {
      JLabel label = Ui.label(text, foreground);
      label.setOpaque(true);
      label.setFont(font);
      label.setBackground(background);
      label.setBorder(new EmptyBorder(3, 10, 3, 10));
      return label;
   }
}
