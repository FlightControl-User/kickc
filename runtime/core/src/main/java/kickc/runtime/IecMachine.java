package kickc.runtime;

import kickc.runtime.diskdrive.iec.IecBus;
import kickc.runtime.diskdrive.iec.IecDrive;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

/** A raster board with a serial port wired to an optional, independently clocked IEC bus. */
public abstract class IecMachine extends PalMachine {
   private IecBus iec;
   private int drivePhase;

   protected IecMachine(RuntimeCpu cpu, boolean processorPort) {
      super(cpu, processorPort);
   }

   /** Mask of ATN, CLK and DATA driven low by the host. */
   protected abstract int serialOutputs();

   /** Connect a powered drive on the paused machine without resetting other units. */
   public void attachDrive(IecDrive drive) {
      Objects.requireNonNull(drive);
      if(iec == null) {
         iec = new IecBus(drive);
         drivePhase = 0;
         iec.host(serialOutputs());
      } else {
         iec.attach(drive);
      }
   }

   protected final IecBus iecBus() { return iec; }
   public final IecDrive drive8() { return drive(8); }
   public final IecDrive drive(int number) { return iec == null ? null : iec.drive(number); }
   public final List<IecDrive> drives() { return iec == null ? List.of() : iec.drives(); }

   /** A conflict on one disk must not prevent saving the other units. */
   public final void flushDrives() throws IOException {
      IOException failure = null;
      for(var drive : drives()) {
         try {
            drive.flush();
         } catch(IOException ex) {
            if(failure == null) failure = ex;
            else failure.addSuppressed(ex);
         }
      }
      if(failure != null) throw failure;
   }

   protected final void restoreDrives(IecMachine saved) {
      iec = saved.iec == null ? null : saved.iec.fork();
      drivePhase = saved.drivePhase;
   }

   protected final void resetDrives() {
      if(iec != null) {
         iec.host(serialOutputs());
         iec.fastHost(true, true);
         for(var drive : iec.drives()) drive.reset();
         drivePhase = 0;
      }
   }

   /** Advance the independent 1 MHz drive oscillator up to this host bus
    * access, including clocks during VIC stalls. Keep the fractional phase
    * across FAST transitions so adjacent IEC port accesses stay ordered. */
   protected final void tickDrive(boolean halfClock) {
      if(iec == null) return;
      drivePhase += halfClock ? 500_000 : 1_000_000;
      while(drivePhase >= clockHz()) {
         drivePhase -= clockHz();
         tickIec(iec);
      }
   }

   protected void tickIec(IecBus iec) { iec.tick(); }
}
