package kickc.runtime.diskdrive.gcr;

import kickc.ic.CpuEngine;
import kickc.ic.Via;
import kickc.runtime.diskdrive.image.GcrDisk;
import kickc.runtime.diskdrive.image.DiskImage;
import kickc.runtime.diskdrive.image.G64Image;
import kickc.runtime.diskdrive.image.GcrCodec;

/** DOS reads and writes the rotating bitstream through VIA 2. */
public final class GcrMechanism {
   private static final int REVOLUTION = 200_000; // 300 RPM at 1 MHz
   private static final int SYNC = 0x3ff; // ten consecutive one bits
   private final Via disk;
   private final CpuEngine cpu;
   private final GcrDataSeparator separator = new GcrDataSeparator();
   private DiskImage image;
   private GcrTrack[] tracks;
   private G64Reader rawReader;
   private G64Writer rawWriter;
   private int halfTrack = 36, phase = -1, side;
   private int rotation, lastBit = -1;
   private int changeClocks;
   private int shift, bits, data = 0xff;
   private boolean pendingReady;
   private int readyLow;
   private boolean writable, present, hadDisk;
   private byte[] writeBuffer;
   private int writeClocks, writeStart, written;

   public GcrMechanism(Via disk, CpuEngine cpu) {
      this.disk = disk;
      this.cpu = cpu;
      disk.inputs(() -> disk.cb2() ? data : 0xff, this::sensors);
   }

   public DiskImage image() { return image; }
   public int track() { return halfTrack / 2; }
   public int halfTrack() { return halfTrack; }

   public boolean byteReady() { return readyLow != 0; }

   public void side(int selected) {
      if(side == selected) return;
      stopWriting();
      side = selected;
      clearReadClock();
   }

   private int logicalTrack() {
      return ((GcrDisk)image).logicalTrack(track(), side);
   }

   public void mount(DiskImage image, boolean writable) {
      mount(image, writable, image != null);
   }

   /** Keep the VIA stepper and write-protect sensor connected when a separate
    * controller handles the recording on this spindle. */
   public void mountExternal(boolean writable) {
      mount(null, writable, true);
   }

   private void mount(DiskImage image, boolean writable, boolean present) {
      GcrTrack[] encoded = null;
      if(image instanceof GcrDisk disk) {
         encoded = new GcrTrack[disk.trackCount() + 1];
         for(int t = 1; t < encoded.length; t++) encoded[t] = GcrTrack.fromImage(disk, t);
      }
      rawReader = image instanceof G64Image g64 ? new G64Reader(g64, halfTrack) : null;
      // Pulse the sensor on replacement, even after an explicit eject.
      // An empty slot and a writable disk both leave PB4 high, so DOS
      // would otherwise keep using the previous disk's cached BAM.
      changeClocks = hadDisk && present ? 50_000 : 0;
      hadDisk |= present;
      this.present = present;
      this.writable = writable && present;
      rawWriter = null;
      stopWriting();
      this.image = image;
      tracks = encoded;
      rotation = 0;
      lastBit = -1;
      separator.reset();
      pendingReady = false;
      readyLow = 0;
      shift = bits = 0;
      data = 0xff;
   }

   public void copyStateFrom(GcrMechanism source) {
      side = source.side;
      image = source.image;
      tracks = source.tracks == null ? null : source.tracks.clone(); // copy a track on first modification
      rawReader = source.rawReader == null ? null : new G64Reader(source.rawReader);
      rawWriter = source.rawWriter == null ? null : new G64Writer(source.rawWriter);
      writable = source.writable;
      present = source.present;
      hadDisk = source.hadDisk;
      writeClocks = source.writeClocks;
      writeStart = source.writeStart;
      written = source.written;
      writeBuffer = source.writeBuffer == null ? null : source.writeBuffer.clone();
      halfTrack = source.halfTrack;
      phase = source.phase;
      rotation = source.rotation;
      changeClocks = source.changeClocks;
      lastBit = source.lastBit;
      separator.copyStateFrom(source.separator);
      pendingReady = source.pendingReady;
      readyLow = source.readyLow;
      shift = source.shift;
      bits = source.bits;
      data = source.data;
   }

   private int sensors() {
      // PB4 is low for write-protected media. PB7 is active-low SYNC.
      boolean protectedSensor = present && !writable;
      if(changeClocks > 0) protectedSensor = !protectedSensor;
      int pins = protectedSensor ? 0xef : 0xff;
      return shift == SYNC ? pins & 0x7f : pins;
   }

   public void tick() {
      if(readyLow > 0) readyLow--;
      disk.setCA1(readyLow == 0);
      if(pendingReady) {
         pendingReady = false;
         signalReady();
      }
      int pins = disk.portB();
      int outputs = disk.peek(2);
      // DOS preloads ORB from pulled-up inputs before enabling the outputs.
      // The first driven phase establishes a reference, without a step.
      int nextPhase = (outputs & 3) == 3 ? pins & 3 : -1;
      if(phase != nextPhase) {
         stopWriting();
         // One adjacent phase change moves half a track. A jump across
         // opposite phases cannot establish a direction.
         int step = (nextPhase - phase) & 3;
         if(phase >= 0 && nextPhase >= 0 && (pins & 4) != 0) {
            int previous = halfTrack;
            if(step == 1) halfTrack = Math.min(halfTrack + 1, G64Image.MAX_HALF_TRACK);
            if(step == 3) halfTrack = Math.max(halfTrack - 1, 2);
            if(previous != halfTrack && rawReader != null) {
               rawReader.seek(halfTrack);
               // A step between aligned tracks does not reset the read circuitry.
               if(!rawReader.hasTrack()) clearReadClock();
            }
         }
         phase = nextPhase;
      }
      if(changeClocks > 0) {
         changeClocks--;
         return;
      }
      if(image == null) return;
      if((pins & 4) == 0) {
         stopWriting();
         clearReadClock();
         return;
      }

      // Capture the exact bit position when CB2 opens the gate, before
      // advancing the spindle. Publish the splice before the next read.
      boolean reading = disk.cb2();
      int zone = (pins >>> 5) & 3;
      if(reading && rawWriter != null) stopWriting();
      if(!reading && side == 0 && writable && rawReader != null && rawWriter == null && writeClocks == 0)
         rawWriter = G64Writer.open((G64Image)image, rawReader, halfTrack, zone);

      // The spindle keeps turning even while the write gate is active.
      int rawBit = rawReader != null ? rawReader.tick() : -1;
      int angle = rotation;
      if(rawReader == null && ++rotation == REVOLUTION) rotation = 0;
      if(!reading) {
         clearReadClock();
         // PB6:5 select the write clock. BYTE READY continues pulsing while
         // the ROM feeds successive GCR bytes into the output latch.
         if(++writeClocks >= 32 - 2 * zone) {
            writeClocks = 0;
            if(rawWriter != null) {
               if(disk.peek(3) == 0xff) rawWriter.writeByte(disk.portA());
               else rawWriter.advanceByte();
            } else if(writable && tracks != null && (halfTrack & 1) == 0 &&
                  logicalTrack() != 0 && disk.peek(3) == 0xff)
               writeByte(angle, disk.portA());
            byteReady(outputs, false);
         }
         return;
      }
      if(writeBuffer != null) finishWrite();
      writeClocks = 0;
      int transition;
      if(rawReader != null) {
         if(!rawReader.hasTrack() || side != 0) return;
         transition = rawBit == 1 ? rawReader.transitionPhase() : 0;
      } else {
         if((halfTrack & 1) != 0 || logicalTrack() == 0) {
            clearReadClock();
            return;
         }
         transition = sectorTransition(angle);
      }
      // PB6:5 tune the decoder independently of the density on the disk.
      int sample = separator.tick(zone, transition);
      if(sample >= 0) readBit(sample, outputs);
   }

   private void clearReadClock() {
      separator.reset();
      shift = bits = 0;
      lastBit = -1;
   }

   /** Locate a flux reversal within this CPU cycle, in 16 MHz clocks. */
   private int sectorTransition(int angle) {
      byte[] stream = tracks[logicalTrack()].bytes();
      int position = angle * stream.length;
      int bit = position / (REVOLUTION / 8);
      if(bit == lastBit) return 0;
      lastBit = bit;
      if((stream[bit >>> 3] & (0x80 >>> (bit & 7))) == 0) return 0;
      int elapsed = position - bit * (REVOLUTION / 8);
      // A seek can land in the middle of a cell whose transition already passed.
      return elapsed < stream.length ? 16 - elapsed * 16 / stream.length : 0;
   }

   private void readBit(int sample, int outputs) {
      shift = ((shift << 1) | sample) & SYNC;
      // Unlatched reads of PA ($1C01 or $1C0F) see the moving shift register.
      // With ACR bit 0 set the VIA itself captures the byte on the CA1 edge.
      data = shift & 0xff;
      if(shift == SYNC) {
         bits = 0; // the first zero after SYNC starts the next byte
         return;
      }
      if(++bits != 8) return;
      bits = 0;
      byteReady(outputs, separator.samplePhase() > 7);
   }

   public boolean hasPendingBytes() {
      return rawWriter != null && rawWriter.hasPendingBytes();
   }

   public void snapshotRawWrite() {
      if(!hasPendingBytes()) return;
      var updated = rawWriter.snapshot((G64Image)image);
      if(updated != image) {
         rawReader.replaceImage(updated, halfTrack);
         image = updated;
      }
   }

   private void stopWriting() {
      snapshotRawWrite();
      rawWriter = null;
      writeClocks = written = 0;
      writeBuffer = null;
   }

   /** Keep the last revolution of an uninterrupted write. Advance by one byte
    * per BYTE READY pulse so the fractional byte at the index cannot drop data. */
   private void writeByte(int angle, int value) {
      if(writeBuffer == null) {
         writeBuffer = new byte[tracks[logicalTrack()].bytes().length];
         writeStart = angle * writeBuffer.length / REVOLUTION;
      }
      writeBuffer[written++ % writeBuffer.length] = (byte)value;
      if(written == 2 * writeBuffer.length) written = writeBuffer.length;
   }

   private void finishWrite() {
      int track = logicalTrack();
      GcrDisk disk = (GcrDisk)image;
      if(written >= writeBuffer.length) {
         // The ROM measures a track with long runs of $FF and $55, then
         // erases it and writes all header/data pairs with the gate still on.
         int split = writeBuffer.length - writeStart;
         byte[] raw = new byte[writeBuffer.length];
         System.arraycopy(writeBuffer, split, raw, 0, writeStart);
         System.arraycopy(writeBuffer, 0, raw, writeStart, split);
         var format = GcrTrack.decode(track, raw, disk);
         if(format == null) {
            tracks[track] = new GcrTrack(raw, new int[0]);
         } else {
            tracks[track] = format.track();
            image = disk.withTrack(track, format.sectors());
         }
      } else {
         // A normal DOS write replaces only the data block after its header.
         for(int pos = 2; pos + GcrCodec.DATA_LENGTH <= written; pos++) {
            if(writeBuffer[pos - 2] != -1 || writeBuffer[pos - 1] != -1 || writeBuffer[pos] == -1) continue;
            int sector = tracks[track].sectorAt((writeStart + pos) % writeBuffer.length);
            if(sector < 0) continue;
            byte[] payload = GcrCodec.decodeData(writeBuffer, pos);
            if(payload == null) continue;
            var updated = disk.withSector(track, sector, payload);
            // Clearing a recorded fault can also restore a missing sync or
            // damaged header. Keep the mounted view consistent with a reload.
            tracks[track] = disk.errorCode(track, sector) == 1
                  ? tracks[track].withData(sector, writeBuffer, pos)
                  : GcrTrack.fromImage(updated, track);
            image = updated;
            break;
         }
      }
      stopWriting();
   }

   private void byteReady(int outputs, boolean late) {
      // CA2 enables BYTE READY. Late shifter edges miss the CPU setup
      // window and are sampled on the next 1 MHz clock.
      if((outputs & 4) != 0 && disk.ca2()) {
         if(late) pendingReady = true;
         else signalReady();
      }
   }

   private void signalReady() {
      readyLow = 2;
      disk.setCA1(false);
      cpu.setFlag(CpuEngine.FLAG_OVERFLOW, true);
   }
}
