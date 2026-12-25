package kickc.runtime.diskdrive.c1541;

import kickc.runtime.diskdrive.image.D64Image;
import kickc.runtime.diskdrive.image.GcrCodec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

class TestC1541Mechanism {
   private static C1541 board(String code) {
      byte[] rom = new byte[16384];
      rom[0x3ffd] = (byte)0xc0;
      byte[] program = HexFormat.of().parseHex(code.replace(" ", ""));
      System.arraycopy(program, 0, rom, 0, program.length);
      return new C1541(rom);
   }

   private static void tick(C1541 drive, int clocks) {
      for(int i = 0; i < clocks; i++) drive.tick();
   }

   /** Step from 18 to 42 with drive code, then insert media at the index. */
   private static C1541 extendedTrackBoard(String command) {
      var code = new StringBuilder("a96f8d021c a9ee8d0c1c a9018d0b1c a9048d001c ");
      for(int step = 1; step <= 48; step++)
         code.append("a90").append(4 | (step & 3)).append("8d001c ");
      var drive = board(code + "a9008d001c a9048d001c " + command);
      tick(drive, 24 + 6 * 48 + 7);
      assertEquals(42, drive.track());
      assertFalse(drive.isMotorOn());
      return drive;
   }

   @Test
   void readsAndRepairsAnExtendedSectorThroughTheWriteGate(@TempDir Path temp) throws IOException {
      int sectors = D64Image.sectorIndex(42, 16) + 1;
      byte[] bytes = new byte[sectors * 257];
      Arrays.fill(bytes, sectors * 256, bytes.length, (byte)1);
      int errors = sectors * 256 + D64Image.sectorIndex(42, 0);
      bytes[errors] = 5;
      bytes[errors + 1] = 9;
      var disk = new D64Image(bytes);
      var reader = extendedTrackBoard("2c001c30fb 2c001c10fb a200 b850fe ad011c 9510 e8e00ad0f3 f0fe");
      reader.mount(disk);
      tick(reader, 1000);
      byte[] header = new byte[GcrCodec.HEADER_LENGTH];
      for(int i = 0; i < header.length; i++) header[i] = (byte)reader.peek(0x10 + i);
      assertEquals(new GcrCodec.Header(42, 0, 0, 0), GcrCodec.decodeHeader(header, 0));

      byte[] payload = new byte[256];
      payload[1] = 42;
      var hex = HexFormat.of();
      var code = new StringBuilder("a9ff8d031c a297 cad0fd a9ce8d0c1c ");
      for(byte b : hex.parseHex("ffffffffff" + hex.formatHex(GcrCodec.encodeData(payload))))
         code.append("a9").append(hex.toHexDigits(b)).append("8d011c b850fe ");
      var writer = extendedTrackBoard(code + "a9ee8d0c1c a9008d001c f0fe");
      Path file = temp.resolve("extended.d64");
      disk.create(file);
      writer.mountWritable(disk, file);
      tick(writer, 11_500);
      writer.flush();
      var saved = D64Image.load(file);
      assertArrayEquals(payload, saved.read(42, 0));
      assertEquals(1, saved.errorCode(42, 0));
      assertEquals(9, saved.errorCode(42, 1));
   }

   /** Send one sector through VIA2, waiting for the SO edge after each byte. */
   private static C1541 writingBoard(byte[] gcr) {
      StringBuilder program = new StringBuilder(
            "a96f8d021c a9ff8d031c a9448d001c " + // output PA, motor on, zone 2
            "a278 cad0fd a9ce8d0c1c ");          // wait for 18/0 header gap, select write
      for(byte b : HexFormat.of().parseHex("ffffffffff" + HexFormat.of().formatHex(gcr)))
         program.append("a9").append(HexFormat.of().toHexDigits(b)).append("8d011c b850fe ");
      program.append("a9ee8d0c1c a9408d001c d0fe");
      return board(program.toString());
   }

   @Test
   void fullRevolutionIsCommittedOnlyWhenWriteGateCloses(@TempDir Path temp) throws IOException {
      var old = D64Image.blank("OLD", "AB");
      var formatted = D64Image.blank("NEW", "CD");
      var track = GcrCodec.encodeTrack(formatted, 18);
      // Copy 28 pages from $C400 through PA. Each byte waits for BYTE READY.
      var code = new StringBuilder("a96f8d021c a9ff8d031c a9448d001c a9ce8d0c1c a000 ");
      var hex = HexFormat.of();
      for(int page = 0xc4; page < 0xc4 + 28; page++)
         code.append("b900").append(hex.toHexDigits((byte)page)).append("8d011c b850fe c8d0f4 ");
      code.append("a9ee8d0c1c a9408d001c d0fe");
      String program = code.toString().replace(" ", "");
      var drive = board(program + "00".repeat(1024 - program.length() / 2)
            + "55".repeat(28 * 256 - track.length) + hex.formatHex(track));
      Path file = temp.resolve("format.d64");
      old.create(file);
      drive.mountWritable(old, file);
      tick(drive, 100_000);
      assertFalse(drive.isDirty());
      var copy = drive.fork();
      drive.eject();
      assertTrue(old.matches(file));
      tick(copy, 110_000);
      assertTrue(copy.isDirty());
      assertArrayEquals(formatted.read(18, 0), copy.image().read(18, 0));
      copy.flush();
      assertTrue(formatted.matches(file));
   }

   @Test
   void completeWriteIsolatedAcrossCheckpointsAndFlushConflicts(@TempDir Path temp) throws IOException {
      var disk = D64Image.blank("FIRST", "01");
      Path file = temp.resolve("write.d64");
      disk.create(file);
      byte[] payload = disk.read(18, 0);
      payload[0x90] = 'Z';
      var drive = writingBoard(GcrCodec.encodeData(payload));
      drive.mountWritable(disk, file);
      assertFalse(drive.isWriteProtected());
      tick(drive, 4_000); // partway through the block
      var copy = drive.fork();
      assertFalse(drive.isDirty());
      tick(copy, 6_000);
      assertTrue(copy.isDirty());
      assertArrayEquals(payload, copy.image().read(18, 0));
      assertSame(disk, drive.image());
      assertTrue(disk.matches(file));
      assertThrows(IllegalStateException.class, copy::eject);
      copy.flush();
      assertTrue(copy.image().matches(file));
      assertFalse(copy.isDirty());
      tick(drive, 6_000);
      assertArrayEquals(payload, drive.image().read(18, 0));
      var other = D64Image.blank("EXTERNAL", "02");
      other.save(file);
      assertThrows(IOException.class, drive::flush);
      assertTrue(other.matches(file));
      assertTrue(drive.isDirty());
      assertThrows(IOException.class, () -> drive.saveAs(file));
      Path recovered = temp.resolve("recovered.d64");
      drive.saveAs(recovered);
      assertTrue(drive.image().matches(recovered));
      assertTrue(other.matches(file));
      assertFalse(drive.isDirty());
   }

   @Test
   void protectedAndInvalidWritesLeaveMediaIntact(@TempDir Path temp) throws IOException {
      var disk = D64Image.blank("TEST", "03");
      byte[] gcr = GcrCodec.encodeData(new byte[256]);
      var protectedDrive = writingBoard(gcr);
      protectedDrive.mount(disk);
      tick(protectedDrive, 10_000);
      assertTrue(protectedDrive.isWriteProtected());
      assertSame(disk, protectedDrive.image());
      gcr[50] = 0;
      var drive = writingBoard(gcr);
      Path file = temp.resolve("test.d64");
      disk.create(file);
      drive.mountWritable(disk, file);
      tick(drive, 10_000);
      assertFalse(drive.isDirty());
      assertSame(disk, drive.image());
   }

   @Test
   void readsFirstGcrHeaderByteThroughSyncOverflowAndLatchedPortA() {
      var drive = board(
            "a96f8d021c a9ee8d0c1c a9018d0b1c " + // DDRB, read mode with SO enabled, latch PA on CA1
            "a9448d001c " +                       // motor on, density 2
            "2c001c30fb 2c001c10fb " +            // wait for low SYNC then high
            "b8 50fe ad011c 8512 " +              // CLV / BVC * / LDA $1c01 / STA $12
            "a9408d001c 4c2bc0");                 // motor off, wait
      tick(drive, 18);
      assertFalse(drive.isMotorOn());
      var image = new D64Image(new byte[D64Image.SIZE]);
      drive.mount(image);
      assertEquals(0x80, drive.peek(0x1c00) & 0x90); // write protected, no sync yet
      tick(drive, 6 + 80);
      assertTrue(drive.isMotorOn());
      assertEquals(0, drive.peek(0x1c00) & 0x80);
      var copy = drive.fork();
      drive.eject();
      assertNull(drive.image());
      assertEquals(0x90, drive.peek(0x1c00) & 0x90);
      assertSame(image, copy.image());
      tick(copy, 100);
      assertEquals(0x52, copy.peek(0x12)); // GCR encoding of a header identifier ($08)
      tick(copy, 30);
      assertFalse(copy.isMotorOn());
      assertEquals(0x80, copy.peek(0x1c00) & 0x80);
      assertEquals(0, drive.peek(0x12));
      copy.reset();
      assertSame(image, copy.image());
   }

   @Test
   void writableDiskAfterEjectionSignalsMediaChange(@TempDir Path temp) throws IOException {
      var drive = board("4c00c0");
      var image = D64Image.blank("TEST", "KC");
      Path file = temp.resolve("test.d64");
      image.create(file);
      drive.mountWritable(image, file);
      assertEquals(0x10, drive.peek(0x1c00) & 0x10);
      drive.eject();
      var copy = drive.fork();
      copy.mountWritable(image, file);
      assertEquals(0, copy.peek(0x1c00) & 0x10);
      tick(copy, 50_000);
      assertEquals(0x10, copy.peek(0x1c00) & 0x10);
   }

   @Test
   void swappingReadOnlyDisksSignalsMediaChangeAcrossCheckpoints() {
      var drive = board("4c00c0");
      drive.mount(new D64Image(new byte[D64Image.SIZE]));
      assertEquals(0, drive.peek(0x1c00) & 0x10);
      drive.mount(new D64Image(new byte[D64Image.SIZE]));
      tick(drive, 10_000);
      var saved = drive.fork();
      assertEquals(0x10, saved.peek(0x1c00) & 0x10);
      tick(saved, 40_000);
      assertEquals(0, saved.peek(0x1c00) & 0x10);
      assertEquals(0x10, drive.peek(0x1c00) & 0x10);
   }

   @Test
   void enablingStepperOutputsAtPowerOnDoesNotMoveTheHead() {
      var drive = board(
            "ad001c 29f7 8d001c " + // DOS $EB25 copies the pulled-up phases to ORB
            "a96f8d021c " +         // DDRB now drives phase 3 with the motor on
            "a9608d001c 4c12c0");   // switch to phase 0 with motor off
      tick(drive, 25);
      assertEquals(18, drive.track());
      assertFalse(drive.isMotorOn());
   }

   @Test
   void stepsInHalfTracksAndKeepsTheHeadPositionOnInsertion() {
      var drive = board(
            "a96f8d021c a9448d001c " + // motor on, initial phase 0
            "a9458d001c a9468d001c " + // two steps in
            "a9458d001c a9448d001c " + // two steps out
            "4c1ec0");
      tick(drive, 19);
      assertEquals(18, drive.track());
      tick(drive, 6);
      assertEquals(19, drive.track());
      drive.mount(new D64Image(new byte[D64Image.SIZE]));
      assertEquals(19, drive.track());
      tick(drive, 12);
      assertEquals(18, drive.track());
   }
}
