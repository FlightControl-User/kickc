package kickc.runtime.diskdrive.mfm;

import kickc.runtime.diskdrive.image.DiskImage;

/**
 * An immutable disk with addressable MFM records. Cylinder, head and index
 * count from zero. The sector argument of a physical transfer is the ID
 * written in the address mark, which can differ from its rotational index.
 */
public interface MfmDisk extends DiskImage {
   int cylinders();
   int heads();
   int sectorsPerTrack();
   int sectorSize();
   default int sectorsPerTrack(int cylinder, int head) { return sectorsPerTrack(); }
   default int sectorSize(int cylinder, int head) { return sectorSize(); }
   default int firstSector() { return 1; }
   default int trackId(int cylinder) { return cylinder; }
   default int headId(int head) { return head; }

   /** ID of the record at the given position in a revolution. */
   default int sectorId(int cylinder, int head, int index) { return firstSector() + index; }

   /** Rotational index of a physical sector ID, or -1 if this track lacks it. */
   default int sectorIndex(int cylinder, int head, int sector) {
      for(int i = 0; i < sectorsPerTrack(cylinder, head); i++)
         if(sectorId(cylinder, head, i) == sector) return i;
      return -1;
   }

   byte[] readPhysical(int cylinder, int head, int sector);
   MfmDisk withPhysical(int cylinder, int head, int sector, byte[] payload);
}
