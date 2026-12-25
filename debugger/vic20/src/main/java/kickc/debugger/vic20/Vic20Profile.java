package kickc.debugger.vic20;

import kickc.debugger.DebugBackend;
import kickc.debugger.RtBackend;
import kickc.debugger.c64.PalMachineProfile;
import kickc.runtime.c64.C64Audio;
import kickc.runtime.vic20.InProcessVic20Runtime;
import kickc.runtime.vic20.Vic20Keyboard;
import kickc.runtime.vic20.Vic20Model;
import kickc.runtime.vic20.Vic20Roms;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.prefs.Preferences;

import static kickc.ide.ui.Docking.Slot.CPU;
import static kickc.ide.ui.Docking.Slot.STACK;

/** Select the board and its BASIC layout before opening a PRG. */
final class Vic20Profile extends PalMachineProfile<Vic20Target> {
   private static final Set<Vic20Model> PRESETS = Set.copyOf(Vic20Model.presets());
   private final Vic20Model model;
   private final String subgroup;
   private Vic20Monitors monitors;
   private List<View> views;

   Vic20Profile(Vic20Model model, Preferences preferences) {
      this(model, preferences, new C64Audio.Controls());
   }

   private Vic20Profile(Vic20Model model, Preferences preferences, C64Audio.Controls playback) {
      super(model.id(), model.title(), "VIC20", Vic20Target.class, preferences, playback, (file, entry, map, vars) -> {
         var firmware = roms("VIC20", preferences, path -> Vic20Roms.load(path, model), () -> Vic20Roms.discover(model));
         var board = new InProcessVic20Runtime(model, firmware);
         return new RtBackend(new Vic20Target(file, entry, board, playback), entry, map, vars);
      });
      this.model = model;
      subgroup = PRESETS.contains(model) ? null : model.standard()
            + (model.memory().hasBlock(0) ? " blocks with +3 KiB" : " blocks without +3 KiB");
   }

   @Override protected String family() { return "VIC-20"; }
   @Override protected String subgroup() { return subgroup; }
   @Override protected String compilerTarget() { return model.compilerTarget(); }
   @Override protected String displayName() { return "VIC-I display"; }
   @Override protected boolean bootsFirmware() { return true; }

   @Override protected void validateRoms(Path path) throws IOException {
      // The family shares one directory, which can contain either or both KERNALs.
      try {
         Vic20Roms.load(path, Vic20Model.PAL);
      } catch(IOException pal) {
         try {
            Vic20Roms.load(path, Vic20Model.NTSC);
         } catch(IOException ntsc) {
            throw new IOException(pal.getMessage() + " " + ntsc.getMessage(), ntsc);
         }
      }
   }

   @Override protected Vic20Keyboard keyboardSwitches(Consumer<Consumer<Vic20Target>> input) {
      return new Vic20Keyboard((column, row, down) -> input.accept(target -> target.key(column, row, down)),
            down -> input.accept(target -> target.restoreKey(down)));
   }

   @Override protected List<View> views() {
      if(views == null) {
         monitors = new Vic20Monitors(playback);
         views = List.of(new View("VIC-I hardware", CPU, monitors.hardware()),
               new View("Memory banks", STACK, monitors.banks()),
               new View("VIC-I sound", STACK, monitors.sound()));
      }
      return views;
   }

   @Override protected void update(DebugBackend.Devices devices) {
      monitors.update((Vic20Snapshot)devices);
   }
}
