package kickc.debugger.pet;

import kickc.debugger.BreakConditions;
import kickc.debugger.DebugBackend;
import kickc.debugger.DebugMap;
import kickc.debugger.DebugSession;
import kickc.debugger.RtBackend;
import kickc.debugger.Variables;
import kickc.ide.ui.Ui;
import kickc.runtime.KeyboardLayout;
import kickc.runtime.pet.InProcessPetRuntime;
import kickc.runtime.pet.PetModel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import javax.swing.*;
import java.awt.event.KeyEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import static kickc.runtime.pet.PetModel.*;
import static org.junit.jupiter.api.Assertions.*;

class PetProfileTest {
   @ParameterizedTest
   @EnumSource(value = PetModel.class, names = {"PET2001", "PET3032B", "PET4032", "PET8032"})
   void keyChangesWaitForTheWorkerAndReachTheCorrectMatrix(PetModel model, @TempDir Path temp) throws Exception {
      // Set PIA1 PA0..3 to output, select data on both ports, select the row containing A.
      int row = model.businessKeyboard() ? 3 : 4;
      byte[] prg = HexFormat.of().parseHex("0010a90f8d10e8a9048d11e88d13e8a90" + row + "8d10e8ad12e860");
      Path file = Files.write(temp.resolve("keyboard.prg"), prg);
      var target = new PetTarget(file, null, PetTargetTest.firmware(model, 0x1000));
      for(int i = 0; i < 7; i++) target.step();
      var map = DebugMap.load(file);
      try(var backend = new RtBackend(target, null, map, Variables.load(file, map))) {
         var profile = new PetProfile(model, null);
         var queue = new ArrayDeque<Consumer<DebugBackend>>();
         SwingUtilities.invokeAndWait(() -> {
            var keyboard = profile.keyboard(queue::add);
            keyboard.setLayout(KeyboardLayout.US);
            keyboard.keyPressed(new KeyEvent(new JPanel(), KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_A, 'a'));
            keyboard.focusLost(null);
         });
         assertEquals(2, queue.size());
         assertEquals(0xff, backend.initial().peek(0xe812));
         queue.remove().accept(backend);
         var pressed = backend.initial();
         assertEquals(0xfe, pressed.peek(0xe812));
         assertEquals(row, ((PetSnapshot)backend.devices()).row());
         var read = backend.execute(DebugSession.Mode.INSTRUCTION, Set.of(), new BreakConditions(List.of()),
               () -> false, frame -> {});
         assertEquals(0xfe, read.a());
         queue.remove().accept(backend);
         assertEquals(0xff, backend.initial().peek(0xe812));
         assertEquals(0xfe, pressed.peek(0xe812));
         assertEquals(0xfe, backend.back(true).peek(0xe812));
      }
   }

   private static JTable table(PetProfile profile, String name) {
      var view = profile.views().stream().filter(v -> v.name().equals(name)).findFirst().orElseThrow();
      return (JTable)((JScrollPane)view.content()).getViewport().getView();
   }

   private static boolean contains(JTable table, String key, String value) {
      for(int row = 0; row < table.getRowCount(); row++)
         if(key.equals(table.getValueAt(row, 0)) && value.equals(table.getValueAt(row, 2))) return true;
      return false;
   }

   @Test void boardViewsUseTheDetachedSnapshotAndClearOnClose() throws Exception {
      var machine = new InProcessPetRuntime(PetTargetTest.firmware(PET8296, 0x1000));
      machine.write(0xe84b, 0x40);
      machine.write(0xfff0, 0x85); // low window maps bank 2 read-only, I/O hidden
      var saved = PetSnapshot.capture(machine);
      machine.write(0xfff0, 0);
      machine.write(0xe84b, 0);
      SwingUtilities.invokeAndWait(() -> {
         Ui.theme();
         var profile = new PetProfile(PET8296, null);
         var hardware = table(profile, "PET hardware");
         var banks = table(profile, "Memory banks");
         profile.update(saved);
         assertTrue(contains(hardware, "VIA", "$40 / $00"));
         assertTrue(contains(banks, "$9000–$9FFF", "Protected"));
         assertTrue(contains(banks, "$E800–$E8FF", "Bank 1"));
         profile.update(null);
         assertEquals(0, hardware.getRowCount());
         assertEquals(0, banks.getRowCount());
      });
   }
}
