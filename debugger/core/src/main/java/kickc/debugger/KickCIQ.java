package kickc.debugger;

import kickc.ide.ui.Ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;
import java.util.prefs.Preferences;

/** Standalone desktop entry point. Backends may supply their own launcher through open(). */
public final class KickCIQ {
   static final String PRODUCT = "KickC-Debug";

   private KickCIQ() {}

   public static void main(String[] args) {
      boolean specified = args.length > 0 && "--runtime".equals(args[0]);
      int first = specified ? 2 : 0;
      String runtime = specified && args.length > 1 ? args[1].toLowerCase(java.util.Locale.ROOT) : "rt";
      var preferences = Preferences.userNodeForPackage(KickCIQ.class);
      var profiles = profiles(RtBackend::new, preferences);
      var machines = profiles.stream().map(profile -> profile.id).toList();
      if(args.length < first || args.length - first > 2 || !machines.contains(runtime)
            || args.length > first && args[first].equals("--help")) {
         System.out.println("Usage: java -jar " + PRODUCT + ".jar [--runtime " + String.join("|", machines)
               + "] [project-folder | program.prg [hex-entry]]");
         return;
      }
      Path program = args.length > first ? Path.of(args[first]) : null;
      Integer entry = args.length > first + 1 ? Inspection.parseAddress(args[first + 1]) : null;
      SwingUtilities.invokeLater(() -> open(profiles, preferences, program, entry, runtime));
   }

   static List<RuntimeProfile> profiles(DebugBackend.Factory normal, Preferences preferences) {
      var profiles = new ArrayList<RuntimeProfile>();
      profiles.add(new RuntimeProfile("rt", "RT · 6502", normal));
      for(var provider : ServiceLoader.load(RuntimeProfile.Provider.class))
         profiles.add(provider.create(preferences));
      return List.copyOf(profiles);
   }

   /** Must be called on the Swing event dispatch thread. */
   public static JFrame open(DebugBackend.Factory backend, Path program, Integer entry) {
      var preferences = Preferences.userNodeForPackage(KickCIQ.class);
      return open(profiles(backend, preferences), preferences, program, entry, "rt");
   }

   /** Open a built program at its default entry on the requested runtime, on the Swing event thread. */
   public static JFrame open(Path program, String runtime) {
      var preferences = Preferences.userNodeForPackage(KickCIQ.class);
      return open(profiles(RtBackend::new, preferences), preferences, program, null, runtime);
   }

   private static JFrame open(List<RuntimeProfile> profiles, Preferences preferences, Path program, Integer entry, String runtime) {
      Ui.theme();
      JFrame frame = new JFrame(PRODUCT + "   ·   6502 debugger");
      Workbench ui = new Workbench(profiles, preferences, frame::dispose);
      ui.selectRuntime(runtime);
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
      if(program != null && Files.isDirectory(program)) ui.openProject(program);
      else if(program != null) ui.open(program, entry);
      return frame;
   }
}
