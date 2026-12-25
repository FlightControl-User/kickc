package kickc.debugger.cbm2;

import kickc.debugger.DebugBackend;
import kickc.debugger.RtBackend;
import kickc.debugger.c64.PalMachineProfile;
import kickc.runtime.c64.C64Audio;
import kickc.runtime.cbm2.*;

import javax.swing.*;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import java.util.prefs.Preferences;

import static kickc.ide.ui.Docking.Slot.CPU;
import static kickc.ide.ui.Docking.Slot.STACK;

final class Cbm2Profile extends PalMachineProfile<Cbm2Target> {
   private final Cbm2Model model;
   private final Preferences preferences;
   private Cbm2Monitors monitors;
   private List<View> views;

   Cbm2Profile(Cbm2Model model, Preferences preferences) {
      this(model, preferences, new C64Audio.Controls());
   }

   private Cbm2Profile(Cbm2Model model, Preferences preferences, C64Audio.Controls playback) {
      super(model.id(), model.title(), "CBM2", Cbm2Target.class, preferences, playback, (file, entry, map, vars) -> {
         var firmware = roms("CBM2", preferences, path -> Cbm2Roms.load(model, path), () -> Cbm2Roms.discover(model));
         var board = new InProcessCbm2Runtime(model, firmware);
         if(preferences != null) {
            for(int device = 8; device <= 11; device++) {
               String key = "cbm2.disk" + device;
               String type = preferences.get(key + ".model", null);
               String first = preferences.get(key, null);
               String second = preferences.get(key + ".unit1", null);
               if(type != null || first != null || second != null)
                  IeeeDrives.attach(board.ieee(), device, type, first == null ? null : Path.of(first),
                        second == null ? null : Path.of(second), false);
            }
         }
         return new RtBackend(new Cbm2Target(file, entry, board, playback), entry, map, vars);
      });
      this.model = model;
      this.preferences = preferences;
   }

   @Override protected String family() { return "CBM-II"; }
   @Override protected String displayName() { return model.vic() ? "VIC-II display" : "CRTC display"; }
   @Override protected int displayPixelHeight() { return model.vic() || model.highProfile() ? 1 : 2; }
   @Override protected boolean bootsFirmware() { return true; }
   @Override protected boolean capturesTab() { return true; }

   @Override protected void validateRoms(Path path) throws IOException {
      IOException failure = new IOException("No complete CBM-II ROM set in " + path);
      for(var candidate : Cbm2Model.values()) {
         try {
            Cbm2Roms.load(candidate, path);
            return;
         } catch(IOException missing) {
            failure.addSuppressed(missing);
         }
      }
      throw failure;
   }

   @Override protected void configure(JMenu menu) {
      super.configure(menu);
      if(preferences == null) return;
      var drives = new JMenu("IEEE-488 disks on next boot");
      for(int device = 8; device <= 11; device++) {
         String key = "cbm2.disk" + device;
         JMenu drive = new JMenu("Device " + device);
         var models = new ButtonGroup();
         var unit1 = mountItem(menu, key + ".unit1", 1);
         for(String type : List.of("Auto", "2031", "4040", "8050", "8250", "SFD-1001")) {
            var item = new JRadioButtonMenuItem(type, type.equals(preferences.get(key + ".model", "Auto")));
            boolean dual = !type.equals("2031") && !type.equals("SFD-1001");
            if(item.isSelected()) unit1.setEnabled(dual);
            item.addActionListener(event -> {
               if(type.equals("Auto")) preferences.remove(key + ".model");
               else preferences.put(key + ".model", type);
               if(!dual) preferences.remove(key + ".unit1");
               unit1.setEnabled(dual);
            });
            drive.add(item);
            models.add(item);
         }
         drive.addSeparator();
         drive.add(mountItem(menu, key, 0));
         drive.add(unit1);
         JMenuItem eject = new JMenuItem("Detach");
         eject.addActionListener(event -> {
            preferences.remove(key);
            preferences.remove(key + ".unit1");
            drive.getItem(0).doClick(0);
         });
         drive.add(eject);
         drives.add(drive);
      }
      menu.add(drives);
   }

   private JMenuItem mountItem(JMenu parent, String key, int unit) {
      var mount = new JMenuItem("Mount read-only image in unit " + unit + "…");
      mount.addActionListener(event -> {
         var chooser = new JFileChooser();
         String previous = preferences.get(key, null);
         if(previous != null) chooser.setSelectedFile(Path.of(previous).toFile());
         chooser.setDialogTitle("Select a CBM-II disk image");
         if(chooser.showOpenDialog(parent) == JFileChooser.APPROVE_OPTION)
            preferences.put(key, chooser.getSelectedFile().getAbsolutePath());
      });
      return mount;
   }

   @Override protected Cbm2Keyboard keyboardSwitches(Consumer<Consumer<Cbm2Target>> input) {
      return new Cbm2Keyboard((row, column, down) -> input.accept(target -> target.key(row, column, down)));
   }

   @Override protected List<View> views() {
      if(views == null) {
         monitors = new Cbm2Monitors(playback);
         views = List.of(new View("CBM-II hardware", CPU, monitors.hardware()),
               new View("Memory banks", STACK, monitors.banks()), new View("SID sound", STACK, monitors.sound()));
      }
      return views;
   }

   @Override protected void update(DebugBackend.Devices devices) {
      monitors.update((Cbm2Snapshot)devices);
   }
}
