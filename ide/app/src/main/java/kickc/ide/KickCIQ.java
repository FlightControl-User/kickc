package kickc.ide;

import kickc.ide.ui.Ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Path;

/** KickC-IQ desktop application. Pass a project directory or a C file to open. */
public final class KickCIQ {
   static final String PRODUCT = "KickC-IQ";

   private KickCIQ() {}

   public static void main(String[] args) {
      if(args.length > 1 || args.length == 1 && args[0].equals("--help")) {
         System.out.println("Usage: java -jar KickC-IQ.jar [project-folder | file.c]");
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
         if(args.length == 1) workbench.openProject(Path.of(args[0]));
      });
   }
}
