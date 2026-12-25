package kickc.runtime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import java.lang.foreign.Arena;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static java.lang.foreign.ValueLayout.JAVA_INT;
import static org.junit.jupiter.api.Assertions.*;

class TestWindowsGamepads {
   @Test
   void digitalUsbAdapterWithFourFireButtonsAndNoHat() {
      try(var arena = Arena.ofConfined()) {
         var caps = arena.allocate(728, 4);
         caps.setString(4, "USB stick", StandardCharsets.UTF_16LE);
         caps.set(JAVA_INT, 72, 2);
         caps.set(JAVA_INT, 80, 2);
         var stick = WindowsGamepads.WinMM.describe(caps);
         assertEquals("USB stick", stick.name());
         // Drivers may zero the unused POV field. That must not hold Up.
         assertEquals(0, stick.mask(1, 1, 0, 0));
         assertEquals(1 | 4 | 16, stick.mask(0, 0, 1, 0));
         assertEquals(2 | 8 | 16, stick.mask(2, 2, 2, 0));
         for(int button = 0; button < 4; button++)
            assertEquals(16, stick.mask(1, 1, 1 << button, 0));
         assertEquals(0, stick.mask(1, 1, 0xf0, 0));
      }
   }

   @Test
   void calibratedAxesAndEightWayHat() {
      var stick = new WindowsGamepads.Stick("Pad", 100, 400, 0, 65535, 0x200);
      assertEquals(0, stick.mask(210, 39000, 0, 65535));
      assertEquals(2 | 4, stick.mask(100, 65535, 0, -1));
      assertEquals(1 | 8, stick.mask(400, 0, 0, 65535));
      int[] directions = {1, 9, 8, 10, 2, 6, 4, 5};
      for(int i = 0; i < directions.length; i++)
         assertEquals(directions[i] | 16, stick.mask(100, 0, 1, i * 4500));
      assertEquals(1, stick.mask(250, 32767, 0, 35900));
   }

   @Test
   void sparseIdsAndHotplugKeepTheOtherPlayerInPlace() {
      var clock = new AtomicLong();
      int[] states = new int[16];
      Arrays.fill(states, -1);
      var devices = new GamepadSource() {
         @Override public int read(int id) { return states[id]; }
         @Override public String name(int id) { return "Stick " + id; }
      };
      try(var pads = new WindowsGamepads(devices, clock::get)) {
         assertEquals(-1, pads.read(0));
         states[3] = 4;
         states[12] = 0;
         // A missing second stick does not trigger a full rescan on every poll.
         assertEquals(-1, pads.read(1));
         clock.addAndGet(TimeUnit.SECONDS.toNanos(1));
         assertEquals(0, pads.read(1));
         assertEquals(4, pads.read(0));
         assertEquals("Stick 3", pads.name(0));
         states[3] = -1;
         assertEquals(-1, pads.read(0));
         states[12] = 16;
         states[15] = 9;
         clock.addAndGet(TimeUnit.SECONDS.toNanos(1));
         assertEquals(9, pads.read(0));
         assertEquals("Stick 15", pads.name(0));
         assertEquals(16, pads.read(1));
         assertEquals("Stick 12", pads.name(1));
      }
   }

   @Test
   @EnabledOnOs(OS.WINDOWS)
   void winmmPollsWithOrWithoutAnAttachedStick() {
      try(var driver = new WindowsGamepads.WinMM(Arena.ofConfined())) {
         for(int id = 0; id < 16; id++) {
            int state = driver.read(id);
            assertTrue(state >= -1 && state <= 31);
            if(state >= 0) assertNotNull(driver.name(id));
         }
      }
   }
}
