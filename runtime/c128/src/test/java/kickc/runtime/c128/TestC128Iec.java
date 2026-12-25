package kickc.runtime.c128;

import kickc.runtime.diskdrive.c1541.C1541;
import kickc.runtime.diskdrive.c1541.C1541Roms;
import kickc.runtime.diskdrive.image.D64Image;
import kickc.runtime.diskdrive.image.DiskImage;
import kickc.runtime.diskdrive.image.G64Image;
import kickc.runtime.diskdrive.image.GcrCodec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HexFormat;

import static kickc.runtime.InProcess6502Runtime.StopReason.CYCLE_BUDGET;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestC128Iec {
   private static InProcessC128Runtime stockMachine() throws IOException {
      Path dir = Files.isDirectory(Path.of("roms")) ? Path.of("roms") : Path.of("runtime", "c128", "roms");
      Path driveDir = C1541Roms.findDirectory();
      assumeTrue(driveDir != null && Files.isRegularFile(dir.resolve("kernal-318020-05.bin")),
            "Install the C128 and 1541 ROM sets");
      var machine = new InProcessC128Runtime(C128Roms.load(dir));
      var drive = new C1541(C1541Roms.load(driveDir));
      machine.attachDrive(drive);
      return machine;
   }

   @Test
   void uploadsFastloaderAndExecutesProgramFromD64() throws IOException {
      var machine = stockMachine();
      // LDA #$28 / STA $2600 / RTS. Only the disk contains this code.
      byte[] payload = Arrays.copyOf(HexFormat.of().parseHex("a9288d002660ea"), 256);
      var disk = D64Image.blank("TEST", "KC").withSector(18, 3, payload);
      machine.drive8().mount(disk);
      machine.powerOn();
      // The same 6502 fixture runs on both computers. It uploads via M-W/M-E,
      // reads the disk on SO, then sends two bits every 24 drive clocks.
      Path runtime = Files.isDirectory(Path.of("../c1541")) ? Path.of("..") : Path.of("runtime");
      machine.autostart(Files.readAllBytes(runtime.resolve("c1541/src/test/resources/fastloader.prg")), 0x2000);
      assertEquals(CYCLE_BUDGET, machine.runFrames(200).stopReason());
      byte[] ram = machine.getMemory();
      assertEquals(new GcrCodec.Header(18, 3, 'K', 'C'), GcrCodec.decodeHeader(ram, 0x2400));
      assertArrayEquals(Arrays.copyOf(GcrCodec.encodeData(payload), 10), Arrays.copyOfRange(ram, 0x240a, 0x2414));
      assertArrayEquals(Arrays.copyOf(payload, 7), Arrays.copyOfRange(ram, 0x2501, 0x2508));
      assertEquals(0x28, ram[0x2600] & 255, "The transferred program did not run");
   }

   @Test
   void basicFormatsAllDensityZonesThroughTheCommandChannel(@TempDir Path temp) throws IOException {
      var machine = stockMachine();
      var drive = machine.drive8();
      Path file = temp.resolve("format.d64");
      var old = D64Image.blank("OLD", "ZZ");
      byte[] used = new byte[D64Image.SECTOR_SIZE];
      Arrays.fill(used, (byte)0xa5);
      int[] tracks = {1, 24, 30, 35};
      for(int track : tracks) old = old.withSector(track, 0, used);
      old.withSector(18, 1, used).save(file);
      drive.mountWritable(D64Image.load(file), file);
      machine.powerOn();
      machine.autostart(HexFormat.of().parseHex(
            "011c3a1c0a00" +                 // 10
            "9f31352c382c31352c224e303a4e45572c4b43223a" + // OPEN15,8,15,"N0:NEW,KC":
            "8431352c45242c4d242c54242c53243a" + // INPUT#15,E$,M$,T$,S$:
            "a031353a9945243b2220444f4e4522" +   // CLOSE15:PRINT E$;" DONE"
            "000000"), null);
      String screen = "";
      for(int frames = 0; frames < 5000 && !screen.contains(" done"); frames += 50) {
         assertEquals(CYCLE_BUDGET, machine.runFrames(50).stopReason());
         screen = String.join("\n", machine.screenRows(false));
      }
      assertTrue(screen.contains("00 done"), screen);
      drive.flush();
      var disk = D64Image.load(file);
      var expected = D64Image.blank("NEW", "KC");
      // Compare the allocation map, name, disk ID and DOS version, ignoring unused BAM bytes.
      assertArrayEquals(Arrays.copyOf(expected.read(18, 0), 0xa7), Arrays.copyOf(disk.read(18, 0), 0xa7));
      assertArrayEquals(expected.read(18, 1), disk.read(18, 1));
      // DOS 2.6 at $FC86 fills offsets 1 through 255, leaving byte zero unspecified.
      byte[] fill = new byte[255];
      Arrays.fill(fill, (byte)1);
      for(int track : tracks)
         assertArrayEquals(fill, Arrays.copyOfRange(disk.read(track, 0), 1, 256), "Track " + track);
   }

   @Test
   void basicSevenSavesAndLoadsOnAnotherDrive(@TempDir Path temp) throws IOException {
      Path file = temp.resolve("basic.d64");
      D64Image.blank("BASIC", "28").save(file);
      assertSaveAndReload(file);
   }

   @Test
   void basicSevenSavesToG64AcrossTrackWrap(@TempDir Path temp) throws IOException {
      Path file = temp.resolve("basic.g64");
      wrappedDirectoryG64(D64Image.blank("BASIC", "28")).save(file);
      byte[] before = Files.readAllBytes(file);
      assertSaveAndReload(file);

      // The boot track, all offset tables and the directory track's variable
      // speed map must survive a write that straddles the end of the track.
      byte[] after = Files.readAllBytes(file);
      var header = ByteBuffer.wrap(before).order(ByteOrder.LITTLE_ENDIAN);
      int programTrack = header.getInt(12 + 8 * (17 - 1));
      int speedMap = header.getInt(12 + 4 * (before[9] & 255) + 8 * (18 - 1));
      assertArrayEquals(Arrays.copyOf(before, programTrack), Arrays.copyOf(after, programTrack));
      assertArrayEquals(Arrays.copyOfRange(before, speedMap, before.length), Arrays.copyOfRange(after, speedMap, after.length));
   }

   private static void assertSaveAndReload(Path file) throws IOException {
      var writer = stockMachine();
      var drive = writer.drive8();
      drive.mountWritable(DiskImage.load(file), file);
      writer.powerOn();
      var hex = HexFormat.of();
      byte[] program = hex.parseHex("011c121c0a009922524f554e445452495022000000"); // 10 PRINT"ROUNDTRIP"
      writer.autostart(program, null);
      // Replace the queued RUN with a direct-mode SAVE, interpreted by BASIC 7.
      byte[] save = "SAVE\"A\",8\r".getBytes(StandardCharsets.US_ASCII);
      System.arraycopy(save, 0, writer.getMemory(), 0x34a, save.length);
      writer.getMemory()[0xd0] = (byte)save.length;
      assertEquals(CYCLE_BUDGET, writer.runFrames(350).stopReason());
      assertTrue(drive.isDirty(), () -> String.join("\n", writer.screenRows(false)));
      drive.flush();
      assertFalse(drive.isDirty());

      var reader = stockMachine();
      reader.drive8().mount(DiskImage.load(file));
      reader.powerOn();
      reader.autostart(hex.parseHex("011c0c1c0a00932241222c38000000"), null); // 10 LOAD"A",8
      assertEquals(CYCLE_BUDGET, reader.runFrames(250).stopReason());
      String screen = String.join("\n", reader.screenRows(false));
      assertTrue(screen.contains("roundtrip"), screen);
      assertArrayEquals(Arrays.copyOfRange(program, 2, program.length),
            Arrays.copyOfRange(reader.getMemory(), 0x1c01, 0x1c01 + program.length - 2));
   }

   @Test
   void basicSevenListsMountedDirectoryAfterBootProbe() throws IOException {
      assertListsHello(helloDisk());
   }

   @Test
   void basicSevenListsAllFourIecDevicesInOrder() throws IOException {
      var machine = stockMachine();
      byte[] rom = C1541Roms.load(C1541Roms.findDirectory());
      for(int device = 9; device <= 11; device++) machine.attachDrive(new C1541(rom, device));
      machine.drive(8).mount(D64Image.blank("FIRST", "08"));
      machine.drive(9).mount(wrappedDirectoryG64(D64Image.blank("SECOND", "09")));
      machine.drive(10).mount(D64Image.blank("THIRD", "10"));
      machine.drive(11).mount(D64Image.blank("FOURTH", "11"));
      machine.powerOn();
      // 10 DIRECTORY U8:DIRECTORY U9:DIRECTORY U10:DIRECTORY U11
      machine.autostart(HexFormat.of().parseHex("011c171c0a00ee55383aee55393aee5531303aee553131000000"), null);
      assertEquals(CYCLE_BUDGET, machine.runFrames(400).stopReason());
      String screen = String.join("\n", machine.screenRows(false));
      int previous = -1;
      for(String name : new String[]{"first", "second", "third", "fourth"}) {
         int row = screen.indexOf("\"" + name + " ");
         assertTrue(row > previous, screen);
         previous = row;
      }
      assertFalse(screen.contains("error"), screen);
   }

   @Test
   void basicSevenListsG64DirectoryAcrossTrackWrap() throws IOException {
      assertListsHello(wrappedDirectoryG64(helloDisk()));
   }

   private static G64Image wrappedDirectoryG64(D64Image source) {
      byte[] boot = GcrCodec.encodeTrack(source, 1);
      byte[] program = GcrCodec.encodeTrack(source, 17);
      byte[] directory = GcrCodec.encodeTrack(source, 18);
      int slots = 84;
      int programSlot = 2 * (17 - 1);
      int directorySlot = 2 * (18 - 1);
      int mapSize = (directory.length + 3) / 4;
      var file = ByteBuffer.allocate(12 + slots * 8 + 6 + boot.length + program.length + directory.length + mapSize)
            .order(ByteOrder.LITTLE_ENDIAN);
      file.put("GCR-1541".getBytes(StandardCharsets.US_ASCII)).put((byte)0).put((byte)slots).putShort((short)boot.length);
      file.position(12 + slots * 8);
      file.putInt(12, file.position());
      file.putInt(12 + slots * 4, GcrCodec.speedZone(1));
      file.putShort((short)boot.length).put(boot);
      file.putInt(12 + programSlot * 4, file.position());
      file.putInt(12 + (slots + programSlot) * 4, GcrCodec.speedZone(17));
      file.putShort((short)program.length).put(program);
      file.putInt(12 + directorySlot * 4, file.position());
      // Split sector 18/1 inside its GCR payload across the end and start of the track.
      int split = GcrCodec.dataOffset(18, 1) + GcrCodec.DATA_LENGTH / 2;
      file.putShort((short)directory.length).put(directory, split, directory.length - split).put(directory, 0, split);
      file.putInt(12 + (slots + directorySlot) * 4, file.position());
      // Zone 2 with a short zone 3 interval away from the directory and BAM.
      for(int i = 0; i < mapSize; i++) file.put((byte)(i == 155 ? 0xae : 0xaa));
      return new G64Image(file.array());
   }

   private static D64Image helloDisk() {
      byte[] bytes = new byte[D64Image.SIZE];
      int bam = D64Image.sectorIndex(18, 0) * 256;
      bytes[bam] = 18;
      bytes[bam + 1] = 1;
      bytes[bam + 2] = 'A';
      Arrays.fill(bytes, bam + 144, bam + 171, (byte)0xa0);
      bytes[bam + 144] = 'X';
      bytes[bam + 162] = 'K';
      bytes[bam + 163] = 'C';
      bytes[bam + 165] = '2';
      bytes[bam + 166] = 'A';
      // One closed PRG named HELLO in the last directory sector.
      int dir = bam + 256;
      byte[] entry = HexFormat.of().parseHex("00ff82110048454c4c4f");
      System.arraycopy(entry, 0, bytes, dir, entry.length);
      Arrays.fill(bytes, dir + entry.length, dir + 21, (byte)0xa0);
      bytes[dir + 30] = 1;
      return new D64Image(bytes);
   }

   private static void assertListsHello(DiskImage image) throws IOException {
      var machine = stockMachine();
      machine.drive8().mount(image);
      machine.powerOn();
      machine.autostart(HexFormat.of().parseHex("011c071c0a00ee000000"), null); // 10 DIRECTORY
      assertEquals(CYCLE_BUDGET, machine.runFrames(200).stopReason());
      String screen = String.join("\n", machine.screenRows(false));
      assertTrue(screen.contains("\"x ") && screen.contains("kc 2a"), screen);
      assertTrue(screen.contains("\"hello\"") && screen.contains("blocks free."), screen);
   }

   @Test
   void basicSevenReadsDrivePowerOnStatus() throws IOException {
      var machine = stockMachine();
      var drive = machine.drive8();
      machine.powerOn();
      // Tokenized BASIC program. The computer's KERNAL handles all serial transfers.
      machine.autostart(HexFormat.of().parseHex(
            "011c3b1c0a00" +                   // 10
            "9f31352c382c31353a" +           // OPEN15,8,15:
            "8431352c45242c4d242c54242c53243a" + // INPUT#15,E$,M$,T$,S$:
            "a031353a" +                     // CLOSE15:
            "9945243b222c223b4d243b222c223b54243b222c223b5324" + // PRINT E$;",";M$;",";T$;",";S$
            "000000"), null);
      var result = machine.runFrames(50);
      assertEquals(CYCLE_BUDGET, result.stopReason(), result.detail());
      String screen = String.join("\n", machine.screenRows(false));
      assertTrue(screen.contains("73,cbm dos v2.6 1541,00,00"),
            () -> "C128 PC=$%04X CIA2=$%02X, 1541 PC=$%04X VIA1=$%02X%n%s".formatted(
                  machine.getProgramCounter(), machine.cia2().peek(0), drive.getProgramCounter(), drive.peek(0x1800), screen));
   }
}
