package kickc.runtime.diskdrive.ieee;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * IEEE-488 host port and disk endpoints. DIO and control lines use physical
 * levels (zero is asserted). ATN addresses every listener. The drive side
 * completes each handshake synchronously with a controller pin change.
 */
public final class IeeeBus {
   public static final int ATN = 1, DAV = 2, EOI = 4, NRFD = 8, NDAC = 16, IFC = 32, SRQ = 64, REN = 128;
   private List<IeeeDrive> drives = List.of();
   private int host = 255, dio = 255;
   private int listeners, talker = -1, secondary = -1;
   private boolean sending;

   public void attach(IeeeDrive drive) {
      if(drive(drive.deviceNumber()) != null)
         throw new IllegalArgumentException("IEEE-488 device " + drive.deviceNumber() + " already attached");
      var attached = new ArrayList<>(drives);
      attached.add(drive);
      attached.sort(Comparator.comparingInt(IeeeDrive::deviceNumber));
      drives = List.copyOf(attached);
   }

   public List<IeeeDrive> drives() { return drives; }
   public IeeeDrive drive(int device) {
      for(var drive : drives) if(drive.deviceNumber() == device) return drive;
      return null;
   }

   public void flush() throws IOException {
      for(var drive : drives) drive.flush();
   }

   public IeeeBus copy() {
      var copy = new IeeeBus();
      copy.drives = drives.stream().map(IeeeDrive::fork).toList();
      copy.host = host;
      copy.dio = dio;
      copy.listeners = listeners;
      copy.talker = talker;
      copy.secondary = secondary;
      copy.sending = sending;
      return copy;
   }

   /** IFC resets the interface and drive channels, preserving inserted media. */
   public void reset() {
      host = dio = 255;
      listeners = 0;
      talker = secondary = -1;
      sending = false;
      for(var drive : drives) drive.reset();
   }

   public int lines() {
      if((host & IFC) == 0 || drives.isEmpty()) return host;
      if((host & ATN) == 0 || listeners != 0)
         return host & ~((host & DAV) == 0 ? NRFD : NDAC);
      if(!sending) return host;
      return host & ~DAV & (drive(talker).last(secondary) ? ~EOI : 255);
   }

   public int data() {
      return sending ? dio & ~drive(talker).peek(secondary) : dio;
   }

   /** Supply the current controller outputs, including pulled-up input pins. */
   public void write(int lines, int data) {
      int old = host;
      if((old & ~lines & IFC) != 0) reset();
      host = lines & 255;
      dio = data & 255;
      if((host & IFC) == 0 || drives.isEmpty()) return;
      if((host & ATN) == 0) {
         sending = false;
         if((old & ~host & DAV) != 0) command(dio ^ 255);
      } else if(listeners != 0) {
         if((old & ~host & DAV) != 0 && secondary >= 0)
            for(var drive : drives) if(listening(drive))
               drive.receive(secondary, dio ^ 255, (host & EOI) == 0);
      } else if(talker >= 0 && secondary >= 0) {
         var drive = drive(talker);
         if(sending && (host & NDAC) != 0) {
            drive.accept(secondary);
            sending = false;
         } else if(!sending && (host & (NRFD | NDAC)) == NRFD) {
            sending = drive.peek(secondary) >= 0;
         }
      }
   }

   private boolean listening(IeeeDrive drive) {
      return (listeners & (1 << drive.deviceNumber())) != 0;
   }

   private void command(int value) {
      int address = value & 31;
      switch(value & 0xe0) {
         case 0x20 -> {
            if(value == 0x3f) {
               for(var drive : drives) if(listening(drive)) drive.unlisten(secondary);
               listeners = 0;
            } else if(drive(address) != null) listeners |= 1 << address;
            talker = secondary = -1;
         }
         case 0x40 -> {
            talker = drive(address) == null ? -1 : address;
            listeners = 0;
            secondary = -1;
         }
         case 0x60, 0xe0 -> {
            secondary = value;
            for(var drive : drives) if(listening(drive)) drive.listen(value);
            if(talker >= 0) drive(talker).talk(value);
         }
      }
   }
}
