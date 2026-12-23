package dk.camelot64.kickc.runtime;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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
      open(title, null);
   }

   private void open(String title, CbmKeyboard keyboard) {
      if(frame != null) {
         return;
      }
      Runnable create = () -> {
         frame = new JFrame(title);
         panel = new ScreenPanel();
         if(keyboard != null) {
            panel.setFocusable(true);
            panel.addKeyListener(keyboard);
            panel.addFocusListener(keyboard);
         }
         frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
         frame.setResizable(false);
         frame.setContentPane(panel);
         frame.pack();
         frame.setLocationByPlatform(true);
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

   /**
    * Runs CPU execution while continuously repainting the C64 screen.
    *
    * <p><b>Throttled mode</b> ({@code runtime.getClockSpeedKhz() > 0}):
    * Uses frame-based execution — one "frame" of cycles is executed on the calling thread,
    * then {@link #repaint()} is posted and the thread sleeps for the remainder of the frame
    * period.  The {@link Thread#sleep} call acts as a Java Memory Model barrier so the EDT
    * is guaranteed to see every memory write made during that frame before it paints.
    *
    * <p><b>Unlimited mode</b> ({@code clockSpeedKhz == 0}):
    * The emulator runs at full speed on a background thread; the calling thread repaints
    * every {@code frameMillis} ms until execution finishes.
    */
   public static InProcess6502Runtime.ExecutionResult runInteractive(
         InProcess6502Runtime runtime,
         int maxInstructions,
         int frameMillis,
         int viewerScale,
         int autoCloseMs,
         String title
   ) throws InterruptedException {

      C64ScreenViewer viewer = new C64ScreenViewer(runtime.getMemory(), viewerScale);
      viewer.open(title, new CbmKeyboard(runtime::enqueueKey, runtime::setStopPressed));

      int savedClockSpeed = runtime.getClockSpeedKhz();

      try {
         if(savedClockSpeed > 0) {
            // ── Frame-based execution (throttled) ─────────────────────────────
            // Disable the per-instruction busy-spin throttle; we pace ourselves
            // by sleeping between frames, which also creates the JMM happens-before
            // relationship needed so the EDT sees fresh memory on every repaint.
            runtime.setClockSpeedKhz(0);

            // cycles to execute per frame, e.g. 10 KHz × 20 ms = 200 cycles/frame
            long cyclesPerFrame = (long) savedClockSpeed * frameMillis;

            int totalExecuted  = 0;
            InProcess6502Runtime.ExecutionResult finalResult = null;

            while(viewer.isOpen()) {
               long frameStart    = System.nanoTime();
               long frameEndCycles = runtime.getCycles() + cyclesPerFrame;

               // Execute this frame's allocation of cycles (no throttle inside)
               InProcess6502Runtime.ExecutionResult r =
                     runtime.runUntilStopOrCycles(maxInstructions - totalExecuted, frameEndCycles);
               totalExecuted += r.executedInstructions();

               // Paint synchronously — invokeAndWait ensures the EDT sees all
               // memory writes from this frame before paintComponent reads them.
               viewer.repaintNow();

               if(r.stopReason() != InProcess6502Runtime.StopReason.CYCLE_BUDGET &&
                     r.stopReason() != InProcess6502Runtime.StopReason.WAITING_FOR_INPUT) {
                  // Real stop: BRK / TIMEOUT / UNSUPPORTED_OPCODE
                  finalResult = new InProcess6502Runtime.ExecutionResult(
                        r.stopReason(), totalExecuted,
                        r.programCounter(), r.stackPointer(), r.cycles(), r.detail(), r.returnedByRts());
                  break;
               }
               if(maxInstructions - totalExecuted <= 0) {
                  finalResult = new InProcess6502Runtime.ExecutionResult(
                        InProcess6502Runtime.StopReason.TIMEOUT, totalExecuted,
                        runtime.getProgramCounter(), runtime.getStackPointer(),
                        runtime.getCycles(), "Instruction budget exceeded");
                  break;
               }

               // Sleep for the rest of the frame (nanosecond precision so sub-ms
               // remainders don't collapse to sleep(0) which may not yield).
               long elapsed    = System.nanoTime() - frameStart;
               long frameNanos = (long) frameMillis * 1_000_000L;
               long remaining  = frameNanos - elapsed;
               if(remaining > 0) {
                  Thread.sleep(remaining / 1_000_000L, (int)(remaining % 1_000_000L));
               }
            }

            // Window closed by user before program ended
            if(finalResult == null) {
               finalResult = new InProcess6502Runtime.ExecutionResult(
                     InProcess6502Runtime.StopReason.TIMEOUT, totalExecuted,
                     runtime.getProgramCounter(), runtime.getStackPointer(),
                     runtime.getCycles(), "Window closed by user");
            }

            return postExecutionWindow(viewer, finalResult, autoCloseMs);

         } else {
            // ── Unlimited speed: background-thread approach ────────────────────
            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<InProcess6502Runtime.ExecutionResult> future = executor.submit(() -> {
               int total = 0;
               while(true) {
                  var result = runtime.runUntilStop(maxInstructions - total);
                  total += result.executedInstructions();
                  if(result.stopReason() != InProcess6502Runtime.StopReason.WAITING_FOR_INPUT || !viewer.isOpen())
                     return new InProcess6502Runtime.ExecutionResult(result.stopReason(), total, result.programCounter(),
                           result.stackPointer(), result.cycles(), result.detail(), result.returnedByRts());
                  Thread.sleep(Math.max(1, frameMillis));
               }
            });
            try {
               while(!future.isDone() && viewer.isOpen()) {
                  viewer.repaint();
                  Thread.sleep(Math.max(1, frameMillis));
               }
               while(!future.isDone()) {
                  Thread.sleep(Math.max(1, frameMillis));
               }
               return postExecutionWindow(viewer, future.get(), autoCloseMs);
            } catch(ExecutionException e) {
               throw new RuntimeException("Interactive runtime execution failed", e.getCause());
            } finally {
               executor.shutdownNow();
            }
         }
      } finally {
         runtime.setClockSpeedKhz(savedClockSpeed);
      }
   }

   /**
    * After execution finishes, does a final repaint and then either keeps the window open
    * until the user closes it, or auto-closes after {@code autoCloseMs} milliseconds.
    * The system property {@code kickc.runtime.interactive.autoclose.ms} overrides the
    * programmatic value when set.  {@code autoCloseMs == 0} means wait for user to close.
    */
   private static InProcess6502Runtime.ExecutionResult postExecutionWindow(
         C64ScreenViewer viewer,
         InProcess6502Runtime.ExecutionResult result,
         int autoCloseMs) throws InterruptedException {
      if(viewer.isOpen()) {
         viewer.repaint();
         Thread.sleep(120);
         // System property overrides the programmatic value when set
         String autoCloseProperty = System.getProperty("kickc.runtime.interactive.autoclose.ms");
         long closeAfterMs = autoCloseMs;
         if(autoCloseProperty != null && !autoCloseProperty.isBlank()) {
            closeAfterMs = Math.max(0L, Long.parseLong(autoCloseProperty));
         }
         if(closeAfterMs == 0) {
            // Wait indefinitely for the user to close the window
            while(viewer.isOpen()) {
               viewer.repaint();
               Thread.sleep(100);
            }
         } else {
            Thread.sleep(closeAfterMs);
            viewer.close();
         }
      }
      return result;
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










