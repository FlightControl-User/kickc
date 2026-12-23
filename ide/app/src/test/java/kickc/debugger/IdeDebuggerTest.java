package kickc.debugger;

import kickc.ide.Debugger;
import kickc.ide.compiler.KickCCompiler;
import kickc.ide.ui.Ui;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.swing.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Drive the Swing workbench with actual IDE builds, without creating a desktop window. */
class IdeDebuggerTest {
   @TempDir Path project;

   @ParameterizedTest
   @ValueSource(strings = {"rt", "rtx", "c64"})
   void debugFromSourceThroughProgramExit(String target) throws Exception {
      if(target.equals("c64"))
         assumeTrue(Files.isRegularFile(Path.of("../../runtime/c64/roms/kernal-901227-03.bin"))
               || Files.isRegularFile(Path.of("runtime/c64/roms/kernal-901227-03.bin"))
               || System.getenv("C64_ROM_DIR") != null || System.getProperty("kickc.c64.roms") != null,
               "Install local C64 ROMs to run the firmware test");
      assertTrue(Debugger.supports(target));
      Path file = Files.createDirectory(project.resolve("src")).resolve("demo.c");
      Files.writeString(file, """
            void main() {
                *(char*)0x0400 = 1;
                *(char*)0x0401 = 2;
                *(char*)0x0402 = 3;
            }
            """);
      var compiler = new KickCCompiler();
      var output = new ArrayList<String>();
      int code = compiler.compile(project, file, target, output::add, problem -> {});
      assertEquals(0, code, () -> String.join("\n", output));
      Path program = compiler.program(project, file);
      var map = DebugMap.load(program);
      assertTrue(map.hasSource(), () -> map.warnings().toString());
      var ui = edt(() -> {
         Ui.theme();
         var workbench = new Workbench(RtBackend::new, null, () -> {});
         workbench.selectRuntime(target.equals("rtx") ? "rt" : target);
         workbench.open(program, null);
         return workbench;
      });
      try {
         var start = stopped(ui);
         assertEquals(new DebugMap.Location(file, 2), map.source(start.pc()));
         var next = command(ui, "Step over");
         assertEquals(new DebugMap.Location(file, 3), map.source(next.pc()));
         assertEquals(1, next.peek(0x0400));
         assertEquals(start.pc(), command(ui, "Step back").pc());
         var line = new DebugMap.Location(file, 4);
         edt(() -> { ui.toggle(map.addresses(line)); return null; });
         var hit = command(ui, "Continue");
         assertEquals(line, map.source(hit.pc()));
         assertEquals(2, hit.peek(0x0401));
         var end = command(ui, "Continue");
         assertTrue(end.halted(), end.reason());
         assertEquals(3, end.peek(0x0402));
         assertEquals(start.pc(), command(ui, "Restart").pc());
      } finally {
         edt(() -> { ui.close(); return null; });
      }
   }

   private static DebugBackend.Stop command(Workbench ui, String name) throws Exception {
      edt(() -> {
         for(var component : ui.menu().getComponents())
            if(component instanceof JMenu menu)
               for(var item : menu.getMenuComponents())
                  if(item instanceof JMenuItem option && name.equals(option.getText())) {
                     assertTrue(option.isEnabled(), name);
                     option.doClick(0);
                     return null;
                  }
         return fail("Missing debugger command " + name);
      });
      return stopped(ui);
   }

   private static DebugBackend.Stop stopped(Workbench ui) throws Exception {
      long limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(90);
      while(edt(ui::busy)) {
         if(System.nanoTime() >= limit) fail("Debugger did not stop");
         Thread.sleep(25);
      }
      var state = edt(ui::state);
      assertNotNull(state, "Debugger could not open the compiled program");
      return state;
   }

   private static <T> T edt(Callable<T> action) throws Exception {
      var task = new FutureTask<>(action);
      SwingUtilities.invokeAndWait(task);
      return task.get();
   }
}
