package kickc.runtime.diskdrive.gcr;

import kickc.runtime.diskdrive.image.GcrCodec;
import kickc.runtime.diskdrive.image.GcrDisk;

import java.util.Arrays;

/** One circular GCR track. Keep the actual sector positions after a format. */
record GcrTrack(byte[] bytes, int[] dataOffsets) {
   static GcrTrack fromImage(GcrDisk image, int track) {
      int cylinder = image.physicalTrack(track);
      int[] offsets = new int[GcrDisk.sectorsOnCylinder(cylinder)];
      for(int s = 0; s < offsets.length; s++) offsets[s] = GcrCodec.dataOffset(cylinder, s);
      return new GcrTrack(GcrCodec.encodeTrack(image, track), offsets);
   }

   /** The shift register and write gate may displace a data write by a few bytes. */
   int sectorAt(int position) {
      for(int s = 0; s < dataOffsets.length; s++) {
         int distance = Math.abs(position - dataOffsets[s]);
         if(Math.min(distance, bytes.length - distance) <= 4) return s;
      }
      return -1;
   }

   GcrTrack withData(int sector, byte[] block, int start) {
      byte[] next = bytes.clone();
      int offset = dataOffsets[sector];
      int first = Math.min(GcrCodec.DATA_LENGTH, next.length - offset);
      System.arraycopy(block, start, next, offset, first);
      System.arraycopy(block, start + first, next, 0, GcrCodec.DATA_LENGTH - first);
      return new GcrTrack(next, dataOffsets);
   }

   record Format(GcrTrack track, byte[][] sectors) {}

   /** Decode one revolution, including a header or data block crossing the index.
    * Calibration patterns and incomplete tracks remain readable by the ROM but
    * cannot replace any sectors in the image. */
   static Format decode(int track, byte[] raw) {
      return decode(track, raw, null);
   }

   static Format decode(int track, byte[] raw, GcrDisk image) {
      int count = GcrDisk.sectorsOnCylinder(image == null ? track : image.physicalTrack(track));
      int[] offsets = new int[count];
      byte[][] sectors = new byte[count][];
      GcrCodec.Header first = null;
      // Start on a header sync, then walk exactly one revolution from there.
      byte[] stream = Arrays.copyOf(raw, 2 * raw.length);
      System.arraycopy(raw, 0, stream, raw.length, raw.length);
      int pos = 2;
      for(int s = 0; s < count; s++) {
         GcrCodec.Header header;
         do {
            pos = nextBlock(stream, pos);
            if(pos < 0 || (first == null && pos > raw.length + 1)) return null;
            header = GcrCodec.decodeHeader(stream, pos++, image);
         } while(first == null && header == null);
         if(header == null || header.track() != track || sectors[header.sector()] != null) return null;
         if(first == null) first = header;
         if(header.id1() != first.id1() || header.id2() != first.id2()) return null;
         pos = nextBlock(stream, pos + GcrCodec.HEADER_LENGTH - 1);
         if(pos < 0) return null;
         byte[] payload = GcrCodec.decodeData(stream, pos);
         if(payload == null) return null;
         sectors[header.sector()] = payload;
         offsets[header.sector()] = pos % raw.length;
         pos += GcrCodec.DATA_LENGTH;
      }
      return new Format(new GcrTrack(raw, offsets), sectors);
   }

   private static int nextBlock(byte[] stream, int pos) {
      for(; pos < stream.length; pos++)
         if(stream[pos - 2] == -1 && stream[pos - 1] == -1 && stream[pos] != -1) return pos;
      return -1;
   }
}
