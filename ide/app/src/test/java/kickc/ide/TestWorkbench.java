package kickc.ide;

import kickc.ide.ui.Ui;
import kickc.ide.ui.ToolRow;
import kickc.runtime.pet.PetModel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class TestWorkbench {
   @TempDir Path temp;

   @Test
   void appearanceAppliesToEditorGutterAndInformationPanels() throws Exception {
      Path source = Project.create(temp.resolve("fonts"), "rt");
      edt(() -> {
         Ui.theme();
         Workbench ui = new Workbench(() -> {});
         assertTrue(menu(ui, "Appearance…").isEnabled());
         assertTrue(menu(ui, Ui.isLight() ? "Light" : "Dark").isSelected());
         var editors = components(ui).filter(Editors.class::isInstance).map(Editors.class::cast).findFirst().orElseThrow();
         var tab = editors.open(source, name -> null, symbol -> {});
         assertEquals(Ui.EDITOR, tab.getFont());
         var pane = (JScrollPane)SwingUtilities.getAncestorOfClass(JScrollPane.class, tab);
         var gutter = pane.getRowHeader().getView();
         int initial = gutter.getPreferredSize().width;
         tab.setFont(tab.getFont().deriveFont(tab.getFont().getSize2D() * 2));
         assertTrue(gutter.getPreferredSize().width > initial);
         assertEquals(tab.getPreferredSize().height, gutter.getPreferredSize().height);
         assertFalse(tab.dirty());
         for(Class<?> type : new Class[]{JTree.class, JTextPane.class})
            assertEquals(Ui.FONT, components(ui).filter(type::isInstance).findFirst().orElseThrow().getFont());
         ui.quit();
         return null;
      });
   }

   @Test
   void toolbarWrapsWithoutClippingLargeLabels() throws Exception {
      edt(() -> {
         JPanel host = new JPanel(new BorderLayout());
         ToolRow bar = new ToolRow(4, 6);
         for(String caption : new String[]{"Open project", "Save", "Build", "Debug"}) {
            var label = new JLabel(caption);
            label.setFont(Ui.FONT.deriveFont(20f));
            bar.add(label);
         }
         host.add(bar, BorderLayout.NORTH);
         host.setSize(bar.getPreferredSize().width / 2, 400);
         host.doLayout();
         bar.doLayout();
         assertTrue(bar.getComponent(3).getY() > bar.getComponent(0).getY());
         for(Component item : bar.getComponents())
            assertTrue(item.getY() + item.getHeight() <= bar.getHeight());
         return null;
      });
   }

   @Test
   void projectFilesAndExternalEdits() throws IOException {
      Path project = temp.resolve("my game");
      Path main = Project.create(project, "cx16");
      Path folder = Project.createItem(project, "levels", true);
      Path level = Project.createItem(folder, "level.c", false);
      assertEquals(project, Project.rootForFile(level));
      assertThrows(IOException.class, () -> Project.createItem(folder, "../bad.c", false));
      assertThrows(IOException.class, () -> Project.create(project, "rt"));
      var scan = Project.scan(project);
      assertEquals("cx16", scan.target());
      assertEquals("nes", scan.withTarget("nes").target());
      assertEquals("nes", Project.scan(project).target());
      assertTrue(scan.paths().contains(level));
      assertTrue(scan.directories().contains(project.resolve("lib")));
      assertEquals(project.relativize(main), scan.entries().getFirst());
      Files.writeString(level, "// A\r\n");
      var file = SourceFile.read(level);
      assertEquals("// A\n", file.text());
      file.save("// B\n");
      assertEquals("// B\r\n", Files.readString(level));
      assertThrows(IOException.class, () -> file.save("// C\n"));
   }

   @Test
   void includeMenuAndOutlineNavigateFromTheClickedSource() throws Exception {
      Path root = temp.resolve("project");
      Path main = Project.create(root, "rt");
      Files.writeString(main, """
            #include "screen.h"
            #import <stdint.h>
            #include "missing.h"
            void main() {}
            """);
      Workbench ui = edt(() -> {
         Ui.theme();
         Workbench workbench = new Workbench(() -> {});
         workbench.openProject(root);
         return workbench;
      });
      try {
         waitFor(() -> target(ui).isEnabled());
         edt(() -> {
            Editor source = editor(ui);
            JList<?> outline = components(ui).filter(c -> "Outline".equals(c.getName()))
                  .map(JList.class::cast).findFirst().orElseThrow();
            assertEquals(4, outline.getModel().getSize());
            for(int row : new int[]{1, 3}) {
               outline.setSelectedIndex(row);
               outline.getActionMap().get("open").actionPerformed(null);
               assertEquals(source.getLineStartOffset(row), source.getCaretPosition());
            }
            assertTrue(source.includeMenu(source.getCaretPosition()).isEmpty());
            var missing = source.includeMenu(source.getText().indexOf("missing")).orElseThrow();
            assertFalse(missing.getComponent(0).isEnabled());
            var menu = source.includeMenu(source.getText().indexOf("screen.h")).orElseThrow();
            var open = (JMenuItem)menu.getComponent(0);
            assertEquals("Open include file", open.getText());
            open.doClick(0);
            assertEquals(root.resolve("include/screen.h"), editor(ui).path());
            assertTrue(editor(ui).isEditable());
            menu(ui, "Close tab").doClick(0);
            source.setCaretPosition(source.getText().indexOf("#import"));
            menu(ui, "Go to definition").doClick(0);
            assertEquals("stdint.h", editor(ui).path().getFileName().toString());
            assertFalse(editor(ui).isEditable());
            return null;
         });
      } finally {
         edt(() -> { ui.quit(); return null; });
      }
   }

   @Test
   void tabsOutlineNavigationUndoAndBuild() throws Exception {
      Path root = temp.resolve("project");
      Path source = Project.create(root, "rt");
      Workbench ui = edt(() -> {
         Ui.theme();
         Workbench workbench = new Workbench(() -> {});
         workbench.openProject(root);
         return workbench;
      });
      try {
         waitFor(() -> components(ui).anyMatch(c -> c instanceof JLabel l && l.getText().endsWith("files indexed")));
         edt(() -> {
            Editor editor = editor(ui);
            assertEquals(source, editor.path());
            assertEquals("main", editor.snapshot().symbols().getFirst().name());
            editor.setCaretPosition(editor.getText().indexOf("SCREEN") + 2);
            assertEquals(root.resolve("include/screen.h"), editor.symbol().orElseThrow().path());
            menu(ui, "Go to definition").doClick(0);
            assertEquals("screen.h", editor(ui).path().getFileName().toString());
            menu(ui, "Close tab").doClick(0);
            assertSame(editor, editor(ui));
            editor.append("// unsaved\n");
            editor.undo();
            assertFalse(editor.getText().contains("unsaved"));
            editor.redo();
            assertTrue(editor.dirty());
            assertTrue(menu(ui, "Debug").isEnabled());
            menu(ui, "Build", "ctrl B").doClick(0);
            assertFalse(editor.dirty());
            assertTrue(Files.readString(source).contains("unsaved"));
            return null;
         });
         waitFor(() -> menu(ui, "Build", "ctrl B").isEnabled());
         String output = edt(() -> components(ui).filter(JTextPane.class::isInstance)
               .map(c -> ((JTextPane)c).getText()).findFirst().orElseThrow());
         assertTrue(Files.isRegularFile(root.resolve("build/main.prg")), output);
         assertTrue(Files.isRegularFile(root.resolve("build/main.dbg")), output);
      } finally {
         edt(() -> { ui.quit(); return null; });
      }
   }

   @Test
   void entryPragmasFollowSelectionUntilTheProgrammerOverridesTheTarget() throws Exception {
      Path main = Files.writeString(temp.resolve("main.c"), """
            // #pragma target(nes)
            /*
            #pragma target(c64)
            */
            void main() {}
            """);
      Path c64 = Files.writeString(temp.resolve("screen.c"), "#pragma target(c64)\nvoid main() {}\n");
      Path vic = Files.writeString(temp.resolve("vic.c"), "#pragma target vic20\nvoid main() {}\n");
      Workbench ui = edt(() -> {
         Ui.theme();
         Workbench workbench = new Workbench(() -> {});
         workbench.openProject(c64);
         return workbench;
      });
      try {
         waitFor(() -> target(ui).isEnabled());
         edt(() -> {
            assertEquals("c64", target(ui).id());
            var entry = components(ui).filter(c -> "Entry file".equals(c.getName()))
                  .map(JComboBox.class::cast).findFirst().orElseThrow();
            entry.setSelectedItem(main.getFileName());
            assertEquals("rt", target(ui).id());
            entry.setSelectedItem(vic.getFileName());
            assertEquals("vic20", target(ui).id());
            assertFalse(Files.exists(temp.resolve(Project.SETTINGS)));
            target(ui).setSelectedItem("rt");
            entry.setSelectedItem(c64.getFileName());
            assertEquals("rt", target(ui).id());
            assertTrue(Project.scan(temp).overrideTarget());
            menu(ui, "Build", "ctrl B").doClick(0);
            return null;
         });
         waitFor(() -> target(ui).isEnabled());
         try(var json = javax.json.Json.createReader(Files.newBufferedReader(temp.resolve("build/screen.o")))) {
            assertEquals("rt", json.readObject().getJsonObject("target_platform").getString("platform"));
         }
         edt(() -> {
            assertEquals("rt", target(ui).id());
            menu(ui, "Use entry target").doClick(0);
            assertEquals("c64", target(ui).id());
            assertFalse(Project.scan(temp).overrideTarget());
            return null;
         });
      } finally {
         edt(() -> { ui.quit(); return null; });
      }
   }

   @Test
   void newPetProjectsEnableF5ForEveryModelAndBuildForPetVideoRam() throws Exception {
      Path root = temp.resolve("pet");
      Project.create(root, "pet8032");
      Workbench ui = edt(() -> {
         Ui.theme();
         Workbench workbench = new Workbench(() -> {});
         workbench.openProject(root);
         return workbench;
      });
      try {
         waitFor(() -> target(ui).isEnabled());
         edt(() -> {
            assertEquals("pet8032", target(ui).id());
            for(PetModel model : PetModel.values()) {
               String id = model.id();
               target(ui).setSelectedItem(id);
               assertEquals(id, target(ui).id());
               assertTrue(menu(ui, "Debug").isEnabled(), id);
               var runtime = new DebugConfiguration("", target(ui).configuration().extension());
               assertTrue(runtime.canLaunch(id), id);
               assertFalse(new DebugConfiguration("", "bin").canLaunch(id), id);
            }
            target(ui).setSelectedItem("pet2001");
            menu(ui, "Build", "ctrl B").doClick(0);
            return null;
         });
         waitFor(() -> target(ui).isEnabled());
         assertEquals("pet2001", Project.scan(root).target());
         assertArrayEquals(new byte[]{0, 4, 0}, Arrays.copyOf(Files.readAllBytes(root.resolve("build/main.prg")), 3));
         assertTrue(Files.readString(root.resolve("build/main.asm")).contains("$8000"));
      } finally {
         edt(() -> { ui.quit(); return null; });
      }
   }

   @ParameterizedTest
   @ValueSource(strings = {"plus4", "c16", "vic20", "vic20_3k", "vic20_8k",
         "cbm510", "cbm610", "cbm620", "cbm710", "cbm720"})
   void newProjectsEnableF5AndBuildForVideoRam(String id) throws Exception {
      Path root = temp.resolve(id);
      Project.create(root, id);
      Workbench ui = edt(() -> {
         Ui.theme();
         Workbench workbench = new Workbench(() -> {});
         assertTrue(menu(workbench, "Debug Plus/4…").isEnabled());
         assertTrue(menu(workbench, "Debug C16…").isEnabled());
         assertTrue(menu(workbench, "Debug VIC-20…").isEnabled());
         workbench.openProject(root);
         return workbench;
      });
      try {
         waitFor(() -> target(ui).isEnabled());
         edt(() -> {
            assertEquals(id, target(ui).id());
            assertTrue(menu(ui, "Debug", "F5").isEnabled());
            assertTrue(new DebugConfiguration("", target(ui).configuration().extension()).canLaunch(id));
            menu(ui, "Build", "ctrl B").doClick(0);
            return null;
         });
         waitFor(() -> target(ui).isEnabled());
         int page = switch(id) {
            case "cbm510", "cbm610", "cbm620", "cbm710", "cbm720" -> 0;
            case "vic20_3k" -> 0x04;
            case "vic20_8k" -> 0x12;
            default -> 0x10;
         };
         String screen = switch(id) {
            case "cbm510", "cbm610", "cbm620", "cbm710", "cbm720" -> "$d000";
            case "vic20", "vic20_3k" -> "$1e00";
            case "vic20_8k" -> "$1000";
            default -> "$c00";
         };
         assertArrayEquals(new byte[]{(byte)(page == 0 ? 3 : 1), (byte)page},
               Arrays.copyOf(Files.readAllBytes(root.resolve("build/main.prg")), 2));
         assertTrue(Files.readString(root.resolve("build/main.asm")).contains(screen));
      } finally {
         edt(() -> { ui.quit(); return null; });
      }
   }

   @Test
   void switchingProjectsRestoresTheSavedMachineAndLinksForIt() throws Exception {
      Path root = temp.resolve("cartridge");
      Path main = Project.create(root, "c64");
      Path legacy = Files.createDirectory(temp.resolve("legacy"));
      Files.writeString(legacy.resolve("example.c"), "void main() {}");
      Workbench ui = edt(() -> {
         Ui.theme();
         Workbench workbench = new Workbench(() -> {});
         workbench.openProject(root);
         return workbench;
      });
      try {
         waitFor(() -> target(ui).isEnabled());
         edt(() -> {
            assertEquals("c64", target(ui).id());
            target(ui).setSelectedItem("nes");
            assertFalse(menu(ui, "Debug").isEnabled());
            assertTrue(target(ui).getToolTipText().contains("nes.ld"));
            ui.openProject(legacy);
            return null;
         });
         waitFor(() -> target(ui).isEnabled());
         assertEquals("rt", edt(() -> target(ui).id()));
         assertFalse(Files.exists(legacy.resolve(Project.SETTINGS)));
         edt(() -> { ui.openProject(main); return null; });
         waitFor(() -> target(ui).isEnabled());
         assertEquals("nes", edt(() -> target(ui).id()));
         edt(() -> { menu(ui, "Build", "ctrl B").doClick(0); return null; });
         waitFor(() -> target(ui).isEnabled());
         byte[] rom = Files.readAllBytes(root.resolve("build/main.nes"));
         assertArrayEquals(new byte[]{'N', 'E', 'S', 0x1a}, Arrays.copyOf(rom, 4));
         assertEquals("nes", edt(() -> target(ui).id()));
         Files.writeString(root.resolve(Project.SETTINGS), "target=uninstalled\n");
         edt(() -> { menu(ui, "Refresh project").doClick(0); return null; });
         waitFor(() -> target(ui).isEnabled());
         assertEquals("uninstalled", edt(() -> target(ui).id()));
         assertFalse(edt(() -> menu(ui, "Build", "ctrl B").isEnabled()));
      } finally {
         edt(() -> { ui.quit(); return null; });
      }
   }

   private static TargetSelector target(Workbench ui) {
      return components(ui).filter(TargetSelector.class::isInstance).map(TargetSelector.class::cast).findFirst().orElseThrow();
   }

   /** Exercise real Swing popups, selection, the debug action and both application windows. */
   @Test
   @EnabledIfSystemProperty(named = "kickciq.desktop", matches = "true")
   void desktop() throws Exception {
      Path root = temp.resolve("desktop");
      KickCIQ.main(new String[0]);
      try {
         waitFor(() -> window("KickC-IQ") != null);
         SwingUtilities.invokeLater(() -> menu((Workbench)window("KickC-IQ").getContentPane(), "New project…").doClick(0));
         waitFor(() -> chooser() != null);
         edt(() -> {
            JFileChooser picker = chooser();
            var selector = components(picker.getAccessory()).filter(TargetSelector.class::isInstance)
                  .map(TargetSelector.class::cast).findFirst().orElseThrow();
            selector.setSelectedItem("rtx");
            assertTrue(selector.getToolTipText().contains("MOS6502X"));
            picker.setSelectedFile(root.toFile());
            picker.approveSelection();
            return null;
         });
         waitFor(() -> window("KickC-IQ") != null && components(window("KickC-IQ"))
               .anyMatch(c -> c instanceof JLabel l && l.getText().endsWith("files indexed")));
         Workbench workbench = edt(() -> (Workbench)window("KickC-IQ").getContentPane());
         SwingUtilities.invokeLater(() -> menu(workbench, "Machine properties…").doClick(0));
         waitFor(() -> propertiesDialog() != null);
         edt(() -> {
            JDialog dialog = propertiesDialog();
            var description = components(dialog).filter(c -> "description".equals(c.getName()))
                  .map(JTextField.class::cast).findFirst().orElseThrow();
            assertTrue(description.getText().contains("6502"));
            description.setText("Project RTX");
            snapshot(dialog, "machine-properties");
            var tabs = components(dialog).filter(JTabbedPane.class::isInstance).map(JTabbedPane.class::cast)
                  .filter(t -> t.indexOfTab("Layout") >= 0).findFirst().orElseThrow();
            tabs.setSelectedIndex(tabs.indexOfTab("Layout"));
            var segments = components(dialog).filter(c -> "Segments".equals(c.getName()))
                  .map(JTable.class::cast).findFirst().orElseThrow();
            assertEquals("Code", segments.getValueAt(2, 0));
            int align = segments.getColumn("Align").getModelIndex();
            assertTrue(segments.editCellAt(2, align));
            ((JTextField)segments.getEditorComponent()).setText("$10");
            assertTrue(segments.getCellEditor().stopCellEditing());
            dialog.validate();
            snapshot(dialog, "layout");
            components(dialog).filter(c -> c instanceof JButton b && "Save".equals(b.getText()))
                  .map(JButton.class::cast).findFirst().orElseThrow().doClick(0);
            return null;
         });
         waitFor(() -> target(workbench).isEnabled() && target(workbench).getToolTipText().contains("Project RTX"));
         assertTrue(Files.readString(root.resolve("target/rtx.tgt")).contains("Project RTX"));
         assertTrue(Files.readString(root.resolve("target/rtx.tgt")).contains("rtx.ld"));
         assertTrue(Files.readString(root.resolve("target/rtx.ld")).contains("align=$10"));
         edt(() -> {
            JFrame frame = window("KickC-IQ");
            var ui = (Workbench)frame.getContentPane();
            assertEquals("rtx", target(ui).id());
            assertEquals("rtx", Project.scan(root).target());
            Editor editor = editor(ui);
            Rectangle header = editor.modelToView2D(editor.getText().indexOf("screen.h")).getBounds();
            editor.dispatchEvent(new MouseEvent(editor, MouseEvent.MOUSE_RELEASED, System.currentTimeMillis(),
                  0, header.x, header.y + header.height / 2, 1, true, MouseEvent.BUTTON3));
            MenuSelectionManager menus = MenuSelectionManager.defaultManager();
            var popup = (JPopupMenu)menus.getSelectedPath()[0];
            assertTrue(popup.isShowing());
            menus.clearSelectedPath();
            ((JMenuItem)popup.getComponent(0)).doClick(0);
            assertEquals(root.resolve("include/screen.h"), editor(ui).path());
            menu(ui, "Close tab").doClick(0);
            int start = editor.getText().indexOf("SCREEN");
            editor.replaceRange("SCRE", start, start + 6);
            editor.setCaretPosition(start + 4);
            editor.getActionMap().get("ctrl SPACE").actionPerformed(null);
            var accept = new KeyEvent(editor, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0, KeyEvent.VK_ENTER, '\n');
            for(var listener : editor.getKeyListeners()) if(listener instanceof Assistance) listener.keyPressed(accept);
            assertTrue(accept.isConsumed());
            assertTrue(editor.getText().contains("SCREEN[i]"));
            editor.getActionMap().get("ctrl Q").actionPerformed(null);
            var image = new BufferedImage(frame.getWidth(), frame.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            frame.paint(g);
            g.dispose();
            Path target = Files.createDirectories(Path.of("target")).resolve("kickc-iq.png");
            ImageIO.write(image, "png", target.toFile());
            menu(ui, "Debug").doClick(0);
            return null;
         });
         waitFor(() -> window("KickC-Debug") != null && components(window("KickC-Debug"))
               .anyMatch(c -> c instanceof JLabel l && l.getText().contains("main.prg")));
         assertTrue(Files.exists(root.resolve("build/main.prg")));
         assertTrue(Files.readString(root.resolve("build/main.asm")).contains("align=$10"));
      } finally {
         edt(() -> {
            for(Window w : Window.getWindows()) if(w instanceof JFrame f && f.isShowing()) {
               if(f.getContentPane() instanceof Workbench ui) {
                  menu(ui, "Save all").doClick(0);
                  ui.quit();
               } else f.dispose();
            }
            return null;
         });
      }
   }

   private static void snapshot(JDialog dialog, String name) throws IOException {
      var image = new BufferedImage(dialog.getWidth(), dialog.getHeight(), BufferedImage.TYPE_INT_RGB);
      Graphics2D g = image.createGraphics();
      dialog.paint(g);
      g.dispose();
      ImageIO.write(image, "png", Path.of("target/" + name + ".png").toFile());
   }

   private static JFileChooser chooser() {
      return Arrays.stream(Window.getWindows()).filter(Window::isShowing).flatMap(TestWorkbench::components)
            .filter(JFileChooser.class::isInstance).map(JFileChooser.class::cast).findFirst().orElse(null);
   }

   private static JDialog propertiesDialog() {
      return Arrays.stream(Window.getWindows()).filter(w -> w.isShowing() && w instanceof JDialog d
            && d.getTitle().startsWith("Machine properties")).map(JDialog.class::cast).findFirst().orElse(null);
   }

   private static JFrame window(String name) {
      return Arrays.stream(Window.getWindows()).filter(w -> w instanceof JFrame f && f.isShowing()
            && f.getTitle().startsWith(name)).map(JFrame.class::cast).findFirst().orElse(null);
   }

   private static Editor editor(Workbench ui) {
      return components(ui).filter(Editors.class::isInstance).map(c -> ((Editors)c).current()).findFirst().orElseThrow();
   }

   private static Stream<Component> components(Component c) {
      return c instanceof Container p ? Stream.concat(Stream.of(c), Arrays.stream(p.getComponents()).flatMap(TestWorkbench::components))
            : Stream.of(c);
   }

   private static JMenuItem menu(Workbench ui, String name, String... shortcut) {
      return Arrays.stream(ui.menu().getComponents()).map(c -> (JMenu)c)
            .flatMap(m -> Arrays.stream(m.getMenuComponents())).filter(c -> c instanceof JMenuItem i && name.equals(i.getText())
                  && (shortcut.length == 0 || KeyStroke.getKeyStroke(shortcut[0]).equals(i.getAccelerator())))
            .map(JMenuItem.class::cast).findFirst().orElseThrow();
   }

   private static <T> T edt(Callable<T> action) throws Exception {
      FutureTask<T> result = new FutureTask<>(action);
      SwingUtilities.invokeAndWait(result);
      return result.get();
   }

   private static void waitFor(Callable<Boolean> condition) throws Exception {
      long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(90);
      while(!edt(condition)) {
         if(System.nanoTime() >= end) fail("Timed out waiting for Swing");
         Thread.sleep(50);
      }
   }
}
