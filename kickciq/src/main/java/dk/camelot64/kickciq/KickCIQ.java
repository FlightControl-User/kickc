package dk.camelot64.kickciq;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.prefs.Preferences;
import java.util.List;

/** Standalone desktop entry point. Backends may supply their own launcher through open(). */
public final class KickCIQ {
   private KickCIQ() {}

   public static void main(String[] args) {
      boolean specified = args.length > 0 && "--runtime".equals(args[0]);
      int first = specified ? 2 : 0;
      String runtime = specified && args.length > 1 ? args[1].toLowerCase(java.util.Locale.ROOT) : "rt";
      if(args.length < first || args.length - first > 2 || !List.of("rt", "c64").contains(runtime)
            || args.length > first && args[first].equals("--help")) {
         System.out.println("Usage: java -jar KickCIQ.jar [--runtime rt|c64] [project-folder | program.prg [hex-entry]]");
         return;
      }
      Path program = args.length > first ? Path.of(args[first]) : null;
      Integer entry = args.length > first + 1 ? Inspection.parseAddress(args[first + 1]) : null;
      SwingUtilities.invokeLater(() -> open(RtBackend::new, program, entry, runtime));
   }

   static List<RuntimeProfile> profiles(DebugBackend.Factory normal, Preferences preferences) {
      return List.of(new RuntimeProfile("rt", "RT · 6502", normal), new C64Profile(preferences));
   }

   /** Must be called on the Swing event dispatch thread. */
   public static JFrame open(DebugBackend.Factory backend, Path program, Integer entry) {
      return open(backend, program, entry, "rt");
   }

   private static JFrame open(DebugBackend.Factory backend, Path program, Integer entry, String runtime) {
      Ui.theme();
      JFrame frame = new JFrame("KickCIQ   ·   6502 / 6510 debugger");
      Workbench ui = new Workbench(backend, Preferences.userNodeForPackage(KickCIQ.class), frame::dispose);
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
