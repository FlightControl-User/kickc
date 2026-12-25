package kickc.runtime;

import kickc.ide.ui.Ui;
import org.junit.jupiter.api.Test;

import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class TestRuntimeWindow {
   @Test
   void settingsShowTheLayoutOfTheAttachedKeyboard() throws Exception {
      assumeFalse(GraphicsEnvironment.isHeadless());
      SwingUtilities.invokeAndWait(() -> {
         var screen = new JPanel();
         var keyboard = new CbmKeyboard(key -> {}, down -> {}, KeyboardLayout.BE);
         JFrame frame = RuntimeWindow.create("RT", screen, keyboard);
         try {
            var settings = frame.getJMenuBar().getMenu(0);
            assertEquals("Settings", settings.getText());
            var layouts = (JMenu) settings.getItem(settings.getItemCount() - 1);
            assertEquals("Keyboard layout", layouts.getText());
            assertEquals("US QWERTY", layouts.getItem(0).getText());
            assertEquals("Belgian AZERTY", layouts.getItem(1).getText());
            assertTrue(layouts.getItem(1).isSelected());
            assertEquals(keyboard, screen.getKeyListeners()[0]);
         } finally {
            frame.dispose();
         }
      });
   }

   @Test
   void layoutMenuRoutesScreenKeysThroughGetin() throws Exception {
      assumeFalse(GraphicsEnvironment.isHeadless());
      var rt = new InProcess6502Runtime();
      byte[] prg = { 1, 8,
            0x20, (byte)0xe4, -1, (byte)0x8d, 0, 4, // JSR GETIN, STA $0400
            0x20, (byte)0xe4, -1, (byte)0x8d, 1, 4, // JSR GETIN, STA $0401
            0x20, (byte)0xe4, -1, (byte)0x8d, 2, 4, // JSR GETIN, STA $0402
            0 }; // BRK
      rt.resetTo(PrgLoader.loadToMemory(prg, rt.getMemory()).startAddress());
      rt.enableCbmKernal();
      SwingUtilities.invokeAndWait(() -> {
         var prefs = Preferences.userNodeForPackage(KeyboardLayout.class);
         String saved = prefs.get("keyboardLayout", null);
         var screen = new JPanel();
         var keyboard = new CbmKeyboard(rt::enqueueKey, rt::setStopPressed, KeyboardLayout.BE);
         JFrame frame = RuntimeWindow.create("RT", screen, keyboard);
         try {
            JMenu settings = frame.getJMenuBar().getMenu(0);
            var layouts = (JMenu) settings.getItem(settings.getItemCount() - 1);
            layouts.getItem(0).doClick(0);
            pressNumberRowOne(screen, '1');
            layouts.getItem(1).doClick(0);
            pressNumberRowOne(screen, '&');
         } finally {
            frame.dispose();
            if(saved == null) prefs.remove("keyboardLayout");
            else prefs.put("keyboardLayout", saved);
         }
      });
      assertEquals(InProcess6502Runtime.StopReason.BRK, rt.runUntilStop(10).stopReason());
      assertEquals('1', rt.peek(0x0400));
      assertEquals('&', rt.peek(0x0401));
      assertEquals(0, rt.peek(0x0402), "Each press and typed pair must enqueue exactly one key");
   }

   private static void pressNumberRowOne(JPanel screen, char typed) {
      var focus = KeyboardFocusManager.getCurrentKeyboardFocusManager();
      var press = new KeyEvent(screen, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_1, KeyEvent.CHAR_UNDEFINED);
      focus.redispatchEvent(screen, press);
      assertTrue(press.isConsumed());
      focus.redispatchEvent(screen, new KeyEvent(screen, KeyEvent.KEY_TYPED, 0, 0, KeyEvent.VK_UNDEFINED, typed));
      focus.redispatchEvent(screen, new KeyEvent(screen, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_1, KeyEvent.CHAR_UNDEFINED));
   }

   @Test
   void settingsAndPaddingKeepTheScreenAtItsNativeScale() throws Exception {
      assumeFalse(GraphicsEnvironment.isHeadless());
      SwingUtilities.invokeAndWait(() -> {
         JPanel screen = new JPanel();
         int width = C64ScreenViewer.FULL_SCREEN_WIDTH;
         int height = C64ScreenViewer.FULL_SCREEN_HEIGHT;
         screen.setPreferredSize(new Dimension(width, height));
         JFrame frame = RuntimeWindow.create("RT", screen);
         try {
            assertEquals("Settings", frame.getJMenuBar().getMenu(0).getText());
            int padding = Ui.padding();
            assertEquals(new Rectangle(padding, padding, width, height), screen.getBounds());
            assertEquals(new Dimension(width + 2 * padding, height + 2 * padding), frame.getContentPane().getSize());
         } finally {
            frame.dispose();
         }
      });
   }
}
