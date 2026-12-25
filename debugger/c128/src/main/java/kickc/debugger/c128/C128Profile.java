package kickc.debugger.c128;

import kickc.debugger.DebugBackend;
import kickc.debugger.DebugDisplay;
import kickc.debugger.RtBackend;
import kickc.debugger.c64.PalProfile;
import kickc.runtime.c128.C128Keyboard;
import kickc.runtime.c128.C128Roms;
import kickc.runtime.c128.CpmDisk;
import kickc.runtime.c128.InProcessC128Runtime;
import kickc.runtime.c64.C64Audio;
import kickc.runtime.c64.C64Roms;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.prefs.Preferences;

import static kickc.ide.ui.Docking.Slot.*;

/** The primary display follows the boot key. The other monitor is always available without restarting. */
final class C128Profile extends PalProfile<C128Target> {
   private static final String VIC = "C128 VIC-IIe (40 columns)";
   private static final String VDC = "C128 VDC (80 columns)";
   enum Boot { BASIC, Z80, C64 }
   private final boolean wide;
   private final Boot boot;
   private boolean compatibility;
   private final Preferences preferences;
   private static final String SYSTEM_DISK = "c128.cpm.disk";
   private DebugDisplay other;
   private C128Monitors monitors;

   C128Profile(Preferences preferences, boolean wide, Boot boot) {
      this(preferences, wide, boot, new C64Audio.Controls());
   }

   private static String id(Boot boot, boolean wide) {
      return switch(boot) {
         case BASIC -> wide ? "c128-80" : "c128";
         case Z80 -> wide ? "c128-cpm" : "c128-cpm-40";
         case C64 -> "c128-c64";
      };
   }

   private C128Profile(Preferences preferences, boolean wide, Boot boot, C64Audio.Controls playback) {
      super(id(boot, wide), boot == Boot.C64 ? "C128 · C64 mode" :
            (boot == Boot.Z80 ? "C128 Z80 · CP/M" : "C128") + (wide ? " · 80 columns" : " · 40 columns"),
            "C128", C128Target.class, preferences, playback, (file, entry, map, vars) ->
                  new RtBackend(open(file, entry, preferences, playback, wide, boot), entry, map, vars));
      this.wide = wide;
      this.boot = boot;
      compatibility = boot == Boot.C64;
      this.preferences = preferences;
   }

   private static C128Target open(Path file, Integer entry, Preferences preferences, C64Audio.Controls playback,
                                  boolean wide, Boot boot) throws IOException {
      var firmware = roms("C128", preferences, C128Roms::load, C128Roms::discover);
      // The C64 ROM preference is shared with the standalone C64 profile.
      // A stale preference must not prevent native BASIC or CP/M from booting.
      if(firmware.compatibility() == null || preferences != null && !preferences.get("c64.roms", "").isBlank()) {
         try {
            firmware = firmware.withC64(roms("C64", preferences, C64Roms::load, C64Roms::discover));
         } catch(IOException missing) {
            if(boot == Boot.C64) throw missing;
            firmware = firmware.withC64(null);
         }
      }
      var machine = new InProcessC128Runtime(firmware, wide);
      if(boot == Boot.C64) machine.bootC64();
      if(boot != Boot.Z80) return new C128Target(file, entry, machine, playback, wide);
      String name = file == null ? "" : file.getFileName().toString().toLowerCase(Locale.ROOT);
      if(entry != null && !name.endsWith(".bin")) throw new IOException("Only a raw Z80 BIN accepts a load address");
      if(file == null) machine.powerOn();
      else if(name.endsWith(".d64")) machine.boot(CpmDisk.load(file));
      else if(name.endsWith(".bin")) machine.loadZ80(Files.readAllBytes(file), entry == null ? 0x100 : entry);
      else if(name.endsWith(".com")) {
         String disk = preferences == null ? null : preferences.get(SYSTEM_DISK, null);
         if(disk == null) disk = System.getProperty("kickc.c128.cpm", System.getenv("C128_CPM_DISK"));
         if(disk == null || disk.isBlank()) throw new IOException("Select the CP/M system disk in Runtime → C128 before opening a COM file.");
         machine.loadCom(CpmDisk.load(Path.of(disk)), Files.readAllBytes(file));
      } else throw new IOException("Expected a C128 CP/M system D64, CP/M COM or raw Z80 BIN");
      return new C128Target(machine, playback, wide, file == null ? "BIOS" : file.getFileName().toString());
   }

   @Override protected void configure(JMenu menu) {
      super.configure(menu);
      if(preferences == null) return;
      var disk = new JMenuItem("CP/M system disk for COM files…");
      disk.addActionListener(event -> {
         var chooser = new JFileChooser();
         chooser.setFileFilter(new FileNameExtensionFilter("C128 CP/M system disk (*.d64)", "d64"));
         if(chooser.showOpenDialog(menu) != JFileChooser.APPROVE_OPTION) return;
         var path = chooser.getSelectedFile().toPath();
         try {
            CpmDisk.load(path);
            preferences.put(SYSTEM_DISK, path.toAbsolutePath().toString());
         } catch(IOException ex) {
            JOptionPane.showMessageDialog(menu, ex.getMessage(), "CP/M disk", JOptionPane.ERROR_MESSAGE);
         }
      });
      menu.add(disk);
   }

   @Override protected void validateRoms(Path path) throws IOException { C128Roms.load(path); }
   @Override protected String family() { return "C128"; }
   @Override protected String compilerTarget() { return boot == Boot.C64 ? "c64" : "c128"; }
   @Override protected String processorName() { return "8502"; }
   @Override protected String displayName() { return wide ? VDC : VIC; }
   @Override protected int displayPixelHeight() { return wide ? 2 : 1; }
   @Override protected boolean capturesTab() { return true; }
   @Override protected boolean bootsFirmware() { return true; }
   @Override protected boolean nativePrograms() { return boot == Boot.Z80; }
   @Override protected List<String> nativeExtensions() { return List.of("d64", "com", "bin"); }

   @Override protected void addMachineViews(List<View> views) {
      monitors = new C128Monitors();
      other = new DebugDisplay(wide ? VIC : VDC, wide ? 1 : 2);
      views.add(new View(other.getName(), DISPLAY, other));
      views.add(new View("Memory banks", CPU, monitors.banks()));
      views.add(new View("VDC monitor", STACK, monitors.vdc()));
   }

   private boolean c64Mode(DebugBackend.Devices devices) {
      if(devices instanceof C128Snapshot.Secondary secondary) return secondary.c64Mode();
      return devices instanceof C128Snapshot data ? data.c64Mode() : boot == Boot.C64;
   }

   @Override protected String displayTransition(DebugBackend.Devices devices) {
      if(!wide || devices == null) return null;
      boolean c64 = c64Mode(devices);
      if(c64 == compatibility) return null;
      return c64 ? VIC : "RT display";
   }

   @Override protected void update(DebugBackend.Devices devices) {
      compatibility = c64Mode(devices);
      if(devices instanceof C128Snapshot.Secondary secondary) {
         other.frame(secondary.image());
         return;
      }
      var data = (C128Snapshot)devices;
      updatePal(data == null ? null : data.pal());
      other.frame(data == null ? null : wide ? data.vicImage() : data.vdcImage());
      monitors.update(data);
   }

   @Override protected C128Keyboard keyboardSwitches(Consumer<Consumer<C128Target>> input) {
      return new C128Keyboard(
            (column, row, down) -> input.accept(target -> target.key(column, row, down)),
            down -> input.accept(target -> target.restoreKey(down)),
            (column, row, down) -> input.accept(target -> target.extraKey(column, row, down)),
            locked -> input.accept(target -> target.capsLock(locked)), () -> compatibility);
   }
}
