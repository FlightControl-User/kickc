package kickc.runtime.diskdrive.c1571;

import kickc.runtime.diskdrive.iec.IecBus;
import kickc.runtime.diskdrive.iec.IecDrive;
import kickc.runtime.diskdrive.image.D71Image;
import kickc.runtime.diskdrive.image.GcrCodec;
import kickc.runtime.diskdrive.image.MfmImage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestC1571 {
   private static C1571 board(String code) {
      byte[] rom = new byte[32768];
      byte[] bytes = HexFormat.of().parseHex(code.replace(" ", ""));
      System.arraycopy(bytes, 0, rom, 0, bytes.length);
      rom[0x7ffd] = (byte)0x80;
      return new C1571(rom);
   }

   private static void run(C1571 drive, int clocks) {
      for(int i = 0; i < clocks; i++) drive.tick();
   }

   @Test
   void mfmReadFollowsTheViaStepperAndSurvivesCheckpoint() {
      // Start on cylinder 17, step two half tracks, then read the first
      // Kaypro sector on cylinder 18 using the WD1770 registers at $2000.
      var d = board("a96f8d021c a9048d001c a9058d001c a9068d001c "
            + "a9128d0120 a9008d0220 a9888d0020 a200 "
            + "ad0020 2902 f0f9 ad0320 9d0003 e8 d0f0 "
            + "ad0020 2902 f0f9 ad0320 9d0004 e8 d0f0 4c4580");
      byte[] payload = new byte[512];
      for(int i = 0; i < payload.length; i++) payload[i] = (byte)(i * 13 + i / 256);
      d.mount(MfmImage.blank().withPhysical(18, 0, 0, payload));
      run(d, 210_000);
      assertEquals(38, d.halfTrack());
      assertEquals(1, d.peek(0x2000) & 1);
      for(var drive : new C1571[]{d, d.fork()}) {
         run(drive, 12_000);
         assertEquals(0, drive.peek(0x2000) & 0x7f);
         for(int i = 0; i < payload.length; i++) assertEquals(payload[i] & 255, drive.peek(0x300 + i));
         assertFalse(drive.isDirty());
      }
   }

   @Test
   void mfmWritePersistsOnlyWhenEnabledAndEjectRestoresGcr(@TempDir Path temp) throws IOException {
      // Run at 2 MHz. Write a constant to all 512 bytes using DRQ, exit on
      // BUSY clear including the write-protected error path.
      String write = "a9208d03188d0118 a96f8d021c a9048d001c "
            + "a9118d0120 a9008d0220 a9a88d0020 "
            + "ad0020 4a 900b 2901 f0f6 a95a8d0320 d0ef 4c3280";
      var drive = board(write);
      var disk = MfmImage.blank();
      drive.mount(disk);
      run(drive, 225_000);
      assertEquals(0x40, drive.peek(0x2000) & 0x7f);
      assertSame(disk, drive.mountedImage());
      assertFalse(drive.isDirty());
      Path path = temp.resolve("data.img");
      disk.create(path);
      drive.mountWritable(disk, path);
      drive.reset();
      run(drive, 225_000);
      assertEquals(0, drive.peek(0x2000) & 0x7f);
      assertTrue(drive.isDirty());
      drive.flush();
      var saved = MfmImage.load(path);
      byte[] expected = new byte[512];
      java.util.Arrays.fill(expected, (byte)0x5a);
      assertArrayEquals(expected, saved.readPhysical(17, 0, 0));
      assertArrayEquals(disk.readPhysical(17, 0, 1), saved.readPhysical(17, 0, 1));
      drive.eject();
      var gcr = D71Image.blank("TEST", "KC");
      drive.mount(gcr);
      assertSame(gcr, drive.mountedImage());
   }

   @Test
   void originalDosSelfTestSwitchesClockAndReturnsToCompatibilityMode() throws IOException {
      Path dir = C1571Roms.findDirectory();
      assumeTrue(dir != null, "Install the 1571 DOS ROM");
      var d = new C1571(C1571Roms.load(dir), 9);
      d.mount(D71Image.blank("TEST", "KC"));
      var bus = new IecBus(d);
      for(int i = 0; i < 100_000; i++) bus.tick();
      assertTrue(d.doubleSpeed());
      for(int i = 0; i < 650_000; i++) bus.tick();
      var status = new StringBuilder();
      for(int i = 0x2d5; i < 0x2fc && d.peek(i) > 0; i++) status.append((char)d.peek(i));
      assertEquals("73,CBM DOS V3.0 1571,00,00", status.toString());
      assertEquals(0x29, d.peek(0x77));
      assertEquals(0x49, d.peek(0x78));
      assertFalse(d.doubleSpeed());
      assertFalse(d.isLedOn());
      assertFalse(d.isMotorOn());
      bus.host(IecDrive.ATN);
      assertEquals(IecDrive.ATN | IecDrive.DATA, bus.asserted());
   }

   @Test
   void readsSideOneHeadersWithByteReadyHandshakeAtTwoMHz() {
      // Enable VIA2 input latching. Select the top head and fast mode on VIA1.
      var d = board("a96f8d021c a9ee8d0c1c a9018d0b1c a9248d0318 8d0118 a9448d001c "
            + "2c001c30fb 2c001c10fb a200 " // wait for both edges of SYNC
            + "2c011830fb ad011c 9510 e8e00ad0f1 f0fe"); // poll PA7, read and acknowledge on VIA2
      run(d, 28);
      assertTrue(d.doubleSpeed());
      assertEquals(1, d.side());
      var disk = D71Image.blank("TEST", "KC");
      d.mount(disk);
      run(d, 200);
      for(var drive : new C1571[]{d, d.fork()}) {
         long start = drive.getCycles();
         run(drive, 1000);
         assertEquals(start + 2000, drive.getCycles());
         byte[] header = new byte[10];
         for(int i = 0; i < 10; i++) header[i] = (byte)drive.peek(0x10 + i);
         assertEquals(new GcrCodec.Header(53, 0, 'K', 'C'), GcrCodec.decodeHeader(header, 0, disk));
      }
   }

   @Test
   void writeGateModifiesOnlyTheSelectedSide(@TempDir Path temp) throws IOException {
      byte[] payload = new byte[256];
      payload[1] = 77;
      var hex = HexFormat.of();
      var code = new StringBuilder("a96f8d021c a9ff8d031c a9248d0318 8d0118 a9448d001c "
            + "a2f0 cad0fd a9ce8d0c1c "); // open the gate after the first header
      for(byte b : hex.parseHex("ffffffffff" + hex.formatHex(GcrCodec.encodeData(payload))))
         code.append("a9").append(hex.toHexDigits(b)).append("8d011c 2c011830fb ");
      var drive = board(code + "a9ee8d0c1c a9408d001c d0fe");
      var disk = D71Image.blank("TEST", "KC");
      Path file = temp.resolve("test.d71");
      disk.create(file);
      drive.mountWritable(disk, file);
      run(drive, 12000);
      assertTrue(drive.isDirty());
      drive.flush();
      var updated = D71Image.load(file);
      assertArrayEquals(payload, updated.read(53, 0));
      assertArrayEquals(disk.read(18, 0), updated.read(18, 0));
   }

   @Test
   void ciaReceivesFastSerialDataAndContinuesAcrossFork() {
      var bus = new IecBus(board("4c0080"));
      send(bus, 0xa2, 7, 4);
      var copy = bus.fork();
      send(bus, 0xa2, 3, 0);
      send(copy, 0xaf, 3, 0);
      assertEquals(0xa2, bus.drive().peek(0x400c));
      assertEquals(0xaf, copy.drive().peek(0x400c));
      assertEquals(8, bus.drive().peek(0x400d) & 8);
   }

   private static void send(IecBus bus, int value, int first, int last) {
      for(int i = first; i >= last; i--) {
         boolean bit = ((value >>> i) & 1) != 0;
         bus.fastHost(bit, false);
         bus.tick();
         bus.fastHost(bit, true);
         bus.tick();
      }
   }

   @Test
   void requiresAnExact32KiBFirmwareImage(@TempDir Path temp) throws IOException {
      assertThrows(IOException.class, () -> C1571Roms.load(temp));
      Path file = temp.resolve("dos1571.rom");
      Files.write(file, new byte[32769]);
      assertThrows(IOException.class, () -> C1571Roms.load(temp));
      Files.write(file, new byte[32768]);
      assertEquals(32768, C1571Roms.load(temp).length);
      assertThrows(IllegalArgumentException.class, () -> new C1571(new byte[16384]));
   }
}
