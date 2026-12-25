package kickc.debugger;

import kickc.ide.ui.Ui;
import kickc.runtime.cbm2.Cbm2Keyboard;
import kickc.runtime.cbm2.Cbm2Model;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class Cbm2WorkbenchTest {
   @Test void launchAllMachinesWithTheirOwnTargetAndKeyboard() throws Exception {
      var profiles = KickCIQ.profiles(RuntimeProfile.RT, null);
      for(var model : Cbm2Model.values()) {
         var profile = profiles.stream().filter(p -> p.id.equals(model.id())).findFirst().orElseThrow();
         assertEquals("CBM-II", profile.family());
         assertTrue(profile.bootsFirmware());
         assertEquals(model == Cbm2Model.CBM610 || model == Cbm2Model.CBM620 ? 2 : 1, profile.displayPixelHeight());
         assertEquals(model.id(), profile.compilerTarget());
         var keyboard = assertInstanceOf(Cbm2Keyboard.class, profile.keyboard(change -> {}));
         keyboard.joysticks().close();
      }
      SwingUtilities.invokeAndWait(() -> {
         Ui.theme();
         var ui = new Workbench(profiles, () -> {});
         try {
            for(var model : Cbm2Model.values()) {
               ui.selectRuntime(model.id());
               assertEquals(model.id(), ui.runtime());
               assertTrue(ui.bootsFirmware());
            }
         } finally {
            ui.close();
         }
      });
   }

   @Test void findBankSwitchBeforeSys() {
      var ram = new byte[65536];
      ram[3] = 18;
      ram[7] = (byte)0x97;
      ram[8] = '2';
      ram[9] = '5';
      ram[10] = '6';
      ram[11] = ',';
      ram[12] = ':';
      ram[13] = (byte)0x9e;
      ram[14] = '2';
      ram[15] = '5';
      ram[16] = '6';
      var loaded = new kickc.runtime.PrgLoader.LoadedPrg(3, 0x401, 1023);
      assertEquals(256, Rt6502Target.basicSys(loaded, ram, 3));
      Arrays.fill(ram, 12, 17, (byte)'0');
      assertNull(Rt6502Target.basicSys(loaded, ram, 3));
   }
}
