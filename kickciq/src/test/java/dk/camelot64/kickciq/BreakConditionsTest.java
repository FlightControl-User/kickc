package dk.camelot64.kickciq;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BreakConditionsTest {
   @TempDir Path dir;

   private Variables symbols;
   private Rt6502Target target;

   private void load() throws IOException {
      // $1000: LDX #3 / INX / INX / JSR main / BRK / main: INC counter / RTS
      Path prg = Files.write(dir.resolve("rules.prg"), new byte[]{0, 0x10,
            (byte)0xa2, 3, (byte)0xe8, (byte)0xe8, 0x20, 8, 0x10, 0, (byte)0xe6, 2, 0x60});
      Files.writeString(dir.resolve("rules.vs"), """
            al C:1008 .main
            al C:0002 .counter
            al C:0010 .items
            """);
      Files.writeString(dir.resolve("rules.runtime.meta"), """
            counter\tschar\tLOAD_STORE\tsigned char counter
            items\tmem,3\tLOAD_STORE\tchar items[3]
            """);
      symbols = Variables.load(prg, DebugMap.load(prg));
      target = new Rt6502Target(prg, null);
   }

   @Test
   void changesAreEventsAndComparisonsUseRisingEdges() throws IOException {
      load();
      var monitor = new BreakConditions(List.of("changed(%X)", "changed(counter)")).monitor(symbols);
      var edge = new BreakConditions(List.of("%X >= 0x03")).monitor(symbols);
      assertNull(monitor.check(target));
      assertNull(edge.check(target));
      for(int i = 0; i < 3; i++) {
         target.step();
         assertTrue(monitor.check(target).contains("changed(%X)"));
         assertEquals(i == 0, edge.check(target) != null);
      }
      assertNull(monitor.check(target));
      target.step();
      assertNull(monitor.check(target));
      target.step();
      assertTrue(monitor.check(target).contains("changed(counter)"));
      assertEquals("1  $01", BreakConditions.value(symbols, "counter", target));
      assertNull(BreakConditions.value(symbols, "not_here", target));
   }

   @Test
   void combinesCallAtEntryWithTypedAndRawComparisons() throws IOException {
      load();
      target.memory()[2] = -1;
      target.memory()[0x11] = 9;
      var and = new BreakConditions(List.of("call(main) && counter == -1 AND items[1] >= 009")).monitor(symbols);
      var or = new BreakConditions(List.of("($0002 == 255 || %X == 2) and %PC == $1008")).monitor(symbols);
      for(int i = 0; i < 4; i++) {
         assertNull(and.check(target));
         assertNull(or.check(target));
         target.step();
      }
      assertEquals(0x1008, target.pc());
      assertNotNull(and.check(target));
      assertNotNull(or.check(target));
      assertNull(and.check(target), "Continue resumes at the same PC");
      target.step();
      assertNull(and.check(target));
      assertNull(or.check(target));
   }

   @Test
   void changeHistoryAlsoSamplesInactiveBranches() throws IOException {
      load();
      var monitor = new BreakConditions(List.of("%X == 0 || %X >= 4 && changed(counter)")).monitor(symbols);
      assertNotNull(monitor.check(target));
      target.step();
      target.memory()[2] = 5;
      assertNull(monitor.check(target));
      target.step();
      assertNull(monitor.check(target));
      target.memory()[2] = 6;
      assertNotNull(monitor.check(target));
   }

   @Test
   void invalidExpressionsFailBeforeFirstInstruction() throws IOException {
      load();
      for(String text : List.of("", "x = 2", "changed()", "(%A == 1", "%X < $XY",
            "x == 2 &&", "changed(x) 1", "call(main) || %X > 2)")) {
         var error = assertThrows(IllegalArgumentException.class, () -> new BreakConditions(List.of(text)), text);
         assertTrue(error.getMessage().contains("column"));
      }
      for(String text : List.of("call(missing)", "missing != 0", "changed(%Q)", "items == 42", "items[3] < 0")) {
         var rules = new BreakConditions(List.of(text));
         assertThrows(IllegalArgumentException.class, () -> rules.monitor(symbols), text);
      }
      assertNull(new BreakConditions(List.of()).monitor(symbols).check(target));
   }

   @Test
   void panelRestoresDetachedSettings() throws Exception {
      var text = new ArrayList<>(List.of("call(main)", "changed($0400)"));
      var saved = new BreakConditions(text);
      text.clear();
      SwingUtilities.invokeAndWait(() -> {
         var panel = new ConditionPanel(message -> fail(message));
         panel.setConditions(saved);
         assertEquals(new BreakConditions(List.of("call(main)", "changed($0400)")), panel.conditions());
         panel.clear();
         assertTrue(panel.conditions().expressions().isEmpty());
      });
   }
}
