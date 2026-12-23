package kickc.ide.machine;

import kickc.ide.compiler.KickCCompiler;
import kickc.ide.compiler.MachineFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.json.JsonObject;
import javax.swing.*;
import java.awt.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class TestMachineProperties {
   @TempDir Path project;

   @Test
   void allSdkTargetsRoundTripThroughTheForm() throws Exception {
      var compiler = new KickCCompiler();
      try(var files = Files.list(compiler.targetDirectory())) {
         for(Path file : files.filter(f -> f.toString().endsWith(".tgt")).toList()) {
            var json = MachineFile.read(file);
            var machine = MachineFile.load(project, compiler.targetDirectory(), file.getFileName().toString().replace(".tgt", ""));
            SwingUtilities.invokeAndWait(() -> assertEquals(json,
                  new MachineProperties(machine, json, List.of(json.getString("link"))).values(), file.toString()));
         }
      }
   }

   @Test
   void projectPropertiesReachTheCompilerAndLinker() throws Exception {
      var compiler = new KickCCompiler();
      var machine = MachineFile.load(project, compiler.targetDirectory(), "asm6502");
      var edited = new AtomicReference<JsonObject>();
      SwingUtilities.invokeAndWait(() -> {
         var form = new MachineProperties(machine, machine.values(), List.of("asm6502.ld"));
         field(form, "start_address").setText("0x3000");
         field(form, "extension").setText("bin");
         edited.set(form.values());
      });
      machine.save(edited.get());
      assertEquals("bin", compiler.targets(project).get("asm6502").extension());
      assertEquals("prg", compiler.targets(null).get("asm6502").extension());
      var entry = Files.writeString(project.resolve("main.c"), "void main() { *(char*)0x0400 = 1; }");
      var output = new ArrayList<String>();
      assertEquals(0, compiler.compile(project, entry, "asm6502", output::add, problem -> {}),
            () -> String.join("\n", output));
      byte[] program = Files.readAllBytes(project.resolve("build/main.bin"));
      assertEquals(0x3000, (program[0] & 255) | ((program[1] & 255) << 8));
   }

   private static JTextField field(Container root, String key) {
      for(Component child : root.getComponents()) {
         if(child instanceof JTextField field && key.equals(field.getName())) return field;
         if(child instanceof Container container) {
            var found = field(container, key);
            if(found != null) return found;
         }
      }
      return null;
   }
}
