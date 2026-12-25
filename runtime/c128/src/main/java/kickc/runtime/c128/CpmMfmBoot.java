package kickc.runtime.c128;

import kickc.runtime.diskdrive.image.MfmImage;

import java.util.Arrays;

/**
 * The standard C128 BOOT probes using a GCR U1 command. The first 512
 * bytes of cpm-mfm.asm supply an alternative SYS program. The second 512
 * belong on the reserved system track and are read by that program over IEC.
 */
final class CpmMfmBoot {
   private static final int PRG_SIZE = 2 + 512;
   private static final int COUNT = 8;
   private static final byte[] LOADER = CpmBootLoader.program("cpm-mfm.prg", 0x1600, 1024);

   private CpmMfmBoot() {}

   static MfmImage create(CpmDisk source) {
      var disk = CpmMfmFiles.convert(source);
      byte[] sector = Arrays.copyOfRange(LOADER, PRG_SIZE, LOADER.length);
      sector[COUNT] = (byte)systemSectors(disk);
      return disk.withPhysical(0, 0, 0, sector);
   }

   private static int systemSectors(MfmImage disk) {
      return CpmBootLoader.systemSectors(disk.readPhysical(0, 1, 18), CpmMfmFiles.systemLength(disk));
   }

   static byte[] bootstrap(MfmImage disk, C128Roms roms) {
      if(disk.geometry() != MfmImage.Geometry.KAYPRO_IV ||
            !Arrays.equals(disk.readPhysical(0, 0, 0), 0, COUNT, LOADER, PRG_SIZE, PRG_SIZE + COUNT))
         throw new IllegalArgumentException("Expected a bootable C128 MFM system disk. Use --create-cpm-mfm SYSTEM.D64 with --cpm-native NEW.img");
      if((disk.readPhysical(0, 0, 0)[COUNT] & 255) != systemSectors(disk))
         throw new IllegalArgumentException("CPM+.SYS size differs from the MFM boot sector");
      if(!roms.supportsMfmBootstrap())
         throw new IllegalArgumentException("MFM boot requires the C128 318020-05 Z80 bootstrap");
      return Arrays.copyOf(LOADER, PRG_SIZE);
   }
}
