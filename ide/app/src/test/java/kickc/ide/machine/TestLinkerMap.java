package kickc.ide.machine;

import kickc.ide.compiler.KickCCompiler;
import kickc.ide.compiler.MachineFile;
import kickc.ide.ui.Ui;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestLinkerMap {
   @Test
   void literalsAndTargetStartAreResolvedWithoutEvaluatingAssemblerExpressions() {
      assertEquals(0x801, LinkerMap.address("%P", "0x0801"));
      assertEquals(0xff, LinkerMap.address("$FF", ""));
      assertEquals(255, LinkerMap.address("255", ""));
      assertNull(LinkerMap.address("base + $300", ""));
      assertNull(LinkerMap.address("%P", ""));
      assertNull(LinkerMap.address("$10000", ""));
   }

   @Test
   void sdkLayoutsAllowSharedBoundsAndOverlaidRomAddressSpaces() throws Exception {
      var targets = new KickCCompiler().targetDirectory();
      try(var files = Files.list(targets)) {
         for(var path : files.filter(p -> p.toString().endsWith(".tgt")).toList()) {
            var json = MachineFile.read(path);
            var script = new LinkerScript(Files.readString(targets.resolve(json.getString("link"))));
            SwingUtilities.invokeAndWait(() -> {
               LinkerMap map = new LinkerMap();
               map.update(script, json.getString("start_address", ""), List.of("0x00..0x01", "0xfc..0xff"));
               assertEquals(List.of(), map.warnings(), path.toString());
            });
         }
      }
   }

   @Test
   void warnsAboutPossibleOverlapsWithinOneGroupOnly() throws Exception {
      SwingUtilities.invokeAndWait(() -> {
         var map = new LinkerMap();
         map.update(new LinkerScript("""
               .file [segments="Code, Data, Assets, Vectors"]
               .file [segments="Bank"]
               .segmentdef Code [start=$0801, max=$09ff]
               .segmentdef Data [startAfter="Code", min=$0801, max=$09ff]
               .segmentdef Assets [start=$09ff]
               .segmentdef Vectors [start=$0a00]
               .segmentdef Bank [start=$0900]
               """), "", List.of());
         assertEquals(List.of("Code may overlap Assets at $09FF."), map.warnings());
      });
   }

   @Test
   void alignsBeforeCheckingPlacementAndAddressSpace() throws Exception {
      var script = new LinkerScript("""
            .segmentdef Code [start=%P, align=$0100, max=$09ff]
            .segmentdef Data [start=$0911, align=$0100]
            .segmentdef Assets [start=$0a00, align=$0100]
            .segmentdef Overflow [start=$fffe, align=$0100]
            .segmentdef Dynamic [start=$0900, align=boundary]
            .segmentdef Invalid [start=$0900, align=0]
            """);
      for(int i = 0; i < script.segments().size(); i++) {
         Integer aligned = LinkerMap.alignedStart(script.segments().get(i), "0x0911");
         if(i < 3) assertEquals(0x0a00, aligned);
         else assertNull(aligned);
      }
      SwingUtilities.invokeAndWait(() -> {
         var map = new LinkerMap();
         map.update(script, "0x0911", List.of());
         String issues = String.join("\n", map.warnings());
         for(String expected : List.of("placement limits at $0A00", "share the start address $0A00",
               "beyond $FFFF", "alignment must be positive"))
            assertTrue(issues.contains(expected), issues);
         assertFalse(issues.contains("Dynamic"), issues);
      });
   }

   @Test
   void reportsDefiniteConflictsAndClearsWarningsOnEdit() throws Exception {
      SwingUtilities.invokeAndWait(() -> {
         var map = new LinkerMap();
         map.update(new LinkerScript("""
               .file [segments="Code, Data, Missing"]
               .segmentdef Code [start=%P, max=$2fff, fill]
               .segmentdef Data [start=$2500, min=$2600]
               .segmentdef Extra [startAfter="Other", max=$10000]
               .segmentdef A [startAfter="B"]
               .segmentdef B [startAfter="A"]
               """), "0x2000", List.of("0xef..0xe0"));
         String issues = String.join("\n", map.warnings());
         for(String expected : List.of("Missing", "overlaps", "placement limits", "Other", "$10000", "Circular", "reservation"))
            assertTrue(issues.contains(expected), issues);
         map.update(new LinkerScript("""
               .file [segments="Bank1"]
               .file [segments="Bank2"]
               .segmentdef Bank1 [start=$A000, max=$BFFF]
               .segmentdef Bank2 [start=$A000, max=$BFFF]
               """), "", List.of());
         assertTrue(map.warnings().isEmpty());
      });
   }

   @Test
   void rendersReservedBytesLimitsAndStartsSeparately() throws Exception {
      SwingUtilities.invokeAndWait(() -> {
         var map = new LinkerMap();
         map.update(new LinkerScript(".segmentdef Code [start=%P, max=$7fff]\n.segmentdef Data [startAfter=\"Code\"]"),
               "0x2000", List.of("0x00..0x01", "0xfc..0xff"));
         map.setSize(map.getPreferredSize());
         layout(map);
         var pane = (JScrollPane)map.getComponent(0);
         var view = pane.getViewport().getView();
         var image = new BufferedImage(view.getWidth(), view.getHeight(), BufferedImage.TYPE_INT_RGB);
         Graphics2D g = image.createGraphics();
         view.paint(g);
         g.dispose();
         for(Color color : List.of(Ui.GOLD, Ui.MINT, Ui.BLUE)) {
            boolean present = false;
            for(int y = 0; y < image.getHeight() && !present; y++)
               for(int x = image.getWidth() / 2; x < image.getWidth(); x++)
                  if(image.getRGB(x, y) == color.getRGB()) present = true;
            assertTrue(present, color.toString());
         }
      });
   }

   private static void layout(Container parent) {
      parent.doLayout();
      for(Component child : parent.getComponents()) if(child instanceof Container c) layout(c);
   }
}
