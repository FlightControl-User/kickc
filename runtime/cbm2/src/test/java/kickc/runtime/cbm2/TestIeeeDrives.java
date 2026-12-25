package kickc.runtime.cbm2;

import kickc.runtime.diskdrive.ieee.IeeeBus;
import kickc.runtime.diskdrive.image.DosDisk;
import kickc.runtime.diskdrive.image.DosDisk.Format;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestIeeeDrives {
   @TempDir Path temp;

   private Path disk(String name, Format format) throws IOException {
      Path path = temp.resolve(name + "." + format.name().toLowerCase(Locale.ROOT));
      DosDisk.blank(format, name, "KC").save("KICKC", 2, new byte[]{1,4,0,0}, false).create(path);
      return path;
   }

   @ParameterizedTest @CsvSource({"2031,D64,1", "4040,D64,2", "8050,D80,2", "8250,D82,2", "1001,D82,1"})
   void attachAndForkEachModel(String model, Format format, int units) throws Exception {
      var bus = new IeeeBus();
      Path first = disk("LEFT", format);
      Path second = units == 2 ? disk("RIGHT", format) : null;
      var drive = IeeeDrives.attach(bus, 9, model, first, second, false);
      assertSame(drive, bus.drive(9));
      assertEquals(model, drive.model());
      assertEquals(units, drive.units());
      assertTrue(drive.status().startsWith("73,"));
      assertTrue(drive.isWriteProtected(0));
      assertEquals(format, drive.mountedImage(0).format());
      if(units == 2) assertTrue(drive.mountedImage(1).matches(second));
      var copy = bus.copy().drive(9);
      assertEquals(drive.getClass(), copy.getClass());
      copy.eject(0);
      assertTrue(drive.hasDisk(0));
      assertFalse(copy.hasDisk(0));
   }

   @ParameterizedTest @CsvSource({"4040,D64", "8050,D80", "8250,D82"})
   void automaticSelection(String model, Format format) throws Exception {
      var bus = new IeeeBus();
      var drive = IeeeDrives.attach(bus, 8, null, disk("FLOPPY", format), null, false);
      assertEquals(model, drive.model());
   }

   /** Send TALK 8 and secondary 15, then reverse direction and clock the status through CIA1. */
   @Test void boardPinsAndCheckpointWithoutFirmware() throws Exception {
      var roms = new Cbm2Roms(Cbm2Model.CBM610, new byte[16384], new byte[8192], new byte[4096]);
      var machine = new InProcessCbm2Runtime(roms);
      IeeeDrives.attach(machine.ieee(), 8, "2031", null, null, false);
      int tpi = 0xde00, cia = 0xdc00;
      machine.writeBank(15, tpi, 0x37);
      machine.writeBank(15, tpi + 3, 0x3f);
      machine.writeBank(15, cia + 2, 255);
      for(int command : new int[]{0x48, 0x6f}) {
         machine.writeBank(15, cia, ~command);
         assertEquals(0x80, machine.peekBank(15, tpi) & 0xc0);
         machine.writeBank(15, tpi, 0x27); // DAV low, disk releases NDAC
         assertEquals(0x40, machine.peekBank(15, tpi) & 0xc0);
         machine.writeBank(15, tpi, 0x37);
      }
      machine.writeBank(15, cia + 2, 0);
      machine.writeBank(15, tpi, 1);
      machine.writeBank(15, tpi + 3, 0xc7);
      machine.writeBank(15, tpi, 0x81); // NRFD high, NDAC low
      assertEquals(0, machine.peekBank(15, tpi) & 0x10);
      var copy = machine.fork();
      assertEquals('7', machine.peekBank(15, cia) ^ 255);
      machine.writeBank(15, tpi, 1);
      machine.writeBank(15, tpi, 0x41);
      machine.writeBank(15, tpi, 0x81);
      assertEquals('3', machine.peekBank(15, cia) ^ 255);
      assertEquals('7', copy.peekBank(15, cia) ^ 255);
   }

   /** Exercise BASIC and the KERNAL through the board's TPI and CIA, including a disk round trip. */
   @Test void directoryFromBasic() throws Exception {
      Cbm2Roms roms;
      try {
         roms = Cbm2Roms.discover(Cbm2Model.CBM610);
      } catch(IOException missing) {
         assumeTrue(false, missing.getMessage());
         return;
      }
      var machine = new InProcessCbm2Runtime(roms);
      Path file = disk("WORK", Format.D82);
      var drive = IeeeDrives.attach(machine.ieee(), 8, "8250", file, null, true);
      String screen = "";
      for(int i = 0; i < 50 && !screen.contains("READY"); i++) {
         machine.runFrames(10);
         screen = String.join("\n", machine.screenRows()).toUpperCase(Locale.ROOT);
      }
      assertTrue(screen.contains("READY"), screen);
      machine.runFrames(5);
      for(String line : new String[]{"10?3+4", "DSAVE\"T\"", "NEW", "DLOAD\"T\"", "RUN"}) {
         machine.type(line + "\r");
         machine.runFrames(20);
      }
      screen = String.join("\n", machine.screenRows());
      assertTrue(screen.lines().anyMatch(line -> line.strip().equals("7")), screen + "\n" + drive.status());
      assertTrue(drive.isDirty(0));
      byte[] program = drive.mountedImage(0).load("T", 2);
      assertEquals(3, program[0]);
      assertEquals(0, program[1]);
      machine.ieee().flush();
      assertArrayEquals(program, DosDisk.load(file).load("T", 2));
      assertFalse(drive.isDirty(0));
      machine.type("DIRECTORY\r");
      for(int i = 0; i < 20 && !screen.contains("BLOCKS FREE"); i++) {
         machine.runFrames(5);
         screen = String.join("\n", machine.screenRows()).toUpperCase(Locale.ROOT);
      }
      assertTrue(screen.contains("WORK") && screen.contains("KICKC") && screen.contains("4131 BLOCKS FREE"),
            screen + "\n" + drive.status());
   }
}
