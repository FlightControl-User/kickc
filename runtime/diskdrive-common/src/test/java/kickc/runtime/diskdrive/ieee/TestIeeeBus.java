package kickc.runtime.diskdrive.ieee;

import kickc.runtime.diskdrive.image.DosDisk;
import kickc.runtime.diskdrive.image.DosDisk.Format;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static kickc.runtime.diskdrive.ieee.IeeeBus.*;
import static org.junit.jupiter.api.Assertions.*;

/** All DOS traffic here goes through the host pins, including status and EOI. */
class TestIeeeBus {
   private static final class TestDrive extends IeeeDrive {
      TestDrive(int device) { super(device, "TEST", "TEST DOS " + device, 2, true, Format.D82, Format.D80); }
      TestDrive(TestDrive source) { super(source); }
      public TestDrive fork() { return new TestDrive(this); }
   }

   @TempDir Path temp;
   private IeeeBus bus = new IeeeBus();
   private final TestDrive drive = new TestDrive(8);

   private void send(int lines, int value) {
      bus.write(lines, ~value);
      assertEquals(NRFD, bus.lines() & (NRFD | NDAC));
      bus.write(lines & ~DAV, ~value);
      assertEquals(NDAC, bus.lines() & (NRFD | NDAC));
      bus.write(lines, ~value);
   }

   private void command(int value) { send(255 ^ ATN, value); }

   private void write(int secondary, String text) {
      write(secondary, text.getBytes(ISO_8859_1));
   }

   private void write(int secondary, byte[] bytes) {
      command(0x28);
      command(secondary);
      for(int i = 0; i < bytes.length; i++) send(i == bytes.length - 1 ? 255 ^ EOI : 255, bytes[i]);
      command(0x3f);
      bus.write(255, 255);
   }

   private void talk(int address, int number) {
      command(0x40 | address);
      command(0x60 | number);
      bus.write(255 ^ NDAC ^ NRFD, 255);
   }

   private byte[] receive() {
      var out = new ByteArrayOutputStream();
      boolean last;
      do {
         bus.write(255 ^ NDAC, 255);
         assertEquals(0, bus.lines() & DAV);
         bus.write(255 ^ NDAC ^ NRFD, 255);
         last = (bus.lines() & EOI) == 0;
         out.write(255 ^ bus.data());
         bus.write(255 ^ NRFD, 255);
         assertEquals(DAV, bus.lines() & DAV);
         bus.write(255 ^ NRFD ^ NDAC, 255);
         assertTrue(out.size() <= 2048);
      } while(!last);
      command(0x5f);
      bus.write(255, 255);
      return out.toByteArray();
   }

   private String read(int address, int number) {
      talk(address, number);
      return new String(receive(), ISO_8859_1);
   }

   @Test void noListenersAddressingResetAndForkDuringTalk() {
      bus.write(255 ^ ATN, 255);
      assertEquals(255 ^ ATN, bus.lines());
      bus.attach(new TestDrive(9));
      bus.attach(drive);
      assertThrows(IllegalArgumentException.class, () -> bus.attach(new TestDrive(8)));
      assertEquals("73,TEST DOS 9,00,00,0\r", read(9, 15));
      talk(8, 15);
      bus.write(255 ^ NDAC, 255);
      IeeeBus copy = bus.copy();
      assertEquals(255 ^ '7', bus.data());
      assertEquals(bus.lines(), copy.lines());
      assertEquals("73,TEST DOS 8,00,00,0\r", new String(receive(), ISO_8859_1));
      assertEquals("00,OK,00,00,0\r", read(8, 15));
      assertEquals("00,OK,00,00,0\r", read(9, 15));
      bus = copy;
      assertEquals("73,TEST DOS 8,00,00,0\r", new String(receive(), ISO_8859_1));
      bus.write(255 ^ IFC, 255);
      bus.write(255, 255);
      assertEquals("73,TEST DOS 8,00,00,0\r", read(8, 15));
   }

   @Test void binarySaveDirectoryLoadAndDualUnitCopy() throws Exception {
      bus.attach(drive);
      var left = temp.resolve("left.d80");
      var right = temp.resolve("right.d82");
      DosDisk.blank(Format.D80, "LEFT", "01").create(left);
      DosDisk.blank(Format.D82, "RIGHT", "02").create(right);
      drive.mount(0, left, true);
      drive.mount(1, right, true);
      byte[] payload = new byte[517];
      for(int i = 0; i < payload.length; i++) payload[i] = (byte)i;
      write(0xf1, "1:HELLO");
      write(0x61, payload);
      write(0xe1, "");
      assertTrue(drive.isDirty(1));
      assertFalse(drive.isDirty(0));
      write(0xf0, "$1:H*");
      String listing = read(8, 0);
      assertTrue(listing.contains("RIGHT"));
      assertTrue(listing.contains("HELLO"));
      write(0xff, "C0:COPIED=1:HELLO");
      write(0xf0, "0:COPIED");
      talk(8, 0);
      assertArrayEquals(payload, receive());
      write(0x6f, "R1:NEW=HELLO");
      write(0x6f, "S1:N*");
      assertEquals("01,FILES SCRATCHED,01,00,1\r", read(8, 15));
      assertThrows(IllegalStateException.class, () -> drive.eject(1));
      assertFalse(DosDisk.load(left).exists("COPIED"));
      bus.flush();
      drive.eject(1);
      assertArrayEquals(payload, DosDisk.load(left).load("COPIED", 2));
      assertEquals(0, DosDisk.load(right).count("*"));
      write(0xf0, "1:MISSING");
      assertEquals("74,DRIVE NOT READY,00,00,1\r", read(8, 15));
   }

   @Test void directBlockAndCommandErrors() throws Exception {
      bus.attach(drive);
      var disk = temp.resolve("disk.d80");
      DosDisk.blank(Format.D80, "DISK", "AB").create(disk);
      drive.mount(0, disk, true);
      write(0xf2, "#");
      write(0x62, "DATA");
      write(0x6f, "U2:2 0 1 4");
      write(0x6f, "U1:2 0 1 4");
      write(0x6f, "B-P:2 1");
      assertTrue(read(8, 2).startsWith("ATA"));
      write(0x6f, "U1:2 0 1 29");
      assertEquals("66,ILLEGAL TRACK OR SECTOR,01,29,0\r", read(8, 15));
      write(0x6f, "U1:2 0 garbage");
      assertTrue(read(8, 15).startsWith("30,"));
      write(0x6f, "N0:OTHER,12");
      assertEquals("12", drive.mountedImage(0).id());
      drive.reset();
      assertTrue(drive.isDirty(0));
      Files.write(disk, new byte[]{1,2,3});
      assertThrows(IOException.class, bus::flush);
      assertArrayEquals(new byte[]{1,2,3}, Files.readAllBytes(disk));
   }

   @Test void protectedMediaAndUnsupportedFormat() throws Exception {
      bus.attach(drive);
      var small = temp.resolve("wrong.d64");
      DosDisk.blank(Format.D64, "D64", "01").create(small);
      assertThrows(IOException.class, () -> drive.mount(0, small, false));
      var disk = temp.resolve("disk.d82");
      DosDisk.blank(Format.D82, "DISK", "AB").create(disk);
      drive.mount(0, disk, false);
      write(0xf1, "FILE");
      assertEquals("26,WRITE PROTECT ON,00,00,0\r", read(8, 15));
      write(0xff, "N0:NEW,00");
      assertTrue(read(8, 15).startsWith("26,"));
      assertFalse(drive.isDirty(0));
      assertEquals("AB", drive.mountedImage(0).id());
   }
}
