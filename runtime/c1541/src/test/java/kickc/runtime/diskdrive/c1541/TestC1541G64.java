package kickc.runtime.diskdrive.c1541;

import kickc.runtime.diskdrive.image.D64Image;
import kickc.runtime.diskdrive.image.DiskImage;
import kickc.runtime.diskdrive.image.G64Image;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

class TestC1541G64 {
   /** One recorded track, with an optional speed map directly after the data. */
   private static byte[] image(int halfTrack, String hex, int zone, int... speeds) {
      byte[] raw = HexFormat.of().parseHex(hex);
      int offset = 12 + 84 * 8;
      var file = ByteBuffer.allocate(offset + 2 + raw.length + speeds.length).order(ByteOrder.LITTLE_ENDIAN);
      file.put("GCR-1541".getBytes(StandardCharsets.US_ASCII)).put((byte)0).put((byte)84).putShort((short)raw.length);
      int slot = 12 + 4 * (halfTrack - 2);
      file.putInt(slot, offset);
      file.putInt(slot + 84 * 4, speeds.length == 0 ? zone : offset + 2 + raw.length);
      file.position(offset).putShort((short)raw.length).put(raw);
      for(int speed : speeds) file.put((byte)speed);
      return file.array();
   }

   @Test
   void firmwareCanDistinguishAProtectionPatternByChangingTheReadDensity() {
      // Repeating 100 at zone 0. With the fastest divider an extra zero
      // fits between transitions. Do not repair or re-encode this pattern.
      var disk = new G64Image(image(36, "924924", 0));
      for(int zone : new int[]{0, 3}) {
         String motor = zone == 0 ? "04" : "64";
         var drive = board("a96f8d021ca9ee8d0c1ca9018d0b1ca9" + motor + "8d001c"
               + "b850fead011c8512d0fe");
         for(int i = 0; i < 18; i++) drive.tick();
         drive.mount(disk);
         for(int i = 0; i < 96; i++) drive.tick();
         assertEquals(zone == 0 ? 0x92 : 0x88, drive.peek(0x12));
      }
   }

   private static C1541 board(String hex) {
      byte[] rom = new byte[16384];
      rom[0x3ffd] = (byte)0xc0;
      byte[] program = HexFormat.of().parseHex(hex.replace(" ", ""));
      System.arraycopy(program, 0, rom, 0, program.length);
      return new C1541(rom);
   }

   /** Send deliberately invalid GCR through the actual VIA write latch. */
   private static C1541 writer(boolean step) {
      var drive = board("a96f8d021c a9ff8d031c a9ee8d0c1c " + // DDRB, DDRA, read mode
            "a9048d001c " + (step ? "a9058d001c " : "") +     // motor, optional half-step
            "a9ce8d0c1c a9ff8d011c b850fe a9008d011c b850fe " + // gate on, $FF, $00
            "a9ee8d0c1c d0fe");
      for(int i = 0; i < 18; i++) drive.tick();
      assertFalse(drive.isMotorOn());
      return drive;
   }

   @Test
   void rawWritesPreserveBoundaryBitsAndCheckpointIsolation(@TempDir Path temp) throws IOException {
      var disk = new G64Image(image(36, "a55af3cc", 0));
      Path file = temp.resolve("custom.g64");
      disk.create(file);
      var drive = writer(false);
      drive.mountWritable(disk, file);
      assertEquals(0x10, drive.peek(0x1c00) & 0x10);
      for(int i = 0; i < 52; i++) drive.tick();
      var saved = drive.fork(); // between the two BYTE READY pulses
      assertTrue(drive.isDirty());
      assertThrows(IllegalStateException.class, drive::eject);
      for(int i = 0; i < 35; i++) drive.tick();
      // Six clocks at zone 0 have already passed two bits of the first byte.
      assertArrayEquals(HexFormat.of().parseHex("bfc033cc"),
            ((G64Image)drive.mountedImage()).track(36).bytes());
      assertTrue(drive.isDirty());
      assertSame(disk, saved.mountedImage());
      assertTrue(disk.matches(file));
      assertThrows(IllegalStateException.class, drive::eject);
      drive.flush();
      assertTrue(drive.mountedImage().matches(file));
      assertFalse(drive.isDirty());

      for(int i = 0; i < 35; i++) saved.tick();
      assertThrows(IOException.class, saved::flush);
      assertTrue(saved.isDirty());
      assertThrows(IOException.class, () -> saved.saveAs(file));
      Path recovered = temp.resolve("recovered.g64");
      saved.saveAs(recovered);
      assertTrue(drive.mountedImage().matches(recovered));
      assertFalse(saved.isDirty());
      assertThrows(IOException.class, () -> drive.mountWritable(disk, file));
   }

   @Test
   void flushingWithGateOpenPreservesTheNextWritePosition(@TempDir Path temp) throws IOException {
      var disk = new G64Image(image(36, "a55af3cc", 0));
      Path file = temp.resolve("active.g64");
      disk.create(file);
      var drive = writer(false);
      drive.mountWritable(disk, file);
      for(int i = 0; i < 52; i++) drive.tick();
      drive.flush();
      assertFalse(drive.isDirty());
      assertArrayEquals(HexFormat.of().parseHex("bfdaf3cc"), G64Image.load(file).track(36).bytes());
      for(int i = 0; i < 35; i++) drive.tick();
      assertTrue(drive.isDirty());
      drive.flush();
      assertArrayEquals(HexFormat.of().parseHex("bfc033cc"), G64Image.load(file).track(36).bytes());
   }

   @Test
   void rawWriteWrapsAtTheIndexAndRespectsWriteProtect(@TempDir Path temp) throws IOException {
      var disk = new G64Image(image(36, "a55a", 0));
      var file = temp.resolve("wrap.g64");
      disk.create(file);
      var protectedDrive = writer(false);
      protectedDrive.mount(disk);
      var drive = writer(false);
      drive.mountWritable(disk, file);
      for(int i = 0; i < 87; i++) {
         protectedDrive.tick();
         drive.tick();
      }
      assertSame(disk, protectedDrive.mountedImage());
      assertFalse(protectedDrive.isDirty());
      drive.flush();
      assertArrayEquals(HexFormat.of().parseHex("3fc0"), G64Image.load(file).track(36).bytes());
   }

   @Test
   void firstWriteToAnEmptyHalfTrackUsesSelectedDensity(@TempDir Path temp) throws IOException {
      var disk = new G64Image(image(36, "55".repeat(6250), 0));
      var file = temp.resolve("half.g64");
      disk.create(file);
      var drive = writer(true);
      drive.mountWritable(disk, file);
      for(int i = 0; i < 93; i++) drive.tick();
      assertEquals(37, drive.halfTrack());
      drive.flush();
      var updated = G64Image.load(file);
      assertArrayEquals(disk.track(36).bytes(), updated.track(36).bytes());
      assertNull(disk.track(37));
      assertEquals(6250, updated.track(37).length());
      assertEquals(0, updated.track(37).speedZone(0));
      assertEquals(0x1f, updated.track(37).byteAt(0));
      assertEquals(0xe0, updated.track(37).byteAt(1));
   }

   @Test
   void unlatchedViaReadsFollowTheShifterWhileTheInputLatchKeepsTheLastByte() {
      for(boolean latch : new boolean[]{true, false}) {
         // DDRB, PCR, ACR, motor on at zone 0. No CPU access acknowledges CA1.
         var drive = board("a96f8d021ca9ee8d0c1ca9" + (latch ? "01" : "00")
               + "8d0b1ca9048d001cd0fe");
         for(int i = 0; i < 18; i++) drive.tick();
         drive.mount(new G64Image(image(36, "a55a", 0)));
         for(int i = 0; i < 6 + 31; i++) drive.tick();
         assertEquals(0, drive.peek(0x1c0d) & 2);
         var copy = drive.fork();
         for(var board : new C1541[]{drive, copy}) {
            board.tick();
            assertEquals(2, board.peek(0x1c0d) & 2);
            assertEquals(0xa5, board.peek(0x1c01));
            for(int i = 0; i < 4; i++) board.tick();
            assertEquals(latch ? 0xa5 : 0x4a, board.peek(0x1c0f));
         }
      }
   }

   @Test
   void overflowDuringBranchOperandReadIsVisibleToTheNextBranch() {
      // 30 clocks after motor start, fetch BVC. BYTE READY falls on the
      // displacement read at clock 32. BVC should still branch, then BVS.
      var drive = board("a96f8d021ca9ee8d0c1ca9018d0b1ca9048d001c"
            + "b8" + "ea".repeat(14) + "5002d0fe7002d0fea9428512d0fe");
      for(int i = 0; i < 18; i++) drive.tick();
      drive.mount(new G64Image(image(36, "a55a", 0)));
      for(int i = 0; i < 6 + 31; i++) drive.tick();
      for(var board : new C1541[]{drive, drive.fork()}) {
         for(int i = 0; i < 18; i++) board.tick();
         assertEquals(0x42, board.peek(0x12));
      }
   }

   @Test
   void steppingBetweenAlignedTracksKeepsTheBitClockAndPartialByte() {
      byte[] bytes = image(36, "a553de55", 0);
      var file = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
      int slot = 12 + 4 * (36 - 2);
      file.putInt(slot + 4, file.getInt(slot)); // 18.0 and 18.5 share one recording
      var disk = new G64Image(bytes);

      // Start the motor, step after six clocks, then latch the first byte on SO.
      var drive = board("a96f8d021ca9ee8d0c1ca9018d0b1ca9448d001c"
            + "a9458d001cb850fead011c8512d0fe");
      // Insert with the motor stopped, after the VIA has driven PB2 low.
      for(int i = 0; i < 18; i++) drive.tick();
      assertFalse(drive.isMotorOn());
      drive.mount(disk);
      for(int i = 0; i < 120; i++) drive.tick();
      assertEquals(37, drive.halfTrack());
      assertEquals(0xa5, drive.peek(0x12));
   }

   @Test
   void driveFirmwareReadsNonstandardSyncAcrossIndexOnHalfAndExtendedTracks() {
      for(int target : new int[]{36, 37, 80, 85}) {
         // Neither a sector nor a byte-aligned SYNC. The last 7 and first 5
         // bits form a single sync mark. The next eight bits are $4D.
         var disk = new G64Image(image(target, "fa6aaaaaaaaaaa7f", 2));
         var code = new StringBuilder("a96f8d021c a9ee8d0c1c a9018d0b1c a9448d001c ");
         var hex = HexFormat.of();
         for(int step = 1; step <= target - 36; step++)
            code.append("a9").append(hex.toHexDigits((byte)(0x44 | (step & 3)))).append("8d001c ");
         // Wait for SYNC, then the 6502 SO input. Read the byte latched by VIA2.
         code.append("2c001c30fb 2c001c10fb b850fe ad011c8512 d0fe");
         var drive = board(code.toString());
         drive.mount(disk);
         for(int i = 0; i < 32 + 6 * (target - 36); i++) drive.tick();
         assertEquals(target, drive.halfTrack());
         var copy = drive.fork();
         drive.eject();
         assertFalse(drive.hasDisk());
         assertSame(disk, copy.mountedImage());
         assertTrue(copy.isWriteProtected());
         assertEquals(0, copy.peek(0x1c00) & 0x10);
         for(int i = 0; i < 600; i++) copy.tick();
         assertEquals(0x4d, copy.peek(0x12), "Half-track " + target);
         assertFalse(copy.isDirty());
      }
   }

   @Test
   void recognizesG64BySignatureAndRejectsBrokenG64WithoutFallingBackToD64(@TempDir Path temp) throws IOException {
      Path raw = Files.write(temp.resolve("image"), image(2, "55", 3));
      assertInstanceOf(G64Image.class, DiskImage.load(raw));
      Path broken = Files.write(temp.resolve("broken.G64"), new byte[D64Image.SIZE]);
      assertThrows(IOException.class, () -> DiskImage.load(broken));
      Path disk = Files.write(temp.resolve("disk"), new byte[D64Image.SIZE]);
      assertInstanceOf(D64Image.class, DiskImage.load(disk));
   }
}
