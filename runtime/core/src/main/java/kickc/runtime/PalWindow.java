package kickc.runtime;

import kickc.runtime.InProcess6502Runtime.ExecutionResult;
import kickc.runtime.InProcess6502Runtime.StopReason;
import kickc.runtime.c64.C64Audio;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;

/** PAL display and keyboard for a running Commodore board. Emulation stays on the calling thread. */
public class PalWindow {
   private JFrame frame;
   private JPanel screen;
   private final List<IecDriveMenu> driveMenus = new ArrayList<>();
   private final DisplayFrames buffers = new DisplayFrames();
   private BufferedImage display;
   private volatile boolean closed;

   private final PalMachine machine;
   private final String name;
   private final KeyboardBridge keyboard;

   public PalWindow(PalMachine machine, String name, KeyboardBridge keyboard) {
      this.machine = machine;
      this.name = name;
      this.keyboard = keyboard;
   }

   /** Read by the emulation thread at frame boundaries, or during initial setup. */
   protected BufferedImage image() { return machine.displayImage(); }

   /** Called on the event dispatch thread before showing the window. */
   protected void configure(JFrame frame, JPanel screen) {}

   /** Display additional frames, or run until the user closes the window if frames is zero. */
   public ExecutionResult run(int scale, long frames, KeyboardLayout layout) throws InterruptedException {
      return run(scale, frames, layout, null, null);
   }

   ExecutionResult run(int scale, long frames, KeyboardLayout layout, C64Audio sound, IecDriveSound mix) throws InterruptedException {
      if(scale < 1 || frames < 0)
         throw new IllegalArgumentException("Expected a positive scale and non-negative frame count");
      if(SwingUtilities.isEventDispatchThread())
         throw new IllegalStateException("Run the emulator outside the Swing event dispatch thread");

      try {
         if(sound != null) sound.prepare();
         SwingUtilities.invokeAndWait(() -> open(scale, layout, mix));
         if(sound != null) sound.awaitReady();
         ExecutionResult result = new ExecutionResult(StopReason.CYCLE_BUDGET, 0, machine.getProgramCounter(),
               machine.getStackPointer(), machine.getCycles(), null);
         PalPacer pacer = new PalPacer(machine);
         for(long i = 0; !closed && (frames == 0 || i < frames); i++) {
            result = machine.runFrames(1);
            if(result.stopReason() != StopReason.CYCLE_BUDGET)
               return result;
            // Only disk operations need the board paused while Swing handles the request.
            for(var menu : driveMenus) {
               if(menu.needsUpdate()) {
                  SwingUtilities.invokeAndWait(this::applyDriveChanges);
                  break;
               }
            }
            if(!closed && buffers.offer(image())) SwingUtilities.invokeLater(() -> present(scale));
            pacer.awaitDeadline();
         }
         return result;
      } catch(InvocationTargetException ex) {
         throw new IllegalStateException("Unable to display " + name + " screen", ex.getCause());
      } finally {
         SwingUtilities.invokeLater(() -> {
            if(frame != null) frame.dispose();
         });
      }
   }

   private void open(int scale, KeyboardLayout layout, IecDriveSound mix) {
      screen = new JPanel() {
         @Override
         protected void paintComponent(Graphics graphics) {
            RuntimeWindow.paintDisplay(graphics, display, 0, 0, getWidth(), getHeight());
         }
      };
      buffers.offer(image());
      display = buffers.take();
      resize(scale);
      keyboard.setLayout(layout);
      frame = RuntimeWindow.create("KickC-Runtime - " + name, screen, keyboard);
      if(machine instanceof IecMachine board && !board.drives().isEmpty()) {
         var drives = board.drives();
         var strip = new JPanel(new GridLayout(1, drives.size()));
         strip.setOpaque(false);
         for(var drive : drives) {
            var menu = new IecDriveMenu(drive, drives, mix == null ? null : mix.voice(drive.deviceNumber()));
            driveMenus.add(menu);
            frame.getJMenuBar().add(menu);
            strip.add(menu.indicator());
         }
         // A row of drive indicators must not stretch the pixel-scaled screen.
         if(strip.getPreferredSize().width > screen.getPreferredSize().width)
            strip.setLayout(new GridLayout(0, 2));
         strip.setPreferredSize(new Dimension(0, strip.getPreferredSize().height + 6));
         frame.getContentPane().add(strip, BorderLayout.SOUTH);
         frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
         frame.pack();
      }
      configure(frame, screen);
      frame.addWindowListener(new WindowAdapter() {
         @Override
         public void windowClosing(WindowEvent event) {
            IecDriveMenu.requestClose(driveMenus, () -> closed = true);
         }
      });
      frame.setVisible(true);
      screen.requestFocusInWindow();
   }

   protected int pixelHeight(BufferedImage image) { return 1; }

   private void resize(int scale) {
      screen.setPreferredSize(new Dimension(display.getWidth() * scale, display.getHeight() * scale * pixelHeight(display)));
      if(frame != null) frame.pack();
   }

   private void applyDriveChanges() {
      for(var menu : driveMenus) {
         try {
            if(menu.needsUpdate()) menu.applyPending();
         } catch(IOException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(frame, ex.getMessage(), menu.getText(), JOptionPane.ERROR_MESSAGE);
         }
      }
   }

   private void present(int scale) {
      if(closed) return;
      var previous = display;
      display = buffers.take();
      if(display.getWidth() != previous.getWidth() || display.getHeight() != previous.getHeight())
         resize(scale);
      screen.paintImmediately(0, 0, screen.getWidth(), screen.getHeight());
   }
}
