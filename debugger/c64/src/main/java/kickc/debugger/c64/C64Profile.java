package kickc.debugger.c64;

import kickc.debugger.DebugBackend;
import kickc.debugger.RtBackend;
import kickc.runtime.c64.C64Audio;
import kickc.runtime.c64.C64Roms;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.prefs.Preferences;

import static kickc.ide.ui.Docking.Slot.CPU;

final class C64Profile extends PalProfile<C64Target> {
   private C64Banks banks;

   C64Profile(Preferences preferences) {
      this(preferences, new C64Audio.Controls());
   }

   private C64Profile(Preferences preferences, C64Audio.Controls playback) {
      super("c64", "C64 · 6510", "C64", C64Target.class, preferences, playback, (file, entry, map, vars) ->
            new RtBackend(new C64Target(file, entry,
                  roms("C64", preferences, C64Roms::load, C64Roms::discover), playback), entry, map, vars));
   }

   @Override protected void validateRoms(Path path) throws IOException { C64Roms.load(path); }
   @Override protected String displayName() { return "C64 display"; }
   @Override protected String processorName() { return "6510"; }

   @Override protected void addMachineViews(List<View> views) {
      banks = new C64Banks();
      views.add(new View("Memory banks", CPU, banks));
   }

   @Override protected void update(DebugBackend.Devices devices) {
      var data = (C64Snapshot)devices;
      updatePal(data);
      banks.refresh(data);
   }
}
