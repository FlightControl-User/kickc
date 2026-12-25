package kickc.debugger;

import kickc.ide.ui.Ui;
import kickc.runtime.RuntimeCpu;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import static kickc.debugger.SwingTestSupport.components;
import static kickc.debugger.SwingTestSupport.edt;
import static org.junit.jupiter.api.Assertions.*;

class WorkbenchTest {
   private Workbench ui;

   @Test
   void rtCpuMenuReloadsProgramAndRestoresSelectionFromWorkspace(@TempDir Path temp) throws Exception {
      Path prg = Files.write(temp.resolve("z.prg"), new byte[]{1, 8, (byte)0xa3, 42, 0}); // LDZ #42
      Path workspace = temp.resolve("z.kiq");
      var available = RuntimeCpu.available();
      var ce02 = RuntimeCpu.parse("csg65ce02");
      try {
         JMenu cpus = edt(() -> {
            Ui.theme();
            ui = new Workbench(List.of(RuntimeProfile.RT), () -> {});
            JMenu runtime = ui.menu().getMenu(1);
            JMenu menu = (JMenu)runtime.getItem(1);
            assertEquals("RT CPU", menu.getText());
            assertEquals("Load CPU JAR…", menu.getItem(available.size() + 1).getText());
            ui.open(prg, null);
            assertFalse(menu.isEnabled());
            return menu;
         });
         assertEquals(RuntimeCpu.defaultCpu(), waitForStop().cpu());
         edt(() -> {
            assertTrue(cpus.isEnabled());
            cpus.getItem(available.indexOf(ce02)).doClick(0);
            return null;
         });
         assertEquals(ce02, waitForStop().cpu());
         assertEquals(42, click("Instruction").z());
         edt(() -> {
            ui.save(workspace);
            cpus.getItem(available.indexOf(RuntimeCpu.defaultCpu())).doClick(0);
            return null;
         });
         assertEquals(RuntimeCpu.defaultCpu(), waitForStop().cpu());
         edt(() -> { ui.restore(workspace); return null; });
         assertEquals(ce02, waitForStop().cpu());
         assertEquals(42, click("Instruction").z());
      } finally { close(); }
   }

   @Test
   void appearanceTracksSharedModeAndWorkspace(@TempDir Path temp) throws Exception {
      edt(() -> {
         Ui.theme();
         boolean initial = Ui.isLight();
         Path settings = temp.resolve("theme.kiq");
         try(var workbench = new Workbench(RtBackend::new, null, () -> {})) {
            var view = java.util.Arrays.stream(workbench.menu().getComponents())
                  .filter(JMenu.class::isInstance).map(JMenu.class::cast)
                  .filter(menu -> "View".equals(menu.getText())).findFirst().orElseThrow();
            var items = java.util.Arrays.stream(view.getMenuComponents())
                  .filter(JMenuItem.class::isInstance).map(JMenuItem.class::cast).toList();
            assertTrue(items.stream().anyMatch(item -> "Appearance…".equals(item.getText()) && item.getAction() != null));
            var light = items.stream().filter(item -> "Light".equals(item.getText())).findFirst().orElseThrow();
            assertEquals(initial, light.isSelected());
            Ui.light(!initial);
            assertEquals(!initial, light.isSelected());
            workbench.save(settings);
            SwingTestSupport.menu(workbench, initial ? "Light" : "Dark");
            assertEquals(initial, Ui.isLight());
            workbench.restore(settings);
            assertEquals(!initial, Ui.isLight());
            assertEquals(!initial, light.isSelected());
         } finally {
            Ui.light(initial);
         }
         return null;
      });
   }

   @Test
   void displayForwardsKeysToRunningProgram(@TempDir Path temp) throws Exception {
      Path prg = Files.write(temp.resolve("echo.prg"), new byte[]{
            1, 8, 0x20, 5, 8, 0,              // JSR main, BRK
            0x20, (byte)0xe4, -1,             // main: JSR GETIN
            (byte)0xc9, 0, (byte)0xf0, -7,    // CMP #0, BEQ main
            0x20, (byte)0xd2, -1,             // JSR CHROUT
            0x20, (byte)0xe1, -1,             // wait: JSR STOP
            (byte)0xd0, -5, 0x60              // BNE wait, RTS
      });
      try {
         start(prg);
         edt(() -> {
            Component display = components(ui).filter(c -> "RT display".equals(c.getName())).findFirst().orElseThrow();
            assertTrue(display.isFocusable());
            menu("Continue");
            long now = System.currentTimeMillis();
            for(var listener : display.getKeyListeners()) {
               listener.keyTyped(new KeyEvent(display, KeyEvent.KEY_TYPED, now, 0, KeyEvent.VK_UNDEFINED, 'b'));
               listener.keyPressed(new KeyEvent(display, KeyEvent.KEY_PRESSED, now, 0, KeyEvent.VK_ESCAPE, (char)27));
            }
            return null;
         });
         var end = waitForStop();
         assertTrue(end.halted());
         assertEquals(2, end.memory()[0x0400]);
         assertEquals(2, end.flags() & 2);
      } finally { close(); }
   }

   @Test
   @org.junit.jupiter.api.condition.EnabledIfSystemProperty(named = "kickciq.desktop", matches = "true")
   void f10StepsOverInsteadOfOpeningTheMenu(@TempDir Path temp) throws Exception {
      org.junit.jupiter.api.Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
      Path prg = Files.write(temp.resolve("calls.prg"), new byte[]{
            1, 8, 0x20, 5, 8, 0,              // $0801 JSR $0805, BRK
            0x20, 9, 8, 0x60,                 // $0805 JSR $0809, RTS
            (byte)0xa9, 0x42, 0x60});         // $0809 LDA #$42, RTS
      JFrame frame = edt(() -> {
         Ui.theme();
         JFrame window = new JFrame(KickCIQ.PRODUCT + " keyboard test");
         ui = new Workbench(RtBackend::new, null, window::dispose);
         window.setJMenuBar(ui.menu());
         window.setContentPane(ui);
         window.setSize(1000, 680);
         window.setVisible(true);
         ui.open(prg, null);
         return window;
      });
      try {
         waitForStop();
         assertEquals(0x0805, click("Step into").pc());
         var after = pressF10(0);
         assertEquals(0x0808, after.pc());
         assertEquals(0x42, after.a());
         // With no C map, Back reverses the RTS at $080B by one instruction.
         assertEquals(0x080b, pressF10(KeyEvent.SHIFT_DOWN_MASK).pc());
      } finally {
         edt(() -> { frame.dispose(); ui.close(); return null; });
      }
   }

   private DebugBackend.Stop pressF10(int modifiers) throws Exception {
      edt(() -> {
         // Send a real Swing key event to this window only, without typing into other applications.
         Component field = components(ui).filter(c -> c instanceof JTextField && c.isShowing()).findFirst().orElseThrow();
         KeyEvent key = new KeyEvent(field, KeyEvent.KEY_PRESSED, System.currentTimeMillis(),
               modifiers, KeyEvent.VK_F10, KeyEvent.CHAR_UNDEFINED);
         KeyboardFocusManager.getCurrentKeyboardFocusManager().dispatchEvent(key);
         assertEquals(0, MenuSelectionManager.defaultManager().getSelectedPath().length);
         return null;
      });
      return waitForStop();
   }

   @Test
   void openProjectStopRescanAndCloseDuringExecution(@TempDir Path temp) throws Exception {
      Path dir = Files.createDirectories(temp.resolve("target"));
      Files.write(dir.resolve("loop.prg"), new byte[]{0, 16, 0x4c, 0, 16});
      try {
         edt(() -> {
            Ui.theme();
            ui = new Workbench(RtBackend::new, null, () -> {});
            ui.openProject(temp);
            return null;
         });
         assertEquals(0x1000, waitForStop().pc());
         edt(() -> {
            menu("Stop debugging");
            assertNull(ui.state());
            assertEquals(temp, project().root());
            return null;
         });
         Files.write(dir.resolve("other.prg"), new byte[]{0, 32, 0});
         edt(() -> { ui.openProject(temp); return null; });
         waitForIdle();
         edt(() -> {
            assertNull(ui.state());
            JList<?> programs = components(project()).filter(JList.class::isInstance)
                  .map(JList.class::cast).findFirst().orElseThrow();
            assertEquals(2, programs.getModel().getSize());
            programs.setSelectedIndex(0);
            programs.getActionMap().get("load").actionPerformed(null);
            return null;
         });
         assertEquals(0x1000, waitForStop().pc());
         edt(() -> {
            menu("Continue");
            menu("Close project");
            return null;
         });
         waitForIdle();
         edt(() -> {
            assertNull(ui.state());
            assertNull(project().root());
            for(String title : List.of("PC", "Register", "Watch", "Step"))
               assertEquals(0, table(title).getRowCount());
            return null;
         });
      } finally { close(); }
   }

   private ProjectPanel project() {
      return components(ui).filter(ProjectPanel.class::isInstance).map(ProjectPanel.class::cast).findFirst().orElseThrow();
   }

   @Test
   void controlsDriveStoppedViewsAndSettings(@TempDir Path temp) throws Exception {
      Path prg = Files.write(temp.resolve("loop.prg"), new byte[]{0, 16, (byte)0xa2, 1, (byte)0x8e, 0, 4, 0});
      Files.writeString(temp.resolve("loop.c"), "void main() {\n  screen[0] = i;\n}\n");
      Files.writeString(temp.resolve("loop.asm"), """
            ldx #1
            // @kickc {"main.i":["X","uchar","char i"]}
            // loop.c:2
            stx $0400
            // @kickc {}
            brk
            """);
      Files.writeString(temp.resolve("loop.dbg"), """
            <C64debugger version="1.0">
            <Sources values="INDEX,FILE">
            1,loop.asm
            </Sources>
            <Segment name="Code">
            <Block name="Code">
            $1000,$1001,1,1,1,1,3
            $1002,$1004,1,4,1,4,3
            $1005,$1005,1,6,1,6,3
            </Block>
            </Segment>
            </C64debugger>
            """);
      Path settings = temp.resolve("debug.kiq");
      try {
         start(prg);
         edt(() -> {
            layout(ui);
            var gutter = components(ui).filter(c -> c.getClass().getSimpleName().equals("Gutter"))
                  .min(java.util.Comparator.comparingInt(Component::getWidth)).orElseThrow();
            var listing = (JList<?>)((JScrollPane)SwingUtilities.getAncestorOfClass(JScrollPane.class, gutter))
                  .getViewport().getView();
            assertEquals(Ui.MONO, listing.getFont());
            assertEquals(Ui.MONO, table("Watch").getFont());
            int row = listing.getFixedCellHeight();
            assertTrue(row >= listing.getFontMetrics(Ui.MONO).getHeight());
            assertEquals(row * listing.getModel().getSize(), gutter.getPreferredSize().height);
            int y = row + row / 2;
            gutter.dispatchEvent(new java.awt.event.MouseEvent(gutter, java.awt.event.MouseEvent.MOUSE_PRESSED,
                  System.currentTimeMillis(), 0, 8, y, 1, false, java.awt.event.MouseEvent.BUTTON1));
            BufferedImage markers = new BufferedImage(gutter.getWidth(), gutter.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = markers.createGraphics();
            gutter.paint(g);
            g.dispose();
            assertEquals(Ui.RED.getRGB(), markers.getRGB(8, y));
            ui.save(settings);
            menu("Clear breakpoints");
            ui.restore(settings);
            return null;
         });
         assertEquals(0x1002, click("Continue").pc());
         edt(() -> {
            JTable watches = table("Watch");
            assertEquals("main.i", watches.getValueAt(0, 0));
            assertEquals("X", watches.getValueAt(0, 2));
            menu("Memory map");
            menu("Execution history");
            assertTrue(table("Step").getRowCount() > 0);
            menu("Watches");
            return null;
         });
         assertEquals(1, click("Step over").memory()[0x400]);
         assertEquals(0x1002, click("Step back").pc());
         assertNotEquals(1, (int)edt(() -> ui.state().memory()[0x400]));
         assertTrue(click("Continue").halted());
         assertEquals(0x1000, click("Restart").pc());
      } finally { close(); }
   }

   /** Optional end-to-end screenshot check with the example built by the current compiler. */
   @Test
   @org.junit.jupiter.api.condition.EnabledIfSystemProperty(named = "kickciq.sample", matches = ".+")
   void compiledExampleInBothThemes() throws Exception {
      Path prg = Path.of(System.getProperty("kickciq.sample"));
      DebugMap map = DebugMap.load(prg);
      Path source = map.sources().get(0);
      int number = map.lines(source).stream().map(String::strip).toList().indexOf("screen[i] = code;") + 1;
      assertTrue(number > 0);
      var line = new DebugMap.Location(source, number);
      try {
         start(prg);
         int entry = waitForStop().pc();
         assertEquals(new DebugMap.Location(source, 9), map.source(entry));
         assertEquals(11, map.source(click("Step over").pc()).line());
         assertEquals(entry, click("Step back").pc());
         assertEquals(11, map.source(click("Step into").pc()).line());
         assertEquals(12, map.source(click("Step over").pc()).line());
         assertEquals(entry, click("Restart").pc());
         edt(() -> {
            menu("Assembly");
            JComboBox<?> files = components(ui).filter(JComboBox.class::isInstance).map(JComboBox.class::cast)
                  .filter(c -> "counter.asm".equals(String.valueOf(c.getSelectedItem()))).findFirst().orElseThrow();
            files.setSelectedIndex(files.getItemCount() - 1);
            return null;
         });
         assertEquals(entry + 2, click("Step over").pc());
         assertEquals(entry + 5, click("Step into").pc());
         assertEquals(entry + 2, click("Step back").pc());
         edt(() -> {
            assertTrue(components(ui).anyMatch(c -> c instanceof JComboBox<?> box
                  && "Disassembly".equals(String.valueOf(box.getSelectedItem()))));
            menu("C source");
            return null;
         });
         assertEquals(11, map.source(click("Step over").pc()).line());
         edt(() -> {
            ui.toggle(map.addresses(line));
            menu("Add watch");
            var input = components(ui).filter(c -> c instanceof JTextField field
                  && "C name, array[index], $0400 or %X".equals(field.getToolTipText()))
                  .map(JTextField.class::cast).findFirst().orElseThrow();
            for(String name : List.of("code", "letter")) {
               input.setText(name);
               input.postActionEvent();
            }
            return null;
         });
         for(int i = 0; i < 15; i++) assertEquals(line, map.source(click("Continue").pc()));
         edt(() -> {
            assertEquals(3, table("Watch").getRowCount());
            assertEquals("main.i", table("Watch").getValueAt(2, 0));
            assertEquals("Local", table("Watch").getValueAt(2, 5));
            boolean initial = Ui.isLight();
            try {
               menu("Dark");
               screenshot("dark");
               menu("Light");
               screenshot("light");
            } finally {
               Ui.light(initial);
            }
            menu("Clear breakpoints");
            return null;
         });
         assertEquals(26, click("Continue").memory()[0x419]);
      } finally { close(); }
   }

   private void start(Path prg) throws Exception {
      edt(() -> {
         Ui.theme();
         ui = new Workbench(RtBackend::new, null, () -> {});
         ui.setSize(1440, 880);
         layout(ui);
         ui.open(prg, null);
         return null;
      });
      waitForStop();
   }

   private void close() throws Exception {
      if(ui != null) edt(() -> { ui.close(); return null; });
   }

   private static void layout(Container root) {
      root.doLayout();
      for(Component c : root.getComponents()) if(c instanceof Container child) layout(child);
   }

   private void screenshot(String name) throws Exception {
      layout(ui);
      layout(ui);
      var image = new BufferedImage(ui.getWidth(), ui.getHeight(), BufferedImage.TYPE_INT_RGB);
      Graphics2D g = image.createGraphics();
      ui.printAll(g);
      g.dispose();
      ImageIO.write(image, "png", Path.of("target", KickCIQ.PRODUCT + "-" + name + ".png").toFile());
   }

   private JTable table(String title) { return SwingTestSupport.table(ui, title); }

   private void menu(String name) { SwingTestSupport.menu(ui, name); }

   private DebugBackend.Stop click(String name) throws Exception {
      edt(() -> {
         JButton button = components(ui).filter(JButton.class::isInstance).map(JButton.class::cast)
               .filter(c -> name.equals(c.getName())).findFirst().orElseThrow();
         assertTrue(button.isEnabled(), name);
         button.doClick(0);
         return null;
      });
      return waitForStop();
   }

   private void waitForIdle() throws Exception {
      long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
      while(edt(ui::busy) && System.nanoTime() < end) Thread.sleep(10);
      assertFalse(edt(ui::busy));
   }

   private DebugBackend.Stop waitForStop() throws Exception {
      waitForIdle();
      var state = edt(ui::state);
      assertNotNull(state);
      return state;
   }
}
