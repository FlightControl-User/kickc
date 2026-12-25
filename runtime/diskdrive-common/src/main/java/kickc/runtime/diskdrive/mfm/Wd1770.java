package kickc.runtime.diskdrive.mfm;

import java.util.Arrays;

/**
 * WD1770 family in double-density mode. The 1571 polls BUSY and DRQ at $2000,
 * the 1581 at $6000. A 250 kbit/s MFM transfer supplies a byte every 64 ticks
 * of the 2 MHz clock. Sector images specify order but contain no physical gaps.
 * @see <a href="https://datasheet.octopart.com/WD1770PH-Western-Digital-datasheet-181528411.pdf">WD177X data sheet</a>
 */
public final class Wd1770 {
   private static final int REVOLUTION = 400_000, BYTE = 64;
   private static final int BUSY = 1, DRQ = 2, LOST = 4, NOT_FOUND = 16, PROTECTED = 64;
   private static final int[] WD1772_STEP = {12_000, 24_000, 4_000, 6_000};
   private static final int[] WD1770_STEP = {12_000, 24_000, 40_000, 60_000};
   private final boolean externalStepper;
   private MfmDisk image;
   private boolean writable, changed, motor, present;
   private int cylinder, head, rotation;
   private int track, sector, data, command, status, delay, direction;
   private int target, position, transferHead, record;
   private byte[] transfer;

   /** WD1772 with direct stepper control, as used in the 1581 with J1 open. */
   public Wd1770() { this(false); }

   /** The 1571 uses a WD1770 but VIA2 drives the stepper coils independently. */
   public Wd1770(boolean externalStepper) {
      this.externalStepper = externalStepper;
      reset();
   }

   public void reset() {
      track = data = command = status = delay = 0;
      sector = direction = 1;
      transfer = null;
   }

   public void mount(MfmDisk disk, boolean writable) { mount(disk, writable, disk != null); }

   /** A GCR disk supplies index pulses but has no addressable MFM recording. */
   public void mount(MfmDisk disk, boolean writable, boolean present) {
      image = disk;
      this.present = present;
      this.writable = writable;
      changed = true;
      if((status & BUSY) != 0) complete(NOT_FOUND);
   }

   /** Physical cylinder from the 1571 stepper, or -1 between tracks. The track
    * register remains under firmware control even when the head moves. */
   public void setCylinder(int value) {
      if(!externalStepper) throw new IllegalStateException("The controller drives its own stepper");
      if(value == cylinder) return;
      cylinder = value;
      if(present) changed = false;
      if(command >= 0x80 && (status & BUSY) != 0) complete(NOT_FOUND);
   }

   public void copyStateFrom(Wd1770 source) {
      if(externalStepper != source.externalStepper)
         throw new IllegalArgumentException("Expected a matching WD177x stepper configuration");
      image = source.image;
      present = source.present;
      writable = source.writable;
      changed = source.changed;
      motor = source.motor;
      cylinder = source.cylinder;
      head = source.head;
      rotation = source.rotation;
      track = source.track;
      sector = source.sector;
      data = source.data;
      command = source.command;
      status = source.status;
      delay = source.delay;
      direction = source.direction;
      target = source.target;
      position = source.position;
      transferHead = source.transferHead;
      record = source.record;
      transfer = source.transfer == null ? null : source.transfer.clone();
   }

   public MfmDisk image() { return image; }
   public int cylinder() { return cylinder; }
   public boolean diskChanged() { return changed || !present; }
   public boolean ready() { return motor && present; }

   public int peek(int reg) {
      return switch(reg & 3) {
         case 0 -> {
            int flags = status | (motor ? 0x80 : 0);
            if(command < 0x80 || (command & 0xf0) == 0xd0) {
               if(cylinder == 0) flags |= 4;
               if(ready()) flags |= 0x20 | (rotation < 4_000 ? 2 : 0);
               if(present && !writable) flags |= PROTECTED;
            }
            yield flags;
         }
         case 1 -> track;
         case 2 -> sector;
         default -> data;
      };
   }

   public int read(int reg) {
      int value = peek(reg);
      if((reg & 3) == 3 && !writing()) status &= ~DRQ;
      return value;
   }

   public void write(int reg, int value) {
      value &= 0xff;
      switch(reg & 3) {
         case 0 -> start(value);
         case 1 -> { if((status & BUSY) == 0) track = value; }
         case 2 -> { if((status & BUSY) == 0) sector = value; }
         case 3 -> {
            data = value;
            if((status & DRQ) != 0 && writing()) {
               transfer[position - 1] = (byte)data;
               status &= ~DRQ;
            }
         }
      }
   }

   private boolean writing() { return (command & 0xe0) == 0xa0 || command >= 0xf0; }

   private void start(int value) {
      if((value & 0xf0) == 0xd0) { // Force interrupt aborts an incomplete transfer.
         command = value;
         complete(0);
         return;
      }
      if((status & BUSY) != 0) return;
      command = value;
      status = BUSY;
      if(command < 0x80) {
         int steps;
         if(command < 0x10) {
            steps = -cylinder;
            track = 0;
         } else if(command < 0x20) {
            steps = data - track;
            track = data;
         } else {
            if(command >= 0x40) direction = command < 0x60 ? 1 : -1;
            steps = direction;
            if((command & 0x10) != 0) track = (track + steps) & 255;
         }
         if(steps != 0) direction = Integer.signum(steps);
         target = Math.clamp(cylinder + steps, 0, 79);
         delay = Math.max(1, Math.abs(steps)) * (externalStepper ? WD1770_STEP : WD1772_STEP)[command & 3];
      } else {
         scheduleTransfer((command & 4) == 0 ? 0 : 60_000);
      }
   }

   private boolean recorded(int side) {
      return image != null && cylinder >= 0 && cylinder < image.cylinders() && side >= 0 && side < image.heads();
   }

   private int sectorSize() { return image.sectorSize(cylinder, transferHead); }
   private int records() { return image.sectorsPerTrack(cylinder, transferHead); }
   private int sectorId(int index) { return image.sectorId(cylinder, transferHead, index); }

   private void scheduleTransfer(int settle) {
      transferHead = head;
      position = 0;
      transfer = null;
      record = -1;
      if(!recorded(head) || records() <= 0) {
         delay = settle + BYTE;
         return;
      }
      int phase = (rotation + settle) % REVOLUTION;
      if(command < 0xc0) {
         record = image.sectorIndex(cylinder, head, sector);
         int start = record * REVOLUTION / records();
         delay = settle + Math.floorMod(start - phase, REVOLUTION) + BYTE;
      } else if(command < 0xd0) {
         int next = (phase * records()) / REVOLUTION + 1;
         record = next % records();
         delay = settle + (next * REVOLUTION + records() - 1) / records() - phase;
      } else {
         delay = settle + REVOLUTION - phase;
      }
   }

   /** One 2 MHz controller tick, independently of the 1571 CPU speed. */
   public void tick(boolean motor, int head) {
      this.motor = motor;
      this.head = head;
      if(motor && ++rotation == REVOLUTION) rotation = 0;
      if(delay == 0 || --delay != 0) return;
      if(command < 0x80) {
         if(!externalStepper) {
            cylinder = target;
            if(present) changed = false;
         }
         boolean verify = (command & 4) != 0;
         complete(verify && (!ready() || !recorded(head) || image.trackId(cylinder) != track) ? NOT_FOUND : 0);
         return;
      }
      if(!ready() || head != transferHead || !recorded(head) || records() <= 0
            || (command < 0xc0 && (image.trackId(cylinder) != track || record < 0))) {
         complete(NOT_FOUND);
         return;
      }
      if(writing() && !writable) {
         complete(PROTECTED);
         return;
      }
      if((status & DRQ) != 0) {
         complete(LOST);
         return;
      }
      if(transfer == null) {
         if(command < 0xc0) {
            transfer = writing() ? new byte[sectorSize()] : image.readPhysical(cylinder, transferHead, sector);
         } else if(command < 0xd0) {
            sector = image.trackId(cylinder);
            transfer = address(sectorId(record));
         } else {
            if(sectorSize() + 62 > REVOLUTION / BYTE / records()) {
               complete(NOT_FOUND);
               return;
            }
            transfer = writing() ? new byte[REVOLUTION / BYTE] : readTrack();
         }
      }
      if(position == transfer.length) {
         if(writing()) {
            if(command >= 0xf0) writeTrack();
            else image = image.withPhysical(cylinder, transferHead, sector, transfer);
         }
         if(command < 0xc0 && (command & 0x10) != 0) {
            sector = (sector + 1) & 255;
            scheduleTransfer(0);
         } else complete(0);
         return;
      }
      if(!writing()) data = transfer[position] & 255;
      position++;
      status |= DRQ;
      delay = BYTE;
   }

   private void complete(int flags) {
      status = flags;
      delay = 0;
      transfer = null;
   }

   private byte sizeCode() { return (byte)(Integer.numberOfTrailingZeros(sectorSize()) - 7); }

   private byte[] address(int number) {
      byte[] id = {(byte)image.trackId(cylinder), (byte)image.headId(transferHead), (byte)number, sizeCode(), 0, 0};
      crc(id, 0, 4, 0xfe);
      return id;
   }

   private static void crc(byte[] bytes, int pos, int count, int marker) {
      int crc = 0xcdb4; // CRC-CCITT after the three A1 sync bytes.
      for(int i = -1; i < count; i++) {
         crc ^= (i < 0 ? marker : bytes[pos + i] & 255) << 8;
         for(int bit = 0; bit < 8; bit++)
            crc = (crc << 1) ^ ((crc & 0x8000) == 0 ? 0 : 0x1021);
      }
      bytes[pos + count] = (byte)(crc >>> 8);
      bytes[pos + count + 1] = (byte)crc;
   }

   private byte[] readTrack() {
      byte[] raw = new byte[REVOLUTION / BYTE];
      Arrays.fill(raw, (byte)0x4e);
      int length = sectorSize();
      int gap = Math.min(32, raw.length / records() - 62 - length);
      for(int i = 0; i < records(); i++) {
         int pos = gap + i * raw.length / records();
         for(int mark : new int[]{pos, pos + 44}) {
            Arrays.fill(raw, mark, mark + 12, (byte)0);
            Arrays.fill(raw, mark + 12, mark + 15, (byte)0xa1);
         }
         raw[pos + 15] = (byte)0xfe;
         System.arraycopy(address(sectorId(i)), 0, raw, pos + 16, 6);
         raw[pos + 59] = (byte)0xfb;
         System.arraycopy(image.readPhysical(cylinder, transferHead, sectorId(i)), 0, raw, pos + 60, length);
         crc(raw, pos + 60, length, 0xfb);
      }
      return raw;
   }

   /** WRITE TRACK uses F5 for A1 sync and F7 for automatic CRC generation.
    * A sector image retains only complete records matching its geometry. */
   private void writeTrack() {
      int number = -1;
      int length = sectorSize();
      for(int i = 3; i + 5 < transfer.length; i++) {
         if(transfer[i - 1] != (byte)0xf5 || transfer[i - 2] != (byte)0xf5 || transfer[i - 3] != (byte)0xf5) continue;
         if((transfer[i] & 255) == 0xfe) {
            number = (transfer[i + 1] & 255) == image.trackId(cylinder) && transfer[i + 4] == sizeCode()
                  ? transfer[i + 3] & 255 : -1;
         } else if((transfer[i] & 255) == 0xfb && number >= 0 && i + length + 1 < transfer.length
               && image.sectorIndex(cylinder, transferHead, number) >= 0) {
            image = image.withPhysical(cylinder, transferHead, number, Arrays.copyOfRange(transfer, i + 1, i + 1 + length));
            number = -1;
            i += length;
         }
      }
   }
}
