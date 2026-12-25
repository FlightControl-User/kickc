package kickc.ide;

import kickc.Emulator;
import kickc.FileNameUtils;
import kickc.ide.compiler.KickCCompiler.Machine;

import javax.swing.*;
import java.awt.Component;
import java.io.IOException;
import java.nio.file.Path;
import java.util.prefs.Preferences;

/** F5 uses a local choice for each compiler target. Projects cannot opt into command execution. */
record DebugConfiguration(String command, String extension) {
   private static final Preferences EMULATORS = Preferences.userRoot().node("kickc/ide/emulators");

   static DebugConfiguration load(String id, Machine machine) {
      return new DebugConfiguration(EMULATORS.get(id, ""), machine.extension());
   }

   boolean external() { return !command.isEmpty(); }

   private boolean runtimeAvailable(String id) {
      return "prg".equals(extension) && Debugger.supports(id);
   }

   boolean canLaunch(String id) {
      return external() || runtimeAvailable(id);
   }

   String description(String id) {
      if(external()) return "External emulator";
      return runtimeAvailable(id) ? "KickC-Debug available" : "Build only";
   }

   void edit(Component parent, String id, Machine machine) {
      var runtime = new JRadioButton("KickC-Debug with machine runtime", !external());
      var emulator = new JRadioButton("External emulator", external());
      var group = new ButtonGroup();
      group.add(runtime);
      group.add(emulator);
      String suggestion = "runtime".equals(machine.emulator()) ? "" : machine.emulator();
      var input = new JTextField(external() ? command : suggestion, 36);
      input.setEnabled(external());
      emulator.addItemListener(e -> input.setEnabled(emulator.isSelected()));
      if(!runtimeAvailable(id)) runtime.setText("Build only (no runtime for this output)");
      Object[] fields = {runtime, emulator, "Command and options (quote paths containing spaces)", input,
            "Check the command before saving. The IDE appends the output file."};
      while(JOptionPane.showConfirmDialog(parent, fields, "Debug configuration for " + id,
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
         if(runtime.isSelected()) {
            EMULATORS.remove(id);
            return;
         }
         String value = input.getText().strip();
         if(!value.isEmpty() && value.length() <= Preferences.MAX_VALUE_LENGTH) {
            EMULATORS.put(id, value);
            return;
         }
         JOptionPane.showMessageDialog(parent, "Enter an emulator command of up to "
               + Preferences.MAX_VALUE_LENGTH + " characters.");
      }
   }

   void launch(Path program, String target) throws IOException {
      if(!external()) {
         Debugger.open(program, target);
         return;
      }
      Path symbols = program.resolveSibling(FileNameUtils.replaceExtension(program.getFileName(), ".vs"));
      new ProcessBuilder(Emulator.command(command, program, java.nio.file.Files.isRegularFile(symbols) ? symbols : null))
            .inheritIO().start();
   }
}
