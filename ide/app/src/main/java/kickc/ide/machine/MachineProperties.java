package kickc.ide.machine;

import kickc.SourceLoader;
import kickc.ide.compiler.MachineFile;
import kickc.model.TargetCpu;
import kickc.model.values.StringEncoding;

import javax.json.Json;
import javax.json.JsonObject;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static kickc.ide.ui.Ui.*;

/** A project edits its own copy of the active KickC target definition. */
public final class MachineProperties extends JPanel {
   private final JsonObject source;
   private final Map<String, Supplier<String>> fields = new LinkedHashMap<>();
   private final MachineTables tables;
   private final MachineFile machine;
   private final LinkerEditor linker;

   MachineProperties(MachineFile machine, JsonObject source, List<String> scripts) {
      super(new BorderLayout(0, 10));
      this.machine = machine;
      this.source = source;
      tables = new MachineTables(source);
      var tabs = new JTabbedPane();
      tabs.setPreferredSize(new Dimension(832, 540));
      add(tabs);

      JPanel general = form(tabs, "Machine");
      text(general, "description", "Description", "Description shown when selecting a machine");
      choice(general, "cpu", "CPU", "Processor and permitted instructions",
            Arrays.stream(TargetCpu.values()).map(Enum::name).toList());
      text(general, "start_address", "Start address", "For example 0x0801. Used by %P in the layout script.");
      text(general, "extension", "Output extension", "File extension without a leading dot, for example prg");
      text(general, "emulator", "Emulator", "KickC emulator command. Suggested in Build → Debug configuration.");

      linker = new LinkerEditor(machine, scripts, source.getString("link", ""), fields.get("start_address"), tables::reservedAddresses);
      fields.put("link", linker::name);
      tabs.addTab("Layout", linker);
      tabs.setToolTipTextAt(tabs.indexOfComponent(linker), "Edit Kick Assembler directives in the selected .ld file");
      tabs.addChangeListener(e -> {
         if(tabs.getSelectedComponent() == linker) linker.refresh();
      });

      JPanel code = form(tabs, "Code generation");
      choice(code, "encoding", "String encoding", "Leave blank for the compiler default",
            Arrays.stream(StringEncoding.values()).map(e -> e.name).toList());
      text(code, "interrupt", "Interrupt type", "Default interrupt handler convention, for example hardware_all");
      text(code, "var_model", "Variable model", "Comma-separated KickC var_model settings");
      choice(code, "struct_model", "Struct model", "Default representation of structs", List.of("classic", "unwind"));
      tables.addTabs(tabs);
   }

   private static JPanel form(JTabbedPane tabs, String title) {
      var panel = new JPanel(new GridBagLayout());
      panel.setBorder(new EmptyBorder(10, 12, 10, 12));
      tabs.addTab(title, panel);
      return panel;
   }

   private void text(JPanel form, String key, String title, String hint) {
      JTextField input = new JTextField(26);
      onChange(input, () -> input.setFont(EDITOR));
      input.setToolTipText(hint);
      input.setText(source.getString(key, ""));
      input.setCaretPosition(0);
      row(form, key, title, input, input::getText);
   }

   private void choice(JPanel form, String key, String title, String hint, List<String> options) {
      JComboBox<String> box = new JComboBox<>();
      onChange(box, () -> box.setFont(EDITOR));
      box.setToolTipText(hint);
      if(!key.equals("cpu")) box.addItem("");
      options.forEach(box::addItem);
      // Retain original casing and custom values until the user actually changes the field.
      box.getModel().setSelectedItem(source.getString(key, ""));
      row(form, key, title, box, () -> String.valueOf(box.getSelectedItem()));
   }

   private void row(JPanel form, String key, String title, JComponent input, Supplier<String> read) {
      fields.put(key, read);
      input.setName(key);
      JLabel name = label(title, DIM);
      name.setLabelFor(input);
      name.setToolTipText(input.getToolTipText());
      GridBagConstraints c = new GridBagConstraints();
      c.gridy = form.getComponentCount() / 2;
      c.anchor = GridBagConstraints.WEST;
      c.insets = new Insets(5, 6, 5, 6);
      c.fill = GridBagConstraints.HORIZONTAL;
      c.ipadx = 10;
      form.add(name, c);
      c.ipadx = 0;
      c.weightx = 1;
      form.add(input, c);
   }

   JsonObject values() {
      linker.finish();
      var result = Json.createObjectBuilder(source);
      fields.forEach((key, read) -> {
         String value = read.get().strip();
         if(value.isEmpty()) result.remove(key);
         else result.add(key, value);
      });
      tables.apply(result);
      return result.build();
   }

   List<Path> save(Predicate<Path> dirty) throws IOException {
      JsonObject values = values();
      var changed = new java.util.ArrayList<Path>();
      if(!values.equals(machine.values()) || linker.modified() && !linker.file().projectName().equals(linker.name()))
         changed.add(machine.destination());
      if(linker.modified()) changed.add(linker.file().destination());
      for(Path path : changed)
         if(dirty.test(path)) throw new IOException("Save or close the edited " + path.getFileName() + " before changing it here.");
      machine.save(values, linker.file(), linker.text());
      return changed;
   }

   public static List<Path> edit(Component owner, MachineFile file, Path root, Path sdkTargets, Predicate<Path> dirty) {
      List<String> scripts = SourceLoader.listFiles(root,
            List.of(root.resolve("target").toString(), sdkTargets.toString()), "ld").stream()
            .map(File::getName).distinct().sorted().toList();
      Path defaults = sdkTargets.resolve(file.source().getFileName());
      boolean hasDefaults = Files.isRegularFile(defaults);
      String[] options = hasDefaults ? new String[]{"Save", "Load SDK defaults", "Cancel"} : new String[]{"Save", "Cancel"};
      var editor = new MachineProperties(file, file.values(), scripts);
      String title = "Machine properties · " + file.source().getFileName();
      while(true) {
         JLabel destination = label("Project file   " + root.relativize(file.destination()), MINT);
         destination.setToolTipText(file.destination().toString());
         var pane = new JOptionPane(new Object[]{destination, editor}, JOptionPane.PLAIN_MESSAGE,
               JOptionPane.DEFAULT_OPTION, null, options, options[0]);
         JDialog dialog = pane.createDialog(owner, title);
         dialog.setResizable(true);
         dialog.setVisible(true);
         dialog.dispose();
         try {
            if(options[0].equals(pane.getValue())) return editor.save(dirty);
            if(!hasDefaults || !options[1].equals(pane.getValue())) return List.of();
            var restored = new MachineProperties(file, MachineFile.read(defaults), scripts);
            restored.linker.loadDefault(sdkTargets);
            editor = restored;
         } catch(IOException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(owner, ex.getMessage(), title, JOptionPane.ERROR_MESSAGE);
         }
      }
   }
}
