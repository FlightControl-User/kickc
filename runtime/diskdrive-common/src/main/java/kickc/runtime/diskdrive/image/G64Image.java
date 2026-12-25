package kickc.runtime.diskdrive.image;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Objects;

/**
 * Immutable G64 version 0. Tracks are raw GCR streams and may have different
 * lengths, speed zones and contents on adjacent half-tracks.
 * @see <a href="https://vice-emu.sourceforge.io/vice_17.html">VICE G64 format</a>
 */
public final class G64Image implements DiskImage {
   public static final int MAX_HALF_TRACK = 85; // 42.5
   private static final String SIGNATURE = "GCR-1541";
   private static final int HEADER = 12;
   // 84 tracks of 65535 bytes plus speed maps fit in 7 MiB. Allow room for metadata.
   private static final int MAX_BYTES = 8 * 1024 * 1024;
   private final byte[] image;
   private final Track[] tracks;

   /** Each track is a view into the same private snapshot, including its optional speed map. */
   public static final class Track {
      private final byte[] image;
      private final int start, length, speed;

      private Track(byte[] image, int start, int length, int speed) {
         this.image = image;
         this.start = start;
         this.length = length;
         this.speed = speed;
      }

      public int length() { return length; }

      /** Editable copy of one revolution, in recorded bit order. */
      public byte[] bytes() { return Arrays.copyOfRange(image, start, start + length); }

      public int byteAt(int index) {
         return image[start + Objects.checkIndex(index, length)] & 255;
      }

      /** A constant zone, or four two-bit zone numbers per byte, most significant pair first. */
      public int speedZone(int index) {
         Objects.checkIndex(index, length);
         if(speed < 4) return speed;
         return (image[speed + index / 4] >>> (6 - 2 * (index & 3))) & 3;
      }
   }

   private boolean hasSlot(int halfTrack) {
      return halfTrack >= 2 && halfTrack < tracks.length;
   }

   /** Physical head position, with 2 for track 1.0 and 3 for track 1.5. Missing tracks return null. */
   public Track track(int halfTrack) {
      return hasSlot(halfTrack) ? tracks[halfTrack] : null;
   }

   /** Check before opening the write gate. Shared recordings need room for a private copy. */
   public boolean canWrite(int halfTrack, int length) {
      if(!hasSlot(halfTrack) || length < 1 || length > 0xffff) return false;
      Track track = tracks[halfTrack];
      if(track != null && length != track.length) return false;
      return image.length + 2 + length <= MAX_BYTES || track != null && !shared(track);
   }

   /** New DOS 2A disk with 35 formatted tracks and space in the table through 42.5. */
   public static G64Image blank(String name, String id) {
      var source = D64Image.blank(name, id);
      int slots = MAX_HALF_TRACK - 1;
      int maximum = 7928;
      int data = HEADER + slots * 8;
      var file = ByteBuffer.allocate(data + D64Image.TRACKS * (2 + maximum)).order(ByteOrder.LITTLE_ENDIAN);
      file.put(SIGNATURE.getBytes(StandardCharsets.US_ASCII)).put((byte)0).put((byte)slots).putShort((short)maximum);
      for(int track = 1; track <= D64Image.TRACKS; track++) {
         int slot = (track - 1) * 2;
         byte[] raw = GcrCodec.encodeTrack(source, track);
         file.putInt(HEADER + slot * 4, data);
         file.putInt(HEADER + (slots + slot) * 4, GcrCodec.speedZone(track));
         file.position(data).putShort((short)raw.length).put(raw);
         data += 2 + maximum;
      }
      return new G64Image(file.array(), false);
   }

   /** Replace the bits of a recorded half-track without interpreting any sectors. */
   public G64Image withTrack(int halfTrack, byte[] raw) {
      Track track = track(halfTrack);
      if(track == null || raw.length != track.length)
         throw new IllegalArgumentException("Expected an existing G64 half-track of the same length");
      int start = track.start;
      if(Arrays.equals(image, start, start + raw.length, raw, 0, raw.length)) return this;

      if(shared(track)) return append(halfTrack, raw, track.speed);
      byte[] next = image.clone();
      System.arraycopy(raw, 0, next, start, raw.length);
      return new G64Image(next, false);
   }

   /** Record an empty slot at a constant speed without moving any existing data. */
   public G64Image withNewTrack(int halfTrack, byte[] raw, int zone) {
      if(!hasSlot(halfTrack) || tracks[halfTrack] != null)
         throw new IllegalArgumentException("Expected an empty G64 half-track slot");
      if(zone < 0 || zone > 3) throw new IllegalArgumentException("Invalid G64 speed zone " + zone);
      return append(halfTrack, raw, zone);
   }

   /** Leave the old bytes in place for other slots, shared maps and trailing metadata. */
   private G64Image append(int halfTrack, byte[] raw, int speed) {
      if(raw.length == 0 || raw.length > 0xffff || image.length + 2 + raw.length > MAX_BYTES)
         throw new IllegalArgumentException("Cannot append a G64 track of length " + raw.length);
      byte[] next = Arrays.copyOf(image, image.length + 2 + raw.length);
      var file = ByteBuffer.wrap(next).order(ByteOrder.LITTLE_ENDIAN);
      int slot = halfTrack - 2;
      int slots = tracks.length - 2;
      if(Short.toUnsignedInt(file.getShort(10)) < raw.length) file.putShort(10, (short)raw.length);
      file.putInt(HEADER + slot * 4, image.length);
      file.putInt(HEADER + (slots + slot) * 4, speed);
      file.position(image.length).putShort((short)raw.length).put(raw);
      return new G64Image(next, false);
   }

   /** Include overlapping length words and speed maps, even the track's own map. */
   private boolean shared(Track track) {
      int end = track.start + track.length;
      for(Track other : tracks) {
         if(other == null) continue;
         if(other != track && other.start - 2 < end && other.start + other.length > track.start)
            return true;
         if(other.speed > 3 && other.speed < end && other.speed + (other.length + 3) / 4 > track.start)
            return true;
      }
      return false;
   }

   @Override public void create(Path path) throws IOException { DiskImageFile.create(path, image); }
   @Override public void save(Path path) throws IOException { DiskImageFile.save(path, image); }
   @Override public boolean matches(Path path) throws IOException { return DiskImageFile.matches(path, image); }

   public static G64Image load(Path path) throws IOException {
      try(var input = Files.newInputStream(path)) {
         return new G64Image(input.readNBytes(MAX_BYTES + 1), false);
      } catch(IllegalArgumentException ex) {
         throw new IOException(path + ": " + ex.getMessage(), ex);
      }
   }

   public G64Image(byte[] bytes) { this(bytes, true); }

   private G64Image(byte[] bytes, boolean copy) {
      if(bytes.length < HEADER || bytes.length > MAX_BYTES)
         throw new IllegalArgumentException("Invalid G64 image size " + bytes.length);
      if(copy) bytes = bytes.clone();
      image = bytes;
      if(!SIGNATURE.equals(new String(bytes, 0, 8, StandardCharsets.US_ASCII)))
         throw new IllegalArgumentException("Expected GCR-1541 signature");
      if(bytes[8] != 0) throw new IllegalArgumentException("Unsupported G64 version " + (bytes[8] & 255));
      ByteBuffer file = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
      int count = bytes[9] & 255;
      int maximum = Short.toUnsignedInt(file.getShort(10));
      int speeds = HEADER + count * 4;
      int tablesEnd = speeds + count * 4;
      if(count < 1 || count > MAX_HALF_TRACK - 1 || maximum == 0 || bytes.length < tablesEnd)
         throw new IllegalArgumentException("Invalid G64 track count, maximum length or offset tables");
      tracks = new Track[count + 2];
      for(int slot = 0; slot < count; slot++) {
         long offset = Integer.toUnsignedLong(file.getInt(HEADER + slot * 4));
         if(offset == 0) continue;
         if(offset < tablesEnd || offset + 2 > bytes.length)
            throw new IllegalArgumentException("Invalid G64 track offset in slot " + slot);
         int length = Short.toUnsignedInt(file.getShort((int)offset));
         if(length == 0 || length > maximum || offset + 2 + length > bytes.length)
            throw new IllegalArgumentException("Invalid G64 track length in slot " + slot);
         long speed = Integer.toUnsignedLong(file.getInt(speeds + slot * 4));
         if(speed > 3 && (speed < tablesEnd || speed + (length + 3) / 4 > bytes.length))
            throw new IllegalArgumentException("Invalid G64 speed map in slot " + slot);
         tracks[slot + 2] = new Track(bytes, (int)offset + 2, length, (int)speed);
      }
   }
}
