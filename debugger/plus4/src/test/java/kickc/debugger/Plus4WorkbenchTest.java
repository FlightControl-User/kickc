package kickc.debugger;

import kickc.debugger.plus4.Plus4TargetTest;
import kickc.ide.ui.Ui;
import kickc.runtime.plus4.Plus4Keyboard;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.*;

class Plus4WorkbenchTest {
   @TempDir Path temp;

   private static <T> T edt(Callable<T> action) throws Exception {
      var task = new FutureTask<>(action);
      SwingUtilities.invokeAndWait(task);
      return task.get();
   }

   private static DebugBackend.Stop stopped(Workbench ui) throws Exception {
      long limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(60);
      while(edt(ui::busy)) {
         if(System.nanoTime() > limit) fail("Worker did not stop");
         Thread.sleep(20);
      }
      return edt(ui::state);
   }

   private static void click(Workbench ui, String name) {
      for(var component : ui.menu().getComponents())
         if(component instanceof JMenu menu)
            for(var item : menu.getMenuComponents())
               if(item instanceof JMenuItem option && name.equals(option.getText())) {
                  assertTrue(option.isEnabled(), name);
                  option.doClick(0);
                  return;
               }
      fail("Missing " + name);
   }

   @Test void commandLineAndProfilesMatchCompilerTargets() {
      var ids = KickCIQ.runtimeIds();
      var profiles = KickCIQ.profiles(RuntimeProfile.RT, null);
      for(String id : List.of("plus4", "c16")) {
         assertEquals(1, ids.stream().filter(id::equals).count());
         var profile = profiles.stream().filter(p -> p.id.equals(id)).findFirst().orElseThrow();
         assertEquals(id, profile.compilerTarget());
         assertTrue(profile.bootsFirmware());
         assertFalse(profile.nativePrograms());
         assertTrue(profile.capturesTab());
         var keyboard = assertInstanceOf(Plus4Keyboard.class, profile.keyboard(change -> {}));
         assertNotNull(keyboard.joysticks());
         keyboard.joysticks().close();
         assertEquals(id, KickCIQ.parse(new String[]{"--runtime", id}, ids).runtime());
         assertThrows(IllegalArgumentException.class, () ->
               KickCIQ.parse(new String[]{"--runtime", id, "--cpu", "mos6502"}, ids));
      }
   }

   @Test void firmwareAndPrgUseSharedRomsAndSwitchRamSize() throws Exception {
      Plus4TargetTest.installFirmware(temp, 0x2000);
      // LDA #42, STA $4C00 (mirrors screen RAM only on C16), RTS.
      var file = Files.write(temp.resolve("mirror.prg"), HexFormat.of().parseHex("0020a92a8d004c60"));
      var prefs = Preferences.userRoot().node("kickc/test/plus4/" + temp.getFileName());
      try {
         prefs.put("plus4.roms", temp.toString());
         var profiles = KickCIQ.profiles(RuntimeProfile.RT, prefs);
         var ui = edt(() -> {
            Ui.theme();
            var workbench = new Workbench(profiles, () -> {});
            workbench.selectRuntime("plus4");
            click(workbench, "Boot firmware");
            return workbench;
         });
         try {
            assertEquals(0xe000, stopped(ui).pc());
            edt(() -> {
               click(ui, "TED hardware");
               click(ui, "Memory banks");
               click(ui, "TED sound");
               ui.open(file, null);
               return null;
            });
            assertEquals(0x2000, stopped(ui).pc());
            edt(() -> { ui.toggle(List.of(0x2005)); click(ui, "Continue"); return null; });
            var plus4 = stopped(ui);
            assertEquals(42, plus4.peek(0x4c00));
            assertEquals(0, plus4.peek(0xc00));
            edt(() -> { ui.selectRuntime("c16"); return null; });
            assertEquals(0x2000, stopped(ui).pc());
            edt(() -> { click(ui, "Continue"); return null; });
            var c16 = stopped(ui);
            assertEquals(0x2005, c16.pc());
            assertEquals(42, c16.peek(0xc00));
            edt(() -> { click(ui, "Step back"); return null; });
            assertEquals(0, stopped(ui).peek(0xc00));
         } finally {
            edt(() -> { ui.close(); return null; });
         }
      } finally {
         prefs.removeNode();
      }
   }
}
