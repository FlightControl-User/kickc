package kickc.runtime.diskdrive.c1541;

import kickc.ic.ClockedCpu;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;
import kickc.ic.CpuModule;
import kickc.ic.IcModules;
import kickc.ic.Via;
import kickc.runtime.diskdrive.gcr.GcrMechanism;
import kickc.runtime.diskdrive.iec.IecDrive;
import kickc.runtime.diskdrive.image.D64Image;
import kickc.runtime.diskdrive.image.DiskImage;
import kickc.runtime.diskdrive.image.G64Image;

/**
 * Commodore 1541 motherboard with an optional IEC bus and disk.
 * The drive's 6502 executes the supplied DOS ROM, including its power-on tests.
 */
public final class C1541 extends IecDrive {
   private final byte[] ram = new byte[2048];
   private final byte[] rom;
   private final CpuModule processor;
   private final Via.Module via;
   private final CpuEngine cpu;
   private final ClockedCpu clock;
   private final Via serial, disk;
   private final GcrMechanism mechanism;
   private boolean atn;
   private long cycles;

   /** The image contains both ROMs in address order, starting at $C000. */
   public C1541(byte[] rom) {
      this(rom, 8);
   }

   /** Select the hardware address straps before the first DOS reset. */
   public C1541(byte[] rom, int deviceNumber) {
      this(rom.clone(), deviceNumber, IcModules.discover().require(CpuModule.class, "mos6502x"),
            IcModules.discover().require(Via.Module.class, "mos6522"));
      reset();
   }

   private C1541(byte[] rom, int deviceNumber, CpuModule processor, Via.Module via) {
      super(deviceNumber);
      if(rom.length != 16384) throw new IllegalArgumentException("Expected a 16 KiB 1541 DOS ROM");
      this.rom = rom;
      this.processor = processor;
      this.via = via;
      cpu = processor.create(new Bus());
      if(!(cpu instanceof ClockedCpu clocked))
         throw new IllegalArgumentException("The 1541 requires a cycle-clocked MOS 6502X");
      clock = clocked;
      serial = via.create();
      disk = via.create();
      if(serial == disk) throw new IllegalArgumentException("The 1541 requires two independent VIAs");
      // Released DATA, CLK and ATN are inverted at PB0, PB2 and PB7.
      serial.inputs(() -> 0xff, this::serialInputs);
      mechanism = new GcrMechanism(disk, cpu);
   }

   @Override public String model() { return "1541"; }
   @Override public boolean fastSerial() { return false; }
   @Override public void attention(boolean asserted) { atn = asserted; serial.setCA1(asserted); }

   private int serialInputs() {
      int low = serialLow();
      return 0x1a | ((deviceNumber() - 8) << 5) | ((low & DATA) != 0 ? 1 : 0)
            | ((low & CLK) != 0 ? 4 : 0) | ((low & ATN) != 0 ? 0x80 : 0);
   }

   @Override public int serialOutputs() {
      int pins = serial.portB() & serial.peek(2);
      boolean acknowledge = atn != ((pins & 0x10) != 0);
      return ((pins & 8) != 0 ? CLK : 0) | ((pins & 2) != 0 || acknowledge ? DATA : 0);
   }

   @Override protected void insert(DiskImage image, boolean writable) {
      if(image != null && !(image instanceof D64Image || image instanceof G64Image))
         throw new IllegalArgumentException("1541 requires D64 or G64 media");
      mechanism.mount(image, writable);
   }

   @Override protected boolean hasPendingBytes() { return mechanism.hasPendingBytes(); }
   @Override protected void snapshotRawWrite() { mechanism.snapshotRawWrite(); }
   @Override public DiskImage mountedImage() { return mechanism.image(); }
   /** D64 sector view. A raw track image has no such view. */
   public D64Image image() { return mountedImage() instanceof D64Image disk ? disk : null; }

   public int track() { return mechanism.track(); }
   /** Physical stepper position in half-tracks, starting at 2 for track 1. */
   public int halfTrack() { return mechanism.halfTrack(); }

   /** Copy the drive at any clock phase. The IEC bus reconnects its own inputs. */
   public C1541 fork() {
      var copy = new C1541(rom, deviceNumber(), processor, via);
      System.arraycopy(ram, 0, copy.ram, 0, ram.length);
      copy.cpu.copyStateFrom(cpu);
      copy.serial.copyStateFrom(serial);
      copy.disk.copyStateFrom(disk);
      copy.mechanism.copyStateFrom(mechanism);
      copy.copyMediaState(this);
      copy.atn = atn;
      copy.cycles = cycles;
      return copy;
   }

   /** Reset the chips and clock through the vector fetch, leaving RAM intact. */
   public void reset() {
      cycles = 0;
      serial.reset();
      // ATN feeds both PB7 and CA1. Establish the initial level without
      // leaving a synthetic edge pending from the VIA's reset pull-up.
      serial.setCA1((serial.peek(0) & 0x80) != 0);
      serial.write(13, 2);
      disk.reset();
      clock.beginReset();
      while(tick() != ClockedCpu.Event.RESET) {
         // The two VIA timers also run during the CPU reset sequence.
      }
   }

   /** Advance one 1 MHz drive clock. Both VIAs share the CPU's IRQ line. */
   public ClockedCpu.Event tick() {
      cycles++;
      serial.tick();
      disk.tick();
      mechanism.tick();
      return clock.tick(true, true, serial.irq() || disk.irq(), false);
   }

   public long getCycles() { return cycles; }
   public int getProgramCounter() { return cpu.getProgramCounter(); }
   public Via serialVia() { return serial; }

   // Pull-ups keep both on during the self-test until DOS configures PB2 and PB3.
   public boolean isMotorOn() { return (disk.portB() & 4) != 0; }
   public boolean isLedOn() { return (disk.portB() & 8) != 0; }

   /** Inspect drive memory without acknowledging a VIA interrupt. */
   public int peek(int address) { return read(address & 0xffff, true); }

   // A15 selects ROM (A14 ignored) or RAM and I/O (A13 and A14 ignored).
   // Each VIA decodes only the low four register bits in its 1 KiB window.
   private int read(int address, boolean peek) {
      if(address >= 0x8000) return rom[address & 0x3fff] & 0xff;
      return switch(address & 0x1c00) {
         case 0, 0x0400 -> ram[address & 0x07ff] & 0xff;
         case 0x1800 -> peek ? serial.peek(address) : serial.read(address);
         case 0x1c00 -> peek ? disk.peek(address) : disk.read(address);
         default -> 0xff;
      };
   }

   private final class Bus implements CpuBus {
      @Override public int fetch(int address) { return read(address); }
      @Override public int read(int address) { return C1541.this.read(address & 0xffff, false); }

      @Override public void write(int address, int value) {
         address &= 0xffff;
         if(address >= 0x8000) return;
         switch(address & 0x1c00) {
            case 0, 0x0400 -> ram[address & 0x07ff] = (byte)value;
            case 0x1800 -> serial.write(address, value);
            case 0x1c00 -> disk.write(address, value);
         }
      }

      @Override public void push(int address, int value, boolean returnByte) { write(address, value); }
      @Override public int pop(int address, boolean returnByte) { return read(address); }
      @Override public void changingStackPointer() {}
      @Override public boolean monitored() { return false; }
      @Override public boolean emulateDummyWrites() { return true; }
      @Override public void advance(int cycles) {
         throw new IllegalStateException("The 1541 clocks the CPU one cycle at a time");
      }
   }
}
