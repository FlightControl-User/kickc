package kickc.runtime;

import kickc.ide.ui.Ui;

import javax.swing.JFrame;
import javax.swing.JMenuBar;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** Shared Swing frame for the live RT and C64 displays. Create on the event dispatch thread. */
public final class RuntimeWindow {
   private RuntimeWindow() {}

   /** Machine screens are opaque, including those stored in ARGB rasters.
    * Replace the destination directly so scaling needs no per-pixel blending. */
   public static void paintDisplay(Graphics graphics, BufferedImage image, int x, int y, int width, int height) {
      Graphics2D g = (Graphics2D)graphics.create();
      try {
         g.setComposite(AlphaComposite.Src);
         g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
         g.drawImage(image, x, y, width, height, null);
      } finally {
         g.dispose();
      }
   }

   public static JFrame create(String title, JPanel screen) {
      return create(title, screen, null);
   }

   public static JFrame create(String title, JPanel screen, KeyboardBridge keyboard) {
      Ui.theme();
      JFrame frame = new JFrame(title);
      frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
      frame.setResizable(false);
      JMenuBar menu = new JMenuBar();
      var settings = Ui.settingsMenu(frame);
      if(keyboard != null) {
         screen.setFocusable(true);
         screen.addKeyListener(keyboard);
         screen.addFocusListener(keyboard);
         var joysticks = keyboard.joysticks();
         if(joysticks != null) {
            settings.add(joysticks.menu());
            frame.addWindowListener(new java.awt.event.WindowAdapter() {
               @Override public void windowClosed(java.awt.event.WindowEvent event) {
                  joysticks.close();
               }
            });
         }
         settings.add(KeyboardBridge.layoutMenu(keyboard.layout(), keyboard::setLayout));
      }
      menu.add(settings);
      frame.setJMenuBar(menu);

      // Pad the host panel so the emulated screen always keeps its exact pixel scale.
      JPanel host = new JPanel(new BorderLayout());
      host.setBackground(Ui.PANEL);
      host.add(screen);
      frame.setContentPane(host);
      Ui.onChange(host, () -> {
         int padding = Ui.padding();
         host.setBorder(new EmptyBorder(padding, padding, padding, padding));
         if(frame.isDisplayable()) frame.pack();
      });
      frame.pack();
      frame.setLocationByPlatform(true);
      return frame;
   }
}
