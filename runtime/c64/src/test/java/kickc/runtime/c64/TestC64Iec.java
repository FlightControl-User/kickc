package kickc.runtime.c64;

import kickc.runtime.C64MemoryMap;
import kickc.runtime.diskdrive.c1541.C1541;
import kickc.runtime.diskdrive.c1541.C1541Roms;
import kickc.runtime.diskdrive.image.D64Image;
import kickc.runtime.diskdrive.image.DiskImage;
import kickc.runtime.diskdrive.image.G64Image;
import kickc.runtime.diskdrive.image.GcrCodec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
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

class TestC64Iec {
   private static InProcessC64Runtime stockMachine() throws IOException {
      Path dir = Files.isDirectory(Path.of("roms")) ? Path.of("roms") : Path.of("runtime", "c64", "roms");
      Path driveDir = C1541Roms.findDirectory();
      assumeTrue(driveDir != null && Files.isRegularFile(dir.resolve("kernal-901227-03.bin")),
            "Install the C64 and 1541 ROM sets");
      var machine = new InProcessC64Runtime(C64Roms.load(dir));
      var drive = new C1541(C1541Roms.load(driveDir));
      machine.attachDrive(drive);
      return machine;
   }

   @Test
   void krillLoaderReadsTheSpriteFromTheExampleDisk() throws IOException {
      String path = System.getProperty("kickc.c64.krill", System.getenv("C64_KRILL_DISK"));
      assumeTrue(path != null, "Set C64_KRILL_DISK to the krillload.d64 built by the compiler example");
      var machine = stockMachine();
      var disk = D64Image.load(Path.of(path));
      machine.drive8().mount(disk);
      // Only inject the first PRG. The loader installs code in drive RAM and
      // uses CIA2 DDRA to transfer the second PRG from disk into $2040.
      machine.autostart(krillFile(disk, 0), null);
      byte[] sprite = krillFile(disk, 1);
      assertEquals(0x2040, ByteBuffer.wrap(sprite).order(ByteOrder.LITTLE_ENDIAN).getShort());
      assertEquals(CYCLE_BUDGET, machine.runFrames(200).stopReason());
      byte[] ram = machine.getMemory();
      assertArrayEquals(Arrays.copyOfRange(sprite, 2, sprite.length),
            Arrays.copyOfRange(ram, 0x2040, 0x2040 + sprite.length - 2));
      assertEquals(0x81, ram[0x07f8] & 255);
      assertEquals(1, machine.peek(0xd015));
   }

   private static byte[] krillFile(D64Image disk, int entry) {
      byte[] directory = disk.read(18, 1);
      int track = directory[3 + 32 * entry] & 255, sector = directory[4 + 32 * entry] & 255;
      var prg = new ByteArrayOutputStream();
      while(track != 0) {
         assertTrue(prg.size() < 65536, "Invalid PRG chain");
         byte[] block = disk.read(track, sector);
         track = block[0] & 255;
         sector = block[1] & 255;
         prg.write(block, 2, track == 0 ? sector - 1 : 254);
      }
      return prg.toByteArray();
   }

   @Test
   void uploadsFastloaderAndExecutesProgramFromG64() throws IOException {
      var machine = stockMachine();
      // LDA #$64 / STA $2600 / RTS. Only the disk contains this code.
      byte[] payload = Arrays.copyOf(HexFormat.of().parseHex("a9648d002660ea"), 256);
      var disk = D64Image.blank("TEST", "KC").withSector(18, 3, payload);
      machine.drive8().mount(helloG64(disk));
      // The same 6502 fixture runs on both computers. It uploads via M-W/M-E,
      // reads the disk on SO, then sends two bits every 24 drive clocks.
      Path runtime = Files.isDirectory(Path.of("../c1541")) ? Path.of("..") : Path.of("runtime");
      machine.autostart(Files.readAllBytes(runtime.resolve("c1541/src/test/resources/fastloader.prg")), 0x2000);
      assertEquals(CYCLE_BUDGET, machine.runFrames(200).stopReason());
      byte[] ram = machine.getMemory();
      assertEquals(new GcrCodec.Header(18, 3, 'K', 'C'), GcrCodec.decodeHeader(ram, 0x2400));
      assertArrayEquals(Arrays.copyOf(GcrCodec.encodeData(payload), 10), Arrays.copyOfRange(ram, 0x240a, 0x2414));
      assertArrayEquals(Arrays.copyOf(payload, 7), Arrays.copyOfRange(ram, 0x2501, 0x2508));
      assertEquals(0x64, ram[0x2600] & 255, "The transferred program did not run");
   }

   private static String formatDisk(InProcessC64Runtime machine, int limit) throws IOException {
      machine.autostart(HexFormat.of().parseHex(
            "01083a080a00" +                 // 10
            "9f31352c382c31352c224e303a4e45572c4b43223a" + // OPEN15,8,15,"N0:NEW,KC":
            "8431352c45242c4d242c54242c53243a" + // INPUT#15,E$,M$,T$,S$:
            "a031353a9945243b2220444f4e4522" +   // CLOSE15:PRINT E$;" DONE"
            "000000"), null);
      String screen = "";
      for(int frames = 0; frames < limit && !screen.contains(" done"); frames += 50) {
         assertEquals(CYCLE_BUDGET, machine.runFrames(50).stopReason());
         screen = String.join("\n", C64MemoryMap.screenRows(machine.getMemory()));
      }
      return screen;
   }

   @Test
   void basicFormatLeavesAProtectedDiskIntact() throws IOException {
      var machine = stockMachine();
      var disk = D64Image.blank("PROTECTED", "ZZ");
      machine.drive8().mount(disk);
      String screen = formatDisk(machine, 300);
      // DOS 2.6 reports a failed format job as error 21 ($C8E8) even
      // when the controller returned write-protect status $08.
      assertTrue(screen.contains("21 done"), screen);
      assertSame(disk, machine.drive8().mountedImage());
      assertFalse(machine.drive8().isDirty());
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
      String screen = formatDisk(machine, 5000);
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

      // Reuse the newly formatted medium immediately, including its new header ID.
      byte[] save = "SAVE\"A\",8\r".getBytes(StandardCharsets.US_ASCII);
      System.arraycopy(save, 0, machine.getMemory(), 0x277, save.length);
      machine.getMemory()[0xc6] = (byte)save.length;
      assertEquals(CYCLE_BUDGET, machine.runFrames(350).stopReason());
      drive.flush();
      assertEquals(0x82, D64Image.load(file).read(18, 1)[2] & 255); // Closed PRG
   }

   @Test
   void basicSavesTwoSectorsAndLoadsThemOnAnotherDrive(@TempDir Path temp) throws IOException {
      Path file = temp.resolve("basic.d64");
      D64Image.blank("BASIC", "64").save(file);
      assertSaveAndReload(file);
   }

   @Test
   void basicSavesOnNineThenLoadsFromNineAndEight(@TempDir Path temp) throws IOException {
      Path eight = temp.resolve("hello.d64");
      Path nine = temp.resolve("loader.g64");
      var source = helloDisk();
      source.save(eight);
      helloG64(D64Image.blank("LOADER", "09")).save(nine);
      var writer = stockMachine();
      byte[] rom = C1541Roms.load(C1541Roms.findDirectory());
      writer.attachDrive(new C1541(rom, 9));
      writer.drive(8).mountWritable(source, eight);
      writer.drive(9).mountWritable(G64Image.load(nine), nine);
      var hex = HexFormat.of();
      writer.autostart(hex.parseHex("010810080a00932248454c4c4f222c38000000"), null); // 10 LOAD"HELLO",8
      byte[] save = "SAVE\"A\",9\r".getBytes(StandardCharsets.US_ASCII);
      System.arraycopy(save, 0, writer.getMemory(), 0x277, save.length);
      writer.getMemory()[0xc6] = (byte)save.length;
      assertEquals(CYCLE_BUDGET, writer.runFrames(350).stopReason());
      assertFalse(writer.drive(8).isDirty());
      assertTrue(writer.drive(9).isDirty(), () -> String.join("\n", C64MemoryMap.screenRows(writer.getMemory())));
      writer.flushDrives();
      assertFalse(writer.drive(9).isDirty());
      assertTrue(source.matches(eight));

      // Only device 9 has A, and only device 8 has the program A chains to.
      var reader = stockMachine();
      reader.attachDrive(new C1541(rom, 9));
      reader.drive(8).mount(D64Image.load(eight));
      reader.drive(9).mount(G64Image.load(nine));
      reader.autostart(hex.parseHex("01080c080a00932241222c39000000"), null); // 10 LOAD"A",9
      assertEquals(CYCLE_BUDGET, reader.runFrames(400).stopReason());
      String screen = String.join("\n", C64MemoryMap.screenRows(reader.getMemory()));
      assertTrue(screen.contains("loaded from disk"), screen);
   }

   @Test
   void basicSavesTwoSectorsToBitShiftedG64(@TempDir Path temp) throws IOException {
      Path file = temp.resolve("basic.g64");
      helloG64(D64Image.blank("BASIC", "64")).save(file);
      byte[] before = Files.readAllBytes(file);
      assertSaveAndReload(file);

      // DOS allocates file blocks on track 17 and updates 18/0 and 18/1.
      // Keep the offset and speed tables, the skewed 18/2 protection marker,
      // all subsequent sectors, track 31 and the original padding verbatim.
      byte[] after = Files.readAllBytes(file);
      var header = ByteBuffer.wrap(before).order(ByteOrder.LITTLE_ENDIAN);
      int tablesEnd = 12 + 8 * (before[9] & 255);
      assertArrayEquals(Arrays.copyOf(before, tablesEnd), Arrays.copyOf(after, tablesEnd));
      int directory = header.getInt(12 + 8 * (18 - 1)) + 2;
      int marker = directory + GcrCodec.dataOffset(18, 2) - 1; // begins three bits before the byte boundary
      assertArrayEquals(Arrays.copyOfRange(before, marker, before.length), Arrays.copyOfRange(after, marker, after.length));
      assertBadChecksum(G64Image.load(file));
   }

   private static void assertSaveAndReload(Path file) throws IOException {
      var writer = stockMachine();
      var drive = writer.drive8();
      drive.mountWritable(DiskImage.load(file), file);

      // 10 REM ... fills the first sector. 20 PRINT"ROUNDTRIP" starts in the second.
      var hex = HexFormat.of();
      byte[] print = hex.parseHex("0e0914009922524f554e445452495022000000");
      byte[] program = new byte[254 + print.length];
      byte[] head = hex.parseHex("0108fd080a008f");
      System.arraycopy(head, 0, program, 0, head.length);
      Arrays.fill(program, head.length, 253, (byte)' ');
      System.arraycopy(print, 0, program, 254, print.length);
      writer.autostart(program, null);
      // Replace the queued RUN with a direct-mode SAVE, interpreted by BASIC.
      byte[] save = "SAVE\"A\",8\r".getBytes(StandardCharsets.US_ASCII);
      System.arraycopy(save, 0, writer.getMemory(), 0x277, save.length);
      writer.getMemory()[0xc6] = (byte)save.length;
      assertEquals(CYCLE_BUDGET, writer.runFrames(350).stopReason());
      assertTrue(drive.isDirty(), () -> String.join("\n", C64MemoryMap.screenRows(writer.getMemory())));
      drive.flush();
      assertFalse(drive.isDirty());

      var reader = stockMachine();
      reader.drive8().mount(DiskImage.load(file));
      reader.autostart(hex.parseHex("01080c080a00932241222c38000000"), null); // 10 LOAD"A",8
      assertEquals(CYCLE_BUDGET, reader.runFrames(250).stopReason());
      String screen = String.join("\n", C64MemoryMap.screenRows(reader.getMemory()));
      assertTrue(screen.contains("roundtrip"), screen);
      assertArrayEquals(Arrays.copyOfRange(program, 2, program.length),
            Arrays.copyOfRange(reader.getMemory(), 0x0801, 0x0801 + program.length - 2));
   }

   @Test
   void basicLoadsAndRunsTwoSectorProgramAcrossDensityZones() throws IOException {
      assertLoadsAndRunsHello(helloDisk());
   }

   @Test
   void basicLoadsAndRunsBitShiftedG64() throws IOException {
      assertLoadsAndRunsHello(helloG64(helloDisk()));
   }

   @Test
   void directReadSeesTheBadChecksumRecordedOnG64() throws IOException {
      assertBadChecksum(helloG64(helloDisk()));
   }

   @Test
   void savePreservesExtendedTracksAndDosDetectsD64ChecksumError(@TempDir Path temp) throws IOException {
      Path file = temp.resolve("extended.d64");
      D64Image.blank("EXTENDED", "40").save(file);
      int sectors = 683 + 5 * 17;
      int table = sectors * D64Image.SECTOR_SIZE;
      byte[] bytes = Arrays.copyOf(Files.readAllBytes(file), table + sectors);
      Arrays.fill(bytes, D64Image.SIZE, table, (byte)0x5a);
      Arrays.fill(bytes, table, bytes.length, (byte)1);
      bytes[table + D64Image.sectorIndex(18, 2)] = 5;
      Files.write(file, bytes);
      assertSaveAndReload(file);
      var disk = D64Image.load(file);
      assertEquals(40, disk.trackCount());
      assertTrue(disk.hasErrorTable());
      assertEquals(5, disk.errorCode(18, 2));
      byte[] after = Files.readAllBytes(file);
      assertArrayEquals(Arrays.copyOfRange(bytes, D64Image.SIZE, bytes.length),
            Arrays.copyOfRange(after, D64Image.SIZE, after.length));
      assertBadChecksum(disk);
   }

   private static void assertBadChecksum(DiskImage disk) throws IOException {
      var machine = stockMachine();
      machine.drive8().mount(disk);
      machine.autostart(HexFormat.of().parseHex(
            "010845080a00" +
            "9f322c382c322c2223223a" +                     // OPEN2,8,2,"#":
            "9f31352c382c31352c2255313a3220302031382032223a" + // OPEN15,8,15,"U1:2 0 18 2":
            "8431352c45242c4d242c54242c53243a" +          // INPUT#15,E$,M$,T$,S$:
            "a0323aa031353a9945243b4d24000000"), null);  // CLOSE2:CLOSE15:PRINT E$;M$
      assertEquals(CYCLE_BUDGET, machine.runFrames(600).stopReason());
      String screen = String.join("\n", C64MemoryMap.screenRows(machine.getMemory()));
      assertTrue(screen.contains("23read error"), screen);
   }

   private static G64Image helloG64(D64Image source) {
      int slots = 84;
      int[] tracks = {17, 18, 31};
      int maximum = GcrCodec.trackLength(17);
      var file = ByteBuffer.allocate(12 + slots * 8 + tracks.length * (2 + maximum)).order(ByteOrder.LITTLE_ENDIAN);
      file.put("GCR-1541".getBytes(StandardCharsets.US_ASCII)).put((byte)0).put((byte)slots).putShort((short)maximum);
      file.position(12 + slots * 8);
      for(int track : tracks) {
         int slot = 2 * (track - 1);
         file.putInt(12 + slot * 4, file.position());
         file.putInt(12 + (slots + slot) * 4, GcrCodec.speedZone(track));
         byte[] raw = GcrCodec.encodeTrack(source, track);
         if(track == 18) {
            // Leave directory sectors readable, but give 18/2 a valid GCR
            // checksum group from a different payload as a protection marker.
            byte[] altered = source.read(18, 2);
            altered[0] ^= 1;
            int last = GcrCodec.DATA_LENGTH - 5;
            System.arraycopy(GcrCodec.encodeData(altered), last, raw, GcrCodec.dataOffset(18, 2) + last, 5);
         }
         file.putShort((short)raw.length);
         // Rotate a full revolution by three bits so only SYNC can establish byte boundaries.
         for(int i = 0; i < raw.length; i++)
            file.put((byte)((raw[i] << 3) | ((raw[(i + 1) % raw.length] & 255) >>> 5)));
         file.position(file.position() + maximum - raw.length);
      }
      return new G64Image(file.array());
   }

   private static D64Image helloDisk() {
      var bytes = new byte[D64Image.SIZE];
      var hex = HexFormat.of();
      int bam = D64Image.sectorIndex(18, 0) * 256;
      bytes[bam] = 18;
      bytes[bam + 1] = 1;
      bytes[bam + 2] = 'A';
      bytes[bam + 0xa2] = 'K';
      bytes[bam + 0xa3] = 'C';
      // Closed PRG HELLO, starts on 17/0, two blocks long.
      int dir = bam + 256;
      byte[] entry = hex.parseHex("00ff82110048454c4c4f");
      System.arraycopy(entry, 0, bytes, dir, entry.length);
      Arrays.fill(bytes, dir + entry.length, dir + 21, (byte)0xa0);
      bytes[dir + 30] = 2;
      // 10 REM ... fills the first sector. Follow its link to track 31.
      int first = D64Image.sectorIndex(17, 0) * 256;
      byte[] head = hex.parseHex("1f000108fd080a008f");
      System.arraycopy(head, 0, bytes, first, head.length);
      Arrays.fill(bytes, first + head.length, first + 255, (byte)' ');
      // 20 PRINT "LOADED FROM DISK"
      int second = D64Image.sectorIndex(31, 0) * 256;
      byte[] tail = hex.parseHex("1509140099224c4f414445442046524f4d204449534b22000000");
      bytes[second + 1] = (byte)(tail.length + 1);
      System.arraycopy(tail, 0, bytes, second + 2, tail.length);
      return new D64Image(bytes);
   }

   private static void assertLoadsAndRunsHello(DiskImage image) throws IOException {
      var machine = stockMachine();
      machine.drive8().mount(image);
      // 10 LOAD"HELLO",8 replaces and restarts the running BASIC program.
      machine.autostart(HexFormat.of().parseHex("010810080a00932248454c4c4f222c38000000"), null);
      assertEquals(CYCLE_BUDGET, machine.runFrames(250).stopReason());
      String screen = String.join("\n", C64MemoryMap.screenRows(machine.getMemory()));
      assertTrue(screen.contains("loaded from disk"), screen);
   }

   @Test
   void basicTwoReadsDrivePowerOnStatus() throws IOException {
      var machine = stockMachine();
      var drive = machine.drive8();
      // Tokenized BASIC program. The computer's KERNAL handles all serial transfers.
      machine.autostart(HexFormat.of().parseHex(
            "01083b080a00" +                   // 10
            "9f31352c382c31353a" +           // OPEN15,8,15:
            "8431352c45242c4d242c54242c53243a" + // INPUT#15,E$,M$,T$,S$:
            "a031353a" +                     // CLOSE15:
            "9945243b222c223b4d243b222c223b54243b222c223b5324" + // PRINT E$;",";M$;",";T$;",";S$
            "000000"), null);
      var result = machine.runFrames(50);
      assertEquals(CYCLE_BUDGET, result.stopReason(), result.detail());
      String screen = String.join("\n", C64MemoryMap.screenRows(machine.getMemory()));
      assertTrue(screen.contains("73,cbm dos v2.6 1541,00,00"),
            () -> "C64 PC=$%04X CIA2=$%02X, 1541 PC=$%04X VIA1=$%02X%n%s".formatted(
                  machine.getProgramCounter(), machine.cia2().peek(0), drive.getProgramCounter(), drive.peek(0x1800), screen));
   }
}
