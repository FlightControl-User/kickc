package kickc.runtime;

import kickc.runtime.diskdrive.image.D64Image;
import kickc.runtime.diskdrive.image.DiskImage;
import kickc.runtime.diskdrive.image.G64Image;
import kickc.runtime.diskdrive.image.MfmImage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.SwingUtilities;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestIecDriveMenu {
   private static final class Disk {
      DiskImage image;
      Path file;
      boolean writable, dirty, motor, fail, closed;
      int flushes;

      IecDriveMenu menu() {
         return menu(8);
      }

      IecDriveMenu menu(int number) {
         return new IecDriveMenu(number, image, () -> dirty, () -> motor, () -> {
            flushes++;
            if(fail) throw new IOException("Cannot save");
            byte[] updated = new byte[D64Image.SIZE];
            updated[0] = 42;
            Files.write(file, updated);
            dirty = false;
         }, (disk, path, write) -> {
            image = disk;
            file = path;
            writable = write;
         }, () -> image = null);
      }
   }

   @Test
   void indicatorShowsTheHeadAndActivityWithoutOpeningTheMenu() throws Exception {
      SwingUtilities.invokeAndWait(() -> {
         var menu = new Disk().menu(10);
         var display = menu.indicator();
         menu.showStatus("1541", 36, false, false);
         assertEquals("Drive 10   T18.0", display.getText());
         assertTrue(display.getToolTipText().contains("LED off"));
         var off = display.getIcon();
         menu.showStatus("1541", 37, true, true);
         assertNotSame(off, display.getIcon());
         assertEquals("Drive 10   T18.5", display.getText());
         assertTrue(display.getToolTipText().contains("LED on"));
         assertTrue(display.getAccessibleContext().getAccessibleName().contains("Motor on"));
         assertFalse(menu.isPopupMenuVisible());
      });
   }

   @Test
   void changesWaitForTheFrameBoundaryAndFailedLoadsLeaveTheDiskInPlace(@TempDir Path directory) throws Exception {
      Path disk = Files.write(directory.resolve("valid.d64"), new byte[D64Image.SIZE]);
      Path bad = Files.createFile(directory.resolve("empty.d64"));
      SwingUtilities.invokeAndWait(() -> {
         var drive = new Disk();
         var menu = drive.menu();
         var eject = menu.getItem(3);
         assertFalse(eject.isEnabled());
         menu.requestMount(disk, true);
         assertNull(drive.image);
         assertDoesNotThrow(menu::applyPending);
         assertTrue(drive.writable);
         assertTrue(eject.isEnabled());
         assertThrows(IOException.class, () -> menu.checkSaveTarget(directory.resolve("wrong.G64")));

         drive.dirty = true;
         menu.requestMount(disk, false);
         assertDoesNotThrow(menu::applyPending);
         assertFalse(drive.writable);
         assertEquals(42, assertInstanceOf(D64Image.class, drive.image).read(1, 0)[0], "Remount must load the flushed file");
         var previous = drive.image;
         menu.requestMount(bad, true);
         assertThrows(IOException.class, menu::applyPending);
         assertSame(previous, drive.image);
         eject.doClick(0);
         assertSame(previous, drive.image);
         assertDoesNotThrow(menu::applyPending);
         assertNull(drive.image);
         assertFalse(eject.isEnabled());
      });
   }

   @Test
   void g64MountsInEitherModeAndKeepsItsFormatOnRecovery(@TempDir Path directory) throws Exception {
      // GCR-1541 version 0, one unformatted half-track, max track size 7928.
      byte[] bytes = HexFormat.of().parseHex("4743522d31353431" + "0001f81e" + "0000000000000000");
      Path file = Files.write(directory.resolve("blank.g64"), bytes);
      SwingUtilities.invokeAndWait(() -> {
         var drive = new Disk();
         var menu = drive.menu();
         menu.requestMount(file, false);
         assertDoesNotThrow(menu::applyPending);
         assertInstanceOf(G64Image.class, drive.image);
         assertFalse(drive.writable);
         assertFalse(menu.getItem(2).isEnabled());
         menu.requestMount(file, true);
         assertDoesNotThrow(menu::applyPending);
         assertTrue(drive.writable);
         assertDoesNotThrow(() -> menu.checkSaveTarget(directory.resolve("recovered.g64")));
         assertThrows(IOException.class, () -> menu.checkSaveTarget(directory.resolve("wrong.D64")));
         // Opening the window after a command-line mount uses the same disk format.
         var reopened = drive.menu();
         assertThrows(IOException.class, () -> reopened.checkSaveTarget(directory.resolve("wrong.d64")));
         menu.getItem(3).doClick(0);
         assertDoesNotThrow(menu::applyPending);
         assertNull(drive.image);
      });
   }

   @Test
   void rawMfmRecoveryPreservesTheGeometryOfEqualSizedImages(@TempDir Path directory) throws Exception {
      Path file = directory.resolve("data.osborne.img");
      DriveModels.blank(file).create(file);
      SwingUtilities.invokeAndWait(() -> {
         var drive = new Disk();
         var menu = drive.menu(9);
         menu.requestMount(file, true);
         assertDoesNotThrow(menu::applyPending);
         var image = assertInstanceOf(MfmImage.class, drive.image);
         assertTrue(drive.writable);
         var suggested = DriveModels.recovery(image).suggestedName();
         assertDoesNotThrow(() -> menu.checkSaveTarget(directory.resolve(suggested)));
         assertDoesNotThrow(() -> menu.checkSaveTarget(directory.resolve("same.osborne.MFM")));
         // A generic 200 KiB image would be interpreted as Kaypro II.
         assertThrows(IOException.class, () -> menu.checkSaveTarget(directory.resolve("wrong.img")));
         assertThrows(IOException.class, () -> menu.checkSaveTarget(directory.resolve("wrong.d71")));
         assertThrows(IOException.class, () -> drive.menu(9).checkSaveTarget(directory.resolve("wrong.d64")));
      });
   }

   @Test
   void motorStopSavesOnceAndFailureBlocksSwapEjectAndCloseUntilRetry(@TempDir Path directory) throws Exception {
      Path path = Files.write(directory.resolve("disk.d64"), new byte[D64Image.SIZE]);
      SwingUtilities.invokeAndWait(() -> {
         var drive = new Disk();
         var menu = drive.menu();
         var save = menu.getItem(2);
         var eject = menu.getItem(3);
         assertFalse(menu.needsUpdate());
         menu.requestMount(path, true);
         assertTrue(menu.needsUpdate());
         assertDoesNotThrow(menu::applyPending);
         var original = drive.image;
         drive.motor = drive.dirty = true;
         assertTrue(menu.needsUpdate());
         assertDoesNotThrow(menu::applyPending);
         assertFalse(menu.needsUpdate());
         assertEquals(0, drive.flushes);
         assertTrue(save.isEnabled());
         drive.motor = false;
         assertTrue(menu.needsUpdate());
         assertDoesNotThrow(menu::applyPending);
         assertFalse(menu.needsUpdate());
         assertDoesNotThrow(menu::applyPending);
         assertEquals(1, drive.flushes);
         assertFalse(save.isEnabled());

         drive.fail = drive.dirty = true;
         assertThrows(IOException.class, menu::applyPending);
         assertFalse(menu.needsUpdate());
         assertDoesNotThrow(menu::applyPending);
         assertEquals(2, drive.flushes, "A failed automatic save must not repeat every frame");
         menu.requestMount(path, false);
         assertThrows(IOException.class, menu::applyPending);
         eject.doClick(0);
         assertThrows(IOException.class, menu::applyPending);
         IecDriveMenu.requestClose(List.of(menu), () -> drive.closed = true);
         assertThrows(IOException.class, menu::applyPending);
         assertFalse(drive.closed);
         assertTrue(drive.dirty);
         assertSame(original, drive.image);
         assertTrue(eject.isEnabled());
         drive.fail = false;
         save.doClick(0);
         assertDoesNotThrow(menu::applyPending);
         assertFalse(drive.dirty);
         drive.dirty = true;
         IecDriveMenu.requestClose(List.of(menu), () -> drive.closed = true);
         assertDoesNotThrow(menu::applyPending);
         assertFalse(drive.dirty);
         assertTrue(drive.closed);
      });
   }

   @Test
   void closingFlushesEveryDriveAndKeepsTheWindowOpenIfOneFailed(@TempDir Path directory) throws Exception {
      SwingUtilities.invokeAndWait(() -> {
         var first = new Disk();
         first.file = directory.resolve("nine.d64");
         var second = new Disk();
         second.file = directory.resolve("eleven.d64");
         var menus = List.of(first.menu(9), second.menu(11));
         assertEquals("Drive 9", menus.getFirst().getText());
         assertEquals("Drive 11", menus.getLast().getText());
         first.dirty = second.dirty = first.fail = true;
         IecDriveMenu.requestClose(menus, () -> first.closed = true);
         assertThrows(IOException.class, menus.getFirst()::applyPending);
         assertDoesNotThrow(menus.getLast()::applyPending);
         assertTrue(first.dirty);
         assertFalse(second.dirty);
         assertFalse(first.closed);
         first.fail = false;
         IecDriveMenu.requestClose(menus, () -> first.closed = true);
         assertDoesNotThrow(menus.getFirst()::applyPending);
         assertFalse(first.closed);
         assertDoesNotThrow(menus.getLast()::applyPending);
         assertTrue(first.closed);
         assertEquals(2, first.flushes);
         assertEquals(1, second.flushes);
      });
   }
}
