package dk.camelot64.kickciq;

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
import java.util.concurrent.TimeUnit;

import static dk.camelot64.kickciq.SwingTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class C64WorkbenchTest {
   @TempDir Path temp;
   private Workbench ui;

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
      ImageIO.write(image, "png", Path.of("target", "KickCIQ-c64.png").toFile());
   }

   @Test void switchesBothWaysAndRestoresWorkspaceAndKeyboard() throws Exception {
      assumeTrue(Files.isRegularFile(Path.of("../rt/c64/roms/kernal-901227-03.bin"))
            || Files.isRegularFile(Path.of("rt/c64/roms/kernal-901227-03.bin")));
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
         ui = new Workbench(List.of(new RuntimeProfile("rt", "RT", RtBackend::new), missing), null, () -> {});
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
