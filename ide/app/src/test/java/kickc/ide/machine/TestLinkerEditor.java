package kickc.ide.machine;

import kickc.ide.compiler.KickCCompiler;
import kickc.ide.compiler.MachineFile;
import kickc.ide.ui.Ui;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class TestLinkerEditor {
   @TempDir Path project;
   private final KickCCompiler compiler = new KickCCompiler();

   @Test
   void editingC64LayoutMovesCodeAndKeepsBasicAndSdkIntact() throws Exception {
      var machine = machine("c64");
      var original = machine.linker("c64.ld");
      byte[] before = Files.readAllBytes(original.source());
      onEdt(() -> {
         var form = form(machine);
         var segments = find(form, JTable.class, "Segments");
         var raw = find(form, JTextArea.class, "Layout source");
         assertEquals("Code", segments.getValueAt(2, 0));
         segments.setValueAt("$2000", 2, 1);
         segments.setValueAt("4096", 2, 5);
         assertEquals("$2fff", segments.getValueAt(2, 4));
         assertTrue(raw.getText().contains("start=$2000, max=$2fff"));
         assertTrue(raw.getText().contains(":BasicUpstart(%E)"));
         assertThrows(IOException.class, () -> form.save(p -> p.equals(original.destination())));
         assertFalse(Files.exists(original.destination()));
         assertEquals(List.of(original.destination()), form.save(p -> false));
         return null;
      });
      assertArrayEquals(before, Files.readAllBytes(original.source()));
      assertEquals(original.destination(), machine("c64").linker("c64.ld").source());
      var entry = Files.writeString(project.resolve("main.c"), "void main() { *(char*)0x0400 = 5; }");
      var log = new ArrayList<String>();
      assertEquals(0, compiler.compile(project, entry, "c64", log::add, problem -> {}), () -> String.join("\n", log));
      var program = Files.readAllBytes(project.resolve("build/main.prg"));
      assertEquals(0x0801, (program[0] & 255) | ((program[1] & 255) << 8));
      assertTrue(Files.readString(project.resolve("build/main.dbg")).contains("$2000,"));
   }

   @Test
   void rawAndVisualViewsStayInSyncAndPreviewDoesNotCreateOverrides() throws Exception {
      var machine = machine("c64");
      onEdt(() -> {
         var form = form(machine);
         var source = find(form, JTextArea.class, "Layout source");
         var files = find(form, JTable.class, "Output files");
         var segments = find(form, JTable.class, "Segments");
         var chooser = find(form, JComboBox.class, "link");
         assertEquals(Ui.EDITOR, source.getFont());
         assertEquals(Ui.FONT, segments.getFont());
         chooser.setSelectedItem("nes.ld");
         assertEquals(4, files.getRowCount());
         assertEquals("%O_chr", files.getValueAt(3, 0));
         assertEquals(9, segments.getRowCount());
         assertTrue(source.getText().contains(".segmentout"));
         chooser.setSelectedItem("c64.ld");
         assertTrue(form.save(p -> false).isEmpty());
         files.setValueAt("bin", 0, 1);
         files.setValueAt("cart.bin", 0, 0);
         assertTrue(source.getText().contains("name=\"cart.bin\", type=\"bin\""));
         source.setText(source.getText().replace("start=%P", "start=$0801"));
         assertEquals("$0801", segments.getValueAt(2, 1));
         assertTrue(find(form, JLabel.class, "Layout diagnostics").getText().contains("warning"));
         source.append("\n// retained in the buffer only\n");
         source.getActionMap().get("Undo").actionPerformed(null);
         assertFalse(source.getText().contains("buffer only"));
         source.getActionMap().get("Redo").actionPerformed(null);
         assertTrue(source.getText().contains("buffer only"));
         return null;
      });
      assertFalse(Files.exists(project.resolve("target")));
   }

   private MachineFile machine(String id) throws IOException {
      return MachineFile.load(project, compiler.targetDirectory(), id);
   }

   private MachineProperties form(MachineFile machine) {
      return new MachineProperties(machine, machine.values(), List.of("c64.ld", "nes.ld"));
   }

   private static <T> T find(Container root, Class<T> type, String name) {
      return components(root).filter(c -> name.equals(c.getName())).map(type::cast).findFirst().orElseThrow();
   }

   private static Stream<Component> components(Component c) {
      return c instanceof Container p ? Stream.concat(Stream.of(c), Arrays.stream(p.getComponents()).flatMap(TestLinkerEditor::components))
            : Stream.of(c);
   }

   private static <T> T onEdt(Callable<T> action) throws Exception {
      FutureTask<T> result = new FutureTask<>(action);
      SwingUtilities.invokeAndWait(result);
      return result.get();
   }
}
