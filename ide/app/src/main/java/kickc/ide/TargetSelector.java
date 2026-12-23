package kickc.ide;

import kickc.ide.compiler.KickCCompiler.Machine;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Map;

import static kickc.ide.ui.Ui.*;

/** The same .tgt names and descriptions are available at creation and in the project toolbar. */
final class TargetSelector extends JComboBox<String> {
   private Map<String, Machine> machines = Map.of();

   TargetSelector() {
      setName("Target");
      getAccessibleContext().setAccessibleName("Target machine");
      setMaximumRowCount(15);
      setRenderer(new DefaultListCellRenderer() {
         @Override public Component getListCellRendererComponent(JList<?> list, Object value, int i, boolean selected, boolean focus) {
            super.getListCellRendererComponent(list, value, i, selected, focus);
            setBorder(new EmptyBorder(3, 6, 3, 6));
            putClientProperty("html.disable", true);
            if(value != null && !machines.containsKey(value)) setForeground(RED);
            return this;
         }
      });
   }

   void load(Map<String, Machine> machines, String id) {
      this.machines = machines;
      var model = new DefaultComboBoxModel<>(machines.keySet().toArray(String[]::new));
      // Keep a missing project target visible. Never silently build for the first available machine.
      model.setSelectedItem(id);
      setModel(model);
      describe();
   }

   String id() { return (String)getSelectedItem(); }
   boolean available() { return id() != null && machines.containsKey(id()); }

   boolean canDebug() {
      return available() && Debugger.supports(id()) && "prg".equals(machines.get(id()).extension());
   }

   void describe() {
      if(!available()) {
         setToolTipText("Missing or invalid " + id() + ".tgt · Choose another target or refresh the project");
         return;
      }
      Machine machine = machines.get(id());
      setToolTipText(machine.description() + "   ·   " + machine.cpu() + "   ·   " + machine.link()
            + "   ·   ." + machine.extension() + (canDebug() ? "   ·   Debug available" : "   ·   Build only"));
   }

   JPanel details() {
      JPanel panel = new JPanel(new BorderLayout(0, 10));
      panel.setBorder(new EmptyBorder(8, 14, 8, 6));
      JPanel choice = new JPanel(new BorderLayout(0, 6));
      choice.add(label("Target machine", MINT), BorderLayout.NORTH);
      choice.add(this);
      panel.add(choice, BorderLayout.NORTH);
      JTextArea info = new JTextArea(9, 22);
      info.setLineWrap(true);
      info.setWrapStyleWord(true);
      info.setEditable(false);
      info.setFocusable(false);
      info.setForeground(DIM);
      panel.add(info);
      Runnable update = () -> {
         describe();
         Machine machine = machines.get(id());
         info.setText(machine.description() + "\n\nCPU   " + machine.cpu() + "\nLayout   " + machine.link()
               + "\nOutput   ." + machine.extension() + "\n\n"
               + (canDebug() ? "KickC-Debug available" : "Build only"));
      };
      addActionListener(e -> update.run());
      update.run();
      return panel;
   }
}
