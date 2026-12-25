package kickc.debugger.c64;

import kickc.debugger.DebugBackend;
import kickc.debugger.RtBackend;
import kickc.debugger.RuntimeProfile;
import kickc.ide.ui.Ui;
import kickc.runtime.JoystickBridge;
import kickc.runtime.c64.C64Audio;
import kickc.runtime.KeyboardBridge;

import javax.swing.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.prefs.Preferences;

/** Firmware selection and worker-queued keyboard and joystick input for PAL boards. */
public abstract class PalMachineProfile<T extends PalTarget<?>> extends RuntimeProfile {
   private final Class<T> targetType;
   private final String machine;
   private final Preferences preferences;
   protected final C64Audio.Controls playback;

   protected PalMachineProfile(String id, String title, String machine, Class<T> targetType, Preferences preferences,
                               C64Audio.Controls playback, DebugBackend.Factory factory) {
      super(id, title, factory);
      this.machine = machine;
      this.targetType = targetType;
      this.preferences = preferences;
      this.playback = playback;
   }

   @FunctionalInterface
   protected interface Loader<R> { R load(Path path) throws IOException; }

   @FunctionalInterface
   protected interface Discovery<R> { R discover() throws IOException; }

   protected static <R> R roms(String name, Preferences preferences, Loader<R> loader, Discovery<R> discovery)
         throws IOException {
      String model = name.toLowerCase(Locale.ROOT);
      String path = preferences == null ? "" : preferences.get(model + ".roms", "");
      try {
         if(!path.isBlank()) return loader.load(Path.of(path));
         Path local = Path.of("runtime", model, "roms");
         Path fromModule = Path.of("../..").resolve(local);
         if(System.getProperty("kickc." + model + ".roms") == null && System.getenv(name + "_ROM_DIR") == null
               && Files.isDirectory(fromModule) && !Files.isDirectory(local))
            return loader.load(fromModule);
         return discovery.discover();
      } catch(IOException | IllegalArgumentException e) {
         throw new IOException("Select the " + name + " ROM directory in Runtime. " + e.getMessage(), e);
      }
   }

   protected abstract void validateRoms(Path path) throws IOException;

   @Override protected void configure(JMenu menu) {
      if(preferences == null) return;
      String key = machine.toLowerCase(Locale.ROOT) + ".roms";
      menu.addSeparator();
      menu.add(Ui.action(machine + " ROM directory…", null, () -> {
         JFileChooser chooser = new JFileChooser(preferences.get(key, "."));
         chooser.setDialogTitle("Select " + machine + " ROMs for the next Open or Reload");
         chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
         if(chooser.showOpenDialog(menu) != JFileChooser.APPROVE_OPTION) return;
         Path path = chooser.getSelectedFile().toPath();
         try {
            validateRoms(path);
            preferences.put(key, path.toAbsolutePath().toString());
         } catch(IOException | IllegalArgumentException e) {
            JOptionPane.showMessageDialog(menu, e.getMessage(), machine + " ROMs", JOptionPane.ERROR_MESSAGE);
         }
      }));
      menu.add(Ui.action("Use automatic ROM discovery", null, () -> preferences.remove(key)));
   }

   protected abstract KeyboardBridge keyboardSwitches(Consumer<Consumer<T>> input);

   @Override protected final KeyboardBridge keyboard(Consumer<Consumer<DebugBackend>> send) {
      Consumer<Consumer<T>> input = change -> send.accept(backend ->
            ((RtBackend)backend).input(target -> change.accept(targetType.cast(target))));
      var keyboard = keyboardSwitches(input);
      keyboard.setJoysticks(new JoystickBridge(
            (port, pressed) -> input.accept(target -> target.joystick(port, pressed))));
      return keyboard;
   }
}
