package kickc.runtime.diskdrive.iec;

import static kickc.runtime.diskdrive.iec.IecDrive.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Open-collector IEC wiring between a host and up to four disk drives.
 * The host and drive ROMs handle all protocol timing and byte transfers.
 * @see <a href="https://www.devili.iki.fi/Computers/Commodore/C1541/Service_Manual/Page_09.html">1541 serial interface</a>
 */
public final class IecBus {

   private List<IecDrive> drives = List.of();
   private int host, fastHost;
   private boolean fast;
   private int sampledLow = -1;

   public IecBus(IecDrive drive) {
      attach(drive);
   }

   private IecBus(int host) { this.host = host; }

   /** Connect while paused. Every unit sees all three wires, including ATN
    * for commands addressed to other units. DOS decides when to listen. */
   public void attach(IecDrive drive) {
      if(drive(drive.deviceNumber()) != null)
         throw new IllegalArgumentException("IEC device " + drive.deviceNumber() + " is already attached");
      var units = new ArrayList<>(drives);
      units.add(drive);
      units.sort(Comparator.comparingInt(IecDrive::deviceNumber));
      drives = List.copyOf(units);
      drive.connect(this::asserted);
      drive.attention((host & ATN) != 0);
      fast |= drive.fastSerial();
   }

   public List<IecDrive> drives() { return drives; }
   public IecDrive drive() { return drive(8); }

   public IecDrive drive(int number) {
      for(var drive : drives) if(drive.deviceNumber() == number) return drive;
      return null;
   }

   /** Reconnect independent VIA inputs without generating a new attention edge. */
   public IecBus fork() {
      var copy = new IecBus(host);
      copy.fastHost = fastHost;
      for(var drive : drives) copy.attach(drive.fork());
      return copy;
   }

   /** All drives see the same inputs on a shared 1 MHz edge. A VIA write
    * made on that edge must not reach a later unit one clock earlier. */
   public void tick() {
      if(!fast && drives.size() == 1) {
         drives.get(0).tick();
         return;
      }
      sampledLow = low();
      try {
         for(int i = 0; i < drives.size(); i++) {
            var drive = drives.get(i);
            if(fast) drive.fastInputs((sampledLow & DATA) == 0, (sampledLow & SRQ) == 0);
            drive.tick();
         }
      } finally {
         sampledLow = -1;
      }
   }

   /** Mask of ATN, CLK and DATA asserted by the host. */
   public void host(int driven) {
      int next = driven & (ATN | CLK | DATA);
      boolean changed = ((host ^ next) & ATN) != 0;
      host = next;
      if(!changed) return;
      for(var drive : drives) drive.attention((host & ATN) != 0);
   }

   /** CIA2 PA6 and PA7 see the actual CLK and DATA levels. */
   public int inputs() {
      return 0xff ^ ((low() & (CLK | DATA)) << 2);
   }

   public boolean fastSerial() { return fast; }

   public void fastHost(boolean sp, boolean cnt) {
      fastHost = (sp ? 0 : DATA) | (cnt ? 0 : SRQ);
   }

   public int asserted() { return sampledLow >= 0 ? sampledLow : low(); }

   private int low() {
      int low = host | fastHost;
      for(int i = 0; i < drives.size(); i++) low |= drives.get(i).serialOutputs();
      return low;
   }
}
