package kickc.debugger;

import kickc.runtime.RuntimeWindow;

import javax.swing.JPanel;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;

import static kickc.ide.ui.Ui.*;

/** A dockable, focusable display for detached frames. Pixel aspect ratio belongs to the monitor. */
public final class DebugDisplay extends JPanel {
   private BufferedImage image;
   int pixelHeight = 1;
   public void frame(BufferedImage image) {
      this.image = image;
      repaint();
   }

   public DebugDisplay(String name, int pixelHeight) {
      this.pixelHeight = pixelHeight;
      setName(name);
      setFocusable(true);
      addMouseListener(new MouseAdapter() {
         @Override public void mousePressed(MouseEvent e) { requestFocusInWindow(); }
      });
      addFocusListener(new FocusAdapter() {
         @Override public void focusGained(FocusEvent e) { repaint(); }
         @Override public void focusLost(FocusEvent e) { repaint(); }
      });
      setBackground(BG);
      setForeground(DIM);
   }
   @Override protected void paintComponent(Graphics g) {
      super.paintComponent(g);
      if(image == null) {
         textAntialiasing(g);
         g.setFont(FONT);
         String message = "Waiting for program";
         g.drawString(message, (getWidth() - g.getFontMetrics().stringWidth(message)) / 2, getHeight() / 2);
         return;
      }
      int height = image.getHeight() * pixelHeight;
      double scale = Math.min((double)getWidth() / image.getWidth(), (double)getHeight() / height);
      int w = (int)(image.getWidth() * scale), h = (int)(height * scale);
      RuntimeWindow.paintDisplay(g, image, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h);
      if(isFocusOwner()) {
         g.setColor(MINT);
         g.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
      }
   }
}
