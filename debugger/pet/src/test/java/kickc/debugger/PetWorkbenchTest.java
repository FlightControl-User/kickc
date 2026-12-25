package kickc.debugger;

import kickc.ide.ui.Ui;
import kickc.runtime.pet.PetKeyboard;
import kickc.runtime.pet.PetModel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.prefs.Preferences;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class PetWorkbenchTest {
   @TempDir Path temp;

   private static Stream<Component> components(Container root) {
      return Arrays.stream(root.getComponents()).flatMap(item -> item instanceof Container nested
            ? Stream.concat(Stream.of(item), components(nested)) : Stream.of(item));
   }

   @Test void commandLineAndProfilesUseCompilerTargetNames() {
      var ids = KickCIQ.runtimeIds();
      for(PetModel model : PetModel.values()) {
         assertEquals(1, ids.stream().filter(model.id()::equals).count());
         var launch = KickCIQ.parse(new String[]{"--runtime", model.name(),
               "demo.prg", "040d"}, ids);
         assertEquals(model.id(), launch.runtime());
         assertEquals(0x040d, launch.entry());
         assertThrows(IllegalArgumentException.class, () ->
               KickCIQ.parse(new String[]{"--runtime", model.id(), "--cpu", "mos6502"}, ids));
      }
   }

   @Test void runtimeMenuAndWorkspaceSwitchProfilesWithoutBooting() throws Exception {
      var preferences = Preferences.userRoot().node("kickc/test/pet/" + temp.getFileName());
      Path settings = temp.resolve("pet.kiq");
      try {
         preferences.put("pet.roms", temp.toString());
         SwingUtilities.invokeAndWait(() -> {
            Ui.theme();
            var profiles = KickCIQ.profiles(RuntimeProfile.RT, preferences);
            try(var ui = new Workbench(profiles, () -> {})) {
               var runtime = ui.menu().getMenu(1);
               var pet = Stream.of(runtime.getMenuComponents()).filter(JMenu.class::isInstance)
                     .map(JMenu.class::cast).filter(m -> m.getText().equals("PET")).findFirst().orElseThrow();
               List<JRadioButtonMenuItem> models = Stream.of(pet.getMenuComponents())
                     .filter(JRadioButtonMenuItem.class::isInstance).map(JRadioButtonMenuItem.class::cast).toList();
               assertEquals(PetModel.values().length + 1, models.size());
               assertEquals(1, Stream.of(pet.getMenuComponents())
                     .filter(item -> item instanceof JMenuItem option && option.getText().startsWith("PET ROM directory")).count());
               for(var model : PetModel.values()) {
                  var profile = profiles.stream().filter(p -> p.id.equals(model.id())).findFirst().orElseThrow();
                  var item = models.stream().filter(option -> profile.title.equals(option.getText())).findFirst().orElseThrow();
                  item.doClick(0);
                  assertEquals(model.id(), ui.runtime());
                  assertEquals(model.columns() / 40, profile.displayPixelHeight());
                  var display = components(ui).filter(c -> "PET display".equals(c.getName())).findFirst().orElseThrow();
                  assertFalse(display.getFocusTraversalKeysEnabled());
                  assertEquals(1, Arrays.stream(display.getKeyListeners()).filter(PetKeyboard.class::isInstance).count());
               }
               ui.selectRuntime("pet3032b");
               ui.save(settings);
               ui.selectRuntime("rt");
               assertTrue(components(ui).noneMatch(c -> "PET display".equals(c.getName())));
               ui.restore(settings);
               assertEquals("pet3032b", ui.runtime());
            } catch(java.io.IOException e) {
               throw new AssertionError(e);
            }
         });
      } finally {
         preferences.removeNode();
      }
   }
}
