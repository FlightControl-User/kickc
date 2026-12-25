package kickc.runtime.diskdrive.ieee;

import kickc.runtime.diskdrive.image.DosDisk;
import kickc.runtime.diskdrive.image.DosDisk.DosError;
import kickc.runtime.diskdrive.image.DosDisk.Format;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

import static java.nio.charset.StandardCharsets.ISO_8859_1;

/**
 * DOS-level IEEE-488 endpoint. Each address has its own command processor,
 * channels and one or two independently mounted volumes. The host firmware
 * still performs the IEEE handshakes through its board's I/O registers.
 * @see <a href="https://retro-bobbel.de/zimmers/cbm/manuals/drives/Disk_Reference_Manual_%28D9090_D9060_8250_8050_4040_2031%29.pdf">CBM Disk Reference Manual</a>
 */
public abstract class IeeeDrive {
   private final int device;
   private final String model, identification;
   private final boolean reportUnit;
   private final Set<Format> formats;
   private final Mechanism[] mechanisms;
   private final Channel[] channels = new Channel[16];
   private final ByteArrayOutputStream request = new ByteArrayOutputStream();
   private boolean overflow;
   private int unit;

   protected IeeeDrive(int device, String model, String identification, int units, boolean reportUnit, Format... formats) {
      if(device < 8 || device > 11) throw new IllegalArgumentException("Expected IEEE-488 device 8 to 11");
      this.device = device;
      this.model = model;
      this.identification = identification;
      this.reportUnit = reportUnit;
      this.formats = Set.of(formats);
      mechanisms = new Mechanism[units];
      Arrays.setAll(mechanisms, _ -> new Mechanism());
      reset();
   }

   /** Share immutable disk images but copy channel cursors, buffers and dirty state. */
   protected IeeeDrive(IeeeDrive source) {
      device = source.device;
      model = source.model;
      identification = source.identification;
      reportUnit = source.reportUnit;
      formats = source.formats;
      mechanisms = new Mechanism[source.units()];
      Arrays.setAll(mechanisms, i -> new Mechanism(source.mechanisms[i]));
      Arrays.setAll(channels, i -> source.channels[i] == null ? null : new Channel(source.channels[i]));
      request.writeBytes(source.request.toByteArray());
      overflow = source.overflow;
      unit = source.unit;
   }

   public abstract IeeeDrive fork();
   public final int deviceNumber() { return device; }
   public final String model() { return model; }
   public final int units() { return mechanisms.length; }
   public final Set<Format> formats() { return formats; }
   public final String status() { return new String(channels[15].data, ISO_8859_1).stripTrailing(); }
   public final boolean hasDisk(int unit) { return mechanism(unit).image != null; }
   public final boolean isDirty(int unit) { return mechanism(unit).dirty(); }
   public final boolean isWriteProtected(int unit) { return mechanism(unit).writable == null; }
   public final DosDisk mountedImage(int unit) { return mechanism(unit).image; }

   private Mechanism mechanism(int unit) {
      if(unit < 0 || unit >= units()) throw new IllegalArgumentException(model + " has no unit " + unit);
      return mechanisms[unit];
   }

   private static final class Mechanism {
      private DosDisk image, persisted;
      private Path writable;

      private Mechanism() {}
      private Mechanism(Mechanism source) {
         image = source.image;
         persisted = source.persisted;
         writable = source.writable;
      }

      private boolean dirty() { return image != persisted; }

      private void flush() throws IOException {
         if(!dirty()) return;
         if(writable == null || !persisted.matches(writable))
            throw new IOException("Disk image changed since it was mounted or saved: " + writable);
         image.save(writable);
         persisted = image;
      }
   }

   public final void mount(int unit, Path file, boolean writable) throws IOException {
      Path path = file.toRealPath();
      if(!Files.isRegularFile(path) || writable && !Files.isWritable(path))
         throw new IOException("Cannot mount disk image " + path);
      DosDisk image = DosDisk.load(path);
      if(!formats.contains(image.format()))
         throw new IOException(model + " cannot mount " + image.format() + " image " + path);
      replace(unit, image, writable ? path : null);
   }

   public final void eject(int unit) { replace(unit, null, null); }

   private void replace(int unit, DosDisk image, Path writable) {
      Mechanism mechanism = mechanism(unit);
      if(mechanism.dirty()) throw new IllegalStateException("Flush pending disk changes before replacing the disk");
      for(int i = 0; i < 15; i++) {
         Channel channel = channels[i];
         if(channel != null && channel.unit == unit)
            throw new IllegalStateException("Close channel " + i + " before replacing the disk");
      }
      mechanism.image = mechanism.persisted = image;
      mechanism.writable = writable;
   }

   public final void flush() throws IOException {
      for(var mechanism : mechanisms) mechanism.flush();
   }

   private static final class Channel {
      private int unit, position;
      private byte[] data;
      private boolean direct;
      private String filename;
      private int type;
      private boolean replace;
      private ByteArrayOutputStream output;

      private Channel(int unit, byte[] data) {
         this.unit = unit;
         this.data = data;
      }

      private Channel(Channel source) {
         unit = source.unit;
         position = source.position;
         direct = source.direct;
         data = direct ? source.data.clone() : source.data;
         filename = source.filename;
         type = source.type;
         replace = source.replace;
         if(source.output != null) {
            output = new ByteArrayOutputStream();
            output.writeBytes(source.output.toByteArray());
         }
      }
   }

   public final void reset() {
      unit = 0;
      request.reset();
      overflow = false;
      Arrays.fill(channels, null);
      status(73, identification, 0, 0);
   }

   private void status(int code, String message, int track, int sector) {
      String text = String.format(Locale.ROOT, "%02d,%s,%02d,%02d", code, message, track, sector);
      if(reportUnit) text += "," + unit;
      channels[15] = new Channel(unit, (text + "\r").getBytes(ISO_8859_1));
   }

   private void ok() { status(0, "OK", 0, 0); }

   private void fault(DosError error) { status(error.code, error.getMessage(), error.track, error.sector); }

   final void listen(int secondary) {
      request.reset();
      overflow = false;
      if((secondary & 0xf0) == 0xe0) {
         try {
            int channel = secondary & 15;
            if(channel == 15) {
               for(int i = 0; i < 15; i++) close(i);
            } else close(channel);
         } catch(DosError error) { fault(error); }
      }
   }

   final void receive(int secondary, int value, boolean end) {
      int number = secondary & 15;
      if(number == 15 || (secondary & 0xf0) == 0xf0) {
         if(request.size() < 256) request.write(value);
         else overflow = true;
         if(end) unlisten(secondary);
      } else {
         Channel channel = channels[number];
         if(channel == null) return;
         if(channel.direct) {
            channel.data[channel.position & 255] = (byte)value;
            channel.position = (channel.position + 1) & 255;
         } else if(channel.output != null) {
            if(channel.output.size() >= mechanisms[channel.unit].image.format().blocks() * 254) {
               channels[number] = null;
               status(72, "DISK FULL", 0, 0);
            } else channel.output.write(value);
         } else status(60, "WRITE FILE OPEN", 0, 0);
      }
   }

   final void unlisten(int secondary) {
      if(request.size() == 0) return;
      String text = request.toString(ISO_8859_1);
      request.reset();
      if(text.endsWith("\r")) text = text.substring(0, text.length() - 1);
      try {
         if(overflow) throw new DosError(32, "SYNTAX ERROR");
         if((secondary & 15) == 15) command(text);
         else open(secondary & 15, text);
      } catch(DosError error) { fault(error); }
   }

   final void talk(int secondary) {
      if(channels[secondary & 15] == null && status().startsWith("00,")) status(61, "FILE NOT OPEN", 0, 0);
   }

   final int peek(int secondary) {
      var channel = channels[secondary & 15];
      if(channel == null || channel.position >= channel.data.length) return -1;
      return channel.data[channel.position] & 255;
   }

   final boolean last(int secondary) {
      var channel = channels[secondary & 15];
      return channel.position + 1 == channel.data.length;
   }

   final void accept(int secondary) {
      int number = secondary & 15;
      var channel = channels[number];
      if(++channel.position == channel.data.length && number == 15) ok();
   }

   private DosDisk disk(int number, boolean write) {
      unit = number;
      if(number < 0 || number >= units() || !hasDisk(number)) throw new DosError(74, "DRIVE NOT READY");
      if(write && isWriteProtected(number)) throw new DosError(26, "WRITE PROTECT ON");
      return mechanisms[number].image;
   }

   private static int type(String field) {
      return switch(field) {
         case "S", "SEQ" -> 1;
         case "P", "PRG" -> 2;
         case "U", "USR" -> 3;
         case "L", "REL" -> 4;
         default -> throw new DosError(64, "FILE TYPE MISMATCH");
      };
   }

   private void open(int number, String text) {
      close(number);
      boolean directory = text.startsWith("$"), replace = text.startsWith("@");
      if(directory || replace) text = text.substring(1);
      int colon = text.indexOf(':');
      unit = 0;
      if(colon == 1 || directory && colon < 0 && text.length() == 1 && Character.isDigit(text.charAt(0))) {
         unit = digit(text.charAt(0));
         text = text.substring(1);
      }
      if(text.startsWith(":")) text = text.substring(1);
      if(text.startsWith("#")) {
         var buffer = new Channel(unit, new byte[256]);
         buffer.direct = true;
         channels[number] = buffer;
      } else if(directory) {
         String[] filter = text.split("=", 2);
         int type = filter.length == 1 ? 0 : type(filter[1]);
         DosDisk disk = disk(unit, false);
         byte[] data = number == 0 ? disk.directory(unit, filter[0].isEmpty() ? "*" : filter[0], type)
               : disk.rawDirectory();
         channels[number] = new Channel(unit, data);
      } else {
         String[] fields = text.split(",", -1);
         String name = fields[0];
         if(name.isEmpty() || name.length() > 16) throw new DosError(33, "SYNTAX ERROR");
         int type = number == 1 ? 2 : 0;
         boolean write = number == 1, append = false;
         for(int i = 1; i < fields.length; i++) {
            switch(fields[i]) {
               case "W" -> write = true;
               case "R" -> write = false;
               case "A" -> append = write = true;
               case "" -> {}
               default -> type = type(fields[i]);
            }
         }
         DosDisk disk = disk(unit, write);
         if(write) {
            if(disk.exists(name) && !replace && !append) throw new DosError(63, "FILE EXISTS");
            var channel = new Channel(unit, new byte[0]);
            channel.output = new ByteArrayOutputStream();
            channel.filename = name;
            channel.type = type == 0 ? 1 : type;
            channel.replace = replace || append;
            if(append) channel.output.writeBytes(disk.load(name, channel.type));
            channels[number] = channel;
         } else channels[number] = new Channel(unit, disk.load(name, type));
      }
      ok();
   }

   private void close(int number) {
      var channel = channels[number];
      channels[number] = null;
      if(channel == null || channel.output == null) return;
      var media = disk(channel.unit, true);
      mechanisms[unit].image = media.save(channel.filename, channel.type, channel.output.toByteArray(), channel.replace);
      ok();
   }

   private static int digit(char c) {
      if(c < '0' || c > '9') throw new DosError(30, "SYNTAX ERROR");
      return c - '0';
   }

   private void command(String command) {
      if(command.isEmpty()) return;
      if(command.equals("UJ") || command.equals("U:")) {
         reset();
         return;
      }
      if(command.startsWith("U") || command.startsWith("B-")) {
         block(command);
         ok();
         return;
      }
      int colon = command.indexOf(':');
      String action = colon < 0 ? command : command.substring(0, colon);
      String text = command.substring(colon + 1);
      unit = 0;
      if(!action.isEmpty() && Character.isDigit(action.charAt(action.length() - 1))) {
         unit = digit(action.charAt(action.length() - 1));
         action = action.substring(0, action.length() - 1);
      }
      switch(action) {
         case "I", "INITIALIZE" -> {
            disk(unit, false);
            for(int i = 0; i < 15; i++) if(channels[i] != null && channels[i].unit == unit) channels[i] = null;
         }
         case "N", "NEW" -> {
            if(colon < 0) throw new DosError(30, "SYNTAX ERROR");
            DosDisk disk = disk(unit, true);
            String[] fields = text.split(",", 2);
            mechanisms[unit].image = disk.format(fields[0], fields.length == 1 ? disk.id() : fields[1]);
         }
         case "S", "SCRATCH" -> {
            if(colon < 0 || text.isEmpty()) throw new DosError(30, "SYNTAX ERROR");
            DosDisk disk = disk(unit, true);
            int count = disk.count(text);
            mechanisms[unit].image = disk.scratch(text);
            status(1, "FILES SCRATCHED", count, 0);
            return;
         }
         case "R", "RENAME", "C", "COPY" -> {
            String[] names = text.split("=", 2);
            if(colon < 0 || names.length != 2) throw new DosError(30, "SYNTAX ERROR");
            int target = unit;
            DosDisk disk = disk(target, true);
            if(action.startsWith("R")) mechanisms[target].image = disk.rename(names[0], names[1]);
            else {
               String source = names[1];
               int from = source.indexOf(':') == 1 ? digit(source.charAt(0)) : target;
               if(source.indexOf(':') == 1) source = source.substring(2);
               DosDisk original = disk(from, false);
               unit = target;
               mechanisms[target].image = disk.save(names[0], original.fileType(source), original.load(source, 0), false);
            }
         }
         default -> throw new DosError(30, "SYNTAX ERROR");
      }
      ok();
   }

   private void block(String text) {
      String[] words = text.split("[: ,]+");
      if(words.length < 3) throw new DosError(30, "SYNTAX ERROR");
      try {
         int n = Integer.parseInt(words[1]);
         if(n < 0 || n >= 15 || channels[n] == null || !channels[n].direct) throw new DosError(70, "NO CHANNEL");
         Channel buffer = channels[n];
         if(words[0].equals("B-P") && words.length == 3) {
            int position = Integer.parseInt(words[2]);
            if(position < 0 || position > 255) throw new DosError(30, "SYNTAX ERROR");
            buffer.position = position;
            return;
         }
         if(words.length != 5) throw new DosError(30, "SYNTAX ERROR");
         int drive = Integer.parseInt(words[2]), track = Integer.parseInt(words[3]), sector = Integer.parseInt(words[4]);
         switch(words[0]) {
            case "U1", "UA" -> buffer.data = disk(drive, false).read(track, sector);
            case "U2", "UB" -> {
               DosDisk media = disk(drive, true);
               mechanisms[drive].image = media.withSector(track, sector, buffer.data);
            }
            default -> throw new DosError(30, "SYNTAX ERROR");
         }
         buffer.position = 0;
      } catch(NumberFormatException ex) { throw new DosError(30, "SYNTAX ERROR"); }
   }
}
