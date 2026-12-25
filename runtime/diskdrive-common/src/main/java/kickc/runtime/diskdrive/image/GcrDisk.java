package kickc.runtime.diskdrive.image;

/** Sector image for single- or double-sided Commodore GCR drives. */
public interface GcrDisk extends DiskImage {
   int MAX_CYLINDER = 42;
   int SECTOR_SIZE = 256;

   int trackCount();
   int errorCode(int track, int sector);
   byte[] read(int track, int sector);
   GcrDisk withSector(int track, int sector, byte[] payload);
   GcrDisk withTrack(int track, byte[][] sectors);

   /** Convert a logical header number to its cylinder for density and sector spacing. */
   default int physicalTrack(int track) { return track; }

   /** Logical header number at the selected head position, or zero outside the medium. */
   default int logicalTrack(int cylinder, int side) {
      return side == 0 && cylinder >= 1 && cylinder <= trackCount() ? cylinder : 0;
   }

   static int sectorsOnCylinder(int cylinder) {
      if(cylinder < 1 || cylinder > MAX_CYLINDER)
         throw new IllegalArgumentException("Invalid GCR cylinder " + cylinder);
      return cylinder <= 17 ? 21 : cylinder <= 24 ? 19 : cylinder <= 30 ? 18 : 17;
   }
}
