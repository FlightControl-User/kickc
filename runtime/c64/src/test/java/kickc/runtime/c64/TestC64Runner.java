package kickc.runtime.c64;

import kickc.runtime.diskdrive.image.D64Image;
import kickc.runtime.diskdrive.image.G64Image;
import kickc.runtime.diskdrive.image.GcrCodec;
import kickc.runtime.diskdrive.image.MfmImage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TestC64Runner {
   @Test
   void rawMfmChoosesA1571AndRespectsPerDriveWriteAccess(@TempDir Path directory) throws IOException {
      Files.write(directory.resolve("basic.rom"), new byte[8192]);
      Files.write(directory.resolve("kernal.rom"), new byte[8192]);
      Files.write(directory.resolve("chargen.rom"), new byte[4096]);
      Files.write(directory.resolve("dos1571.rom"), new byte[32768]);
      var runner = new C64Runner();
      var cli = new CommandLine(runner);
      Path data = directory.resolve("data.IMG");
      Path other = directory.resolve("work.kaypro2.mfm");
      cli.parseArgs("--drive-rom-dir", directory.toString(), "--new-disk8", data.toString(), "--new-disk11", other.toString());
      var fresh = runner.create(directory);
      assertEquals("1571", fresh.drive(8).model());
      assertEquals("1571", fresh.drive(11).model());
      assertFalse(fresh.drive(8).isWriteProtected());
      assertInstanceOf(MfmImage.class, fresh.drive(8).mountedImage());
      assertEquals(409600, Files.size(data));
      assertEquals(204800, Files.size(other));
      assertEquals(0xe5, Files.readAllBytes(data)[0] & 255);
      assertThrows(java.nio.file.FileAlreadyExistsException.class, () -> runner.create(directory));

      cli.parseArgs("--drive-rom-dir", directory.toString(), "--disk9", other.toString(),
            "--disk10", data.toString(), "--writable10");
      var reopened = runner.create(directory);
      assertNull(reopened.drive8());
      assertTrue(reopened.drive(9).isWriteProtected());
      assertTrue(reopened.drive(9).mountedImage().matches(other));
      assertEquals(data.toRealPath(), reopened.drive(10).backingFile());
      assertInstanceOf(MfmImage.class, reopened.drive(10).mountedImage());

      for(String incompatible : new String[]{"1541", "1581"}) {
         cli.parseArgs("--drive9-model", incompatible, "--disk9", data.toString());
         assertThrows(IllegalArgumentException.class, () -> runner.create(directory));
      }
   }

   @Test
   void modelSelectionFollowsTheImageUnlessExplicitlyOverridden(@TempDir Path directory) throws IOException {
      Files.write(directory.resolve("basic.rom"), new byte[8192]);
      Files.write(directory.resolve("kernal.rom"), new byte[8192]);
      Files.write(directory.resolve("chargen.rom"), new byte[4096]);
      Files.write(directory.resolve("dos1571.rom"), new byte[32768]);
      Files.write(directory.resolve("dos1581.rom"), new byte[32768]);
      Path d71 = directory.resolve("double.D71");
      Path d81 = directory.resolve("large.d81");
      Path d64 = directory.resolve("single.d64");
      D64Image.blank("TEST", "KC").create(d64);
      var runner = new C64Runner();
      var cli = new CommandLine(runner);
      cli.parseArgs("--drive-rom-dir", directory.toString(), "--new-disk8", d71.toString(),
            "--new-disk9", d81.toString(), "--drive10-model", "1571", "--disk10", d64.toString());
      var machine = runner.create(directory);
      assertEquals("1571", machine.drive(8).model());
      assertEquals("1581", machine.drive(9).model());
      assertEquals("1571", machine.drive(10).model());
      assertEquals(d71.toRealPath(), machine.drive(8).backingFile());
      assertEquals(d81.toRealPath(), machine.drive(9).backingFile());
      assertTrue(machine.drive(10).isWriteProtected());

      cli.parseArgs("--drive-rom-dir", directory.toString(), "--disk8", d81.toString(), "--disk11", d71.toString());
      var reopened = runner.create(directory);
      assertEquals("1581", reopened.drive8().model());
      assertEquals("1571", reopened.drive(11).model());
      assertTrue(reopened.drive8().mountedImage().matches(d81));
      assertTrue(reopened.drive(11).mountedImage().matches(d71));
   }

   @Test
   void driveSoundIsOptionalAndModelConflictsAreCaughtBeforeCreatingImages(@TempDir Path directory) throws IOException {
      Files.write(directory.resolve("basic.rom"), new byte[8192]);
      Files.write(directory.resolve("kernal.rom"), new byte[8192]);
      Files.write(directory.resolve("chargen.rom"), new byte[4096]);
      Files.write(directory.resolve("dos1541.rom"), new byte[16384]);
      var runner = new C64Runner();
      var cli = new CommandLine(runner);
      cli.parseArgs("--no-drive-sound");
      assertFalse(runner.driveSound());
      assertTrue(runner.create(directory).drives().isEmpty());
      cli.parseArgs("--drive-rom-dir", directory.toString(), "--drive9-model", "1541");
      assertTrue(runner.driveSound());
      var machine = runner.create(directory);
      assertNull(machine.drive8());
      assertEquals("1541", machine.drive(9).model());
      var invalid = directory.resolve("invalid.d81");
      cli.parseArgs("--drive8-model", "1541", "--new-disk8", invalid.toString());
      assertThrows(IllegalArgumentException.class, () -> runner.create(directory));
      assertFalse(Files.exists(invalid));
      cli.parseArgs("--drive10-model", "9999");
      assertThrows(IllegalArgumentException.class, () -> runner.create(directory));
   }

   @Test
   void unitsHaveIndependentMediaAndWriteAccess(@TempDir Path directory) throws IOException {
      Files.write(directory.resolve("basic.rom"), new byte[8192]);
      Files.write(directory.resolve("kernal.rom"), new byte[8192]);
      Files.write(directory.resolve("chargen.rom"), new byte[4096]);
      Files.write(directory.resolve("dos1541.rom"), new byte[16384]);
      Path source = directory.resolve("source.d64");
      D64Image.blank("SOURCE", "KC").create(source);
      Path target = directory.resolve("target.g64");
      var runner = new C64Runner();
      var cli = new CommandLine(runner);
      cli.parseArgs("--drive-rom-dir", directory.toString(), "--disk8", source.toString(), "--disk9", source.toString(),
            "--writable9", "--new-disk10", target.toString(), "--drive11");
      var machine = runner.create(directory);
      assertEquals(4, machine.drives().size());
      assertSame(machine.drive8(), machine.drive(8));
      assertTrue(machine.drive(8).isWriteProtected());
      assertTrue(machine.drive(8).mountedImage().matches(source));
      assertEquals(source.toRealPath(), machine.drive(9).backingFile());
      assertEquals(target.toRealPath(), machine.drive(10).backingFile());
      assertInstanceOf(G64Image.class, machine.drive(10).mountedImage());
      assertFalse(machine.drive(11).hasDisk());

      cli.parseArgs("--drive-rom-dir", directory.toString(), "--disk8", source.toString(), "--writable8",
            "--disk11", directory.resolve(".").resolve("source.d64").toString(), "--writable11");
      var error = assertThrows(IOException.class, () -> runner.create(directory));
      assertTrue(error.getMessage().contains("already writable in drive 8"));
      Path conflict = directory.resolve("duplicate.g64");
      cli.parseArgs("--drive-rom-dir", directory.toString(), "--new-disk8", conflict.toString(), "--new-disk9", conflict.toString());
      assertThrows(IOException.class, () -> runner.create(directory));
      assertFalse(Files.exists(conflict));
      cli.parseArgs("--drive-rom-dir", directory.toString(), "--disk9", source.toString(), "--writable");
      assertThrows(IllegalArgumentException.class, () -> runner.create(directory));
      cli.parseArgs("--drive-rom-dir", directory.toString(), "--new-disk9", directory.resolve("invalid.d64").toString(),
            "--disk10", target.toString(), "--new-disk10", source.toString());
      assertThrows(IllegalArgumentException.class, () -> runner.create(directory));
      assertFalse(Files.exists(directory.resolve("invalid.d64")));
   }

   @Test
   void g64MountsReadOnlyUnlessWriteBackIsRequested(@TempDir Path directory) throws IOException {
      Files.write(directory.resolve("basic.rom"), new byte[8192]);
      Files.write(directory.resolve("kernal.rom"), new byte[8192]);
      Files.write(directory.resolve("chargen.rom"), new byte[4096]);
      Files.write(directory.resolve("dos1541.rom"), new byte[16384]);
      // A single GCR track at offset 20, speed zone 3.
      var track = GcrCodec.encodeTrack(D64Image.blank("ROM", "KC"), 1);
      var g64 = ByteBuffer.allocate(22 + track.length).order(ByteOrder.LITTLE_ENDIAN);
      g64.put("GCR-1541".getBytes(StandardCharsets.US_ASCII)).put((byte)0).put((byte)1);
      g64.putShort((short)track.length).putInt(20).putInt(3).putShort((short)track.length).put(track);
      Path file = Files.write(directory.resolve("test.g64"), g64.array());
      var runner = new C64Runner();
      var cli = new CommandLine(runner);
      cli.parseArgs("--drive-rom-dir", directory.toString(), "--disk8", file.toString());
      var drive = runner.create(directory).drive8();
      assertTrue(drive.hasDisk());
      assertTrue(drive.isWriteProtected());
      var image = assertInstanceOf(G64Image.class, drive.mountedImage());
      assertEquals(track.length, image.track(2).length());
      cli.parseArgs("--drive-rom-dir", directory.toString(), "--disk8", file.toString(), "--writable");
      var writable = runner.create(directory).drive8();
      assertFalse(writable.isWriteProtected());
      assertInstanceOf(G64Image.class, writable.mountedImage());
      assertFalse(writable.isDirty());
      writable.flush();
      assertArrayEquals(g64.array(), Files.readAllBytes(file));
   }

   @Test
   void driveIsOptionalAndUsesItsOwnRomDirectory(@TempDir Path directory) throws IOException {
      Files.write(directory.resolve("basic.rom"), new byte[8192]);
      Files.write(directory.resolve("kernal.rom"), new byte[8192]);
      Files.write(directory.resolve("chargen.rom"), new byte[4096]);
      var runner = new C64Runner();
      var cli = new CommandLine(runner);
      cli.parseArgs();
      assertNull(runner.create(directory).drive8());

      Path roms = Files.createDirectory(directory.resolve("drive"));
      cli.parseArgs("--drive-rom-dir", roms.toString());
      assertThrows(IOException.class, () -> runner.create(directory));
      byte[] dos = new byte[16384];
      dos[0x3ffd] = (byte)0xc0;
      Files.write(roms.resolve("dos1541.rom"), dos);
      assertEquals(0xc000, runner.create(directory).drive8().getProgramCounter());
      var file = directory.resolve("test.d64");
      cli.parseArgs("--drive-rom-dir", roms.toString(), "--disk8", file.toString());
      Files.write(file, new byte[256]);
      assertThrows(IOException.class, () -> runner.create(directory));
      byte[] bytes = new byte[D64Image.SIZE];
      bytes[0] = 42;
      Files.write(file, bytes);
      var machine = runner.create(directory);
      assertEquals(42, assertInstanceOf(D64Image.class, machine.drive8().mountedImage()).read(1, 0)[0]);
      var saved = machine.fork();
      machine.drive8().eject();
      assertNull(machine.drive8().mountedImage());
      machine.restore(saved);
      assertEquals(42, assertInstanceOf(D64Image.class, machine.drive8().mountedImage()).read(1, 0)[0]);
      assertArrayEquals(bytes, Files.readAllBytes(file));
      assertTrue(machine.drive8().isWriteProtected());

      cli.parseArgs("--drive-rom-dir", roms.toString(), "--disk8", file.toString(), "--writable");
      assertFalse(runner.create(directory).drive8().isWriteProtected());
      Path blank = directory.resolve("blank.d64");
      cli.parseArgs("--drive-rom-dir", roms.toString(), "--new-disk8", blank.toString());
      var fresh = runner.create(directory).drive8();
      assertFalse(fresh.isWriteProtected());
      assertTrue(fresh.mountedImage().matches(blank));
      assertThrows(java.nio.file.FileAlreadyExistsException.class, () -> runner.create(directory));
      cli.parseArgs("--writable");
      assertThrows(IllegalArgumentException.class, () -> runner.create(directory));
   }
}
