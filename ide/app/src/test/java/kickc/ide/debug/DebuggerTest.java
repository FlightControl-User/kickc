package kickc.ide.debug;

import kickc.debugger.BreakConditions;
import kickc.debugger.DebugMap;
import kickc.debugger.DebugSession;
import kickc.debugger.RtBackend;
import kickc.debugger.Variables;
import kickc.ide.Debugger;
import kickc.ide.compiler.KickCCompiler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DebuggerTest {
   @TempDir Path project;

   @Test
   void discoversTheBundledDebuggerAndChecksBuildOutputs() throws IOException {
      assertTrue(Debugger.supports("rt"));
      assertTrue(Debugger.supports("rtx"));
      assertTrue(Debugger.supports("c64"));
      assertFalse(Debugger.supports("nes"));
      Path program = project.resolve("demo.prg");
      assertThrows(IOException.class, () -> Debugger.open(program, "nes"));
      assertThrows(IOException.class, () -> Debugger.open(program, "rt"));
      Files.createFile(program);
      var missing = assertThrows(IOException.class, () -> Debugger.open(program, "c64"));
      assertTrue(missing.getMessage().contains("demo.asm"));
   }

   @Test
   void stepsThroughTheSourceOfAnIdeBuild() throws Exception {
      Path file = Files.createDirectory(project.resolve("src")).resolve("demo.c");
      Files.writeString(file, """
            void main() {
                *(char*)0x0400 = 1;
                *(char*)0x0401 = 2;
            }
            """);
      var compiler = new KickCCompiler();
      var output = new ArrayList<String>();
      int code = compiler.compile(project, file, "rt", output::add, problem -> {});
      assertEquals(0, code, () -> String.join("\n", output));

      Path program = compiler.program(project, file);
      var map = DebugMap.load(program);
      assertTrue(map.hasSource(), () -> map.warnings().toString());
      try(var backend = new RtBackend(program, null, map, Variables.load(program, map))) {
         var start = backend.initial();
         assertEquals(new DebugMap.Location(file, 2), map.source(start.pc()));
         var next = backend.execute(DebugSession.Mode.OVER, Set.of(), new BreakConditions(List.of()),
               () -> false, frame -> {});
         assertEquals(new DebugMap.Location(file, 3), map.source(next.pc()));
         assertEquals(1, next.peek(0x0400));
      }
   }
}
