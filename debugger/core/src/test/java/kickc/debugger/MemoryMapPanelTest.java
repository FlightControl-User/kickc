package kickc.debugger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class MemoryMapPanelTest {
   private static DebugBackend.Stop stop(byte[] ram) {
      return new DebugBackend.Stop("Paused", false, 0x0801, 0, 0, 0, 255, 0, 0, ram, List.of(), null);
   }

   private static MouseEvent click(MemoryMapPanel panel, int x, int y) {
      return new MouseEvent(panel, MouseEvent.MOUSE_CLICKED, 0, 0, x, y, 1, false, MouseEvent.BUTTON1);
   }

   @Test
   void hoverShowsMappedRegionsAndChangesBetweenStops(@TempDir Path dir) throws Exception {
      Files.writeString(dir.resolve("demo.asm"), "lda #1\n.byte 0\n");
      Files.writeString(dir.resolve("demo.dbg"), """
            <Sources>
            1,demo.asm
            </Sources>
            <Block name="Code">
            $0801,$0802,1,1,1,1,5
            </Block>
            <Block name="Data">
            $0803,$0803,1,2,1,2,5
            $0900,$0900,1,2,1,2,5
            </Block>
            """);
      DebugMap map = DebugMap.load(dir.resolve("demo.prg"));
      SwingUtilities.invokeAndWait(() -> {
         AtomicInteger selected = new AtomicInteger(-1);
         MemoryMapPanel panel = new MemoryMapPanel(selected::set);
         panel.setSize(520, 280);
         var grid = panel.grid();
         int y = grid.y + grid.height / 32;
         MouseEvent code = click(panel, grid.x + grid.width * 17 / 32, y);
         panel.refresh(stop(new byte[65536]), map);
         assertTrue(panel.getToolTipText(code).contains("Code + data   PC $0801"));
         assertTrue(panel.getToolTipText(click(panel, grid.x + grid.width * 19 / 32, y)).contains("Data"));
         assertTrue(panel.getToolTipText(click(panel, grid.x + grid.width / 32, y)).contains("Zero page"));
         assertTrue(panel.getToolTipText(click(panel, grid.x + grid.width * 3 / 32, y)).contains("Stack"));
         assertTrue(panel.getToolTipText(click(panel, grid.x + grid.width * 9 / 32, y)).contains("Screen"));
         byte[] ram = new byte[65536];
         ram[0x0803] = 2;
         panel.refresh(stop(ram), map);
         assertTrue(panel.getToolTipText(code).contains("1 changed"));
         panel.dispatchEvent(code);
         assertEquals(0x0800, selected.get());
         panel.reset();
         assertNull(panel.getToolTipText(code));
         panel.refresh(stop(ram), map);
         assertTrue(panel.getToolTipText(code).contains("0 changed"));
      });
   }

   @Test
   void lastPageIsReachableAfterResizeAndLegendDoesNotJump() throws Exception {
      SwingUtilities.invokeAndWait(() -> {
         AtomicInteger selected = new AtomicInteger(-1);
         MemoryMapPanel panel = new MemoryMapPanel(selected::set);
         panel.refresh(stop(new byte[65536]), DebugMap.empty());
         for(int width : new int[]{520, 283}) {
            panel.setSize(width, width / 2 + 20);
            var image = new BufferedImage(width, panel.getHeight(), BufferedImage.TYPE_INT_RGB);
            var g = image.createGraphics();
            panel.paint(g);
            g.dispose();
            selected.set(-1);
            panel.dispatchEvent(click(panel, width - 10, 70));
            assertEquals(-1, selected.get());
            var grid = panel.grid();
            panel.dispatchEvent(click(panel, grid.x + grid.width - 1, grid.y + grid.height - 1));
            assertEquals(0xff00, selected.get());
         }
      });
   }
}
