package kickc.debugger;

import kickc.ide.ui.Ui;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static kickc.debugger.SwingTestSupport.*;
import static java.awt.event.KeyEvent.*;
import static org.junit.jupiter.api.Assertions.*;

/** The four RT builds run in visible Swing windows. All execution requests go through the UI. */
@EnabledIfSystemProperty(named = "kickciq.queens", matches = ".+")
class EightQueensTest {
   @TempDir Path temp;
   private Workbench ui;

   @TestFactory
   Stream<DynamicTest> eightQueens() {
      return Stream.of("none", "normal", "coalesced", "uplifted").map(mode ->
            DynamicTest.dynamicTest(mode, () -> exercise(mode)));
   }

   private void exercise(String mode) throws Exception {
      Path project = Path.of(System.getProperty("kickciq.queens"), mode);
      assertTrue(Files.isRegularFile(project.resolve("eightqueens.prg")), project.toString());
      System.out.println(KickCIQ.PRODUCT + " " + mode + " — open project, main, inspectors and workspace");
      JFrame frame = edt(() -> {
         Ui.theme();
         var window = new JFrame(KickCIQ.PRODUCT + "   ·   eightqueens   ·   " + mode);
         ui = new Workbench(RtBackend::new, null, window::dispose);
         window.setContentPane(ui);
         window.setJMenuBar(ui.menu());
         window.setSize(1380, 850);
         window.setVisible(true);
         return window;
      });
      try {
         edt(() -> { choose(ui, "Open project folder…", project); return null; });
         DebugBackend.Stop entry = stop();
         line(20);
         assertEquals(2, entry.callStack().size());
         edt(() -> {
            EightQueensViews.check(ui, Files.createDirectory(temp.resolve(mode)));
            return null;
         });
         System.out.println(KickCIQ.PRODUCT + " " + mode + " — C and assembly keys, restart, history, run to cursor");
         stepping(entry.pc());
         System.out.println(KickCIQ.PRODUCT + " " + mode + " — queens, legal, inline diff, print and conditional stops");
         functions(mode, project);
         System.out.println(KickCIQ.PRODUCT + " " + mode + " — run to completion and compare RT display");
         finish(mode, project);
         action("Reload");
         line(20);
         action("Stop debugging");
         assertNull(edt(ui::state));
         action("Close project");
         assertNull(edt(() -> components(ui).filter(ProjectPanel.class::isInstance)
               .map(ProjectPanel.class::cast).findFirst().orElseThrow().root()));
         edt(() -> { choose(ui, "Open PRG…", project.resolve("eightqueens.prg")); return null; });
         assertEquals(entry.pc(), stop().pc());
         line(20);
         key(VK_F10, 0);
         line(21);
      } finally {
         edt(() -> { ui.close(); frame.dispose(); return null; });
      }
   }

   private void stepping(int main) throws Exception {
      key(VK_F10, 0);
      line(21);
      assertEquals(main + 3, stop().pc());
      action("Assembly");
      assertEquals(main + 5, key(VK_F10, 0).pc());
      assertEquals(main + 3, key(VK_F10, SHIFT_DOWN_MASK).pc());
      assertEquals(main + 5, key(VK_F7, 0).pc());
      assertEquals(main + 3, key(VK_F7, SHIFT_DOWN_MASK).pc());
      assertEquals(main, action("Restart").pc());
      assertEquals(3, key(VK_F11, 0).callStack().size());
      assertEquals(main + 3, key(VK_F11, SHIFT_DOWN_MASK).pc());
      action("C source");
      key(VK_F10, 0);
      line(22);
      key(VK_F10, SHIFT_DOWN_MASK);
      line(21);
      action("Restart");
      action("Instruction");
      edt(() -> {
         menu(ui, "Execution history");
         JTable table = table(ui, "Step");
         assertEquals(Disassembler.hex(main), table.getValueAt(0, 1));
         table.setRowSelectionInterval(0, 0);
         return null;
      });
      edt(() -> {
         var button = components(ui).filter(c -> c instanceof JButton b && "Restore".equals(b.getText()))
               .map(JButton.class::cast).findFirst().orElseThrow();
         assertTrue(button.isEnabled());
         button.doClick(0);
         return null;
      });
      assertEquals(main, stop().pc());
      selectLine(23);
      key(VK_F10, CTRL_DOWN_MASK);
      line(23);
   }

   private void functions(String mode, Path project) throws Exception {
      watch("board[1]", "count");
      assertEquals(3, key(VK_F11, 0).callStack().size());
      line(38);
      automatic("queens.row");
      assertEquals("1  $01", cell("queens.row", 1));
      assertTrue(cell("queens.row", 2).startsWith("$00"));
      assertEquals("Zero page", cell("queens.row", 4));
      assertEquals("Local", cell("queens.row", 5));
      condition("changed(board[1])");
      assertTrue(action("Continue").reason().contains("changed(board[1])"));
      assertEquals("1  $01", cell("board[1]", 1));
      action("Clear breakpoints");
      selectLine(50);
      action("Run to cursor");
      line(50);
      // Argument setup can expose both queens.row and legal.row at this PC.
      automatic("queens.row");
      watch("row");
      checkWatch("queens.row", "Local", 1);
      unpin("row");
      assertEquals(4, action("Step into").callStack().size());
      line(71);
      automatic("legal.row", "legal.column", "legal.i");
      assertEquals("1  $01", cell("legal.row", 1));
      assertEquals("1  $01", cell("legal.column", 1));
      selectLine(86);
      key(VK_F9, 0);
      assertTrue(action("Continue").reason().startsWith("Breakpoint"));
      line(86);
      for(String parameter : List.of("legal.row", "legal.column")) {
         assertEquals("2  $02", cell(parameter, 1));
         assertTrue(cell(parameter, 2).startsWith("$00"));
         assertEquals("Zero page", cell(parameter, 4));
         assertEquals("Parameter", cell(parameter, 5));
      }
      assertEquals("1  $01", cell("legal.i", 1));
      assertEquals("Local", cell("legal.i", 5));
      assertEquals(mode.equals("uplifted") ? "Register" : "Zero page", cell("legal.i", 4));
      String location = cell("legal.i", 2);
      if(mode.equals("uplifted")) assertEquals("X", location);
      else assertTrue(location.startsWith("$00"), location);
      edt(() -> { EightQueensViews.filters(ui); return null; });
      action("Clear breakpoints");
      inlineDiff(mode, project);
      assertEquals(3, action("Step out").callStack().size());
      automatic("queens.row");
      // Reverse the RTS by one instruction to re-enter legal, then back up to live values.
      assertEquals(4, key(VK_F7, SHIFT_DOWN_MASK).callStack().size());
      line(82);
      automatic();
      action("Step back");
      assertEquals("1  $01", cell("legal.i", 1));
      assertEquals("2  $02", cell("legal.column", 1));
      assertEquals(3, action("Step out").callStack().size());
      automatic("queens.row");
      selectLine(54);
      action("Toggle breakpoint");
      action("Continue");
      line(54);
      assertEquals("0  $00000000", cell("count", 1));
      action("Clear breakpoints");
      action("Step over");
      line(56);
      watch("row");
      checkWatch("queens.row", "Local", 8);
      unpin("row");
      condition("call(print) && board[1] == 1");
      assertTrue(action("Continue").reason().contains("call(print)"));
      line(94);
      automatic();
      action("Clear breakpoints");
      printLoops(project);
      assertEquals(3, action("Step out").callStack().size());
      screen(stop(), 6, "#1:");
   }

   private void inlineDiff(String mode, Path project) throws Exception {
      // Both calls have a=1 and b=2 here. Check their different storage as well as their values.
      watch("a", "b");
      automatic("legal.row", "legal.column", "legal.i", "diff.a", "diff.b");
      checkWatch("diff.a", "Parameter", 1);
      checkWatch("diff.b", "Parameter", 2);
      assertEquals(cell("legal.column", 2), cell("diff.b", 2));
      if(mode.equals("uplifted")) assertEquals("A", cell("diff.a", 2));
      else assertEquals("Zero page", cell("diff.a", 4));
      screenshot(project.resolve("eightqueens-legal.png"));

      action("Step over");
      line(87);
      action("Step over");
      line(86);
      automatic("legal.row", "legal.column", "legal.i", "diff.a", "diff.b");
      checkWatch("diff.a", "Parameter", 1);
      checkWatch("diff.b", "Parameter", 2);
      assertEquals(cell("legal.i", 2), cell("diff.a", 2));
      assertEquals(cell("legal.row", 2), cell("diff.b", 2));
      unpin("a", "b");
   }

   private void printLoops(Path project) throws Exception {
      selectLine(97);
      action("Run to cursor");
      line(97);
      watch("i");
      automatic("print.i");
      checkWatch("print.i", "Local", 1);
      // The next loop declares a different i. Keep the same pin across the scope change.
      for(int row = 1; row <= 2; row++) {
         selectLine(99);
         action("Run to cursor");
         line(99);
         automatic("print.i");
         checkWatch("print.i", "Local", row);
         action("Step over");
         line(100);
         action("Step over");
         line(101);
         if(row == 1) watch("j");
         automatic("print.i", "print.j");
         checkWatch("print.i", "Local", row);
         checkWatch("print.j", "Local", 1);
      }
      screenshot(project.resolve("eightqueens-print.png"));
      unpin("i", "j");
   }

   /** Check the unqualified C watch and the automatic watch against the stopped machine. */
   private void checkWatch(String qualified, String role, int expected) throws Exception {
      String name = qualified.substring(qualified.lastIndexOf('.') + 1);
      String location = cell(qualified, 2);
      assertEquals(role, cell(qualified, 5), qualified);
      assertEquals("Pinned", cell(name, 5), name);
      assertEquals("%d  $%02X".formatted(expected, expected), cell(qualified, 1), qualified);
      assertEquals(cell(qualified, 1), cell(name, 1), name);
      assertEquals(location, cell(name, 2), name);
      var state = stop();
      int actual = switch(location) {
         case "A" -> state.a();
         case "X" -> state.x();
         case "Y" -> state.y();
         default -> {
            assertTrue(location.startsWith("$00"), qualified + " at " + location);
            yield state.memory()[Integer.parseInt(location.substring(1), 16)] & 255;
         }
      };
      assertEquals(expected, actual, qualified + " at " + location);
   }

   private void automatic(String... expected) throws Exception {
      edt(() -> {
         menu(ui, "Watches");
         var names = EightQueensViews.names(ui);
         JTable watch = table(ui, "Watch");
         int first = 0;
         while(first < names.size() && "Pinned".equals(watch.getValueAt(first, 5))) first++;
         assertEquals(Set.of(expected), Set.copyOf(names.subList(first, names.size())), "Automatic watches");
         return null;
      });
   }

   private void unpin(String... expressions) throws Exception {
      edt(() -> {
         JTable watch = table(ui, "Watch");
         for(String name : expressions) {
            int row = EightQueensViews.names(ui).indexOf(name);
            assertTrue(row >= 0, name);
            assertEquals("Pinned", watch.getValueAt(row, 5));
            watch.setRowSelectionInterval(row, row);
            watch.getActionMap().get("remove").actionPerformed(null);
         }
         return null;
      });
   }

   private void finish(String mode, Path project) throws Exception {
      edt(() -> {
         menu(ui, "Continue");
         menu(ui, "Pause");
         return null;
      });
      assertEquals("Paused", stop().reason());
      DebugBackend.Stop end = action("Continue");
      assertTrue(end.halted(), end.reason());
      assertEquals(0x0804, end.pc());
      assertEquals(0xff, end.sp());
      assertTrue(end.callStack().isEmpty());
      screen(end, 6, "#92:");
      screen(end, 17, "solutions: 92 ");
      String variant = "runtime" + mode;
      Path reference = Path.of("compiler/src/test/ref/runtime", variant, "rt", "eightqueens." + variant + ".png");
      if(!Files.isRegularFile(reference)) reference = Path.of("../..").resolve(reference);
      BufferedImage expected = ImageIO.read(reference.toFile());
      int w = expected.getWidth(), h = expected.getHeight();
      assertEquals(w, end.display().getWidth());
      assertEquals(h, end.display().getHeight());
      assertArrayEquals(expected.getRGB(0, 0, w, h, null, 0, w), end.display().getRGB(0, 0, w, h, null, 0, w));
      screenshot(project.resolve("eightqueens-ui.png"));
      System.out.printf(KickCIQ.PRODUCT + " %s — 92 solutions, %,d cycles, reference display matched%n", mode, end.cycles());
   }

   private void screenshot(Path output) throws Exception {
      edt(() -> {
         menu(ui, "RT display");
         menu(ui, "Watches");
         BufferedImage image = new BufferedImage(ui.getWidth(), ui.getHeight(), BufferedImage.TYPE_INT_RGB);
         Graphics2D g = image.createGraphics();
         ui.printAll(g);
         g.dispose();
         ImageIO.write(image, "png", output.toFile());
         return null;
      });
   }

   private static void screen(DebugBackend.Stop state, int row, String text) {
      for(int i = 0; i < text.length(); i++) {
         char c = text.charAt(i);
         assertEquals(c >= 'a' && c <= 'z' ? c - 'a' + 1 : c, state.memory()[0x400 + 40 * row + i] & 255,
               "RT screen row " + row + ", column " + i);
      }
   }

   private void watch(String... names) throws Exception {
      edt(() -> {
         menu(ui, "Add watch");
         JTextField input = components(ui).filter(c -> c instanceof JTextField field
               && "C name, array[index], $0400 or %X".equals(field.getToolTipText()))
               .map(JTextField.class::cast).findFirst().orElseThrow();
         for(String name : names) {
            input.setText(name);
            input.postActionEvent();
         }
         return null;
      });
   }

   private String cell(String name, int col) throws Exception {
      return edt(() -> {
         menu(ui, "Watches");
         JTable table = table(ui, "Watch");
         for(int i = 0; i < table.getRowCount(); i++)
            if(name.equals(table.getValueAt(i, 0))) return table.getValueAt(i, col).toString();
         return fail("Missing watch " + name);
      });
   }

   private void condition(String expression) throws Exception {
      edt(() -> {
         menu(ui, "Break conditions");
         var panel = (ConditionPanel)components(ui).filter(ConditionPanel.class::isInstance).findFirst().orElseThrow();
         var field = (JTextField)components(panel).filter(JTextField.class::isInstance).findFirst().orElseThrow();
         field.setText(expression);
         field.postActionEvent();
         assertTrue(panel.conditions().expressions().contains(expression));
         return null;
      });
   }

   private JList<?> source() {
      var file = components(ui).filter(c -> c instanceof JComboBox<?> box
            && "eightqueens.c".equals(String.valueOf(box.getSelectedItem()))).findFirst().orElseThrow();
      var view = SwingUtilities.getAncestorOfClass(CodeView.class, file);
      return (JList<?>)components(view).filter(JList.class::isInstance).findFirst().orElseThrow();
   }

   private void selectLine(int number) throws Exception {
      edt(() -> {
         menu(ui, "C source");
         source().setSelectedIndex(number - 1);
         return null;
      });
   }

   private void line(int number) throws Exception {
      edt(() -> {
         menu(ui, "Call stack");
         JTable stack = table(ui, "PC");
         assertEquals("eightqueens.c:" + number, stack.getValueAt(0, 1), ui.state().reason());
         assertEquals(ui.state().callStack().size() + 1, stack.getRowCount());
         assertEquals(number - 1, source().getSelectedIndex());
         assertEquals(ui.state().pc(), table(ui, "Register").getValueAt(0, 2));
         return null;
      });
   }

   private DebugBackend.Stop key(int code, int modifiers) throws Exception {
      edt(() -> {
         // Deliver to the test frame only. Never inject input into another desktop application.
         var event = new KeyEvent(ui, KEY_PRESSED, System.currentTimeMillis(), modifiers, code, CHAR_UNDEFINED);
         KeyboardFocusManager.getCurrentKeyboardFocusManager().dispatchEvent(event);
         assertTrue(event.isConsumed(), KeyEvent.getKeyText(code));
         assertEquals(0, MenuSelectionManager.defaultManager().getSelectedPath().length);
         return null;
      });
      return stop();
   }

   private DebugBackend.Stop action(String name) throws Exception {
      edt(() -> { menu(ui, name); return null; });
      return stop();
   }

   private DebugBackend.Stop stop() throws Exception {
      long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
      while(edt(ui::busy) && System.nanoTime() < end) Thread.sleep(10);
      assertFalse(edt(ui::busy), "Timed out waiting for the debugger");
      return edt(ui::state);
   }
}
