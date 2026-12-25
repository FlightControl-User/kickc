package kickc.ide;

import kickc.ide.compiler.Diagnostic;
import kickc.ide.compiler.KickCCompiler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class TestBuildPanel {
   @TempDir Path project;
   private BuildPanel panel;
   private Diagnostic selected;
   private record Completion(boolean success, boolean onEdt) {}

   @Test
   void externalEmulatorEnablesLaunchWithoutAnInstalledRuntime() {
      var compiler = new KickCCompiler();
      var nes = compiler.targets(null).get("nes");
      var emulator = new DebugConfiguration(nes.emulator(), nes.extension());
      assertFalse(new DebugConfiguration("", nes.extension()).canLaunch("nes"));
      assertTrue(emulator.canLaunch("nes"));
      assertTrue(emulator.external());
      assertEquals(project.resolve("build/game.nes"),
            compiler.program(project, Path.of("game.c"), emulator.extension()));
      assertTrue(new DebugConfiguration("", "prg").canLaunch("c64"));
      assertFalse(new DebugConfiguration("", "bin").canLaunch("c64"));
   }

   @Test
   void rawBinaryNamedPrgBuildsButCannotLaunch() throws Exception {
      var compiler = new KickCCompiler();
      var finished = new LinkedBlockingQueue<Boolean>();
      Path source = Files.writeString(project.resolve("main.c"), "void main() { *(char*)0x0400 = 1; }\n");
      String layout = Files.readString(compiler.targetDirectory().resolve("rt.ld"));
      Files.writeString(project.resolve("rt.ld"), layout.replace("type=\"prg\"", "type=\"bin\""));

      SwingUtilities.invokeAndWait(() -> {
         panel = new BuildPanel(problem -> {}, finished::add);
         panel.build(compiler, project, source, "rt", new DebugConfiguration("", "prg"), false);
      });
      assertEquals(Boolean.FALSE, finished.poll(120, TimeUnit.SECONDS));
      assertTrue(Files.isRegularFile(compiler.program(project, source)));
      SwingUtilities.invokeAndWait(() -> {
         String log = find(panel, JTextPane.class).getText();
         assertTrue(log.contains("Cannot debug main.prg in bin format"), log);
         assertTrue(log.contains("prg in Layout"), log);
         panel.build(compiler, project, source, "rt", null, false);
      });
      assertEquals(Boolean.TRUE, finished.poll(120, TimeUnit.SECONDS));
   }

   @Test
   void canCancelThenNavigateAnErrorAndRebuild() throws Exception {
      var compiler = new KickCCompiler();
      var finished = new LinkedBlockingQueue<Completion>();
      Path source = Files.writeString(project.resolve("broken.c"), "void main() {\n  char value = ;\n}\n");
      SwingUtilities.invokeAndWait(() -> {
         panel = new BuildPanel(problem -> selected = problem,
               success -> finished.add(new Completion(success, SwingUtilities.isEventDispatchThread())));
         panel.build(compiler, project, source, "rt", null, false);
         assertTrue(panel.busy());
         panel.cancel();
      });
      assertEquals(new Completion(false, true), finished.poll(30, TimeUnit.SECONDS));

      SwingUtilities.invokeAndWait(() -> panel.build(compiler, project, source, "rt", null, false));
      assertEquals(new Completion(false, true), finished.poll(120, TimeUnit.SECONDS));
      SwingUtilities.invokeAndWait(() -> {
         assertFalse(panel.busy());
         JList<?> list = find(panel, JList.class);
         assertNotNull(list);
         Object action = list.getInputMap().get(KeyStroke.getKeyStroke("ENTER"));
         list.getActionMap().get(action).actionPerformed(null);
         assertEquals(source, selected.file());
         assertEquals(2, selected.line());
         assertFalse(selected.warning());
         panel.reset();
         assertNull(find(panel, JList.class));
      });

      Files.writeString(source, "void main() { *(char*)0x0400 = 1; }\n");
      SwingUtilities.invokeAndWait(() -> panel.build(compiler, project, source, "rt", null, false));
      assertEquals(new Completion(true, true), finished.poll(120, TimeUnit.SECONDS));
      assertTrue(Files.isRegularFile(compiler.program(project, source)));
   }

   private static <T extends Component> T find(Container parent, Class<T> type) {
      for(Component child : parent.getComponents()) {
         if(type.isInstance(child)) return type.cast(child);
         if(child instanceof Container container) {
            var result = find(container, type);
            if(result != null) return result;
         }
      }
      return null;
   }
}
