package kickc.runtime.diskdrive.mfm;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class TestWd1770External {
   /** Two test cylinders with different geometries. Physical sector IDs begin
    * at zero on the first side, and continue on the second side with skew. */
   private record Disk(int written, byte[] bytes) implements MfmDisk {
      @Override public int cylinders() { return 2; }
      @Override public int heads() { return 2; }
      @Override public int sectorsPerTrack() { return 16; }
      @Override public int sectorSize() { return 256; }
      @Override public int sectorsPerTrack(int cylinder, int head) { return cylinder == 0 ? 16 : 5; }
      @Override public int sectorSize(int cylinder, int head) { return cylinder == 0 ? 256 : 1024; }
      @Override public int firstSector() { return 0; }
      @Override public int trackId(int cylinder) { return cylinder + 1; }
      @Override public int headId(int head) { return 0; }
      @Override public int sectorId(int cylinder, int head, int index) {
         int count = sectorsPerTrack(cylinder, head);
         return head * count + index * 3 % count;
      }
      @Override public byte[] readPhysical(int cylinder, int head, int sector) {
         if(written == sector) return bytes.clone();
         byte[] payload = new byte[sectorSize(cylinder, head)];
         Arrays.fill(payload, (byte)sector);
         return payload;
      }
      @Override public Disk withPhysical(int cylinder, int head, int sector, byte[] payload) {
         assertEquals(sectorSize(cylinder, head), payload.length);
         return new Disk(sector, payload.clone());
      }
      @Override public void create(Path path) { throw new UnsupportedOperationException(); }
      @Override public void save(Path path) { throw new UnsupportedOperationException(); }
      @Override public boolean matches(Path path) { throw new UnsupportedOperationException(); }
   }

   private static void waitFor(Wd1770 fdc, int head, int mask, int expected) {
      for(int i = 0; i < 500_000 && (fdc.peek(0) & mask) != expected; i++) fdc.tick(true, head);
      assertEquals(expected, fdc.peek(0) & mask);
   }

   private static byte[] read(Wd1770 fdc, int head, int command, int size) {
      fdc.write(0, command);
      byte[] bytes = new byte[size];
      for(int i = 0; i < size; i++) {
         waitFor(fdc, head, 3, 3);
         bytes[i] = (byte)fdc.read(3);
      }
      waitFor(fdc, head, 0x7f, 0);
      return bytes;
   }

   @Test
   void externalHeadControlsTrackAddressAndRecordSize() {
      var fdc = new Wd1770(true);
      var disk = new Disk(-1, null);
      fdc.mount(disk, true);
      fdc.tick(true, 1);
      // The next address after index has skewed ID 19 and side byte zero.
      assertArrayEquals(new byte[]{1, 0, 19, 1}, Arrays.copyOf(read(fdc, 1, 0xc8, 6), 4));
      fdc.write(1, 1);
      fdc.write(2, 19);
      assertArrayEquals(disk.readPhysical(0, 1, 19), read(fdc, 1, 0x88, 256));

      fdc.write(3, 2);
      fdc.write(0, 0x18); // SEEK updates the register but cannot step the 1571.
      waitFor(fdc, 1, 1, 0);
      assertEquals(2, fdc.peek(1));
      assertEquals(0, fdc.cylinder());
      fdc.write(0, 0x88);
      waitFor(fdc, 1, 0x7f, 0x10);
      fdc.setCylinder(1);
      fdc.tick(true, 0);
      fdc.write(2, 0);
      fdc.write(0, 0xa8);
      for(int i = 0; i < 1024; i++) {
         waitFor(fdc, 0, 3, 3);
         fdc.write(3, i);
      }
      waitFor(fdc, 0, 0x7f, 0);
      byte[] actual = read(fdc, 0, 0x88, 1024);
      for(int i = 0; i < actual.length; i++) assertEquals((byte)i, actual[i]);
      assertNotSame(disk, fdc.image());
      assertEquals(3, read(fdc, 0, 0xc8, 6)[3]);
   }

   @Test
   void indexRequiresMediaAndMfmSearchRequiresARecordedTrack() {
      var fdc = new Wd1770(true);
      fdc.tick(true, 0);
      assertFalse(fdc.ready());
      assertEquals(0, fdc.peek(0) & 2);
      fdc.mount(null, false, true); // GCR disk
      assertTrue(fdc.ready());
      assertEquals(2, fdc.peek(0) & 2);
      waitFor(fdc, 0, 2, 0);
      fdc.write(0, 0xc8);
      for(int i = 0; i < 16; i++) fdc.tick(true, 0);
      assertEquals(1, fdc.peek(0) & 1);
      waitFor(fdc, 0, 0x7f, 0x10);
      fdc.mount(new Disk(-1, null), true);
      fdc.setCylinder(-1);
      fdc.write(0, 0x88);
      waitFor(fdc, 0, 0x7f, 0x10);
   }

   @Test
   void movingTheHeadAbortsAnUnfinishedWriteWithoutAffectingCheckpoint() {
      var fdc = new Wd1770(true);
      var disk = new Disk(-1, null);
      fdc.mount(disk, true);
      fdc.tick(true, 0);
      fdc.write(1, 1);
      fdc.write(2, 0);
      fdc.write(0, 0xa8);
      waitFor(fdc, 0, 3, 3);
      fdc.write(3, 42);
      var copy = new Wd1770(true);
      copy.copyStateFrom(fdc);
      fdc.setCylinder(1);
      assertEquals(0x10, fdc.peek(0) & 0x7f);
      assertSame(disk, fdc.image());
      for(int i = 1; i < 256; i++) {
         waitFor(copy, 0, 3, 3);
         copy.write(3, 0);
      }
      waitFor(copy, 0, 0x7f, 0);
      assertEquals(42, copy.image().readPhysical(0, 0, 0)[0]);
      fdc.mount(disk, false);
      fdc.write(1, 2);
      fdc.write(0, 0xa8);
      waitFor(fdc, 0, 0x7f, 0x40);
   }
}
