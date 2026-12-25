package kickc.debugger;

import kickc.ide.ui.Docking;
import kickc.ide.ui.ToolRow;
import kickc.runtime.KeyboardBridge;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import static kickc.debugger.Disassembler.hex;
import static kickc.ide.ui.Docking.Slot.*;
import static kickc.ide.ui.Ui.*;

/** Stopped-state inspectors. Never make live machine reads from Swing. */
final class Inspection {
   private final Docking docks;
   private final JTextField expression = field("C name, array[index], $0400 or %X", 13);
   private final JTextField address = field("Address in hex", 7);
   private final JTextField pc = field("Toggle a breakpoint at a hex address", 6);
   private final List<String> watches = new ArrayList<>();
   private final JTable watch = table("Watch", "Value", "Location", "Type", "Storage", "Scope");
   private final JCheckBox locals = new JCheckBox("Locals", true);
   private final JCheckBox parameters = new JCheckBox("Parameters", true);
   private final Map<String, Variables.Value> previousValues = new HashMap<>();
   private DebugBackend.Stop previous;
   private final JTable variables = table("Variable", "Value", "Location", "Declaration");
   private final JTable stack = table("PC", "Call stack");
   private final JTable breaks = table("PC", "Breakpoint");
   private final JTable registers = table("Register", "Hex", "Decimal");
   private final JLabel flags = label("–", GOLD);
   private final JLabel cycles = label("0 cycles", DIM);
   private final Memory memory = new Memory();
   private final JTable bytes = new JTable(memory);
   private final MemoryMapPanel memoryMap;
   private final JTextArea output = new JTextArea();
   private final DebugDisplay screen = new DebugDisplay("RT display", 1);
   private final List<DebugDisplay> displays = new ArrayList<>();
   private Variables symbols = Variables.empty();
   private DebugMap map = DebugMap.empty();
   private DebugBackend.Stop state;

   Inspection(Docking docks, IntConsumer navigate, Consumer<List<Integer>> toggle) {
      this.docks = docks;
      docks.addView("RT display", DISPLAY, screen);
      JPanel watchPane = pane(watch);
      JPanel bar = new JPanel(new BorderLayout(6, 0));
      bar.setBorder(new EmptyBorder(4, 6, 4, 6));
      JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
      for(var filter : List.of(locals, parameters)) {
         filter.setToolTipText("Automatically watch " + filter.getText().toLowerCase(java.util.Locale.ROOT)
               + " in the active procedure");
         filter.addActionListener(e -> refreshWatches());
         filters.add(filter);
      }
      bar.add(filters, BorderLayout.WEST);
      bar.add(expression);
      expression.addActionListener(e -> addWatch(expression.getText()));
      JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
      tools.add(button(action("+ Add", null, () -> addWatch(expression.getText()))));
      Action remove = action("Remove", null, () -> {
         int row = watch.getSelectedRow();
         if(row >= 0 && row < watches.size()) {
            watches.remove(row);
            refreshValues();
         }
      });
      tools.add(button(remove));
      remove.setEnabled(false);
      watch.getSelectionModel().addListSelectionListener(e ->
            remove.setEnabled(watch.getSelectedRow() >= 0 && watch.getSelectedRow() < watches.size()));
      styleWatches();
      watch.getInputMap().put(KeyStroke.getKeyStroke("DELETE"), "remove");
      watch.getActionMap().put("remove", remove);
      bar.add(tools, BorderLayout.EAST);
      watchPane.add(bar, BorderLayout.NORTH);
      docks.addView("Watches", INSPECT, watchPane);
      JPanel vars = pane(variables);
      vars.add(label("  Double-click a variable to add a watch", DIM), BorderLayout.SOUTH);
      docks.addView("Variables", INSPECT, vars);
      doubleClick(variables, name -> addWatch(name));
      doubleClick(watch, name -> {
         expression.setText(name);
         expression.selectAll();
         expression.requestFocusInWindow();
      });
      style(bytes);
      bytes.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
      onChange(bytes, () -> {
         int cell = bytes.getFontMetrics(bytes.getFont()).charWidth('0');
         int addressWidth = Math.max(72, Math.max(cell * 5, bytes.getFontMetrics(FONT).stringWidth("Address")) + 16);
         for(int col = 0; col <= 8; col++)
            bytes.getColumnModel().getColumn(col).setPreferredWidth(col == 0 ? addressWidth : Math.max(39, cell * 2 + 16));
      });
      JPanel ram = pane(bytes);
      JPanel go = new ToolRow(5, 5);
      address.setText("$0400");
      go.add(label("Address", DIM));
      go.add(address);
      address.addActionListener(e -> {
         try {
            int value = parseAddress(address.getText());
            bytes.changeSelection(value / 8, 1 + value % 8, false, false);
            bytes.scrollRectToVisible(bytes.getCellRect(value / 8, 1 + value % 8, true));
         } catch(IllegalArgumentException ex) { log(ex.getMessage()); }
      });
      go.add(button(action("Go", null, address::postActionEvent)));
      ram.add(go, BorderLayout.NORTH);
      docks.addView("Memory", INSPECT, ram);
      memoryMap = new MemoryMapPanel(value -> {
         docks.showView("Memory");
         address.setText(hex(value));
         address.postActionEvent();
      });
      docks.addView("Memory map", INSPECT, memoryMap);
      output.setEditable(false);
      output.setBackground(BG);
      onChange(output, () -> output.setFont(MONO.deriveFont(MONO.getSize2D() - 2)));
      output.setBorder(new EmptyBorder(8, 8, 8, 8));
      output.setLineWrap(true);
      output.setWrapStyleWord(true);
      docks.addView("Output", INSPECT, scroll(output));

      for(var table : List.of(stack, breaks)) {
         onChange(table, () -> {
            int width = Math.max(75, table.getFontMetrics(table.getFont()).stringWidth("$FFFF") + 16);
            var pcColumn = table.getColumnModel().getColumn(0);
            pcColumn.setMaxWidth(width);
            pcColumn.setPreferredWidth(width);
         });
      }
      doubleClick(stack, addr -> navigate.accept(parseAddress(addr)));
      doubleClick(breaks, addr -> navigate.accept(parseAddress(addr)));
      docks.addView("Call stack", STACK, pane(stack));
      JPanel points = pane(breaks);
      JPanel edit = new ToolRow(4, 4);
      pc.setText("$0801");
      edit.add(pc);
      pc.addActionListener(e -> {
         if(state == null) return;
         try { toggle.accept(List.of(parseAddress(pc.getText()))); }
         catch(IllegalArgumentException ex) { log(ex.getMessage()); }
      });
      edit.add(button(action("Toggle", null, pc::postActionEvent)));
      edit.add(button(action("Remove", null, () -> {
         int row = breaks.getSelectedRow();
         if(state != null && row >= 0) toggle.accept(List.of(parseAddress(breaks.getValueAt(row, 0).toString())));
      })));
      points.add(edit, BorderLayout.SOUTH);
      docks.addView("Breakpoints", STACK, points);
      JPanel cpu = pane(registers);
      JPanel status = new JPanel(new BorderLayout());
      onChange(flags, () -> flags.setFont(MONO.deriveFont(MONO.getSize2D() - 1)));
      status.setBorder(new EmptyBorder(6, 9, 6, 9));
      status.add(flags);
      status.add(cycles, BorderLayout.EAST);
      cpu.add(status, BorderLayout.SOUTH);
      docks.addView("CPU", CPU, cpu);
   }

   /** Changed values and addresses stay highlighted until the next stop. */
   private void styleWatches() {
      int[] widths = {148, 122, 67, 63, 81, 80};
      for(int col = 0; col < widths.length; col++)
         watch.getColumnModel().getColumn(col).setPreferredWidth(widths[col]);
      TableCellRenderer base = watch.getDefaultRenderer(Object.class);
      watch.setDefaultRenderer(Object.class, (table, value, selected, focused, row, col) -> {
         JLabel cell = (JLabel)base.getTableCellRendererComponent(table, value, selected, focused, row, col);
         if(col >= 4) cell.setFont(FONT);
         if(col == 4) cell.setForeground(switch(value.toString()) {
            case "Register" -> PURPLE;
            case "Zero page" -> MINT;
            case "Memory" -> BLUE;
            default -> DIM;
         });
         if(col == 5) cell.setForeground(DIM);
         Variables.Value before = previousValues.get(table.getValueAt(row, 0));
         if(before != null && !before.address().isEmpty() && !table.getValueAt(row, 2).toString().isEmpty()) {
            String old = col == 1 ? before.value() : col == 2 ? before.address() : null;
            if(old != null && !old.equals(value)) {
               cell.setForeground(GOLD);
               cell.setToolTipText("Previous " + old + "   →   " + value);
            }
         }
         return cell;
      });
   }

   static int parseAddress(String text) {
      try {
         int value = Integer.parseInt(text.trim().replaceFirst("^(?:[$]|0[xX])", ""), 16);
         if(value >= 0 && value <= 65535) return value;
      } catch(NumberFormatException ignored) { }
      throw new IllegalArgumentException("Expected a hexadecimal address from $0000 to $FFFF.");
   }

   /** Release the last program and snapshot when its project closes. */
   void clear() {
      state = null;
      previous = null;
      previousValues.clear();
      symbols = Variables.empty();
      map = DebugMap.empty();
      watches.clear();
      expression.setText("");
      address.setText("$0400");
      pc.setText("$0801");
      output.setText("");
      for(JTable table : List.of(watch, variables, stack, breaks, registers)) clear(table);
      flags.setText("–");
      cycles.setText("0 cycles");
      memory.fireTableDataChanged();
      bytes.clearSelection();
      bytes.scrollRectToVisible(bytes.getCellRect(0, 0, true));
      memoryMap.reset();
      frame(null);
   }

   void load(Variables symbols, DebugMap map, boolean sameProgram) {
      this.map = map;
      memoryMap.reset();
      this.symbols = symbols;
      output.setText("");
      state = null;
      if(!sameProgram) watches.clear();
      map.warnings().forEach(this::log);
      symbols.warnings().forEach(this::log);
   }

   void log(String message) {
      output.append(message + "\n");
      output.setCaretPosition(output.getDocument().getLength());
   }

   void addWatch(String text) {
      String name = text.strip();
      if(name.isEmpty()) return;
      if(!watches.contains(name)) watches.add(name);
      expression.setText("");
      docks.showView("Watches");
      refreshWatches();
      if(state != null) {
         int row = watches.indexOf(name);
         watch.setRowSelectionInterval(row, row);
         watch.scrollRectToVisible(watch.getCellRect(row, 0, true));
      }
   }

   void focusWatch() {
      docks.showView("Watches");
      expression.requestFocusInWindow();
   }

   /** A snapshot for the history worker. Only explicit expressions belong in saved settings. */
   record WatchSelection(List<String> pinned, boolean locals, boolean parameters) {
      Map<String, String> rows(Variables symbols, DebugState state) {
         var rows = new LinkedHashMap<String, String>();
         for(String name : pinned) rows.put(name, "Pinned");
         for(var member : symbols.automatic(state, locals, parameters))
            rows.putIfAbsent(member.name(), member.parameter() ? "Parameter" : "Local");
         return rows;
      }
   }

   WatchSelection watchSelection() {
      return new WatchSelection(List.copyOf(watches), locals.isSelected(), parameters.isSelected());
   }

   void setWatches(List<String> names, boolean showLocals, boolean showParameters) {
      locals.setSelected(showLocals);
      parameters.setSelected(showParameters);
      watches.clear();
      watches.addAll(names);
      refreshWatches();
   }

   String tooltip(String name) {
      if(state == null) return null;
      var v = symbols.inspect(name, state);
      if(v.value().equals("Unknown symbol")) return null;
      return (v.declaration().isBlank() ? name : v.declaration()) + "   " + v.value() + "   " + v.address();
   }

   private KeyAdapter input;
   private JMenu runtimeMenu, joystickMenu;
   private int joystickIndex;

   void addInputMenus(JMenu runtime) {
      runtimeMenu = runtime;
      runtime.add(KeyboardBridge.layoutMenu(layout -> {
         if(input instanceof KeyboardBridge keyboard) keyboard.setLayout(layout);
      }));
      joystickIndex = runtime.getItemCount();
   }

   void detachKeyboard() {
      if(input == null) return;
      for(var display : displays) {
         display.removeKeyListener(input);
         if(input instanceof FocusListener listener) display.removeFocusListener(listener);
      }
      displays.clear();
      if(input instanceof KeyboardBridge bridge) bridge.setJoysticks(null);
      if(joystickMenu != null) {
         runtimeMenu.remove(joystickMenu);
         joystickMenu = null;
      }
      input = null;
   }

   void keyboard(RuntimeProfile profile, KeyAdapter keyboard) {
      detachKeyboard();
      input = keyboard;
      screen.setName(profile.displayName());
      screen.pixelHeight = profile.displayPixelHeight();
      displays.add(screen);
      for(var view : profile.views())
         if(view.content() instanceof DebugDisplay display) displays.add(display);
      for(var display : displays) {
         display.setToolTipText(profile.keyboardHint());
         display.setFocusTraversalKeysEnabled(!profile.capturesTab());
         display.addKeyListener(keyboard);
         if(keyboard instanceof FocusListener listener) {
            display.addFocusListener(listener);
            if(display.isFocusOwner()) listener.focusGained(new FocusEvent(display, FocusEvent.FOCUS_GAINED));
         }
      }
      if(keyboard instanceof KeyboardBridge bridge && bridge.joysticks() != null) {
         joystickMenu = bridge.joysticks().menu();
         runtimeMenu.insert(joystickMenu, joystickIndex);
      }
   }

   void frame(BufferedImage image) {
      if(state == null && image != null) return;
      screen.frame(image);
   }

   void refresh(DebugBackend.Stop snapshot) {
      if(snapshot == null) {
         clear();
         return;
      }
      previous = state;
      state = snapshot;
      frame(state.display());
      memory.fireTableDataChanged();
      memoryMap.refresh(state, map);
      refreshValues();
      var model = clear(stack);
      model.addRow(new Object[]{hex(state.pc()), describe(state.pc())});
      for(int pc : state.callStack()) model.addRow(new Object[]{hex(pc), describe(pc)});
      model = clear(registers);
      for(var reg : state.processor().registers(state))
         model.addRow(new Object[]{reg.name(), reg.word() ? hex(reg.value()) : "$%02X".formatted(reg.value()), reg.value()});
      StringBuilder bits = new StringBuilder();
      for(int i = 0; i < 8; i++) {
         char flag = state.processor().flagNames().charAt(i);
         bits.append((state.flags() & (128 >> i)) == 0 ? Character.toLowerCase(flag) : flag).append(' ');
      }
      flags.setText(bits.toString());
      flags.setToolTipText(state.processor().flagDescription() + " Uppercase means set.");
      cycles.setText("%,d cycles".formatted(state.cycles()));
   }

   void breakpoints(Set<Integer> addresses) {
      var model = clear(breaks);
      for(int pc : addresses) model.addRow(new Object[]{hex(pc), describe(pc)});
   }

   private String describe(int pc) {
      var loc = map.source(pc);
      if(loc != null) return loc.file().getFileName() + ":" + loc.line();
      String label = symbols.label(pc);
      return label != null ? label : state == null ? "" : Disassembler.decode(state, pc).text();
   }

   private void refreshWatches() {
      if(state == null) return;
      var model = clear(watch);
      previousValues.clear();
      watchSelection().rows(symbols, state).forEach((name, role) -> {
         var v = symbols.inspect(name, state);
         if(previous != null) previousValues.put(name, symbols.inspect(name, previous));
         model.addRow(new Object[]{name, v.value(), v.address(), v.type(), v.storage(), role});
      });
   }

   private void refreshValues() {
      if(state == null) return;
      refreshWatches();
      var model = clear(variables);
      for(String name : symbols.names()) {
         var v = symbols.inspect(name, state);
         model.addRow(new Object[]{name, v.value(), v.address(), v.declaration()});
      }
   }

   private static void doubleClick(JTable table, Consumer<String> callback) {
      table.addMouseListener(new MouseAdapter() {
         @Override public void mouseClicked(MouseEvent e) {
            int row = table.rowAtPoint(e.getPoint());
            if(row >= 0 && e.getClickCount() == 2) callback.accept(table.getValueAt(row, 0).toString());
         }
      });
   }

   private static DefaultTableModel clear(JTable table) {
      var model = (DefaultTableModel)table.getModel();
      model.setRowCount(0);
      return model;
   }

   private static JTable table(String... columns) {
      JTable table = new JTable(new DefaultTableModel(columns, 0) {
         @Override public boolean isCellEditable(int r, int c) { return false; }
      });
      style(table);
      return table;
   }

   private static JPanel pane(JTable table) {
      JPanel panel = new JPanel(new BorderLayout());
      panel.add(scroll(table));
      return panel;
   }

   private class Memory extends AbstractTableModel {
      public int getRowCount() { return 8192; }
      public int getColumnCount() { return 9; }
      public String getColumnName(int col) { return col == 0 ? "Address" : "+" + (col - 1); }
      public Object getValueAt(int row, int col) {
         if(col == 0) return hex(row * 8);
         return state == null ? "–" : "%02X".formatted(state.memory()[row * 8 + col - 1]);
      }
   }
}
