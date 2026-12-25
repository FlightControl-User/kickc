package kickc.debugger.c128;

import kickc.ic.C128Mmu;
import kickc.runtime.c128.C128Roms;
import kickc.runtime.c128.InProcessC128Runtime;
import kickc.runtime.c64.C64Roms;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class C128MonitorsTest {
   private static InProcessC128Runtime machine() {
      return new InProcessC128Runtime(new C128Roms(
            new byte[16384], new byte[16384], new byte[16384], new byte[8192]), true);
   }

   private static Stream<Component> children(Container parent) {
      return Stream.of(parent.getComponents()).flatMap(c -> c instanceof Container child
            ? Stream.concat(Stream.of(c), children(child)) : Stream.of(c));
   }

   private static JTable table(JComponent view, String name) {
      return children(view).filter(JTable.class::isInstance).map(JTable.class::cast)
            .filter(t -> name.equals(t.getColumnName(0))).findFirst().orElseThrow();
   }

   private static Object value(JTable table, String key) {
      for(int row = 0; row < table.getRowCount(); row++)
         if(key.equals(table.getValueAt(row, 0))) return table.getValueAt(row, 1);
      throw new AssertionError("Missing row " + key);
   }

   @Test void videoOnlyFramesSwitchMonitorsImmediatelyOnGo64AndRewind() throws Exception {
      var image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
      var nativeFrame = new C128Snapshot.Secondary(image, false);
      var c64Frame = new C128Snapshot.Secondary(image, true);
      SwingUtilities.invokeAndWait(() -> {
         var profile = new C128Profile(null, true, C128Profile.Boot.BASIC);
         profile.addMachineViews(new ArrayList<>());
         assertNull(profile.displayTransition(nativeFrame));
         assertEquals("C128 VIC-IIe (40 columns)", profile.displayTransition(c64Frame));
         profile.update(c64Frame);
         assertNull(profile.displayTransition(c64Frame));
         assertEquals("RT display", profile.displayTransition(nativeFrame));
         profile.update(nativeFrame);
         assertNull(profile.displayTransition(nativeFrame));
      });
   }

   @Test void capturesBothLiveOutputsAndHiddenVramWithoutTouchingTheUpdatePort() {
      var board = machine();
      var vdc = board.vdc();
      vdc.write(0, 31);
      vdc.write(1, 0x81);
      vdc.write(0, 19);
      vdc.write(1, 0);
      vdc.write(0, 31);
      board.write(0xff00, 0x3f);
      board.vic().image().setRGB(0, 0, 0xff123456);
      vdc.image().setRGB(639, 199, 0xffabcdef);
      long cycles = board.getCycles();
      var data = C128Snapshot.capture(board, new int[0]);
      assertEquals(cycles, board.getCycles());
      assertEquals(0, vdc.register(19));
      assertEquals(0x81, vdc.peek(1));
      assertEquals(0, data.status() & 0x80);
      board.vic().reset();
      vdc.reset();
      assertEquals(0xff123456, data.vicImage().getRGB(0, 0));
      assertEquals(0xffabcdef, data.vdcImage().getRGB(639, 199));
      assertEquals(0x81, data.vdc()[31]);
      assertEquals(0x81, data.vram()[0] & 255);
   }

   @Test void mapUsesMmuPageSwapsWriteThroughRomAndBothPhysicalBanks() throws Exception {
      var board = machine();
      board.write(0xd506, 0x40);
      board.write(0xd508, 1);
      board.write(0xd507, 0x23);
      board.write(0xff00, 0x40);
      board.bank(0)[0x4000] = 0x41;
      board.write(0x4000, 0x42);
      var data = C128Snapshot.capture(board, new int[0]);
      board.bank(0)[0x4000] = board.bank(1)[0x4000] = 0;
      board.write(0xff00, 0x3f);
      assertEquals(1, data.vicBank());
      assertEquals(0x12302, data.regions().getFirst().physical());
      assertTrue(data.regions().stream().anyMatch(r -> r.first() == 0x2300 && r.physical() == 0x10000));
      assertTrue(data.regions().stream().anyMatch(r -> r.first() == 0x4000 && r.read() == C128Mmu.Target.BASIC
            && r.write() == C128Mmu.Target.RAM && r.physical() == 0x14000));
      SwingUtilities.invokeAndWait(() -> {
         var monitors = new C128Monitors();
         monitors.update(data);
         var map = table(monitors.banks(), "Address");
         assertEquals("MMU", value(map, "$D500–D50B"));
         assertEquals("MMU", value(map, "$FF00–FF04"));
         assertEquals("$40", value(table(monitors.banks(), "MMU"), "$D500"));
         assertEquals("41", value(table(monitors.banks(), "Bank 0"), "$4000"));
         assertEquals("42", value(table(monitors.banks(), "Bank 1"), "$4000"));
         assertFalse(map.isCellEditable(0, 1));
         monitors.update(null);
         assertEquals(0, map.getRowCount());
         assertEquals(0, table(monitors.banks(), "Bank 1").getRowCount());
      });
   }

   @Test void z80BootMemoryAndPortsUseIndependentMappingsWithoutReadingTheVdc() throws Exception {
      var board = machine();
      board.powerOn();
      board.bank(0)[0xd000] = 0x5a;
      board.vdc().write(0, 31);
      board.vdc().write(1, 0x81);
      board.vdc().write(0, 19);
      board.vdc().write(1, 0);
      board.vdc().write(0, 31);
      board.z80().bc(0xd601);
      var boot = C128Snapshot.capture(board, new int[0]);
      assertTrue(boot.z80Active());
      assertEquals(0, boot.regions().getFirst().firstByte());
      assertEquals(0x5a, boot.ports().getFirst().firstByte());
      assertEquals(0x81, boot.portBC());
      assertEquals(0, board.vdc().register(19));
      board.loadZ80(new byte[]{0x76}, 0);
      var ram = C128Snapshot.capture(board, new int[0]);
      assertEquals(0x76, ram.regions().getFirst().firstByte());
      assertEquals(0x10000, ram.regions().getFirst().physical());
      assertEquals(0xd601, boot.z80().bc());
      board.mmu().write(0xd505, 1);
      var nativeMode = C128Snapshot.capture(board, new int[0]);
      SwingUtilities.invokeAndWait(() -> {
         var monitors = new C128Monitors();
         monitors.update(boot);
         var map = table(monitors.banks(), "Address");
         var ports = table(monitors.banks(), "Port");
         assertEquals("BIOS $D000", value(map, "$0000–0FFF"));
         assertEquals("I/O $D800", value(map, "$1000–13FF"));
         assertEquals("RAM 0  $D000", value(ports, "$0000–0FFF"));
         assertEquals("MMU", value(ports, "$D500–D50B"));
         monitors.update(ram);
         assertEquals("RAM 1  $0000", map.getValueAt(0, 1));
         monitors.update(nativeMode);
         assertEquals("8502 port", value(map, "$0000–0001"));
         monitors.update(null);
         assertEquals(0, ports.getRowCount());
      });
   }

   @Test void vdcViewDistinguishesTheEditorFromTheDisplayKeyAndNavigatesMirroredVram() throws Exception {
      var board = machine();
      board.write(0xd600, 12);
      board.write(0xd601, 0x42);
      board.write(0xd600, 13);
      board.write(0xd601, 0x03);
      board.write(0xd600, 18);
      board.write(0xd601, 2);
      board.write(0xd600, 19);
      board.write(0xd601, 3);
      board.write(0xd600, 31);
      board.write(0xd601, 0xd7);
      var data = C128Snapshot.capture(board, new int[0]);
      SwingUtilities.invokeAndWait(() -> {
         var monitors = new C128Monitors();
         monitors.update(data);
         var display = table(monitors.vdc(), "VDC");
         assertEquals("40 columns", value(display, "Editor"));
         assertEquals("80 columns", value(display, "Display key"));
         assertEquals("$4203", value(display, "Screen"));
         assertEquals("$0204", value(display, "Update"));
         assertEquals("$42", value(table(monitors.vdc(), "Index"), "R12"));
         var bytes = table(monitors.vdc(), "VRAM");
         children(monitors.vdc()).filter(c -> c instanceof JButton b && "Screen".equals(b.getText()))
               .map(JButton.class::cast).findFirst().orElseThrow().doClick(0);
         monitors.update(data);
         assertEquals("D7", bytes.getValueAt(bytes.getSelectedRow(), bytes.getSelectedColumn()));
         assertFalse(bytes.isCellEditable(0, 1));
         monitors.update(null);
         assertEquals(0, bytes.getRowCount());
         assertEquals(0, display.getRowCount());
      });
   }

   @Test void compatibilityUsesTheC64PlaWhilePreservingBothRamBanksAndTheVdc() throws Exception {
      var c64 = new C64Roms(new byte[8192], new byte[8192], new byte[4096]);
      var board = new InProcessC128Runtime(new C128Roms(
            new byte[16384], new byte[16384], new byte[16384], new byte[8192], c64));
      var nativeMode = C128Snapshot.capture(board, new int[0]);
      board.bank(0)[0xa000] = 0x11;
      board.write(0xd506, 0x40); // VIC and CPU use RAM bank 1
      board.write(0xff00, 0x40);
      board.write(0xd505, 0x71);
      board.write(0, 7);
      board.write(1, 7);
      board.write(0xa000, 0x22);
      board.write(0xd600, 31);
      board.write(0xd601, 0x33);
      var compat = C128Snapshot.capture(board, new int[0]);
      assertTrue(compat.c64Mode());
      assertEquals(1, compat.vicBank());
      assertEquals(1, compat.pal().bank() >>> 16);
      assertTrue(compat.ports().isEmpty());
      assertTrue(compat.regions().isEmpty());
      assertEquals(0x33, compat.vram()[0]);
      board.write(1, 0);
      var ram = C128Snapshot.capture(board, new int[0]);
      board.resetTo(0);
      board.write(0xd505, 0x70); // C64 mode with Z80 bus ownership
      var z80 = C128Snapshot.capture(board, new int[0]);
      assertTrue(z80.c64Mode() && z80.z80Active());
      assertFalse(z80.ports().isEmpty());
      assertEquals(C128Mmu.Target.RAM, z80.regions().getFirst().read());
      SwingUtilities.invokeAndWait(() -> {
         var monitors = new C128Monitors();
         monitors.update(nativeMode);
         var tabs = children(monitors.banks()).filter(JTabbedPane.class::isInstance)
               .map(JTabbedPane.class::cast).findFirst().orElseThrow();
         int ports = tabs.indexOfTab("Z80 ports");
         tabs.setSelectedIndex(ports);
         monitors.update(compat);
         assertFalse(tabs.isEnabledAt(ports));
         assertEquals("C64 map", tabs.getTitleAt(tabs.getSelectedIndex()));
         var map = table(monitors.banks(), "Address");
         assertEquals("BASIC ROM", value(map, "$A000–BFFF"));
         assertEquals("KERNAL ROM", value(map, "$E000–FFFF"));
         assertEquals("I/O", value(map, "$D000–DFFF"));
         assertEquals("11", table(monitors.banks(), "Bank 0").getValueAt(0xa000 / 8, 1));
         assertEquals("22", table(monitors.banks(), "Bank 1").getValueAt(0xa000 / 8, 1));
         assertEquals("33", table(monitors.vdc(), "VRAM").getValueAt(0, 1));
         monitors.update(ram);
         assertEquals("RAM 1  $A000", value(map, "$A000–BFFF"));
         monitors.update(z80);
         assertTrue(tabs.isEnabledAt(ports));
         assertEquals("RAM 0  $0000", table(monitors.banks(), "Address").getValueAt(0, 1));
         monitors.update(nativeMode);
         assertTrue(tabs.isEnabledAt(ports));
         assertEquals("MMU", value(table(monitors.banks(), "Address"), "$FF00–FF04"));
      });
   }
}
