package kickc.debugger.plus4;

import kickc.debugger.DebugBackend;
import kickc.debugger.RtBackend;
import kickc.debugger.c64.PalMachineProfile;
import kickc.runtime.c64.C64Audio;
import kickc.runtime.plus4.Plus4Keyboard;
import kickc.runtime.plus4.Plus4Model;
import kickc.runtime.plus4.Plus4Roms;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.prefs.Preferences;

import static kickc.ide.ui.Docking.Slot.CPU;
import static kickc.ide.ui.Docking.Slot.STACK;

/** The two TED machines share the ROM directory but keep separate board and view state. */
final class Plus4Profile extends PalMachineProfile<Plus4Target> {
   private Plus4Monitors monitors;
   private List<View> views;

   Plus4Profile(Plus4Model model, Preferences preferences) {
      this(model, preferences, new C64Audio.Controls());
   }

   private Plus4Profile(Plus4Model model, Preferences preferences, C64Audio.Controls playback) {
      super(model.name().toLowerCase(Locale.ROOT), model.displayName() + " · " + model.ramSize() / 1024 + " KiB",
            "PLUS4", Plus4Target.class, preferences, playback, (file, entry, map, vars) -> {
               var firmware = roms("PLUS4", preferences, path -> Plus4Roms.load(path, model),
                     () -> Plus4Roms.discover(model));
               return new RtBackend(new Plus4Target(file, entry, model, firmware, playback), entry, map, vars);
            });
   }

   @Override protected String family() { return "Plus/4 and C16"; }
   @Override protected String displayName() { return "TED display"; }
   @Override protected String keyboardHint() { return "Click to send keys. Tab or Pause is RUN/STOP. F8 is HELP."; }
   @Override protected boolean capturesTab() { return true; }
   @Override protected boolean bootsFirmware() { return true; }

   @Override protected void validateRoms(Path path) throws IOException {
      // Only BASIC and KERNAL are required for both boards.
      Plus4Roms.load(path, Plus4Model.C16);
   }

   @Override protected Plus4Keyboard keyboardSwitches(Consumer<Consumer<Plus4Target>> input) {
      return new Plus4Keyboard((column, row, down) -> input.accept(target -> target.key(column, row, down)));
   }

   @Override protected List<View> views() {
      if(views == null) {
         monitors = new Plus4Monitors(playback);
         views = List.of(new View("TED hardware", CPU, monitors.hardware()),
               new View("Memory banks", STACK, monitors.banks()),
               new View("TED sound", STACK, monitors.sound()));
      }
      return views;
   }

   @Override protected void update(DebugBackend.Devices devices) {
      monitors.update((Plus4Snapshot)devices);
   }
}
