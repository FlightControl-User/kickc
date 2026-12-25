package kickc.runtime;

import kickc.ic.C64Palette;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.lang.reflect.InvocationTargetException;
import java.io.IOException;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/**
 * C64 char-mode screen renderer and interactive viewer (40×25 text screen at $0400).
 * <p>
 * Renders the full C64 PAL display including border:
 * <ul>
 *   <li>Inner text area: 320×200 px  (40 cols × 8 px, 25 rows × 8 px)</li>
 *   <li>Left/right border: {@value #BORDER_LEFT}/{@value #BORDER_RIGHT} px each</li>
 *   <li>Top/bottom border: {@value #BORDER_TOP}/{@value #BORDER_BOTTOM} px each</li>
 *   <li>Full frame: {@value #FULL_SCREEN_WIDTH}×{@value #FULL_SCREEN_HEIGHT} px</li>
 * </ul>
 * Border colour is read from $D020, background from $D021.
 */
public class C64ScreenViewer {

   // ── C64 PAL canonical border dimensions ──────────────────────────────────
   /** Left border width in pixels (canonical C64 PAL). */
   public static final int BORDER_LEFT   = 32;
   /** Right border width in pixels (canonical C64 PAL). */
   public static final int BORDER_RIGHT  = 32;
   /** Top border height in pixels (canonical C64 PAL). */
   public static final int BORDER_TOP    = 35;
   /** Bottom border height in pixels (canonical C64 PAL). */
   public static final int BORDER_BOTTOM = 35;

   /** Full frame width  = {@value #BORDER_LEFT} + 320 + {@value #BORDER_RIGHT} = 384 px. */
   public static final int FULL_SCREEN_WIDTH  =
         BORDER_LEFT + C64MemoryMap.SCREEN_WIDTH * C64Charset.CHAR_WIDTH + BORDER_RIGHT;   // 384
   /** Full frame height = {@value #BORDER_TOP} + 200 + {@value #BORDER_BOTTOM} = 270 px. */
   public static final int FULL_SCREEN_HEIGHT =
         BORDER_TOP + C64MemoryMap.SCREEN_HEIGHT * C64Charset.CHAR_HEIGHT + BORDER_BOTTOM; // 270

   private final byte[] memory;
   private final int scale;

   private JFrame frame;
   private ScreenPanel panel;

   public C64ScreenViewer(byte[] memory, int scale) {
      this.memory = memory;
      this.scale = Math.max(1, scale);
      C64Charset.initializeDefaultChargen();
   }

   public void open(String title) {
      open(title, null, null);
   }

   private void open(String title, CbmKeyboard keyboard, Consumer<JFrame> configure) {
      if(frame != null) {
         return;
      }
      Runnable create = () -> {
         panel = new ScreenPanel();
         frame = RuntimeWindow.create(title, panel, keyboard);
         if(configure != null) configure.accept(frame);
         frame.setVisible(true);
         if(keyboard != null) panel.requestFocusInWindow();
      };
      if(SwingUtilities.isEventDispatchThread()) {
         create.run();
      } else {
         try {
            SwingUtilities.invokeAndWait(create);
         } catch(InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while opening interactive C64 screen", e);
         } catch(InvocationTargetException e) {
            throw new RuntimeException("Failed opening interactive C64 screen", e.getCause());
         }
      }
   }

   public void repaint() {
      if(panel == null) {
         return;
      }
      SwingUtilities.invokeLater(panel::repaint);
   }

   /**
    * Paints the screen synchronously on the EDT using {@link javax.swing.JComponent#paintImmediately}.
    *
    * <p>Unlike the async {@link #repaint()}, this method blocks until the EDT has actually
    * painted the current memory state.  Use this from the throttled frame loop where you
    * need a guaranteed visible update before the calling thread sleeps for the frame remainder.
    */
   public void repaintNow() throws InterruptedException {
      if(panel == null || !panel.isShowing()) {
         return;
      }
      try {
         SwingUtilities.invokeAndWait(
               () -> panel.paintImmediately(0, 0, panel.getWidth(), panel.getHeight()));
      } catch(InvocationTargetException e) {
         // ignore transient paint errors (e.g. window closed mid-paint)
      }
   }

   public boolean isOpen() {
      return frame != null && frame.isDisplayable();
   }

   public void close() {
      if(frame == null) {
         return;
      }
      SwingUtilities.invokeLater(() -> {
         if(frame != null) {
            frame.dispose();
         }
      });
   }

   /**
    * Renders the full C64 frame — border + text area — as a {@value #FULL_SCREEN_WIDTH}×{@value #FULL_SCREEN_HEIGHT}
    * pixel bitmap at 1:1 scale.
    * Border colour is taken from $D020; background from $D021.
    */
   public static BufferedImage renderScreenBitmap(byte[] memory) {
      BufferedImage image = new BufferedImage(FULL_SCREEN_WIDTH, FULL_SCREEN_HEIGHT, BufferedImage.TYPE_INT_ARGB);
      Graphics2D g = image.createGraphics();
      try {
         g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
         g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

         int borderColor = memory[C64MemoryMap.VIC_BORDER_COLOR & 0xffff] & 0x0f;
         int bgColor     = memory[C64MemoryMap.VIC_BACKGROUND_COLOR_0 & 0xffff] & 0x0f;

         // Full frame filled with border colour first
         g.setColor(C64Palette.get(borderColor));
         g.fillRect(0, 0, FULL_SCREEN_WIDTH, FULL_SCREEN_HEIGHT);

         // Inner text area background
         int innerW = C64MemoryMap.SCREEN_WIDTH  * C64Charset.CHAR_WIDTH;
         int innerH = C64MemoryMap.SCREEN_HEIGHT * C64Charset.CHAR_HEIGHT;
         g.setColor(C64Palette.get(bgColor));
         g.fillRect(BORDER_LEFT, BORDER_TOP, innerW, innerH);

         // Characters
         for(int row = 0; row < C64MemoryMap.SCREEN_HEIGHT; row++) {
            for(int col = 0; col < C64MemoryMap.SCREEN_WIDTH; col++) {
               int screenAddr = C64MemoryMap.screenAddress(row, col);
               int colorAddr  = C64MemoryMap.colorAddress(row, col);
               int screenCode = memory[screenAddr & 0xffff] & 0xff;
               int fgColor    = memory[colorAddr  & 0xffff] & 0x0f;
               int px = BORDER_LEFT + col * C64Charset.CHAR_WIDTH;
               int py = BORDER_TOP  + row * C64Charset.CHAR_HEIGHT;
               drawGlyph(g, screenCode, fgColor, px, py, 1);
            }
         }
      } finally {
         g.dispose();
      }
      return image;
   }

   public static void saveScreenPng(byte[] memory, Path outputFile) throws IOException {
      BufferedImage image = renderScreenBitmap(memory);
      ImageIO.write(image, "png", outputFile.toFile());
   }

   /** Display the initialized screen without executing instructions. Only the caller waits. */
   static void showIdle(InProcess6502Runtime runtime, int scale, KeyboardLayout layout) throws InterruptedException {
      var viewer = new C64ScreenViewer(runtime.getMemory(), scale);
      var closed = new CountDownLatch(1);
      viewer.open("KickC-Runtime - Idle", new CbmKeyboard(runtime::enqueueKey, runtime::setStopPressed, layout), frame -> {
         frame.getJMenuBar().add(new RuntimeCpuMenu("CPU", runtime::getCpu, runtime::setCpu));
         frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent event) {
               closed.countDown();
            }
         });
      });
      try {
         long autoCloseMs = Long.getLong("kickc.runtime.interactive.autoclose.ms", 0L);
         if(autoCloseMs > 0) closed.await(autoCloseMs, TimeUnit.MILLISECONDS);
         else closed.await();
      } finally {
         viewer.close();
      }
   }

   /** Runs on the caller's thread. The Swing thread only requests CPU changes. */
   public static InProcess6502Runtime.ExecutionResult runInteractive(
         InProcess6502Runtime runtime,
         int maxInstructions,
         int frameMillis,
         int viewerScale,
         int autoCloseMs,
         String title
   ) throws InterruptedException {
      return runInteractive(runtime, maxInstructions, frameMillis, viewerScale, autoCloseMs, title, KeyboardLayout.preferred());
   }

   public static InProcess6502Runtime.ExecutionResult runInteractive(
         InProcess6502Runtime runtime, int maxInstructions, int frameMillis, int viewerScale,
         int autoCloseMs, String title, KeyboardLayout layout
   ) throws InterruptedException {
      var viewer = new C64ScreenViewer(runtime.getMemory(), viewerScale);
      var run = new InteractiveRun(runtime, maxInstructions);
      int clock = runtime.getClockSpeedKhz();
      long frameNanos = TimeUnit.MILLISECONDS.toNanos(Math.max(1, frameMillis));
      // Bound unlimited runs too, so that closing the window or choosing another CPU
      // does not have to wait for the full instruction budget to expire.
      long frameCycles = clock > 0 ? (long) clock * Math.max(1, frameMillis) : 100_000;
      long closeAfter = TimeUnit.MILLISECONDS.toNanos(
            Long.getLong("kickc.runtime.interactive.autoclose.ms", autoCloseMs));
      viewer.open(title, new CbmKeyboard(runtime::enqueueKey, runtime::setStopPressed, layout), frame -> {
         if(run.initial != null) frame.getJMenuBar().add(run.cpuMenu());
      });
      try {
         long lastPaint = System.nanoTime();
         while(viewer.isOpen()) {
            long start = System.nanoTime();
            var reason = run.execute(frameCycles);
            if(clock == 0 && reason == InProcess6502Runtime.StopReason.CYCLE_BUDGET) {
               if(start - lastPaint >= frameNanos) {
                  viewer.repaint();
                  lastPaint = start;
               }
               continue;
            }

            viewer.repaintNow();
            if(run.stopped != null) {
               // Even a short PRG can be rerun from the CPU menu after it has stopped.
               long stoppedAt = System.nanoTime();
               while(viewer.isOpen() && !run.cpuChanged()) {
                  if(closeAfter > 0 && System.nanoTime() - stoppedAt >= closeAfter)
                     return run.stopped;
                  Thread.sleep(25);
               }
            } else {
               // Pace a throttled frame, or wait for keyboard input without spinning.
               TimeUnit.NANOSECONDS.sleep(frameNanos - (System.nanoTime() - start));
            }
         }
         return run.result();
      } finally {
         viewer.close();
      }
   }

   static final class InteractiveRun {
      private final InProcess6502Runtime runtime;
      private final InProcess6502Runtime initial;
      private final int maxInstructions;
      private volatile RuntimeCpu selected;
      private int executed;
      private InProcess6502Runtime.ExecutionResult stopped;

      InteractiveRun(InProcess6502Runtime runtime, int maxInstructions) {
         this.runtime = runtime;
         this.maxInstructions = maxInstructions;
         selected = runtime.getCpu();
         // A monitored compiler test has a single-use write policy and a fixed CPU.
         initial = runtime.hasMemoryMonitor() ? null : new InProcess6502Runtime(selected);
         if(initial != null) initial.copyCpuStateFrom(runtime);
      }

      RuntimeCpuMenu cpuMenu() {
         return new RuntimeCpuMenu("CPU", () -> selected, cpu -> selected = cpu);
      }

      private boolean cpuChanged() {
         return selected != runtime.getCpu();
      }

      InProcess6502Runtime.StopReason execute(long cycles) {
         RuntimeCpu cpu = selected;
         if(cpu != runtime.getCpu()) {
            runtime.setCpu(cpu);
            runtime.resetTo(initial.getProgramCounter());
            System.arraycopy(initial.getMemory(), 0, runtime.getMemory(), 0, runtime.getMemory().length);
            runtime.copyKernalStateFrom(initial);
            runtime.clearTrace();
            executed = 0;
            stopped = null;
         }
         if(stopped != null) return stopped.stopReason();
         var result = runtime.runUntilStopOrCycles(maxInstructions - executed, runtime.getCycles() + cycles);
         executed += result.executedInstructions();
         if(result.stopReason() != InProcess6502Runtime.StopReason.CYCLE_BUDGET &&
               result.stopReason() != InProcess6502Runtime.StopReason.WAITING_FOR_INPUT) {
            stopped = new InProcess6502Runtime.ExecutionResult(result.stopReason(), executed,
                  result.programCounter(), result.stackPointer(), result.cycles(), result.detail(), result.returnedByRts());
         }
         return result.stopReason();
      }

      InProcess6502Runtime.ExecutionResult result() {
         if(stopped != null) return stopped;
         return new InProcess6502Runtime.ExecutionResult(InProcess6502Runtime.StopReason.TIMEOUT, executed,
               runtime.getProgramCounter(), runtime.getStackPointer(), runtime.getCycles(), "Window closed by user");
      }
   }

   private class ScreenPanel extends JPanel {

      private ScreenPanel() {
         int width  = FULL_SCREEN_WIDTH  * scale;
         int height = FULL_SCREEN_HEIGHT * scale;
         setPreferredSize(new Dimension(width, height));
      }

      @Override
      protected void paintComponent(Graphics graphics) {
         super.paintComponent(graphics);
         Graphics2D g = (Graphics2D) graphics;
         g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
         g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

         int borderColor = memory[C64MemoryMap.VIC_BORDER_COLOR & 0xffff] & 0x0f;
         int bgColor     = memory[C64MemoryMap.VIC_BACKGROUND_COLOR_0 & 0xffff] & 0x0f;

         // Fill entire panel with border colour
         g.setColor(C64Palette.get(borderColor));
         g.fillRect(0, 0, getWidth(), getHeight());

         // Inner text area background
         int bL = BORDER_LEFT   * scale;
         int bT = BORDER_TOP    * scale;
         int charPixelW = C64Charset.CHAR_WIDTH  * scale;
         int charPixelH = C64Charset.CHAR_HEIGHT * scale;
         int innerW = C64MemoryMap.SCREEN_WIDTH  * charPixelW;
         int innerH = C64MemoryMap.SCREEN_HEIGHT * charPixelH;

         g.setColor(C64Palette.get(bgColor));
         g.fillRect(bL, bT, innerW, innerH);

         // Characters
         for(int row = 0; row < C64MemoryMap.SCREEN_HEIGHT; row++) {
            for(int col = 0; col < C64MemoryMap.SCREEN_WIDTH; col++) {
               int screenAddr = C64MemoryMap.screenAddress(row, col);
               int colorAddr  = C64MemoryMap.colorAddress(row, col);
               int screenCode = memory[screenAddr & 0xffff] & 0xff;
               int fgColor    = memory[colorAddr  & 0xffff] & 0x0f;
               drawGlyph(g, screenCode, fgColor, bL + col * charPixelW, bT + row * charPixelH);
            }
         }
      }

      private void drawGlyph(Graphics2D g, int screenCode, int fgColor, int x, int y) {
         C64ScreenViewer.drawGlyph(g, screenCode, fgColor, x, y, scale);
      }
   }

   private static void drawGlyph(Graphics2D g, int screenCode, int fgColor, int x, int y, int scale) {
      byte[] rows = C64Charset.glyphForScreenCode(screenCode);
      Color color = C64Palette.get(fgColor);
      g.setColor(color);
      for(int py = 0; py < C64Charset.CHAR_HEIGHT; py++) {
         int bits = rows[py] & 0xff;
         for(int px = 0; px < C64Charset.CHAR_WIDTH; px++) {
            if((bits & (0x80 >> px)) != 0) {
               g.fillRect(x + (px * scale), y + (py * scale), scale, scale);
            }
         }
      }
   }
}










