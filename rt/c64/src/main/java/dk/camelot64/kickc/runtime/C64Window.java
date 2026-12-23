package dk.camelot64.kickc.runtime;

import dk.camelot64.kickc.runtime.InProcess6502Runtime.ExecutionResult;
import dk.camelot64.kickc.runtime.InProcess6502Runtime.StopReason;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.TimeUnit;

/** PAL display and keyboard for a running C64. Emulation stays on the calling thread. */
public final class C64Window {
   private static final int FRAME_CYCLES = C64VicII.CYCLES_PER_FRAME;
   private static final long FRAME_NANOS = 1_000_000_000L * FRAME_CYCLES / C64Sid.CLOCK_HZ;

   private JFrame frame;
   private JPanel screen;
   private BufferedImage display;
   private volatile boolean closed;

   private C64Window() {
   }

   /** Display additional frames, or run until the user closes the window if frames is zero. */
   public static ExecutionResult run(InProcessC64Runtime machine, int scale, long frames) throws InterruptedException {
      if(scale < 1 || frames < 0)
         throw new IllegalArgumentException("Expected a positive scale and non-negative frame count");
      if(SwingUtilities.isEventDispatchThread())
         throw new IllegalStateException("Run the emulator outside the Swing event dispatch thread");

      C64Window window = new C64Window();
      try {
         SwingUtilities.invokeAndWait(() -> window.open(machine, scale));
         ExecutionResult result = new ExecutionResult(StopReason.CYCLE_BUDGET, 0, machine.getProgramCounter(),
               machine.getStackPointer(), machine.getCycles(), null);
         // Keep deadlines aligned to the VIC even when an instruction crosses a frame boundary.
         long target = (result.cycles() / FRAME_CYCLES + 1) * FRAME_CYCLES;
         long deadline = System.nanoTime() + (target - result.cycles()) * 1_000_000_000L / C64Sid.CLOCK_HZ;
         for(long i = 0; !window.closed && (frames == 0 || i < frames); i++) {
            result = machine.runUntilStopOrCycles(FRAME_CYCLES, target);
            if(result.stopReason() != StopReason.CYCLE_BUDGET)
               return result;
            SwingUtilities.invokeAndWait(() -> window.present(machine.vic().image()));
            TimeUnit.NANOSECONDS.sleep(deadline - System.nanoTime());
            target += FRAME_CYCLES;
            deadline += FRAME_NANOS;
         }
         return result;
      } catch(InvocationTargetException ex) {
         throw new IllegalStateException("Unable to display C64 screen", ex.getCause());
      } finally {
         SwingUtilities.invokeLater(() -> {
            if(window.frame != null) window.frame.dispose();
         });
      }
   }

   private void open(InProcessC64Runtime machine, int scale) {
      BufferedImage source = machine.vic().image();
      display = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
      screen = new JPanel() {
         @Override
         protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics;
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(display, 0, 0, getWidth(), getHeight(), null);
         }
      };
      screen.setPreferredSize(new Dimension(display.getWidth() * scale, display.getHeight() * scale));
      C64Keyboard keyboard = new C64Keyboard(machine);
      screen.setFocusable(true);
      screen.addKeyListener(keyboard);
      screen.addFocusListener(keyboard);

      frame = new JFrame("KickC C64");
      frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
      frame.addWindowListener(new WindowAdapter() {
         @Override
         public void windowClosing(WindowEvent event) {
            closed = true;
         }
      });
      frame.setContentPane(screen);
      frame.setResizable(false);
      frame.pack();
      frame.setLocationByPlatform(true);
      frame.setVisible(true);
      screen.requestFocusInWindow();
   }

   /** Copy while emulation is paused. Later Swing repaints only read the copy. */
   private void present(BufferedImage source) {
      if(closed) return;
      source.copyData(display.getRaster());
      screen.paintImmediately(0, 0, screen.getWidth(), screen.getHeight());
   }
}
