package kickc.ide;

import kickc.ide.ui.Ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Path;
import java.util.List;

/** KickC-IQ desktop application. Pass a project directory or a C file to open. */
public final class KickCIQ {
   static final String PRODUCT = "KickC-IQ";
   record Firmware(String id, String label) {}
   static final List<Firmware> FIRMWARE = List.of(
         new Firmware("vic20", "VIC-20"),
         new Firmware("plus4", "Plus/4"),
         new Firmware("c16", "C16"),
         new Firmware("cbm510", "CBM 510 (P500)"),
         new Firmware("cbm610", "CBM 610 (B128)"),
         new Firmware("cbm620", "CBM 620 (B256)"),
         new Firmware("cbm710", "CBM 710"),
         new Firmware("cbm720", "CBM 720"),
         new Firmware("superpet-6809", "SuperPET 6809"));

   private KickCIQ() {}

   public static void main(String[] args) {
      boolean debug = (args.length == 2 || args.length == 3)
            && args[0].equals("--debug") && (FIRMWARE.stream().anyMatch(model -> model.id().equals(args[1]))
            || args[1].startsWith("vic20_") && Debugger.supports(args[1]));
      if(!debug && (args.length > 1 || args.length == 1 && args[0].startsWith("--"))) {
         System.out.println("Usage: java -jar KickC-IQ.jar [project-folder | file.c | --debug (vic20 | vic20_3k | vic20_8k | plus4 | c16 | cbm510 | cbm610 | cbm620 | cbm710 | cbm720) [program.prg] | --debug superpet-6809 [program.s19 | program.prg]]");
         return;
      }
      SwingUtilities.invokeLater(() -> {
         Ui.theme();
         JFrame frame = new JFrame(PRODUCT);
         Workbench workbench = new Workbench(frame::dispose);
         frame.setJMenuBar(workbench.menu());
         frame.setContentPane(workbench);
         frame.setIconImage(Ui.mark());
         frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
         frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { workbench.quit(); }
         });
         Rectangle desktop = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
         frame.setMinimumSize(new Dimension(Math.min(930, desktop.width), Math.min(540, desktop.height)));
         frame.setSize(Math.min(1500, desktop.width), Math.min(940, desktop.height));
         frame.setLocationRelativeTo(null);
         frame.setVisible(true);
         if(debug) workbench.debugMachine(args[1], args.length == 3 ? Path.of(args[2]) : null);
         else if(args.length == 1) workbench.openProject(Path.of(args[0]));
      });
   }
}
