package kickc.runtime.diskdrive.c1581;

import kickc.ic.C64Cia;
import kickc.ic.ClockedCpu;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;
import kickc.ic.CpuModule;
import kickc.ic.IcModules;
import kickc.runtime.diskdrive.iec.IecDrive;
import kickc.runtime.diskdrive.image.D81Image;
import kickc.runtime.diskdrive.image.DiskImage;
import kickc.runtime.diskdrive.mfm.Wd1770;

/**
 * Commodore 1581 with a 2 MHz 6502A, 8 KiB RAM and the 32 KiB DOS ROM.
 * The 8520 port, timer and serial functions use the shared CIA engine.
 * Jumper J1 is open (WD1772), leaving the CIA event input disconnected.
 * @see <a href="https://www.historybit.it/wp-content/uploads/2024/03/1581_Service_Manual_1987_Jun.pdf">Commodore 1581 Service Manual, PCB 250471</a>
 * @see <a href="https://www.ythiee.com/2021/06/06/floppy-drive-deep-dive/">CIA port assignments</a>
 */
public final class C1581 extends IecDrive {
   private final byte[] ram = new byte[8192];
   private final byte[] rom;
   private final CpuModule processor;
   private final C64Cia.Module ciaModule;
   private final C64Cia cia;
   private final CpuEngine cpu;
   private final ClockedCpu clock;
   private final Wd1770 fdc = new Wd1770();
   private long cycles;
   private boolean atn;

   public C1581(byte[] rom) { this(rom, 8); }

   public C1581(byte[] rom, int number) {
      this(rom.clone(), number, IcModules.discover().require(CpuModule.class, "mos6502x"),
            IcModules.discover().require(C64Cia.Module.class, "mos6526"));
      reset();
   }

   private C1581(byte[] rom, int number, CpuModule processor, C64Cia.Module ciaModule) {
      super(number);
      if(rom.length != 32768) throw new IllegalArgumentException("Expected a 32 KiB 1581 DOS ROM");
      this.rom = rom;
      this.processor = processor;
      this.ciaModule = ciaModule;
      cia = ciaModule.create(2_000_000, 0);
      cia.inputs(this::sensors, this::serialInputs);
      cpu = processor.create(new Bus());
      if(!(cpu instanceof ClockedCpu clocked)) throw new IllegalArgumentException("The 1581 requires a clocked MOS 6502X");
      clock = clocked;
   }

   @Override public String model() { return "1581"; }
   @Override public boolean fastSerial() { return true; }
   @Override public D81Image mountedImage() { return (D81Image)fdc.image(); }

   @Override protected void insert(DiskImage image, boolean writable) {
      if(image != null && !(image instanceof D81Image))
         throw new IllegalArgumentException("The 1581 requires a D81 image");
      fdc.mount((D81Image)image, writable);
   }

   @Override public int track() { return fdc.cylinder() + 1; }
   @Override public int halfTrack() { return 2 * track(); }
   @Override public boolean isMotorOn() { return (cia.portA() & 4) == 0; }
   @Override public boolean isLedOn() { return (cia.portA() & 0x40) != 0; }
   @Override public int getProgramCounter() { return cpu.getProgramCounter(); }
   @Override public long getCycles() { return cycles; }

   @Override public C1581 fork() {
      var copy = new C1581(rom, deviceNumber(), processor, ciaModule);
      System.arraycopy(ram, 0, copy.ram, 0, ram.length);
      copy.cpu.copyStateFrom(cpu);
      copy.cia.copyStateFrom(cia);
      copy.fdc.copyStateFrom(fdc);
      copy.atn = atn;
      copy.cycles = cycles;
      copy.copyMediaState(this);
      return copy;
   }

   private int sensors() {
      return 0x65 | (deviceNumber() - 8) << 3 | (fdc.ready() ? 0 : 2) | (fdc.diskChanged() ? 0 : 0x80);
   }

   private int serialInputs() {
      int low = serialLow();
      return 0x3a | (isWriteProtected() ? 0 : 0x40) | ((low & DATA) != 0 ? 1 : 0)
            | ((low & CLK) != 0 ? 4 : 0) | (atn ? 0x80 : 0);
   }

   @Override public int serialOutputs() {
      int pins = cia.portB() & cia.peek(3);
      int low = (pins & 8) != 0 ? CLK : 0;
      // PB4 enables the automatic acknowledge gate while ATN is asserted.
      if((pins & 2) != 0 || (atn && (pins & 16) != 0)) low |= DATA;
      if((pins & 32) != 0) {
         if(!cia.sp()) low |= DATA;
         if(!cia.cnt()) low |= SRQ;
      }
      return low;
   }

   @Override public void attention(boolean asserted) {
      atn = asserted;
      cia.setFlag(!asserted);
   }

   @Override public void fastInputs(boolean sp, boolean cnt) {
      if((cia.portB() & 32) == 0) {
         cia.setSp(sp);
         cia.setCnt(cnt);
      }
   }

   @Override public void reset() {
      cycles = 0;
      cia.reset();
      cia.setFlag(!atn);
      fdc.reset();
      clock.beginReset();
      while(cycle() != ClockedCpu.Event.RESET) {
         // The CIA runs during the reset sequence.
      }
   }

   /** Two 2 MHz CPU cycles per microsecond on the common IEC timeline. */
   @Override public ClockedCpu.Event tick() {
      cycle();
      return cycle();
   }

   private ClockedCpu.Event cycle() {
      cycles++;
      cia.tick();
      // The 1581 writes the first 20 logical blocks to the upper head.
      // PA0 low selects that head, corresponding to the first half of a D81.
      fdc.tick(isMotorOn(), cia.portA() & 1);
      return clock.tick(true, true, cia.irq(), false);
   }

   @Override public int peek(int address) { return read(address & 0xffff, true); }

   private int read(int address, boolean peek) {
      if(address >= 0x8000) return rom[address - 0x8000] & 255;
      if(address < 0x2000) return ram[address] & 255;
      if(address < 0x4000) return 0xff;
      if(address < 0x6000) return peek ? cia.peek(address) : cia.read(address);
      return peek ? fdc.peek(address) : fdc.read(address);
   }

   private final class Bus implements CpuBus {
      @Override public int fetch(int address) { return read(address); }
      @Override public int read(int address) { return C1581.this.read(address & 0xffff, false); }
      @Override public void write(int address, int value) {
         address &= 0xffff;
         if(address < 0x2000) ram[address] = (byte)value;
         else if(address >= 0x4000 && address < 0x6000) cia.write(address, value);
         else if(address >= 0x6000 && address < 0x8000) fdc.write(address, value);
      }
      @Override public void push(int address, int value, boolean returnByte) { write(address, value); }
      @Override public int pop(int address, boolean returnByte) { return read(address); }
      @Override public void changingStackPointer() {}
      @Override public boolean monitored() { return false; }
      @Override public boolean emulateDummyWrites() { return true; }
      @Override public void advance(int count) { throw new IllegalStateException("The 1581 clocks each CPU cycle"); }
   }
}
