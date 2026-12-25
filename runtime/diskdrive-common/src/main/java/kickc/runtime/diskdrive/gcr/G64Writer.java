package kickc.runtime.diskdrive.gcr;

import kickc.runtime.diskdrive.image.G64Image;

/** One uninterrupted write to the circular bitstream. Only the bits clocked
 * out by the drive are replaced, including invalid GCR and arbitrary sync. */
final class G64Writer {
   private final int halfTrack, zone, shift;
   private final byte[] raw;
   private int index;
   private boolean pending;

   static G64Writer open(G64Image image, G64Reader head, int halfTrack, int zone) {
      var track = image.track(halfTrack);
      int length = track == null ? 200_000 / (32 - 2 * zone) : track.length();
      if(!image.canWrite(halfTrack, length)) return null;
      byte[] raw = track == null ? new byte[length] : track.bytes();
      return new G64Writer(halfTrack, zone, raw, head.nextBit(length));
   }

   private G64Writer(int halfTrack, int zone, byte[] raw, int startBit) {
      this.halfTrack = halfTrack;
      this.zone = zone;
      this.raw = raw;
      index = startBit >>> 3;
      shift = startBit & 7;
   }

   G64Writer(G64Writer source) {
      this(source.halfTrack, source.zone, source.raw.clone(), source.index * 8 + source.shift);
      pending = source.pending;
   }

   boolean hasPendingBytes() { return pending; }

   void advanceByte() {
      if(++index == raw.length) index = 0;
   }

   /** The output latch shifts MSB first. Preserve the unwritten ends of
    * both file bytes even if the second one wraps across the index. */
   void writeByte(int value) {
      pending = true;
      int mask = 0xff >>> shift;
      raw[index] = (byte)((raw[index] & ~mask) | (value >>> shift));
      advanceByte();
      if(shift != 0) raw[index] = (byte)((raw[index] & mask) | (value << (8 - shift)));
   }

   /** A manual flush can occur before the gate closes. Keep the write cursor
    * intact so the next byte continues the same recording. */
   G64Image snapshot(G64Image image) {
      var updated = image.track(halfTrack) == null
            ? image.withNewTrack(halfTrack, raw, zone) : image.withTrack(halfTrack, raw);
      pending = false;
      return updated;
   }
}
