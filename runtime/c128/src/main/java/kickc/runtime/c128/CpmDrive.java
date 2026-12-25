package kickc.runtime.c128;

import java.util.regex.Pattern;

/**
 * Device 8 at the 8502 KERNAL channel boundary. Both the Z80 ROM loader and
 * the disk BIOS use the 1541 direct-access buffer and DOS command channel.
 * The guest runs its own sector loader, BIOS, BDOS, CCP and console drivers.
 */
final class CpmDrive {
   private static final Pattern BLOCK = Pattern.compile("U([12]):?\\s*\\d+[, ]+0[, ]+(\\d+)[, ]+(\\d+)");
   private static final Pattern POSITION = Pattern.compile("B-P:?\\s*\\d+[, ]+(\\d+)");
   private static final String OK = "00, OK,00,00\r";
   private final CpmDisk disk;
   private boolean booting = true;
   private int control = -1, data = -1, input = -1, output = -1;
   private String command = "", status = OK;
   private int position, reply;
   private byte[] buffer = new byte[256];

   CpmDrive(CpmDisk disk) { this.disk = disk; }

   CpmDrive fork() {
      var copy = new CpmDrive(disk.fork());
      copy.booting = booting;
      copy.control = control;
      copy.data = data;
      copy.input = input;
      copy.output = output;
      copy.command = command;
      copy.status = status;
      copy.position = position;
      copy.reply = reply;
      copy.buffer = buffer.clone();
      return copy;
   }

   /** Deliver the CBM sector to the stock editor once RAM and the screen are initialized. */
   void start(InProcessC128Runtime machine) {
      if(!booting) return;
      var sector = disk.read(1, 0);
      System.arraycopy(sector, 0, machine.bank(0), 0xb00, sector.length);
      int offset = 7;
      for(int field = 0; field < 2; field++) {
         while(offset < 256 && sector[offset] != 0) offset++;
         offset++;
      }
      if(offset >= 256 || sector[6] != 0)
         throw new IllegalArgumentException("Expected a single-sector C128 CP/M boot loader");
      machine.setProgramCounter(0xb00 + offset);
      booting = false;
   }

   boolean handles(InProcessC128Runtime machine, int pc) {
      if(booting) return false;
      return switch(pc) {
         case 0xffc0 -> machine.peek(0xba) == 8; // OPEN
         case 0xffc3 -> file(machine.getAccumulator()); // CLOSE
         case 0xffc6, 0xffc9 -> file(machine.getX()); // CHKIN, CHKOUT
         case 0xffcc -> input >= 0 || output >= 0;
         case 0xffcf -> input >= 0;
         case 0xffd2 -> output >= 0;
         case 0xffe7 -> control >= 0 || data >= 0;
         default -> false;
      };
   }

   private boolean file(int number) { return number == control || number == data; }

   void call(InProcessC128Runtime machine, int pc) {
      int a = machine.getAccumulator();
      switch(pc) {
         case 0xffc0 -> {
            int number = machine.peek(0xb8);
            if((machine.peek(0xb9) & 15) == 15) {
               control = number;
               status = OK;
               reply = 0;
            } else {
               data = number;
               position = 0;
            }
         }
         case 0xffc3 -> {
            if(control == a) control = -1;
            if(data == a) data = -1;
            if(input == a) input = -1;
            if(output == a) output = -1;
         }
         case 0xffc6 -> input = machine.getX();
         case 0xffc9 -> output = machine.getX();
         case 0xffcc -> {
            if(output >= 0 && output == control && !command.isEmpty()) execute();
            input = output = -1;
         }
         case 0xffcf -> {
            if(input == control) {
               a = status.charAt(reply++);
               if(reply == status.length()) {
                  status = OK;
                  reply = 0;
               }
            } else {
               a = buffer[position] & 255;
               position = (position + 1) & 255;
            }
            machine.setAccumulator(a);
            machine.setStatus((machine.getStatus() & ~0x82) | (a & 128) | (a == 0 ? 2 : 0));
         }
         case 0xffd2 -> {
            if(output == control) {
               if(a == 13) execute();
               else if(command.length() < 80) command += (char)a;
            } else {
               buffer[position] = (byte)a;
               position = (position + 1) & 255;
            }
         }
         case 0xffe7 -> control = data = input = output = -1;
      }
      machine.write(0x90, 0); // READST
      machine.setStatus(machine.getStatus() & ~1);
   }

   private void execute() {
      status = OK;
      reply = 0;
      var block = BLOCK.matcher(command.trim());
      var pointer = POSITION.matcher(command.trim());
      try {
         if(block.matches()) {
            int track = Integer.parseInt(block.group(2)), sector = Integer.parseInt(block.group(3));
            if(block.group(1).equals("1")) buffer = disk.read(track, sector);
            else disk.write(track, sector, buffer);
            position = 0;
         } else if(pointer.matches()) {
            position = Integer.parseInt(pointer.group(1)) & 255;
         } else if(!command.equals("I") && !command.startsWith("U0")) {
            status = "30, SYNTAX ERROR,00,00\r";
         }
      } catch(IllegalArgumentException ex) {
         status = "66, ILLEGAL TRACK OR SECTOR,00,00\r";
      }
      command = "";
   }
}
