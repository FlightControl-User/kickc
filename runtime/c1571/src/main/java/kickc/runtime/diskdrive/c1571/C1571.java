package kickc.runtime.diskdrive.c1571;

import kickc.ic.C64Cia;
import kickc.ic.ClockedCpu;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;
import kickc.ic.CpuModule;
import kickc.ic.IcModules;
import kickc.ic.Via;
import kickc.runtime.diskdrive.gcr.GcrMechanism;
import kickc.runtime.diskdrive.iec.IecDrive;
import kickc.runtime.diskdrive.image.D64Image;
import kickc.runtime.diskdrive.image.D71Image;
import kickc.runtime.diskdrive.image.DiskImage;
import kickc.runtime.diskdrive.image.G64Image;
import kickc.runtime.diskdrive.image.MfmImage;
import kickc.runtime.diskdrive.mfm.Wd1770;

/**
 * The 1571 shares its spindle and VIA-controlled stepper between the GCR
 * circuitry and the WD1770. The VIAs and serial CIA follow the 6502 clock.
 * @see <a href="https://www.ythiee.com/2021/06/06/floppy-drive-deep-dive/">1571 memory map, VIA pins and BYTE READY timing</a>
 */
public final class C1571 extends IecDrive {
   private final byte[] ram = new byte[2048];
   private final byte[] rom;
   private final CpuEngine cpu;
   private final ClockedCpu clock;
   private final Via serial, disk;
   private final C64Cia cia;
   private final GcrMechanism mechanism;
   private final Wd1770 fdc = new Wd1770(true);
   private boolean atn, ready, previousReady;
   private long cycles;

   public C1571(byte[] rom) { this(rom, 8); }

   public C1571(byte[] rom, int number) {
      super(number);
      if(rom.length != 32768) throw new IllegalArgumentException("Expected a 32 KiB 1571 DOS ROM");
      this.rom = rom.clone();
      var chips = IcModules.discover();
      cpu = chips.require(CpuModule.class, "mos6502x").create(new Bus());
      if(!(cpu instanceof ClockedCpu clocked)) throw new IllegalArgumentException("Expected cycle-clocked MOS 6502X");
      clock = clocked;
      var via = chips.require(Via.Module.class, "mos6522");
      serial = via.create();
      disk = via.create();
      cia = chips.require(C64Cia.Module.class, "mos6526").create(2_000_000, 0);
      mechanism = new GcrMechanism(disk, cpu);
      serial.inputs(this::sensors, this::busInputs);
      reset();
   }

   @Override public String model() { return "1571"; }
   @Override public int getProgramCounter() { return cpu.getProgramCounter(); }
   @Override public long getCycles() { return cycles; }
   @Override public int track() { return mechanism.track(); }
   @Override public int halfTrack() { return mechanism.halfTrack(); }
   @Override public boolean isMotorOn() { return (disk.portB() & 4) != 0; }
   @Override public boolean isLedOn() { return (disk.portB() & 8) != 0; }
   public Via serialVia() { return serial; }
   @Override public DiskImage mountedImage() { return fdc.image() != null ? fdc.image() : mechanism.image(); }

   /** In 310654-05 the last successful CPY at $8EF4 leaves carry set on
    * return to $8E91, reporting error 7 even for an exact match. The host
    * can use the native DOS verify switch before writing MFM data. */
   public boolean needsMfmVerifyWorkaround() {
      return fdc.image() != null && !isWriteProtected() && C1571Roms.is31065405(rom);
   }

   @Override protected boolean hasPendingBytes() { return mechanism.hasPendingBytes(); }
   @Override protected void snapshotRawWrite() { mechanism.snapshotRawWrite(); }

   @Override protected void insert(DiskImage image, boolean writable) {
      if(image instanceof MfmImage mfm) {
         mechanism.mountExternal(writable);
         fdc.mount(mfm, writable);
      } else {
         if(image != null && !(image instanceof D71Image || image instanceof D64Image || image instanceof G64Image))
            throw new IllegalArgumentException("1571 requires D71, D64, G64 or MFM media");
         mechanism.mount(image, writable);
         fdc.mount(null, writable, image != null);
      }
      ready = previousReady = false;
   }

   @Override public C1571 fork() {
      var copy = new C1571(rom, deviceNumber());
      System.arraycopy(ram, 0, copy.ram, 0, ram.length);
      copy.fdc.copyStateFrom(fdc);
      copy.cpu.copyStateFrom(cpu);
      copy.serial.copyStateFrom(serial);
      copy.disk.copyStateFrom(disk);
      copy.cia.copyStateFrom(cia);
      copy.mechanism.copyStateFrom(mechanism);
      copy.copyMediaState(this);
      copy.atn = atn;
      copy.ready = ready;
      copy.previousReady = previousReady;
      copy.cycles = cycles;
      return copy;
   }

   @Override public void reset() {
      cycles = 0;
      ready = previousReady = false;
      serial.reset();
      serial.setCA1(atn);
      serial.write(13, 2);
      disk.reset();
      cia.reset();
      fdc.reset();
      clock.beginReset();
      while(tick() != ClockedCpu.Event.RESET) {
         // Complete the reset vector fetch with the peripherals running.
      }
   }

   // VIA1 PA0 is the active-low outer-track switch. PA7 is active-low BYTE READY.
   private int sensors() {
      return 0x7e | (halfTrack() == 2 ? 0 : 1) | (ready ? 0 : 0x80);
   }

   private int control() { return serial.portA() & serial.peek(3); }
   public int side() { return (control() >>> 2) & 1; }
   public boolean doubleSpeed() { return (control() & 0x20) != 0; }

   private int busInputs() {
      int low = serialLow();
      return 0x1a | ((deviceNumber() - 8) << 5) | (atn ? 0x80 : 0)
            | ((low & DATA) != 0 ? 1 : 0) | ((low & CLK) != 0 ? 4 : 0);
   }

   @Override public void attention(boolean asserted) {
      atn = asserted;
      serial.setCA1(atn);
   }

   @Override public void fastInputs(boolean sp, boolean cnt) {
      if((control() & 2) == 0) {
         cia.setSp(sp);
         cia.setCnt(cnt);
      }
   }

   @Override public int serialOutputs() {
      int pins = serial.portB() & serial.peek(2);
      int low = (pins & 8) != 0 ? CLK : 0;
      if((pins & 2) != 0 || atn != ((pins & 0x10) != 0)) low |= DATA;
      if((control() & 2) != 0) {
         if(!cia.sp()) low |= DATA;
         if(!cia.cnt()) low |= SRQ;
      }
      return low;
   }

   /** One microsecond. PA5 selects either one or two CPU clocks per spindle tick. */
   @Override public ClockedCpu.Event tick() {
      boolean fast = doubleSpeed();
      var event = step(true, fast);
      if(!fast) return event;
      var second = step(false, fast);
      return event == ClockedCpu.Event.IRQ ? event : second;
   }

   private ClockedCpu.Event step(boolean spindle, boolean fast) {
      cycles++;
      serial.tick();
      disk.tick();
      cia.tick();
      if(spindle) {
         mechanism.side(side());
         mechanism.tick();
         // MFM cylinder 0 and GCR track 1 share the outermost head position.
         fdc.setCylinder((halfTrack() & 1) == 0 ? track() - 1 : -1);
         // At 2 MHz the 64H156 holds BYTE READY until a VIA2 bus access.
         boolean low = mechanism.byteReady();
         if(!fast || (low && !previousReady)) ready = low;
         previousReady = low;
      }
      // The WD clock is independent of the 1/2 MHz processor speed switch.
      fdc.tick(isMotorOn(), side());
      if(!fast) fdc.tick(isMotorOn(), side());
      return clock.tick(true, true, serial.irq() || disk.irq() || cia.irq(), false);
   }

   @Override public int peek(int address) { return read(address & 0xffff, true); }

   private int read(int address, boolean peek) {
      if(address >= 0x8000) return rom[address & 0x7fff] & 255;
      if(address >= 0x4000) return peek ? cia.peek(address) : cia.read(address);
      if(address >= 0x2000) return peek ? fdc.peek(address) : fdc.read(address);
      if(address >= 0x1c00) {
         if(peek) return disk.peek(address);
         ready = false;
         return disk.read(address);
      }
      if(address >= 0x1000) return peek ? serial.peek(address) : serial.read(address);
      return ram[address & 0x7ff] & 255;
   }

   private final class Bus implements CpuBus {
      @Override public int fetch(int address) { return read(address); }
      @Override public int read(int address) { return C1571.this.read(address & 0xffff, false); }

      @Override public void write(int address, int value) {
         address &= 0xffff;
         if(address >= 0x8000) return;
         if(address >= 0x4000) cia.write(address, value);
         else if(address >= 0x2000) fdc.write(address, value);
         else if(address >= 0x1c00) {
            ready = false;
            disk.write(address, value);
         } else if(address >= 0x1000) serial.write(address, value);
         else ram[address & 0x7ff] = (byte)value;
      }

      @Override public void push(int address, int value, boolean returnByte) { write(address, value); }
      @Override public int pop(int address, boolean returnByte) { return read(address); }
      @Override public void changingStackPointer() {}
      @Override public boolean monitored() { return false; }
      @Override public boolean emulateDummyWrites() { return true; }
      @Override public void advance(int count) { throw new IllegalStateException("1571 CPU requires single clocks"); }
   }
}
