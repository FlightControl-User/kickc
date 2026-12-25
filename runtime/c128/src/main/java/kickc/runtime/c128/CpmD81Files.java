package kickc.runtime.c128;

import kickc.runtime.diskdrive.image.D81Image;

import java.util.Arrays;

/** CP/M Plus on the 1581, using the May 1987 C128 BIOS disk parameters. */
public final class CpmD81Files {
   private static final int BLOCKS = 397;
   private static final int SECTOR = D81Image.SECTOR_SIZE;
   private static final int HEADER = 39 * D81Image.SECTORS * SECTOR;
   private static final int RESERVED = 20 * SECTOR;

   private CpmD81Files() {}

   /** Keep the first side of cylinder 39 for CBM DOS and the boot loader.
    * The BIOS skips this side between logical tracks 77 and 78. */
   public static D81Image convert(CpmDisk source) {
      byte[] data = CpmMfmFiles.repack(source, BLOCKS);
      byte[] raw = new byte[D81Image.SIZE];
      System.arraycopy(data, 0, raw, 0, HEADER);
      System.arraycopy(data, HEADER, raw, HEADER + RESERVED, data.length - HEADER);

      // Protect the entire CP/M volume from CBM DOS allocation. Preserve the
      // header, BAM links, disk ID and empty directory terminator.
      var formatted = D81Image.blank("CP/M PLUS", "CP");
      for(int sector = 0; sector < 4; sector++) {
         byte[] block = formatted.read(40, sector);
         if(sector == 1 || sector == 2) Arrays.fill(block, 16, block.length, (byte)0);
         System.arraycopy(block, 0, raw, HEADER + sector * SECTOR, SECTOR);
      }
      return new D81Image(raw);
   }

   /** Verify CPM+.SYS starts at 1/16 and occupies contiguous blocks. */
   public static int systemLength(D81Image disk) {
      byte[] dir = new byte[CpmMfmFiles.DIRECTORY];
      for(int pos = 0; pos < dir.length; pos += SECTOR)
         System.arraycopy(disk.read(1, pos / SECTOR), 0, dir, pos, SECTOR);
      return CpmMfmFiles.systemLength(dir, BLOCKS);
   }
}
