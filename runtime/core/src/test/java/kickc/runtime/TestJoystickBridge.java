package kickc.runtime;

import org.junit.jupiter.api.Test;

import javax.swing.JMenu;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.prefs.Preferences;

import static kickc.runtime.JoystickBridge.*;
import static kickc.runtime.JoystickBridge.Source.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class TestJoystickBridge {
   private record Change(int port, int value) {}

   @Test
   void liveUsbInputFollowsTheAssignedPortsAndClearsOnDisconnect() throws Exception {
      var masks = new AtomicIntegerArray(new int[]{UP | FIRE, LEFT});
      var released = new CountDownLatch(1);
      var changes = new LinkedBlockingQueue<Change>();
      var bridge = new JoystickBridge((port, value) -> changes.add(new Change(port, value)), () -> new GamepadSource() {
         @Override public int read(int index) { return masks.get(index); }
         @Override public void close() { released.countDown(); }
      });
      try {
         SwingUtilities.invokeAndWait(bridge::focusGained);
         assertEquals(new Change(1, LEFT), changes.poll(3, TimeUnit.SECONDS));
         assertEquals(new Change(2, UP | FIRE), changes.poll(3, TimeUnit.SECONDS));
         SwingUtilities.invokeAndWait(bridge::swap);
         assertEquals(new Change(1, UP | FIRE), changes.poll());
         assertEquals(new Change(2, LEFT), changes.poll());
         masks.set(0, -1);
         assertEquals(new Change(1, 0), changes.poll(3, TimeUnit.SECONDS));
         masks.set(0, DOWN | RIGHT);
         assertEquals(new Change(1, DOWN | RIGHT), changes.poll(3, TimeUnit.SECONDS));
         SwingUtilities.invokeAndWait(bridge::release);
         assertEquals(new Change(1, 0), changes.poll());
         assertEquals(new Change(2, 0), changes.poll());
         assertTrue(released.await(3, TimeUnit.SECONDS));
         SwingUtilities.invokeAndWait(() -> assertTrue(changes.isEmpty()));
      } finally {
         SwingUtilities.invokeAndWait(bridge::close);
      }
   }

   @Test
   void settingsSaveSourcesAndSwapTheTwoPorts() throws Exception {
      assumeFalse(GraphicsEnvironment.isHeadless());
      SwingUtilities.invokeAndWait(() -> {
         var settings = Preferences.userNodeForPackage(JoystickBridge.class);
         String previous1 = settings.get("joystickPort1", null);
         String previous2 = settings.get("joystickPort2", null);
         var keyboard = new CbmKeyboard(key -> {}, down -> {});
         var bridge = new JoystickBridge((port, value) -> {}, () -> index -> -1);
         keyboard.setJoysticks(bridge);
         var window = RuntimeWindow.create("Joystick settings", new JPanel(), keyboard);
         try {
            var menu = window.getJMenuBar().getMenu(0);
            JMenu sticks = (JMenu)menu.getItem(menu.getItemCount() - 2);
            assertEquals("Joysticks", sticks.getText());
            ((JMenu)sticks.getItem(0)).getItem(ARROWS.ordinal()).doClick(0);
            ((JMenu)sticks.getItem(1)).getItem(LETTERS.ordinal()).doClick(0);
            sticks.getItem(sticks.getItemCount() - 1).doClick(0);
            assertEquals(LETTERS, bridge.source(1));
            assertEquals(ARROWS, bridge.source(2));
            try(var restored = new JoystickBridge((port, value) -> {})) {
               assertEquals(LETTERS, restored.source(1));
               assertEquals(ARROWS, restored.source(2));
               restored.setSource(1, ARROWS);
               assertEquals(LETTERS, restored.source(2));
            }
         } finally {
            window.dispose();
            if(previous1 == null) settings.remove("joystickPort1"); else settings.put("joystickPort1", previous1);
            if(previous2 == null) settings.remove("joystickPort2"); else settings.put("joystickPort2", previous2);
         }
      });
   }
}
