package kickc.debugger.c64;

import kickc.debugger.DebugBackend;
import kickc.debugger.RtBackend;
import kickc.debugger.RuntimeProfile;
import kickc.ide.ui.Ui;

import kickc.runtime.c64.C64Audio;
import kickc.runtime.c64.C64Keyboard;
import kickc.runtime.c64.C64Roms;

import javax.swing.*;
import java.awt.event.KeyAdapter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import java.util.prefs.Preferences;

import static kickc.ide.ui.Docking.Slot.*;

/** C64-specific input, firmware selection and dockable views for the shared workbench. */
final class C64Profile extends RuntimeProfile {
   private static final String DIRECTORY = "c64.roms";
   private final Preferences preferences;
   private final C64Audio.Controls playback;
   private C64Graphics graphics;
   private C64Monitors monitors;
   private C64Banks banks;
   private List<View> views;

   C64Profile(Preferences preferences) {
      this(preferences, new C64Audio.Controls());
   }

   private C64Profile(Preferences preferences, C64Audio.Controls playback) {
      super("c64", "C64 · 6510", (file, entry, map, vars) ->
            new RtBackend(new C64Target(file, entry, roms(preferences), playback), entry, map, vars));
      this.preferences = preferences;
      this.playback = playback;
   }

   private static C64Roms roms(Preferences preferences) throws IOException {
      String path = preferences == null ? "" : preferences.get(DIRECTORY, "");
      try {
         if(!path.isBlank()) return C64Roms.load(Path.of(path));
         if(System.getProperty("kickc.c64.roms") == null && System.getenv("C64_ROM_DIR") == null
               && Files.isDirectory(Path.of("../../runtime/c64/roms")) && !Files.isDirectory(Path.of("runtime/c64/roms")))
            return C64Roms.load(Path.of("../../runtime/c64/roms"));
         return C64Roms.discover();
      } catch(IOException | IllegalArgumentException e) {
         throw new IOException("Select Runtime → C64 ROM directory… for BASIC, KERNAL and chargen. " + e.getMessage(), e);
      }
   }

   @Override protected void configure(JMenu menu) {
      if(preferences == null) return;
      menu.addSeparator();
      menu.add(Ui.action("C64 ROM directory…", null, () -> {
         JFileChooser chooser = new JFileChooser(preferences.get(DIRECTORY, "."));
         chooser.setDialogTitle("Select C64 ROMs for the next Open or Reload");
         chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
         if(chooser.showOpenDialog(menu) != JFileChooser.APPROVE_OPTION) return;
         Path path = chooser.getSelectedFile().toPath();
         try {
            C64Roms.load(path);
            preferences.put(DIRECTORY, path.toAbsolutePath().toString());
         } catch(IOException | IllegalArgumentException e) {
            JOptionPane.showMessageDialog(menu, e.getMessage(), "C64 ROMs", JOptionPane.ERROR_MESSAGE);
         }
      }));
      menu.add(Ui.action("Use automatic ROM discovery", null, () -> preferences.remove(DIRECTORY)));
   }

   @Override protected String displayName() { return "C64 display"; }

   @Override protected List<View> views() {
      if(views == null) {
         graphics = new C64Graphics();
         monitors = new C64Monitors(playback);
         banks = new C64Banks();
         views = List.of(new View("Sprites", DISPLAY, graphics.sprites()),
               new View("Bitmap", DISPLAY, graphics.bitmap()),
               new View("Character map", DISPLAY, graphics.characters()),
               new View("Sound monitor", STACK, monitors.sound()),
               new View("Interrupt monitor", CPU, monitors.interrupts()),
               new View("Memory banks", CPU, banks));
      }
      return views;
   }

   @Override protected void update(DebugBackend.Devices devices) {
      C64Snapshot data = (C64Snapshot)devices;
      graphics.update(data);
      monitors.update(data);
      banks.refresh(data);
   }

   @Override protected KeyAdapter keyboard(Consumer<Consumer<DebugBackend>> send) {
      return new C64Keyboard(
            (column, row, down) -> send.accept(backend -> ((RtBackend)backend).input(
                  target -> ((C64Target)target).key(column, row, down))),
            down -> send.accept(backend -> ((RtBackend)backend).input(
                  target -> ((C64Target)target).restoreKey(down))));
   }
}
