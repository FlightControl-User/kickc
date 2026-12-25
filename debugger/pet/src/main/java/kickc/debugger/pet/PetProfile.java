package kickc.debugger.pet;

import kickc.debugger.DebugBackend;
import kickc.debugger.RtBackend;
import kickc.debugger.RuntimeProfile;
import kickc.ide.ui.Ui;
import kickc.runtime.pet.PetKeyboard;
import kickc.runtime.pet.PetModel;
import kickc.runtime.pet.PetRoms;
import kickc.runtime.pet.SuperPet6809;
import kickc.runtime.pet.WaterlooRoms;

import javax.swing.*;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import java.util.prefs.Preferences;

import static kickc.ide.ui.Docking.Slot.CPU;
import static kickc.ide.ui.Docking.Slot.STACK;

/** One debugger runtime per KickC PET target. All models share the firmware directory. */
final class PetProfile extends RuntimeProfile {
   private static final String DIRECTORY = "pet.roms";
   private static final String AUDIO = "pet.audio";
   private final PetModel model;
   private final Preferences preferences;
   private PetMonitors monitors;
   private List<View> views;

   PetProfile(PetModel model, Preferences preferences) {
      super(model.id(), title(model), (file, entry, map, vars) ->
            new RtBackend(new PetTarget(file, entry, roms(model, preferences),
                  () -> model.crtc() && preferences != null && preferences.getBoolean(AUDIO, true)), entry, map, vars));
      this.model = model;
      this.preferences = preferences;
   }

   PetProfile(Preferences preferences) {
      super(SuperPet6809.ID, "SuperPET 6809 · 80×25", (file, entry, map, vars) ->
            new RtBackend(new SuperPetTarget(file, entry, waterloo(preferences),
                  () -> preferences != null && preferences.getBoolean(AUDIO, true)), entry, map, vars));
      model = PetModel.SUPERPET;
      this.preferences = preferences;
   }

   private static String title(PetModel model) {
      String name = model == PetModel.SUPERPET ? "SuperPET 6502" : "PET " + model.name().substring(3);
      return name + " · " + model.columns() + "×25";
   }

   @Override protected String family() { return "PET"; }
   @Override protected String displayName() { return "PET display"; }
   @Override protected int displayPixelHeight() { return model.columns() == 80 ? 2 : 1; }
   @Override protected boolean capturesTab() { return true; }
   @Override protected boolean bootsFirmware() { return SuperPet6809.ID.equals(id); }
   @Override protected boolean nativePrograms() { return SuperPet6809.ID.equals(id); }

   @Override protected List<View> views() {
      if(views == null) {
         monitors = new PetMonitors();
         views = List.of(new View("PET hardware", CPU, monitors.hardware()),
               new View("Memory banks", STACK, monitors.banks()));
      }
      return views;
   }

   @Override protected void update(DebugBackend.Devices devices) {
      monitors.update((PetSnapshot)devices);
   }

   @Override protected PetKeyboard keyboard(Consumer<Consumer<DebugBackend>> send) {
      return new PetKeyboard(model, (row, column, pressed) -> send.accept(backend ->
            ((RtBackend)backend).input(target -> ((PetBoardTarget)target).key(row, column, pressed))));
   }

   private static WaterlooRoms waterloo(Preferences preferences) throws IOException {
      String path = preferences == null ? "" : preferences.get(DIRECTORY, "");
      try {
         return path.isBlank() ? WaterlooRoms.discover() : WaterlooRoms.load(Path.of(path));
      } catch(IOException | IllegalArgumentException e) {
         throw new IOException("Select Runtime → PET → PET ROM directory… for the SuperPET and Waterloo ROMs. "
               + e.getMessage(), e);
      }
   }

   static PetRoms roms(PetModel model, Preferences preferences) throws IOException {
      String path = preferences == null ? "" : preferences.get(DIRECTORY, "");
      try {
         if(!path.isBlank()) return PetRoms.load(model, Path.of(path));
         return PetRoms.discover(model);
      } catch(IOException | IllegalArgumentException e) {
         throw new IOException("Select Runtime → PET → PET ROM directory… for " + model.id()
               + " BASIC, editor, KERNAL and character ROMs. " + e.getMessage(), e);
      }
   }

   @Override protected void configure(JMenu menu) {
      if(preferences == null) return;
      menu.addSeparator();
      menu.add(Ui.action("PET ROM directory…", null, () -> {
         JFileChooser chooser = new JFileChooser(preferences.get(DIRECTORY, "."));
         chooser.setDialogTitle("Select PET ROMs for the next Open or Reload");
         chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
         if(chooser.showOpenDialog(menu) != JFileChooser.APPROVE_OPTION) return;
         Path path = chooser.getSelectedFile().toPath();
         // The user can install the full VICE set or just one model. Validate the selected
         // model on Open, independent of which profile contributed the shared menu.
         preferences.put(DIRECTORY, path.toAbsolutePath().toString());
      }));
      menu.add(Ui.action("Use automatic ROM discovery", null, () -> preferences.remove(DIRECTORY)));
      var audio = new JCheckBoxMenuItem("Play PET speaker on Continue", preferences.getBoolean(AUDIO, true));
      audio.addActionListener(event -> preferences.putBoolean(AUDIO, audio.isSelected()));
      menu.add(audio);
   }
}
