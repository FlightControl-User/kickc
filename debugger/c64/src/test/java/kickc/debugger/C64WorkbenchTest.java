package kickc.debugger;

import kickc.ide.ui.Ui;
import kickc.runtime.JoystickBridge;
import kickc.runtime.KeyboardBridge;
import kickc.runtime.KeyboardLayout;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.prefs.Preferences;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class C64WorkbenchTest {
   @TempDir Path temp;
   private Workbench ui;

   private static <T> T edt(Callable<T> action) throws Exception {
      FutureTask<T> task = new FutureTask<>(action);
      SwingUtilities.invokeAndWait(task);
      return task.get();
   }

   private static Stream<Component> components(Container root) {
      return Stream.of(root.getComponents()).flatMap(item -> item instanceof Container nested
            ? Stream.concat(Stream.of(item), components(nested)) : Stream.of(item));
   }

   private static void menu(Workbench ui, String name) {
      JMenuItem item = Stream.of(ui.menu().getComponents()).filter(JMenu.class::isInstance)
            .flatMap(menu -> Stream.of(((JMenu)menu).getMenuComponents()))
            .filter(JMenuItem.class::isInstance).map(JMenuItem.class::cast)
            .filter(option -> name.equals(option.getText())).findFirst().orElseThrow();
      assertTrue(item.isEnabled(), name);
      item.doClick(0);
   }

   @AfterEach void close() throws Exception {
      if(ui != null) edt(() -> { ui.close(); return null; });
   }

   private Path program() throws IOException {
      // 10 SYS2061, SEI / LDA #2 / STA $D020 / RTS
      return Files.write(temp.resolve("border.prg"), HexFormat.of().parseHex("01080b080a009e3230363100000078a9028d20d060"));
   }

   private DebugBackend.Stop stopped() throws Exception {
      long limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(90);
      while(edt(ui::busy)) {
         if(System.nanoTime() >= limit) fail("Worker did not stop");
         Thread.sleep(25);
      }
      return edt(ui::state);
   }

   private JComboBox<?> selector() {
      return (JComboBox<?>)components(ui).filter(c -> "Runtime".equals(c.getName())).findFirst().orElseThrow();
   }

   private static void layout(Container root) {
      root.doLayout();
      for(Component child : root.getComponents()) if(child instanceof Container children) layout(children);
   }

   private void screenshot() throws IOException {
      layout(ui);
      layout(ui);
      BufferedImage image = new BufferedImage(ui.getWidth(), ui.getHeight(), BufferedImage.TYPE_INT_RGB);
      Graphics2D g = image.createGraphics();
      ui.printAll(g);
      g.dispose();
      ImageIO.write(image, "png", Path.of("target", KickCIQ.PRODUCT + "-c64.png").toFile());
   }

   @Test void discoversC64ProfileWithoutFirmware() {
      var profiles = KickCIQ.profiles(RtBackend::new, null);
      assertEquals("rt", profiles.getFirst().id);
      assertEquals(1, profiles.stream().filter(profile -> "c64".equals(profile.id)).count());
   }

   private KeyboardBridge keyboard(String display) {
      return components(ui).filter(component -> display.equals(component.getName()))
            .flatMap(component -> Stream.of(component.getKeyListeners()))
            .filter(KeyboardBridge.class::isInstance).map(KeyboardBridge.class::cast).findFirst().orElseThrow();
   }

   private long joystickMenus() {
      return Stream.of(ui.menu().getMenu(1).getMenuComponents())
            .filter(item -> item instanceof JMenu menu && "Joysticks".equals(menu.getText())).count();
   }

   @Test void joystickMenuAndControllerFollowTheActiveDisplay() throws Exception {
      edt(() -> {
         Ui.theme();
         ui = new Workbench(KickCIQ.profiles(RuntimeProfile.RT, null), () -> {});
         assertEquals(0, joystickMenus());
         ui.selectRuntime("c64");
         assertEquals(1, joystickMenus());
         var previous = keyboard("C64 display");
         assertNotNull(previous.joysticks());
         ui.selectRuntime("rt");
         assertNull(previous.joysticks());
         assertEquals(0, joystickMenus());
         ui.selectRuntime("c64");
         assertEquals(1, joystickMenus());
         var current = keyboard("C64 display");
         ui.close();
         ui = null;
         assertNull(current.joysticks());
         return null;
      });
   }

   @Test void keyboardJoystickSwapReachesTheCiaAndInstructionHistory() throws Exception {
      assumeTrue(Files.isRegularFile(Path.of("../../runtime/c64/roms/kernal-901227-03.bin"))
            || Files.isRegularFile(Path.of("runtime/c64/roms/kernal-901227-03.bin")));
      // SYS 2061, SEI, configure both CIA1 ports as inputs, loop reading joystick 2 into A and 1 into X.
      Path program = Files.write(temp.resolve("joystick.prg"), HexFormat.of().parseHex(
            "01080b080a009e32303631000000" + "78a9008d02dc8d03dcad00dcae01dc4c1608"));
      edt(() -> {
         Ui.theme();
         ui = new Workbench(KickCIQ.profiles(RuntimeProfile.RT, null), () -> {});
         ui.selectRuntime("c64");
         ui.open(program, null);
         return null;
      });
      assertEquals(0x080d, stopped().pc());
      edt(() -> {
         var keys = keyboard("C64 display");
         keys.joysticks().setSource(1, JoystickBridge.Source.NONE);
         keys.joysticks().setSource(2, JoystickBridge.Source.ARROWS);
         keys.keyPressed(new KeyEvent(ui, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_LEFT, KeyEvent.CHAR_UNDEFINED));
         keys.keyPressed(new KeyEvent(ui, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_SPACE, ' '));
         ui.toggle(List.of(0x081c));
         menu(ui, "Continue");
         return null;
      });
      var first = stopped();
      assertEquals(0x081c, first.pc());
      assertEquals(0xeb, first.a()); // left + fire, active low
      assertEquals(0xff, first.x());
      edt(() -> {
         var keys = keyboard("C64 display");
         keys.focusLost(null);
         keys.joysticks().swap();
         keys.keyPressed(new KeyEvent(ui, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_UP, KeyEvent.CHAR_UNDEFINED));
         menu(ui, "Continue");
         return null;
      });
      var swapped = stopped();
      assertEquals(0x081c, swapped.pc());
      assertEquals(0xff, swapped.a());
      assertEquals(0xfe, swapped.x());
      edt(() -> { menu(ui, "Back one instruction"); return null; });
      var restored = stopped();
      assertEquals(0x0819, restored.pc());
      assertEquals(0xfe, restored.peek(0xdc01));
   }

   @Test void keyboardLayoutFollowsTheActiveDisplay() throws Exception {
      edt(() -> {
         Ui.theme();
         ui = new Workbench(KickCIQ.profiles(RuntimeProfile.RT, null), () -> {});
         JMenu runtime = ui.menu().getMenu(1);
         JMenu layouts = Stream.of(runtime.getMenuComponents()).filter(JMenu.class::isInstance)
               .map(JMenu.class::cast).filter(item -> "Keyboard layout".equals(item.getText())).findFirst().orElseThrow();
         int selected = layouts.getItem(0).isSelected() ? 0 : 1;
         var initial = KeyboardLayout.preferred();
         var other = initial == KeyboardLayout.US ? KeyboardLayout.BE : KeyboardLayout.US;
         var prefs = Preferences.userNodeForPackage(KeyboardLayout.class);
         String saved = prefs.get("keyboardLayout", null);
         try {
            assertEquals(initial, keyboard("RT display").layout());
            layouts.getItem(1 - selected).doClick(0);
            assertEquals(other, keyboard("RT display").layout());
            ui.selectRuntime("c64");
            assertEquals(other, keyboard("C64 display").layout());
            layouts.getItem(selected).doClick(0);
            assertEquals(initial, keyboard("C64 display").layout());
            ui.selectRuntime("rt");
            assertEquals(initial, keyboard("RT display").layout());
         } finally {
            if(saved == null) prefs.remove("keyboardLayout");
            else prefs.put("keyboardLayout", saved);
         }
         return null;
      });
   }

   @Test void switchesBothWaysAndRestoresWorkspaceAndKeyboard() throws Exception {
      assumeTrue(Files.isRegularFile(Path.of("../../runtime/c64/roms/kernal-901227-03.bin"))
            || Files.isRegularFile(Path.of("runtime/c64/roms/kernal-901227-03.bin")));
      Path program = program(), settings = temp.resolve("debug.kiq");
      edt(() -> {
         Ui.theme();
         ui = new Workbench(RtBackend::new, null, () -> {});
         ui.setSize(1500, 940);
         ui.open(program, null);
         return null;
      });
      assertEquals(0x080d, stopped().pc());
      edt(() -> {
         assertEquals("rt", ui.runtime());
         ui.toggle(List.of(0x0813));
         selector().setSelectedIndex(1);
         assertFalse(selector().isEnabled());
         return null;
      });
      var boot = stopped();
      assertEquals(0x080d, boot.pc());
      assertTrue(boot.cycles() > 0);
      edt(() -> {
         assertEquals("c64", ui.runtime());
         for(String tool : List.of("Sprites", "Bitmap", "Character map", "Memory banks",
               "C64 display", "Sound monitor", "Interrupt monitor")) menu(ui, tool);
         ui.save(settings);
         var display = components(ui).filter(c -> "C64 display".equals(c.getName())).findFirst().orElseThrow();
         for(var listener : display.getKeyListeners())
            listener.keyPressed(new KeyEvent(display, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_A, 'a'));
         menu(ui, "Continue");
         return null;
      });
      var hit = stopped();
      assertEquals(0x0813, hit.pc());
      assertEquals(0xf2, hit.peek(0xd020));
      assertTrue(hit.reason().contains("Breakpoint"));
      edt(() -> { screenshot(); menu(ui, "Back one instruction"); return null; });
      assertEquals(0x0810, stopped().pc());
      edt(() -> { menu(ui, "RT · 6502"); return null; });
      assertEquals(0, stopped().cycles());
      edt(() -> {
         assertEquals("rt", ui.runtime());
         assertTrue(components(ui).noneMatch(c -> "C64 display".equals(c.getName())));
         ui.restore(settings);
         return null;
      });
      assertEquals(boot.cycles(), stopped().cycles());
      assertEquals("c64", edt(ui::runtime));
   }

   @Test void failedSwitchLeavesCurrentTargetAttached() throws Exception {
      Path program = program();
      edt(() -> {
         Ui.theme();
         RuntimeProfile missing = new RuntimeProfile("failed", "Unavailable", (file, entry, map, vars) -> {
            throw new IOException("Missing ROM");
         });
         ui = new Workbench(List.of(new RuntimeProfile("rt", "RT", RtBackend::new), missing), () -> {});
         ui.open(program, null);
         return null;
      });
      var initial = stopped();
      edt(() -> { selector().setSelectedIndex(1); return null; });
      assertSame(initial, stopped());
      edt(() -> {
         assertEquals(0, selector().getSelectedIndex());
         menu(ui, "Instruction");
         return null;
      });
      assertEquals(initial.pc() + 1, stopped().pc());
   }
}
