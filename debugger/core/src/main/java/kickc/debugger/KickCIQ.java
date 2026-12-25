package kickc.debugger;

import kickc.ide.ui.Ui;
import kickc.runtime.RuntimeCpu;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.prefs.Preferences;

/** Standalone desktop entry point. Backends may supply their own launcher through open(). */
public final class KickCIQ {
   static final String PRODUCT = "KickC-Debug";

   private KickCIQ() {}

   public static void main(String[] args) {
      List<RuntimeCpu> cpus;
      try {
         cpus = RuntimeCpu.available();
      } catch(ServiceConfigurationError ex) {
         System.err.println("Cannot load RT CPUs: " + ex.getMessage());
         return;
      }
      var preferences = Preferences.userNodeForPackage(KickCIQ.class);
      var profiles = profiles(RuntimeProfile.RT, preferences);
      var machines = profiles.stream().map(profile -> profile.id).toList();
      try {
         Launch launch = parse(args, machines);
         SwingUtilities.invokeLater(() -> open(profiles, launch));
      } catch(IllegalArgumentException ex) {
         if(ex.getMessage() != null) System.err.println(ex.getMessage());
         System.out.println("Usage: java -jar " + PRODUCT + ".jar [--runtime " + String.join("|", machines)
               + "] [--cpu CPU] [project-folder | program [hex-entry]]");
         if(machines.contains("c128-cpm"))
            System.out.println("C128 Z80/CP/M: omit program for BIOS reset, open a system D64, COM (C128_CPM_DISK), or BIN [hex-entry].");
         if(machines.contains("superpet-6809"))
            System.out.println("SuperPET 6809: omit program for Waterloo ROM boot, or open S19, PRG or BIN with hex-entry.");
         if(cpus.isEmpty()) System.out.println("No RT CPU providers found. Use Runtime → RT CPU → Load CPU JAR…");
         else System.out.println("RT CPUs (default " + RuntimeCpu.defaultCpu().id() + "): "
               + String.join(", ", cpus.stream().map(RuntimeCpu::id).toList()));
         System.out.println("Place CPU JARs in ic/ beside the executable JAR, or specify "
               + "-Dkickc.ic.path=path/to/cpu.jar before -jar.");
      }
   }

   record Launch(String runtime, RuntimeCpu cpu, Path program, Integer entry) {}

   static Launch parse(String[] args, List<String> machines) {
      String runtime = "rt";
      RuntimeCpu cpu = null;
      var positional = new ArrayList<String>();
      for(int i = 0; i < args.length; i++) {
         String arg = args[i];
         switch(arg) {
            case "--help", "-h" -> throw new IllegalArgumentException();
            case "--runtime", "--cpu", "-cpu" -> {
               if(++i == args.length) throw new IllegalArgumentException("Expected a value for " + arg);
               if(arg.equals("--runtime")) runtime = args[i].toLowerCase(java.util.Locale.ROOT);
               else cpu = RuntimeCpu.parse(args[i]);
            }
            default -> {
               if(arg.startsWith("-")) throw new IllegalArgumentException("Unknown option " + arg);
               positional.add(arg);
            }
         }
      }
      if(!machines.contains(runtime)) throw new IllegalArgumentException("Unknown runtime " + runtime);
      if(cpu != null && !runtime.equals("rt")) throw new IllegalArgumentException("--cpu applies only to RT");
      if(positional.size() > 2) throw new IllegalArgumentException("Too many arguments");
      Path program = positional.isEmpty() ? null : Path.of(positional.getFirst());
      Integer entry = positional.size() < 2 ? null : Inspection.parseAddress(positional.get(1));
      return new Launch(runtime, cpu == null ? RuntimeCpu.preferred() : cpu, program, entry);
   }

   static List<RuntimeProfile> profiles(DebugBackend.Factory normal, Preferences preferences) {
      return profiles(new RuntimeProfile("rt", "RT · 6502", normal), preferences);
   }

   static List<RuntimeProfile> profiles(RuntimeProfile normal, Preferences preferences) {
      var profiles = new ArrayList<RuntimeProfile>();
      profiles.add(normal);
      for(var provider : ServiceLoader.load(RuntimeProfile.Provider.class))
         profiles.addAll(provider.createAll(preferences));
      return List.copyOf(profiles);
   }

   /** Runtime IDs available to an IDE, without booting a machine or opening a window. */
   public static List<String> runtimeIds() {
      return profiles(RuntimeProfile.RT, null).stream().map(profile -> profile.id).toList();
   }

   /** Must be called on the Swing event dispatch thread. */
   public static JFrame open(DebugBackend.Factory backend, Path program, Integer entry) {
      var preferences = Preferences.userNodeForPackage(KickCIQ.class);
      return open(profiles(backend, preferences), new Launch("rt", RuntimeCpu.preferred(), program, entry));
   }

   /** Open a built program at its default entry on the requested runtime, on the Swing event thread. */
   public static JFrame open(Path program, String runtime) {
      var preferences = Preferences.userNodeForPackage(KickCIQ.class);
      return open(profiles(RuntimeProfile.RT, preferences), new Launch(runtime, RuntimeCpu.preferred(), program, null));
   }

   private static JFrame open(List<RuntimeProfile> profiles, Launch launch) {
      Ui.theme();
      JFrame frame = new JFrame(PRODUCT);
      Workbench ui = new Workbench(profiles, frame::dispose);
      ui.selectRuntime(launch.runtime, launch.cpu);
      frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
      frame.addWindowListener(new WindowAdapter() {
         @Override public void windowClosed(WindowEvent e) { ui.close(); }
      });
      frame.setJMenuBar(ui.menu());
      frame.setContentPane(ui);
      frame.setIconImage(Ui.mark());
      Rectangle desktop = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
      frame.setMinimumSize(new Dimension(Math.min(880, desktop.width), Math.min(540, desktop.height)));
      frame.setSize(Math.min(1500, desktop.width), Math.min(940, desktop.height));
      frame.setLocationRelativeTo(null);
      frame.setVisible(true);
      if(launch.program != null && Files.isDirectory(launch.program)) ui.openProject(launch.program);
      else if(launch.program != null || ui.bootsFirmware()) ui.open(launch.program, launch.entry);
      return frame;
   }
}
