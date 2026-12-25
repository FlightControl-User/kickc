package kickc.debugger;

import kickc.ide.ui.Ui;
import kickc.runtime.vic20.Vic20Keyboard;
import kickc.runtime.vic20.Vic20Model;
import org.junit.jupiter.api.Test;

import javax.swing.*;

import static org.junit.jupiter.api.Assertions.*;

class Vic20WorkbenchTest {
   @Test void allBlockCombinationsHaveDistinctLaunchIdsAndMatchingCompilerTargets() {
      var profiles = KickCIQ.profiles(RuntimeProfile.RT, null);
      var ids = KickCIQ.runtimeIds();
      assertEquals(64, ids.stream().filter(id -> id.startsWith("vic20")).distinct().count());
      for(var model : Vic20Model.all()) {
         String id = model.id();
         assertEquals(1, ids.stream().filter(id::equals).count());
         assertEquals(id, KickCIQ.parse(new String[]{"--runtime", id}, ids).runtime());
         var profile = profiles.stream().filter(p -> p.id.equals(id)).findFirst().orElseThrow();
         assertEquals("VIC-20", profile.family());
         assertEquals(Vic20Model.presets().contains(model), profile.subgroup() == null);
         assertEquals(model.compilerTarget(), profile.compilerTarget());
         assertTrue(profile.bootsFirmware());
         assertFalse(profile.nativePrograms());
      }
   }

   private static JMenuItem item(JMenu menu, String name) {
      for(var component : menu.getMenuComponents())
         if(component instanceof JMenuItem option && name.equals(option.getText())) return option;
      return fail("Missing " + name);
   }

   private static JMenu menu(Workbench ui, String name) {
      for(var component : ui.menu().getComponents())
         if(component instanceof JMenu menu && name.equals(menu.getText())) return menu;
      return fail("Missing " + name);
   }

   @Test void switchBetweenCustomBlocksAndPresetsWithSharedInputAndDocking() throws Exception {
      var profiles = KickCIQ.profiles(RuntimeProfile.RT, null);
      var custom = profiles.stream().filter(p -> p.id.equals("vic20_b05_ntsc")).findFirst().orElseThrow();
      var keyboard = assertInstanceOf(Vic20Keyboard.class, custom.keyboard(change -> {}));
      assertNotNull(keyboard.joysticks());
      keyboard.joysticks().close();
      SwingUtilities.invokeAndWait(() -> {
         Ui.theme();
         var ui = new Workbench(profiles, () -> {});
         try {
            var group = (JMenu)item(menu(ui, "Runtime"), "VIC-20");
            var submenu = (JMenu)item(group, custom.subgroup());
            item(submenu, custom.title).doClick(0);
            assertEquals(custom.id, ui.runtime());
            assertTrue(ui.bootsFirmware());
            var windows = menu(ui, "Window");
            for(String title : new String[]{"VIC-I display", "VIC-I hardware", "VIC-I sound", "Memory banks"})
               assertTrue(item(windows, title).isEnabled());
            item(group, Vic20Model.PAL.title()).doClick(0);
            assertEquals("vic20", ui.runtime());
            ui.selectRuntime("rt");
            assertEquals("rt", ui.runtime());
         } finally {
            ui.close();
         }
      });
   }
}
