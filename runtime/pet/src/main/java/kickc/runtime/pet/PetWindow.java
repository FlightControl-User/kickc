package kickc.runtime.pet;

import kickc.runtime.DisplayFrames;
import kickc.runtime.FramePacer;
import kickc.runtime.InProcess6502Runtime.ExecutionResult;
import kickc.runtime.InProcess6502Runtime.StopReason;
import kickc.runtime.KeyboardLayout;
import kickc.runtime.RuntimeWindow;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.lang.reflect.InvocationTargetException;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.function.IntFunction;
import java.util.function.LongSupplier;

/** Live PET display. Render at frame boundaries and let Swing paint an independent buffer. */
public final class PetWindow {
   private JFrame frame;
   private JPanel screen;
   private final DisplayFrames buffers = new DisplayFrames();
   private BufferedImage raster, display;
   private volatile boolean closed;

   private PetWindow() {}

   public static ExecutionResult run(InProcessPetRuntime machine, int scale, long frames, KeyboardLayout layout)
         throws InterruptedException {
      return run(machine, machine.model().id(), scale, frames, layout, machine::getCycles, machine::runFrames,
            machine.getProgramCounter(), machine.getStackPointer());
   }

   public static ExecutionResult run(SuperPet6809 machine, int scale, long frames, KeyboardLayout layout)
         throws InterruptedException {
      return run(machine.board(), "SuperPET 6809", scale, frames, layout, machine::cycles, machine::runFrames,
            machine.cpu().pc(), machine.cpu().s());
   }

   private static ExecutionResult run(InProcessPetRuntime machine, String title, int scale, long frames,
                                      KeyboardLayout layout, LongSupplier clock, IntFunction<ExecutionResult> run,
                                      int pc, int sp) throws InterruptedException {
      if(scale < 1 || frames < 0)
         throw new IllegalArgumentException("Expected a positive scale and non-negative frame count");
      if(SwingUtilities.isEventDispatchThread())
         throw new IllegalStateException("Run the emulator outside the Swing event dispatch thread");
      PetWindow window = new PetWindow();
      try {
         PetSpeaker speaker = machine.speaker();
         if(speaker != null) speaker.prepare();
         window.render(machine);
         int vertical = machine.model().columns() == 80 ? 2 : 1;
         SwingUtilities.invokeAndWait(() -> window.open(machine, title, scale, vertical, layout));
         if(speaker != null) speaker.awaitReady();
         long cycles = clock.getAsLong();
         var pacer = new FramePacer(1_000_000, cycles);
         ExecutionResult result = new ExecutionResult(StopReason.CYCLE_BUDGET, 0, pc, sp, cycles, null);
         for(long frame = 0; !window.closed && (frames == 0 || frame < frames); frame++) {
            result = run.apply(1);
            if(result.stopReason() != StopReason.CYCLE_BUDGET) return result;
            if(!window.closed && window.render(machine))
               SwingUtilities.invokeLater(() -> window.present(scale, vertical));
            pacer.await(clock.getAsLong());
         }
         return result;
      } catch(InvocationTargetException ex) {
         throw new IllegalStateException("Unable to display PET screen", ex.getCause());
      } finally {
         SwingUtilities.invokeLater(() -> {
            if(window.frame != null) window.frame.dispose();
         });
      }
   }

   /** Only the emulation thread reads the mutable video memory and CRTC registers. */
   private boolean render(InProcessPetRuntime machine) {
      raster = PetDisplay.render(machine, raster);
      return buffers.offer(raster);
   }

   private void open(InProcessPetRuntime machine, String title, int scale, int vertical, KeyboardLayout layout) {
      screen = new JPanel() {
         @Override protected void paintComponent(Graphics graphics) {
            RuntimeWindow.paintDisplay(graphics, display, 0, 0, getWidth(), getHeight());
         }
      };
      screen.setFocusTraversalKeysEnabled(false); // The business keyboard has a Tab key.
      PetKeyboard keyboard = new PetKeyboard(machine);
      keyboard.setLayout(layout);
      frame = RuntimeWindow.create("KickC-Runtime - " + title, screen, keyboard);
      frame.addWindowListener(new WindowAdapter() {
         @Override public void windowClosed(WindowEvent event) { closed = true; }
      });
      present(scale, vertical);
      frame.setVisible(true);
      screen.requestFocusInWindow();
   }

   private void present(int scale, int vertical) {
      if(!frame.isDisplayable()) return;
      BufferedImage previous = display;
      display = buffers.take();
      if(previous == null || previous.getWidth() != display.getWidth() || previous.getHeight() != display.getHeight()) {
         // The 80-column PET doubles the horizontal dot clock on the same monitor.
         screen.setPreferredSize(new Dimension(display.getWidth() * scale, display.getHeight() * scale * vertical));
         frame.pack();
      }
      screen.repaint();
   }
}
