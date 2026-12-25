package kickc.runtime;

import javax.swing.*;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** CPU selection shared by the RT runner and debugger. Use on the Swing event thread. */
public final class RuntimeCpuMenu extends JMenu {
   private final Supplier<RuntimeCpu> current;
   private final Consumer<RuntimeCpu> select;
   private final JMenuItem load = new JMenuItem("Load CPU JAR…");
   private final ButtonGroup choices = new ButtonGroup();

   public RuntimeCpuMenu(String title, Supplier<RuntimeCpu> current, Consumer<RuntimeCpu> select) {
      super(title);
      this.current = current;
      this.select = select;
      add(load);
      load.addActionListener(event -> chooseJar());
      addMenuListener(new MenuListener() {
         @Override public void menuSelected(MenuEvent event) { refresh(); }
         @Override public void menuDeselected(MenuEvent event) {}
         @Override public void menuCanceled(MenuEvent event) {}
      });
      refresh();
   }

   /** Other windows in the same process can add providers while this menu is closed. */
   public void refresh() {
      List<RuntimeCpu> cpus = RuntimeCpu.available();
      if(cpus.isEmpty()) return;
      if(choices.getButtonCount() == 0) insertSeparator(0);
      for(int i = choices.getButtonCount(); i < cpus.size(); i++) {
         RuntimeCpu cpu = cpus.get(i);
         var item = new JRadioButtonMenuItem(cpu.id());
         item.setToolTipText("Changing CPU restarts the program");
         item.addActionListener(event -> select.accept(cpu));
         choices.add(item);
         insert(item, i);
      }
      RuntimeCpu selected = current.get();
      int index = cpus.indexOf(selected == null ? RuntimeCpu.defaultCpu() : selected);
      if(index >= 0) getItem(index).setSelected(true);
   }

   /** Select a single new provider only in the window that requested it. */
   void jarLoaded(List<RuntimeCpu> added) {
      if(added.size() == 1 && isEnabled()) select.accept(added.getFirst());
      refresh();
   }

   private void chooseJar() {
      var owner = SwingUtilities.getWindowAncestor(this);
      var chooser = new JFileChooser();
      chooser.setDialogTitle("Load a trusted CPU module");
      chooser.setFileFilter(new FileNameExtensionFilter("Java archive (*.jar)", "jar"));
      chooser.setAccessory(new JLabel("Only load trusted JARs. The module runs Java code."));
      if(chooser.showDialog(owner, "Load CPU JAR") != JFileChooser.APPROVE_OPTION) return;
      var jar = chooser.getSelectedFile().toPath();
      load.setEnabled(false);
      new SwingWorker<List<RuntimeCpu>, Void>() {
         @Override protected List<RuntimeCpu> doInBackground() {
            return RuntimeCpu.load(jar);
         }
         @Override protected void done() {
            load.setEnabled(true);
            try {
               var added = get();
               // A nested debugger menu can be detached while its popup is closed.
               if(owner != null && !owner.isDisplayable()) return;
               jarLoaded(added);
               if(added.size() > 1)
                  JOptionPane.showMessageDialog(owner, "Loaded " + added + ". Choose a CPU in " + getText() +
                        " to restart the program.", "CPU module", JOptionPane.INFORMATION_MESSAGE);
            } catch(InterruptedException ex) {
               Thread.currentThread().interrupt();
            } catch(ExecutionException ex) {
               JOptionPane.showMessageDialog(owner, ex.getCause().getMessage(),
                     "Cannot load CPU module", JOptionPane.ERROR_MESSAGE);
            }
         }
      }.execute();
   }
}
