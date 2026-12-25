package kickc.debugger;

import kickc.ide.ui.Ui;
import kickc.runtime.KeyboardBridge;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.*;
import java.awt.event.KeyEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.*;

class C128WorkbenchTest {
   @TempDir Path temp;
   private Workbench ui;
   private Preferences prefs;

   private static <T> T edt(Callable<T> action) throws Exception {
      var task = new FutureTask<>(action);
      SwingUtilities.invokeAndWait(task);
      return task.get();
   }

   @AfterEach void close() throws Exception {
      if(ui != null) edt(() -> { ui.close(); return null; });
      if(prefs != null) prefs.removeNode();
   }

   private DebugBackend.Stop stopped() throws Exception {
      long limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(60);
      while(edt(ui::busy)) {
         if(System.nanoTime() > limit) fail("Worker did not stop");
         Thread.sleep(25);
      }
      return edt(ui::state);
   }

   private void menu(String name) {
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

   @Test void cpMWorkbenchStartsAtComEntryAndStepsIntoBdos() throws Exception {
      String system = System.getProperty("kickc.c128.cpm", System.getenv("C128_CPM_DISK"));
      org.junit.jupiter.api.Assumptions.assumeTrue(system != null, "Set C128_CPM_DISK for the firmware test");
      var file = Files.write(temp.resolve("write.com"),
            HexFormat.of().parseHex("0e09110901cd0500c95a383020544553540d0a24"));
      prefs = Preferences.userNodeForPackage(getClass()).node("test-" + temp.getFileName());
      prefs.put("c128.cpm.disk", system);
      var profiles = KickCIQ.profiles(RuntimeProfile.RT, prefs);
      edt(() -> {
         Ui.theme();
         ui = new Workbench(profiles, () -> {});
         ui.selectRuntime("c128-cpm");
         ui.open(file, null);
         return null;
      });
      var start = stopped();
      assertNotNull(start);
      assertEquals(0x100, start.pc());
      assertEquals(640, start.display().getWidth());
      assertEquals("ld c,$09", start.processor().decode(start, start.pc()).text());
      edt(() -> { ui.toggle(List.of(5)); menu("Continue"); return null; });
      var bdos = stopped();
      assertEquals(5, bdos.pc());
      assertEquals(9, bdos.processor().register(bdos, "C").value());
      assertEquals(0x109, bdos.processor().register(bdos, "DE").value());
      edt(() -> { menu("Step out"); return null; });
      assertEquals(0x108, stopped().pc());
      assertTrue(stopped().callStack().isEmpty());
      edt(() -> { menu("Step back"); return null; });
      assertTrue(stopped().callStack().contains(0x105));
      edt(() -> { menu("Restart"); return null; });
      assertEquals(0x100, stopped().pc());
      edt(() -> { ui.selectRuntime("c128-cpm-40"); return null; });
      assertEquals(384, stopped().display().getWidth());
      edt(() -> { ui.open(Path.of(system), null); return null; });
      assertEquals(0, stopped().pc());
      edt(() -> { menu("Instruction"); return null; });
      assertEquals(2, stopped().pc());
   }

   @Test void c64ProfileReusesTheConfiguredRomsAndBootsOnThe8502() throws Exception {
      var c64 = Files.createDirectory(temp.resolve("c64"));
      var bios = new byte[16384];
      byte[] stub = HexFormat.of().parseHex("0105d53ef1ed79");
      System.arraycopy(stub, 0, bios, 0x1000, stub.length);
      Files.write(temp.resolve("kernal.rom"), bios);
      Files.write(temp.resolve("basiclo.rom"), new byte[16384]);
      Files.write(temp.resolve("basichi.rom"), new byte[16384]);
      Files.write(temp.resolve("chargen.rom"), new byte[8192]);
      var kernal = new byte[8192];
      kernal[0x1ffd] = (byte)0xe0;
      var program = HexFormat.of().parseHex("a9358d00044c05e0");
      System.arraycopy(program, 0, kernal, 0, program.length);
      Files.write(c64.resolve("kernal.rom"), kernal);
      Files.write(c64.resolve("basic.rom"), new byte[8192]);
      Files.write(c64.resolve("chargen.rom"), new byte[4096]);
      prefs = Preferences.userNodeForPackage(getClass()).node("test-" + temp.getFileName());
      prefs.put("c128.roms", temp.toString());
      prefs.put("c64.roms", c64.toString());
      var profiles = KickCIQ.profiles(RuntimeProfile.RT, prefs);
      edt(() -> {
         Ui.theme();
         ui = new Workbench(profiles, () -> {});
         ui.selectRuntime("c128-c64");
         menu("Boot firmware");
         return null;
      });
      var reset = stopped();
      assertNotNull(reset);
      assertEquals(0xe000, reset.pc());
      assertEquals("mos8502", reset.cpu().id());
      assertEquals(384, reset.display().getWidth());
      edt(() -> {
         menu("Memory banks");
         menu("C128 VDC (80 columns)");
         ui.toggle(List.of(0xe005));
         menu("Continue");
         return null;
      });
      assertEquals(0x35, stopped().peek(0x400));
      edt(() -> { menu("Step back"); return null; });
      assertEquals(0, stopped().peek(0x400));
      edt(() -> { menu("Restart"); return null; });
      assertEquals(reset.pc(), stopped().pc());
   }

   @Test void firmwareProfilesShareInputAcrossBothDisplaysAndRestoreFromWorkspace() throws Exception {
      byte[] kernal = new byte[16384];
      kernal[0x3ffd] = (byte)0xe0;
      // Select extended column K0, read the CIA rows and loop.
      byte[] code = HexFormat.of().parseHex("a9068d2fd0ad01dc4c08e0");
      System.arraycopy(code, 0, kernal, 0x2000, code.length);
      Files.write(temp.resolve("kernal.rom"), kernal);
      Files.write(temp.resolve("basiclo.rom"), new byte[16384]);
      Files.write(temp.resolve("basichi.rom"), new byte[16384]);
      Files.write(temp.resolve("chargen.rom"), new byte[8192]);
      prefs = Preferences.userNodeForPackage(getClass()).node("test-" + temp.getFileName());
      prefs.put("c128.roms", temp.toString());
      Path saved = temp.resolve("debug.kiq");
      var profiles = KickCIQ.profiles(RuntimeProfile.RT, prefs);
      assertTrue(KickCIQ.runtimeIds().containsAll(List.of("c128", "c128-80")));
      var wide = profiles.stream().filter(p -> p.id.equals("c128-80")).findFirst().orElseThrow();
      var input = edt(() -> {
         Ui.theme();
         ui = new Workbench(profiles, () -> {});
         ui.selectRuntime("c128-80");
         assertEquals(2, wide.displayPixelHeight());
         for(String tool : List.of("C128 VIC-IIe (40 columns)", "C128 VDC (80 columns)", "Memory banks",
               "VDC monitor", "Sound monitor", "Interrupt monitor", "Sprites", "Bitmap", "Character map"))
            menu(tool);
         var other = (DebugDisplay)wide.views().stream().map(RuntimeProfile.View::content)
               .filter(DebugDisplay.class::isInstance).findFirst().orElseThrow();
         assertFalse(other.getFocusTraversalKeysEnabled());
         ui.save(saved);
         menu("Boot firmware");
         return java.util.Arrays.stream(other.getKeyListeners()).filter(KeyboardBridge.class::isInstance)
               .map(KeyboardBridge.class::cast).findFirst().orElseThrow();
      });
      var reset = stopped();
      assertNotNull(reset);
      assertEquals(0xe000, reset.pc());
      assertEquals(640, reset.display().getWidth());
      assertEquals(0, reset.peek(0xd505) & 128);
      edt(() -> {
         input.keyPressed(new KeyEvent(ui, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_TAB, '\t'));
         ui.toggle(List.of(0xe008));
         menu("Continue");
         return null;
      });
      assertEquals(0xf7, stopped().a());
      edt(() -> { ui.selectRuntime("c128"); return null; });
      assertEquals(384, stopped().display().getWidth());
      assertNull(input.joysticks());
      edt(() -> { ui.restore(saved); return null; });
      assertEquals(640, stopped().display().getWidth());
      assertEquals("c128-80", edt(ui::runtime));
      edt(() -> { ui.selectRuntime("rt"); return null; });
      assertNull(edt(ui::state));
   }
}
