package kickc.runtime.c128;

import kickc.runtime.diskdrive.image.D81Image;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * C128 CP/M system D81. The 1581 autoloads a USR file on initialization.
 * It redirects the KERNAL's first 1/0 read to 40/5, leaving 1/0 available
 * for the CP/M directory. All code runs on the original emulated CPUs.
 * @see <a href="https://www.commodore.ca/wp-content/uploads/2015/12/the_transactor_vol09_06_1989_aug-www-commodore-ca.pdf#page=23">The Transactor, August 1989, pp. 21-22</a>
 */
final class CpmD81Boot {
   private static final int SIZE = D81Image.SECTOR_SIZE;
   private static final int COUNT = 8; // number of 512-byte records at $1808
   private static final byte[] LOADER = CpmBootLoader.program("cpm-d81.prg", 0x0b00, 3 * SIZE);

   private CpmD81Boot() {}

   static D81Image create(CpmDisk source) {
      var disk = CpmD81Files.convert(source);
      int records = systemSectors(disk);
      for(int part = 1; part <= 2; part++) {
         byte[] bam = disk.read(40, part);
         bam[7] = (byte)0x80; // enable DOS autoload on initialize
         disk = disk.withSector(40, part, bam);
      }
      byte[] directory = disk.read(40, 3);
      directory[2] = (byte)0x83; // closed USR, one block
      directory[3] = 40;
      directory[4] = 4;
      System.arraycopy("COPYRIGHT CBM 86".getBytes(StandardCharsets.US_ASCII), 0, directory, 5, 16);
      directory[30] = 1;
      disk = disk.withSector(40, 3, directory).withSector(40, 4, utility());
      for(int i = 0; i < 3; i++) {
         int offset = 2 + i * SIZE;
         byte[] sector = Arrays.copyOfRange(LOADER, offset, offset + SIZE);
         if(i == 1) sector[COUNT] = (byte)records;
         disk = disk.withSector(40, 5 + i, sector);
      }
      return disk;
   }

   /** DOS utility file with load address, length, code and end-around carry checksum. */
   private static byte[] utility() {
      byte[] prg = CpmBootLoader.program("cpm-d81-usr.prg", 0x0300, 75);
      byte[] sector = new byte[SIZE];
      int last = prg.length + 3;
      sector[1] = (byte)last;
      sector[2] = prg[0];
      sector[3] = prg[1];
      sector[4] = (byte)(prg.length - 2);
      System.arraycopy(prg, 2, sector, 5, prg.length - 2);
      int sum = 0;
      for(int i = 2; i < last; i++) {
         sum += sector[i] & 255;
         if(sum > 255) sum -= 255;
      }
      sector[last] = (byte)sum;
      return sector;
   }

   private static int systemSectors(D81Image disk) {
      return CpmBootLoader.systemSectors(disk.read(1, 16), CpmD81Files.systemLength(disk));
   }

   /** Allow existing third-party CBM loaders to use their own layouts. */
   static void validate(D81Image disk, C128Roms roms) {
      if(!cbm(disk.read(40, 5)) && !cbm(disk.read(1, 0)))
         throw new IllegalArgumentException("Expected a bootable CP/M D81. Use --create-cpm-d81 SYSTEM.D64 with --cpm-native NEW.d81");
      byte[] stage = disk.read(40, 6);
      if(!Arrays.equals(stage, 0, COUNT, LOADER, 2 + SIZE, 2 + SIZE + COUNT)) return;
      if(!roms.supportsMfmBootstrap())
         throw new IllegalArgumentException("This D81 boot loader requires the C128 318020-05 Z80 bootstrap");
      if((stage[COUNT] & 255) != systemSectors(disk))
         throw new IllegalArgumentException("CPM+.SYS size differs from the D81 boot loader");
   }

   private static boolean cbm(byte[] sector) {
      return sector[0] == 'C' && sector[1] == 'B' && sector[2] == 'M';
   }
}
