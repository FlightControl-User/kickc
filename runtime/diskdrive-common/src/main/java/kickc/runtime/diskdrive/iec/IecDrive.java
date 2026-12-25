package kickc.runtime.diskdrive.iec;

import kickc.ic.ClockedCpu;
import kickc.runtime.diskdrive.image.DiskImage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.IntSupplier;

/** A physical IEC endpoint with its own CPU, address straps and media snapshot.
 * A bus tick spans one microsecond, independent of the drive CPU speed. */
public abstract class IecDrive {
   public static final int ATN = 8, CLK = 16, DATA = 32, SRQ = 64;
   private final int number;
   private Path backingFile;
   private DiskImage persisted;
   private IntSupplier lines = () -> 0;

   protected IecDrive(int number) {
      if(number < 8 || number > 11)
         throw new IllegalArgumentException("Expected a device number from 8 to 11");
      this.number = number;
   }

   public final int deviceNumber() { return number; }
   public abstract String model();
   public abstract IecDrive fork();
   public abstract void reset();
   public abstract ClockedCpu.Event tick();
   public abstract int getProgramCounter();
   public abstract long getCycles();
   public abstract int peek(int address);
   public abstract int track();
   public abstract int halfTrack();
   public abstract boolean isMotorOn();
   public abstract boolean isLedOn();

   /** Signals are asserted low. Output resolution must never read the bus recursively. */
   public abstract int serialOutputs();
   public abstract void attention(boolean asserted);
   public boolean fastSerial() { return true; }
   public void fastInputs(boolean sp, boolean cnt) {}
   protected final int serialLow() { return lines.getAsInt(); }
   final void connect(IntSupplier lines) { this.lines = lines; }

   public abstract DiskImage mountedImage();
   protected abstract void insert(DiskImage image, boolean writable);
   protected boolean hasPendingBytes() { return false; }
   protected void snapshotRawWrite() {}

   protected final void copyMediaState(IecDrive source) {
      backingFile = source.backingFile;
      persisted = source.persisted;
   }

   /** Canonical write-back path, or null for a protected or empty drive. */
   public final Path backingFile() { return backingFile; }
   public final boolean hasDisk() { return mountedImage() != null; }
   public final boolean isWriteProtected() { return backingFile == null; }
   public final boolean isDirty() { return mountedImage() != persisted || hasPendingBytes(); }

   public final void mount(DiskImage image) { replace(Objects.requireNonNull(image), null); }

   public final void mountWritable(DiskImage image, Path path) throws IOException {
      Path file = path.toRealPath();
      if(!Files.isRegularFile(file) || !Files.isWritable(file))
         throw new IOException("Cannot write disk image " + file);
      if(!image.matches(file)) throw new IOException("Disk image changed before mounting " + file);
      replace(image, file);
   }

   public final void eject() { replace(null, null); }

   private void replace(DiskImage image, Path file) {
      if(isDirty()) throw new IllegalStateException("Flush pending disk changes before replacing the disk");
      insert(image, file != null);
      backingFile = file;
      persisted = mountedImage();
   }

   /** Refuse to overwrite changes made by another application or checkpoint. */
   public final void flush() throws IOException {
      snapshotRawWrite();
      if(!isDirty()) return;
      if(backingFile == null) throw new IOException("No writable disk mounted");
      if(!persisted.matches(backingFile)) throw new IOException("Disk image changed since it was mounted or saved: " + backingFile);
      mountedImage().save(backingFile);
      persisted = mountedImage();
   }

   public final void saveAs(Path file) throws IOException {
      if(isWriteProtected()) throw new IllegalStateException("No writable disk mounted");
      snapshotRawWrite();
      mountedImage().create(file);
      backingFile = file.toRealPath();
      persisted = mountedImage();
   }
}
