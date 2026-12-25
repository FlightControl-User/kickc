package kickc.debugger.c64;

import kickc.runtime.c64.C64Audio;
import kickc.runtime.c64.C64Roms;
import kickc.runtime.c64.InProcessC64Runtime;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class C64MonitorsTest {
   private static InProcessC64Runtime machine() {
      byte[] kernal = new byte[8192];
      kernal[0x1ffb] = 9;
      kernal[0x1fff] = 10;
      return new InProcessC64Runtime(new C64Roms(new byte[8192], kernal, new byte[4096]));
   }

   private static Stream<Component> children(Container parent) {
      return Stream.of(parent.getComponents()).flatMap(c -> c instanceof Container child
            ? Stream.concat(Stream.of(c), children(child)) : Stream.of(c));
   }

   private static JTable table(JComponent view, String name) {
      return children(view).filter(JTable.class::isInstance).map(JTable.class::cast)
            .filter(t -> name.equals(t.getColumnName(0))).findFirst().orElseThrow();
   }

   @Test
   void playbackControlsSurviveRefreshWithoutChangingTheSidMix() throws Exception {
      var machine = machine();
      machine.write(0xd418, 0x0b);
      var snapshot = C64Snapshot.capture(machine, new int[]{1234, -1234});
      var controls = new C64Audio.Controls();
      controls.setVolume(50);
      SwingUtilities.invokeAndWait(() -> {
         var monitors = new C64Monitors(controls);
         monitors.update(snapshot);
         JComponent sound = monitors.sound();
         JSlider volume = children(sound).filter(JSlider.class::isInstance)
               .map(JSlider.class::cast).findFirst().orElseThrow();
         JButton mute = children(sound).filter(JButton.class::isInstance)
               .map(JButton.class::cast).filter(b -> "Mute".equals(b.getText())).findFirst().orElseThrow();
         assertEquals(50, volume.getValue());
         assertEquals(0, volume.getMinimum());
         assertEquals(100, volume.getMaximum());
         mute.doClick(0);
         assertTrue(controls.muted());
         assertEquals("Unmute", mute.getText());
         assertEquals(50, controls.volume());
         volume.setValue(27);
         assertEquals(27, controls.volume());
         assertTrue(children(sound).anyMatch(c -> c instanceof JLabel l && "27%".equals(l.getText())));
         monitors.update(null);
         monitors.update(snapshot);
         assertTrue(controls.muted());
         assertEquals(27, volume.getValue());
         assertEquals("11 / 15", table(sound, "Volume").getValueAt(0, 0));
         mute.doClick(0);
         assertFalse(controls.muted());
         assertEquals("Mute", mute.getText());
         assertEquals(27, controls.volume());
      });
   }

   @Test
   void decodesVoiceRegistersAndLiveDacValuesFromTheSameStop() throws Exception {
      var machine = machine();
      machine.sid().reset();
      machine.write(0xd401, 0x20);
      machine.write(0xd403, 0xf8);
      machine.write(0xd404, 0x27);
      machine.write(0xd406, 0xfa);
      machine.write(0xd415, 0xff);
      machine.write(0xd416, 0x11);
      machine.write(0xd417, 0xc1);
      machine.write(0xd418, 0x9f);
      for(int i = 0; i < 18; i++) machine.sid().tick();
      var snapshot = C64Snapshot.capture(machine, new int[0]);
      machine.sid().reset();
      SwingUtilities.invokeAndWait(() -> {
         var monitors = new C64Monitors(new C64Audio.Controls());
         monitors.update(snapshot);
         JTable voices = table(monitors.sound(), "SID 6581");
         assertFalse(voices.isCellEditable(0, 1));
         assertEquals(2, voices.getValueAt(0, 1));
         assertEquals("Saw", voices.getValueAt(1, 1));
         assertEquals("481.08 Hz", voices.getValueAt(2, 1).toString());
         assertEquals("$800", voices.getValueAt(3, 1));
         assertEquals("0 0 15 10", voices.getValueAt(4, 1));
         assertEquals("Open", voices.getValueAt(5, 1).toString());
         assertEquals("Sync Ring", voices.getValueAt(6, 1));
         assertEquals("$024", voices.getValueAt(7, 1));
         assertEquals("Filter", voices.getValueAt(8, 1));
         assertEquals("Muted", voices.getValueAt(8, 3));
         JTable mixer = table(monitors.sound(), "Volume");
         assertEquals("LP", mixer.getValueAt(0, 1));
         assertEquals("$08F", mixer.getValueAt(0, 2));
         assertEquals("12 / 15", mixer.getValueAt(0, 3));
         monitors.update(null);
         assertNull(voices.getValueAt(0, 1));
      });
   }

   @Test
   void inspectingPendingSourcesPreservesTheChipLatches() throws Exception {
      var machine = machine();
      machine.write(0x0314, 0x31);
      machine.write(0x0315, 0xea);
      machine.write(0xd01a, 1); // Match at line zero during reset
      machine.write(0xdc0d, 0x85);
      machine.write(0xdc04, 0);
      machine.write(0xdc05, 0);
      machine.write(0xdc0e, 0x19);
      machine.write(0xdd06, 0xcd);
      machine.write(0xdd07, 0xab);
      machine.write(0xdd0f, 0x61);
      // Allow the timer start and interrupt pipelines to reach the pins.
      for(int i = 0; i < 3; i++) machine.tick();
      var snapshot = C64Snapshot.capture(machine, new int[0]);
      SwingUtilities.invokeAndWait(() -> {
         var monitors = new C64Monitors(new C64Audio.Controls());
         monitors.update(snapshot);
         JTable lines = table(monitors.interrupts(), "6510");
         assertEquals("Asserted", lines.getValueAt(0, 1).toString());
         assertEquals("Masked", lines.getValueAt(0, 3));
         assertEquals("$0A00", lines.getValueAt(0, 2));
         assertEquals("$EA31", lines.getValueAt(0, 4).toString());
         assertEquals("$0900", lines.getValueAt(1, 2));
         JTable sources = table(monitors.interrupts(), "Source");
         assertEquals("$F1 Raster", sources.getValueAt(0, 1).toString());
         assertEquals("$81 TA", sources.getValueAt(1, 1).toString());
         assertEquals("$05 TA TOD", sources.getValueAt(1, 2));
         JTable timers = table(monitors.interrupts(), "Timer");
         assertEquals("$ABCD", timers.getValueAt(3, 1));
         assertEquals("Continuous", timers.getValueAt(3, 2));
         assertEquals("TA + CNT", timers.getValueAt(3, 3));
      });
      assertEquals(0x81, machine.read(0xdc0d));
      assertEquals(0x81, machine.read(0xd019) & 0x81);
   }

   @Test
   void scopeTracksTheLatestSampleWindowAndHandlesSilence() throws Exception {
      var machine = machine();
      var samples = C64Snapshot.capture(machine, new int[]{-32768, 0, 32767});
      var empty = C64Snapshot.capture(machine, new int[0]);
      SwingUtilities.invokeAndWait(() -> {
         var monitors = new C64Monitors(new C64Audio.Controls());
         monitors.update(samples);
         JPanel scope = children(monitors.sound()).filter(JPanel.class::isInstance).map(JPanel.class::cast)
               .filter(p -> p.getToolTipText() != null).findFirst().orElseThrow();
         scope.setSize(520, 98);
         var image = new BufferedImage(520, 98, BufferedImage.TYPE_INT_RGB);
         var g = image.createGraphics();
         try {
            scope.paint(g);
            MouseEvent last = new MouseEvent(scope, MouseEvent.MOUSE_MOVED, 0, 0, 510, 50, 0, false);
            assertEquals("Sample 2   32767", scope.getToolTipText(last));
            monitors.update(empty);
            scope.paint(g);
            assertNull(scope.getToolTipText(last));
         } finally {
            g.dispose();
         }
      });
   }
}
