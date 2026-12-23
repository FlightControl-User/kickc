package kickc.debugger;

import kickc.ide.ui.Docking;
import kickc.ide.ui.Ui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import static kickc.ide.ui.Docking.Slot.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class DockingTest {
   private static class Workspace {
      final Docking docks = new Docking(KickCIQ.PRODUCT);
      final JPanel source = new JPanel(), assembly = new JPanel(), watches = new JPanel(), variables = new JPanel();

      Workspace() {
         docks.addView("Source", SOURCE, source);
         docks.addView("Assembly", ASM, assembly);
         docks.addView("Watches", INSPECT, watches);
         docks.addView("Variables", INSPECT, variables);
         docks.setSize(1000, 680);
         layout(docks);
      }

      void choose(String item) {
         JMenu menu = docks.menu();
         for(Component c : menu.getMenuComponents()) {
            if(c instanceof JMenuItem entry && entry.getText().equals(item)) {
               entry.doClick(0);
               return;
            }
         }
         fail("Missing Window menu item " + item);
      }
   }

   /** Offscreen tests have no native validate root. */
   private static void layout(Container root) {
      root.doLayout();
      for(Component child : root.getComponents()) if(child instanceof Container c) layout(c);
   }

   @Test
   void workspaceRoundTripRestoresMovedHiddenAndSelectedTabs(@TempDir Path temp) throws Exception {
      Path file = temp.resolve("debug workspace.properties");
      var watches = List.of("main.i", "letter", "$0400", "items[2]");
      var stops = Set.of(0, 0x0815, 0xffff);
      var conditions = new BreakConditions(List.of("changed(letter)", "%X >= 0x03"));
      Properties saved = new Properties();
      SwingUtilities.invokeAndWait(() -> {
         Workspace w = new Workspace();
         w.docks.move("Watches", ASM);
         w.docks.hideView("Variables");
         w.choose("Assembly");
         saved.putAll(Settings.capture(null, w.docks, true, watches, stops, conditions));
      });
      Settings.save(file, saved);
      Settings loaded = Settings.load(file);
      assertTrue(loaded.light());
      assertEquals(watches, loaded.watches());
      assertEquals(stops, loaded.stops());
      assertEquals(conditions, loaded.conditions());
      SwingUtilities.invokeAndWait(() -> {
         Workspace w = new Workspace();
         w.docks.restore(loaded.properties());
         assertSame(w.assembly.getParent(), w.watches.getParent());
         assertTrue(w.assembly.isVisible());
         assertFalse(w.watches.isVisible());
         assertFalse(w.docks.visible("Variables"));
         Properties current = new Properties();
         w.docks.save(current);
         assertEquals("0", current.getProperty("view.Assembly.order"));
         assertEquals("1", current.getProperty("view.Watches.order"));
         assertEquals("Assembly", current.getProperty("active.ASM"));
         w.choose("Watches");
         assertTrue(w.watches.isVisible());
         assertFalse(w.assembly.isVisible());
         w.choose("Variables");
         assertTrue(w.docks.visible("Variables"));
         w.choose("Reset layout");
         assertSame(w.variables.getParent(), w.watches.getParent());
         assertNotSame(w.assembly.getParent(), w.watches.getParent());
      });
   }

   @Test
   void rejectsUnrecognizedSettings(@TempDir Path temp) throws IOException {
      Path file = Files.writeString(temp.resolve("other.properties"), "theme=light\n");
      assertThrows(IOException.class, () -> Settings.load(file));
   }

   @Test
   void activeTabRepaintsInBothThemesWithoutRebuildingTheView() throws Exception {
      SwingUtilities.invokeAndWait(() -> {
         Workspace w = new Workspace();
         JLabel title = title(w.docks, "Watches");
         JLabel inactive = title(w.docks, "Variables");
         assertNotNull(title);
         assertNotNull(inactive);
         int initial = Ui.BG.getRGB();
         Ui.light(false);
         boolean wasLight = initial != Ui.BG.getRGB();
         try {
            int dark = background(title);
            assertEquals(Ui.ACTIVE_TAB.getRGB(), dark);
            assertEquals(Ui.HEADER.getRGB(), background(inactive));
            assertNotEquals(dark, background(inactive));
            Ui.light(true);
            int light = background(title);
            assertEquals(Ui.ACTIVE_TAB.getRGB(), light);
            assertEquals(Ui.HEADER.getRGB(), background(inactive));
            assertNotEquals(dark, light);
         } finally {
            Ui.light(wasLight);
         }
      });
   }

   private static int background(JLabel label) {
      var image = new BufferedImage(label.getWidth(), label.getHeight(), BufferedImage.TYPE_INT_RGB);
      Graphics2D g = image.createGraphics();
      label.paint(g);
      g.dispose();
      return image.getRGB(1, 1);
   }

   private static JLabel title(Container root, String text) {
      for(Component c : root.getComponents()) {
         if(c instanceof JLabel label && text.equals(label.getText())) return label;
         if(c instanceof Container child) {
            JLabel match = title(child, text);
            if(match != null) return match;
         }
      }
      return null;
   }

   @Test
   @EnabledIfSystemProperty(named = "kickciq.desktop", matches = "true")
   void realTabDragDetachAndDockOnDialogClose() throws Exception {
      assumeFalse(GraphicsEnvironment.isHeadless());
      SwingUtilities.invokeAndWait(() -> {
         Workspace w = new Workspace();
         JFrame frame = new JFrame(KickCIQ.PRODUCT + " docking test");
         try {
            frame.setContentPane(w.docks);
            frame.setSize(1000, 680);
            frame.setVisible(true);
            JLabel tab = title(w.docks, "Watches");
            assertNotNull(tab);
            Point from = tab.getLocationOnScreen();
            Point to = w.assembly.getLocationOnScreen();
            mouse(tab, MouseEvent.MOUSE_PRESSED, from, 1);
            mouse(tab, MouseEvent.MOUSE_DRAGGED, to, 1);
            mouse(tab, MouseEvent.MOUSE_RELEASED, to, 1);
            frame.validate();
            assertSame(w.assembly.getParent(), w.watches.getParent());
            assertTrue(w.watches.isShowing());
            mouse(tab, MouseEvent.MOUSE_PRESSED, tab.getLocationOnScreen(), 2);
            JDialog dialog = assertInstanceOf(JDialog.class, SwingUtilities.getWindowAncestor(w.watches));
            assertTrue(dialog.isShowing());
            Properties saved = Settings.capture(frame, w.docks, false, List.of(), Set.of(), new BreakConditions(List.of()));
            assertNotNull(saved.getProperty("view.Watches.float"));
            dialog.dispatchEvent(new WindowEvent(dialog, WindowEvent.WINDOW_CLOSING));
            assertFalse(dialog.isDisplayable());
            assertSame(frame, SwingUtilities.getWindowAncestor(w.watches));
            assertSame(w.assembly.getParent(), w.watches.getParent());
            w.docks.restore(saved);
            assertInstanceOf(JDialog.class, SwingUtilities.getWindowAncestor(w.watches));
            w.choose("Reset layout");
            assertSame(frame, SwingUtilities.getWindowAncestor(w.watches));
         } finally {
            frame.dispose();
         }
      });
   }

   /** Dispatch only to this frame's own tab, independent of OS focus and pointer position. */
   private static void mouse(JLabel tab, int id, Point screen, int clicks) {
      Point point = new Point(screen.x + 5, screen.y + 5);
      Point local = new Point(point);
      SwingUtilities.convertPointFromScreen(local, tab);
      int button = id == MouseEvent.MOUSE_DRAGGED ? MouseEvent.NOBUTTON : MouseEvent.BUTTON1;
      int mask = id == MouseEvent.MOUSE_RELEASED ? 0 : MouseEvent.BUTTON1_DOWN_MASK;
      tab.dispatchEvent(new MouseEvent(tab, id, System.currentTimeMillis(), mask, local.x, local.y,
            point.x, point.y, clicks, false, button));
   }
}
