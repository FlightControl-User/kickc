package kickc.debugger;

import kickc.ide.Debugger;
import kickc.ide.compiler.KickCCompiler;
import kickc.ide.ui.Ui;
import kickc.runtime.pet.PetModel;
import kickc.runtime.pet.PetRoms;
import kickc.runtime.pet.SuperPet6809;
import kickc.runtime.pet.WaterlooRoms;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import javax.swing.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Drive the Swing workbench with actual IDE builds, without creating a desktop window. */
class IdeDebuggerTest {
   @TempDir Path project;

   @Test void debugWaterlooFirmwareAndNativeProgram() throws Exception {
      assertTrue(Debugger.supports(SuperPet6809.ID));
      try {
         WaterlooRoms.discover();
      } catch(IOException ex) {
         org.junit.jupiter.api.Assumptions.abort(ex.getMessage());
      }
      var file = Files.writeString(project.resolve("demo.s19"), """
            S11510008E8000CC36388D07CC3039ED8420FEED813993
            S9031000EC
            """);
      var ui = edt(() -> {
         Ui.theme();
         var workbench = new Workbench(RtBackend::new, null, () -> {});
         workbench.selectRuntime(SuperPet6809.ID);
         return workbench;
      });
      try {
         var reset = command(ui, "Boot firmware");
         assertEquals(reset.peek(0xfffe) << 8 | reset.peek(0xffff), reset.pc());
         assertTrue(reset.processor().bigEndian());
         assertNotEquals(reset.pc(), command(ui, "Instruction").pc());
         assertEquals(reset.pc(), command(ui, "Restart").pc());
         edt(() -> { ui.open(file, null); return null; });
         assertEquals(0x1000, stopped(ui).pc());
         assertEquals(0x8000, command(ui, "Instruction").x());
         edt(() -> { ui.toggle(java.util.List.of(0x100d)); return null; });
         var hit = command(ui, "Continue");
         assertEquals(0x100d, hit.pc());
         assertEquals('6', hit.peek(0x8000));
         assertEquals('9', hit.peek(0x8003));
         assertEquals(0, command(ui, "Step back").peek(0x8003));
         edt(() -> { ui.selectRuntime("superpet"); return null; });
         assertNull(edt(ui::state));
      } finally {
         edt(() -> { ui.close(); return null; });
      }
   }

   static Stream<String> targets() {
      return Stream.concat(Stream.of("rt", "rtx", "c64", "c128", "c128-80", "c128-c64"), Stream.of(PetModel.values()).map(PetModel::id));
   }

   /** Some installations only include ROMs for one model. */
   private static void requirePetRoms(PetModel model) {
      try {
         PetRoms.discover(model);
      } catch(IOException ex) {
         org.junit.jupiter.api.Assumptions.abort(ex.getMessage());
      }
   }

   @ParameterizedTest
   @MethodSource("targets")
   void debugFromSourceThroughProgramExit(String target) throws Exception {
      assertTrue(Debugger.supports(target));
      boolean pet = target.startsWith("pet") || target.equals("superpet");
      if(pet) requirePetRoms(PetModel.parse(target));
      if(target.equals("c64") || target.equals("c128-c64"))
         assumeTrue(Files.isRegularFile(Path.of("../../runtime/c64/roms/kernal-901227-03.bin"))
               || Files.isRegularFile(Path.of("runtime/c64/roms/kernal-901227-03.bin"))
               || System.getenv("C64_ROM_DIR") != null || System.getProperty("kickc.c64.roms") != null,
               "Install local C64 ROMs to run the firmware test");
      if(target.startsWith("c128"))
         assumeTrue(Files.isRegularFile(Path.of("../../runtime/c128/roms/kernal-318020-05.bin"))
               || Files.isRegularFile(Path.of("runtime/c128/roms/kernal-318020-05.bin"))
               || System.getenv("C128_ROM_DIR") != null || System.getProperty("kickc.c128.roms") != null,
               "Install local C128 ROMs to run the firmware test");
      debugProgram(target, pet ? 0x8000 : 0x0400);
   }

   @ParameterizedTest
   @ValueSource(strings = {"plus4", "c16"})
   void debugTedProgramFromSource(String target) throws Exception {
      assertTrue(Debugger.supports(target));
      assumeTrue(Files.isRegularFile(Path.of("../../runtime/plus4/roms/kernal-318004-05.bin"))
            || Files.isRegularFile(Path.of("runtime/plus4/roms/kernal-318004-05.bin"))
            || System.getenv("PLUS4_ROM_DIR") != null || System.getProperty("kickc.plus4.roms") != null,
            "Install local Plus/4 ROMs to run the firmware test");
      debugProgram(target, 0x0c00);
   }

   @ParameterizedTest
   @ValueSource(strings = {"vic20", "vic20_3k", "vic20_8k"})
   void debugVic20ProgramFromSource(String target) throws Exception {
      assertTrue(Debugger.supports(target));
      assumeTrue(Files.isDirectory(Path.of("../../runtime/vic20/roms"))
            || Files.isDirectory(Path.of("runtime/vic20/roms"))
            || System.getenv("VIC20_ROM_DIR") != null || System.getProperty("kickc.vic20.roms") != null,
            "Install local VIC-20 ROMs to run the firmware test");
      debugProgram(target, target.equals("vic20_8k") ? 0x1000 : 0x1e00);
   }

   @ParameterizedTest
   @ValueSource(strings = {"cbm510", "cbm610", "cbm620", "cbm710", "cbm720"})
   void debugCbm2ProgramFromSource(String target) throws Exception {
      assumeTrue(Files.isDirectory(Path.of("../../runtime/cbm2/roms"))
            || Files.isDirectory(Path.of("runtime/cbm2/roms"))
            || System.getenv("CBM2_ROM_DIR") != null || System.getProperty("kickc.cbm2.roms") != null,
            "Install local CBM-II ROMs to run the firmware test");
      // Exercise source stepping and rewind in ordinary RAM in the execution bank.
      debugProgram(target, 0x3000);
   }

   private void debugProgram(String target, int screen) throws Exception {
      Path file = Files.createDirectory(project.resolve("src")).resolve("demo.c");
      Files.writeString(file, """
            void main() {
                *(char*)0x%04x = 1;
                *(char*)0x%04x = 2;
                *(char*)0x%04x = 3;
            }
            """.formatted(screen, screen + 1, screen + 2));
      var compiler = new KickCCompiler();
      var output = new ArrayList<String>();
      String compilerTarget = switch(target) {
         case "c128-80" -> "c128";
         case "c128-c64" -> "c64";
         default -> target;
      };
      int code = compiler.compile(project, file, compilerTarget, output::add, problem -> {});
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
         assertEquals(target.equals("rtx") ? "rt" : target, edt(ui::runtime));
         assertEquals(new DebugMap.Location(file, 2), map.source(start.pc()));
         var next = command(ui, "Step over");
         assertEquals(new DebugMap.Location(file, 3), map.source(next.pc()));
         assertEquals(1, next.peek(screen));
         assertEquals(start.pc(), command(ui, "Step back").pc());
         var line = new DebugMap.Location(file, 4);
         edt(() -> { ui.toggle(map.addresses(line)); return null; });
         var hit = command(ui, "Continue");
         assertEquals(line, map.source(hit.pc()));
         assertEquals(2, hit.peek(screen + 1));
         var end = command(ui, "Continue");
         assertTrue(end.halted(), end.reason());
         if(target.startsWith("cbm")) {
            assertEquals(target.equals("cbm510") ? 0 : 1, start.peek(0) & 15);
            assertEquals(15, end.peek(0) & 15, "SYS returned to the firmware bank");
         } else assertEquals(3, end.peek(screen + 2));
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
