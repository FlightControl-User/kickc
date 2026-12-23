package dk.camelot64.kickc.runtime;

import java.io.ByteArrayOutputStream;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static dk.camelot64.kickc.runtime.InProcess6502Runtime.FLAG_CARRY;

/** In-memory KERNAL devices. No host files, IEC bus or guest workspace. */
final class CbmIo {
   private static final int EOI = 0x40;
   private static final int VERIFY_MISMATCH = 0x10;
   private static final int DEVICE_NOT_PRESENT = 0x80;

   /** Published files are immutable. Writers publish a new byte array on CLOSE. */
   private record FileKey(int device, String name) {}
   private final Map<FileKey, byte[]> files = new LinkedHashMap<>();
   private final Map<Integer, Channel> channels = new HashMap<>();
   private final ArrayDeque<Integer> serial = new ArrayDeque<>();
   private final Map<Integer, ByteArrayOutputStream> printers = new HashMap<>();
   private int input = -1;
   private int output = -1;
   private int logical, device, secondary;
   private String filename = "";
   private int status;

   private static final class Channel {
      final FileKey file;
      final byte[] data;
      final ByteArrayOutputStream writer;
      int cursor;

      Channel(FileKey file, byte[] data, char mode) {
         this.file = file;
         this.data = data;
         writer = mode == 'W' || mode == 'A' ? new ByteArrayOutputStream() : null;
         if(mode == 'A') writer.writeBytes(data);
      }

      Channel(Channel source) {
         this(source.file, source.data, source.writer == null ? 'R' : 'W');
         cursor = source.cursor;
         if(writer != null) writer.writeBytes(source.writer.toByteArray());
      }

      boolean readable() {
         return switch(file.device) {
            case 0, 2, 3 -> true;
            default -> data != null && writer == null;
         };
      }

      boolean writable() {
         return file.device >= 2 && file.device <= 7 || writer != null;
      }
   }

   CbmIo() {
   }

   CbmIo(CbmIo source) {
      files.putAll(source.files);
      source.channels.forEach((id, channel) -> channels.put(id, new Channel(channel)));
      serial.addAll(source.serial);
      source.printers.forEach((id, stream) -> {
         ByteArrayOutputStream copy = new ByteArrayOutputStream();
         copy.writeBytes(stream.toByteArray());
         printers.put(id, copy);
      });
      input = source.input;
      output = source.output;
      logical = source.logical;
      device = source.device;
      secondary = source.secondary;
      filename = source.filename;
      status = source.status;
   }

   private static boolean fileDevice(int device) {
      return device == 1 || device >= 8 && device <= 30;
   }

   void mount(int device, String filename, byte[] contents) {
      if(!fileDevice(device)) throw new IllegalArgumentException("Expected tape 1 or disk 8–30");
      files.put(new FileKey(device, normalize(filename)), contents.clone());
   }

   byte[] output(int device) {
      ByteArrayOutputStream stream = printers.get(device);
      return stream == null ? new byte[0] : stream.toByteArray();
   }

   boolean hasInput() {
      return input >= 0 && channels.get(input).file.device != 0 && !screenInput();
   }

   boolean screenInput() {
      return input >= 0 && channels.get(input).file.device == 3;
   }

   boolean hasOutput() {
      return output >= 0 && channels.get(output).file.device != 3;
   }

   void call(CbmKernal.Entry entry, InProcess6502Runtime cpu, CbmScreenEditor.Store store) {
      int a = cpu.getAccumulator();
      int xy = cpu.getX() | cpu.getY() << 8;
      byte[] ram = cpu.getMemory();
      switch(entry) {
         case SETLFS -> {
            logical = a;
            device = cpu.getX();
            secondary = cpu.getY();
            return;
         }
         case SETNAM -> {
            StringBuilder name = new StringBuilder(a);
            for(int i = 0; i < a; i++) name.append((char) (ram[(xy + i) & 0xffff] & 0xff));
            filename = normalize(name.toString());
            return;
         }
         case SETMSG, READST -> {
            // RT emits no firmware messages. SETMSG falls through to READST in the C64 KERNAL.
            result(cpu, status);
            return;
         }
         case CLRCHN, CLALL -> {
            if(entry == CbmKernal.Entry.CLALL) {
               channels.values().forEach(this::publish);
               channels.clear();
            }
            input = output = -1;
            return;
         }
      }

      status = 0;
      int error = switch(entry) {
         case OPEN, LOAD, SAVE -> {
            if(device > 30) {
               status = DEVICE_NOT_PRESENT;
               yield 5;
            }
            String[] parts = filename.split(",", -1);
            FileKey file = new FileKey(device, parts[0]);
            if(device >= 8 && file.name.isEmpty()) yield 8; // Missing filename
            if(entry == CbmKernal.Entry.OPEN) yield open(file, parts);
            if(!fileDevice(device)) yield 9; // Illegal device
            if(entry == CbmKernal.Entry.SAVE) yield save(file, ram, a, xy);
            yield load(file, cpu, store, a != 0, xy);
         }
         case CLOSE -> {
            Channel channel = channels.remove(a);
            if(channel != null) publish(channel);
            if(input == a) input = -1;
            if(output == a) output = -1;
            yield 0;
         }
         case CHKIN, CHKOUT -> {
            int id = cpu.getX();
            Channel channel = channels.get(id);
            if(channel == null) yield 3; // File not open
            if(entry == CbmKernal.Entry.CHKIN) {
               if(!channel.readable()) yield 6;
               input = id;
            } else {
               if(!channel.writable()) yield 7;
               output = id;
            }
            // Both KickC channel-selection wrappers return A as the status.
            result(cpu, 0);
            yield 0;
         }
         case CHRIN, GETIN -> {
            Channel channel = channels.get(input);
            if(channel.file.device == 2) {
               result(cpu, serial.isEmpty() ? 0 : serial.removeFirst());
            } else {
               int value = channel.cursor < channel.data.length ? channel.data[channel.cursor++] & 0xff : 0;
               if(channel.cursor == channel.data.length) status = EOI;
               result(cpu, value);
            }
            yield 0;
         }
         case CHROUT -> {
            Channel channel = channels.get(output);
            int target = channel.file.device;
            if(target == 2) serial.addLast(a); // RS-232 loopback
            else if(target >= 4 && target <= 7)
               printers.computeIfAbsent(target, id -> new ByteArrayOutputStream()).write(a);
            else channel.writer.write(a);
            yield 0;
         }
         default -> throw new IllegalArgumentException("Unexpected file call " + entry);
      };
      cpu.setFlag(FLAG_CARRY, error != 0);
      if(error != 0) result(cpu, error);
   }

   private static void result(InProcess6502Runtime cpu, int value) {
      cpu.setAccumulator(value);
      cpu.setZN(value);
   }

   /** Fold ASCII and shifted PETSCII letters. Accept the usual drive and replace prefixes. */
   private static String normalize(String name) {
      StringBuilder normalized = new StringBuilder(name.length());
      for(int i = 0; i < name.length(); i++) {
         char c = name.charAt(i);
         if(c >= 0xc1 && c <= 0xda) c -= 0x80;
         if(c >= 'a' && c <= 'z') c -= 0x20;
         normalized.append(c);
      }
      String value = normalized.toString();
      if(value.startsWith("@")) value = value.substring(1);
      if(value.startsWith("0:")) value = value.substring(2);
      return value;
   }

   private int open(FileKey file, String[] parts) {
      if(channels.containsKey(logical)) return 2; // File already open
      if(channels.size() >= 10) return 1; // Too many files
      if(!fileDevice(device)) {
         channels.put(logical, new Channel(file, null, ' '));
         return 0;
      }
      char mode = secondary == 1 || device == 1 && secondary == 2 ? 'W' : 'R';
      if(device >= 8) {
         for(int i = 1; i < parts.length; i++) {
            switch(parts[i]) {
               case "R", "W", "A" -> mode = parts[i].charAt(0);
            }
         }
      }
      byte[] data = mode == 'W' ? null : read(file);
      if(mode != 'W' && data == null) return 4; // File not found
      channels.put(logical, new Channel(file, data, mode));
      return 0;
   }

   private byte[] read(FileKey file) {
      // An unnamed tape read accepts the first available tape file.
      if(file.device == 1 && file.name.isEmpty()) {
         for(var entry : files.entrySet())
            if(entry.getKey().device == 1) return entry.getValue();
      }
      return files.get(file);
   }

   private void publish(Channel channel) {
      if(channel.writer != null) files.put(channel.file, channel.writer.toByteArray());
   }

   private int load(FileKey file, InProcess6502Runtime cpu, CbmScreenEditor.Store store,
                    boolean verify, int address) {
      byte[] data = read(file);
      if(data == null || data.length < 2) return 4;
      if(secondary != 0) address = (data[0] & 0xff) | (data[1] & 0xff) << 8;
      if(data.length - 2 > C64MemoryMap.MEMORY_SIZE - address) return 16; // Out of memory
      for(int i = 2; i < data.length; i++, address++) {
         if(verify) {
            if(cpu.getMemory()[address] != data[i]) status |= VERIFY_MISMATCH;
         } else {
            store.write(address, data[i] & 0xff);
         }
      }
      status |= EOI;
      cpu.setX(address & 0xff);
      cpu.setY(address >>> 8);
      return 0;
   }

   private int save(FileKey file, byte[] ram, int pointer, int end) {
      // SAVE's A argument identifies the caller's own two-byte pointer in zero page.
      int start = (ram[pointer] & 0xff) | (ram[(pointer + 1) & 0xff] & 0xff) << 8;
      if(end == 0 && start != 0) end = C64MemoryMap.MEMORY_SIZE;
      if(end < start) return 16;
      byte[] data = new byte[2 + end - start];
      data[0] = (byte) start;
      data[1] = (byte) (start >>> 8);
      System.arraycopy(ram, start, data, 2, end - start);
      files.put(file, data);
      return 0;
   }
}
