package kickc.runtime.cbm2;

import kickc.ic.Acia;
import kickc.ic.BankedCpu;
import kickc.ic.C64Cia;
import kickc.ic.C64Sid;
import kickc.ic.C64VicII;
import kickc.ic.ClockedCpu;
import kickc.ic.Crtc;
import kickc.ic.Tpi;
import kickc.runtime.PalMachine;
import kickc.runtime.PrgLoader;
import kickc.runtime.diskdrive.ieee.IeeeBus;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.function.IntConsumer;

/** Commodore CBM-II motherboard. The 6509 drives four bank pins in addition to its address bus. */
public final class InProcessCbm2Runtime extends PalMachine {
   public static final int SYSTEM_BANK = 15;
   private final Cbm2Roms roms;
   private final Cbm2Model model;
   private final Cbm2Chips chips;
   private final BankedCpu cpu;
   private final Tpi tpi1, tpi2;
   private final Acia acia;
   private final C64Cia cia;
   private final C64Sid sid;
   private final C64VicII vic;
   private final Crtc crtc;
   private final byte[][] banks = new byte[16][];
   private final AtomicIntegerArray keys = new AtomicIntegerArray(16);
   private final AtomicIntegerArray sticks = new AtomicIntegerArray(2);
   private IeeeBus ieee = new IeeeBus();
   private int retrace, period, sidPhase;
   private BufferedImage raster;

   public InProcessCbm2Runtime(Cbm2Model model) throws IOException {
      this(Cbm2Roms.discover(model));
   }

   public InProcessCbm2Runtime(Cbm2Model model, Cbm2Roms roms) {
      this(roms);
      if(model != roms.model()) throw new IllegalArgumentException("Expected firmware for " + model);
   }

   public InProcessCbm2Runtime(Cbm2Roms roms) {
      this(roms, Cbm2Chips.stock(roms.model()));
   }

   public InProcessCbm2Runtime(Cbm2Roms roms, Cbm2Chips chips) {
      super(chips.cpu());
      this.roms = roms;
      this.chips = chips;
      model = roms.model();
      if(!(cpuEngine() instanceof BankedCpu banked)) throw new IllegalArgumentException("CBM-II requires a 6509");
      cpu = banked;
      // getMemory() is physical RAM on the program bank, even when the CPU is in the KERNAL.
      banks[model.programBank()] = getMemory();
      for(int i = 0; i < 16; i++)
         if(model.hasRam(i) && banks[i] == null) banks[i] = new byte[65536];
      banks[SYSTEM_BANK] = new byte[65536];
      tpi1 = chips.tpi().create();
      tpi2 = chips.tpi().create();
      if(tpi1 == tpi2) throw new IllegalArgumentException("Each TPI socket requires a separate chip");
      acia = chips.acia().create();
      acia.clockHz(clockHz());
      cia = chips.cia().create(clockHz(), 50);
      cia.inputs(this::dataPins, this::joystickPins);
      sid = chips.sid().create();
      crtc = model.vic() ? null : chips.crtc().create();
      vic = model.vic() ? chips.vic().create(this::dotRead, this::colorRead) : null;
      if(vic != null) vic.matrixRead(this::matrixRead);
      resetFromVector();
   }

   public Cbm2Model model() { return model; }
   public Tpi tpi1() { return tpi1; }
   public Tpi tpi2() { return tpi2; }
   public Acia acia() { return acia; }
   public C64Cia cia() { return cia; }
   public C64Sid sid() { return sid; }
   public C64VicII vic() { return vic; }
   public Crtc crtc() { return crtc; }
   public IeeeBus ieee() { return ieee; }
   public int executionBank() { return cpu.executionBank(); }
   public int indirectBank() { return cpu.indirectBank(); }
   @Override public int clockHz() { return model.clockHz(); }
   @Override public int clocksPerFrame() { return period; }
   public int cyclesPerFrame() { return clocksPerFrame(); }
   @Override public long palClocks() { return getCycles(); }
   @Override public BufferedImage displayImage() {
      if(vic != null) return vic.image();
      raster = Cbm2Display.render(this, raster);
      return raster;
   }
   public String[] screenRows() { return Cbm2Display.rows(this).toArray(String[]::new); }
   @Override public void audio(IntConsumer samples) { sid.audio(samples); }
   @Override protected boolean hostKernalVisible() { return false; }
   @Override protected boolean irqAsserted() { return irq(); }
   public boolean irq() { return tpi1.irq() || vic != null && vic.irq(); }
   public ClockedCpu.Event tick() { return clockOneCycle(); }

   @Override public void resetTo(int address) {
      super.resetTo(address);
      tpi1.reset();
      tpi2.reset();
      acia.reset();
      cia.reset();
      sid.reset();
      if(vic != null) vic.reset();
      if(crtc != null) crtc.reset();
      ieee.reset();
      retrace = sidPhase = 0;
      // Start with the editor's nominal timing, before its CRTC register writes.
      period = model.vic() ? C64VicII.CYCLES_PER_FRAME : model.highProfile() ? 108 * 367 : 128 * 313;
      updateIeee();
   }

   @Override protected ClockedCpu.Event clockMachine(ClockedCpu processor) {
      cia.tick();
      acia.tick();
      tpi1.tick();
      tpi2.tick();
      // The business board clocks its CPU at 2 MHz. The sound chip runs at half that rate.
      if(vic != null || (sidPhase ^= 1) == 0) sid.tick();
      boolean stolen = vic != null && vic.tick();
      if(++retrace >= period) {
         retrace = 0;
         // The ROM writes timing registers individually. Ignore partial geometry changes within the frame.
         if(crtc != null && crtc.clocksPerFrame() > 1) period = crtc.clocksPerFrame();
      }
      boolean blank = vic == null ? crtc.vsync(retrace) : retrace == 0;
      int asserted = (blank ? 1 : 0) | (cia.irq() ? 4 : 0) | (acia.irq() ? 16 : 0);
      tpi1.inputs(2, 255 ^ asserted);
      return processor.tick(vic == null || !vic.baLow(), !stolen, irq(), false);
   }

   @Override protected void cpuBusAccess(int address, int data, boolean write) {
      if(vic != null) vic.cpuBus(data);
   }

   @Override public void setKey(int row, int column, boolean pressed) {
      int mask = 1 << Objects.checkIndex(column, 6);
      keys.getAndUpdate(row, value -> pressed ? value | mask : value & ~mask);
   }

   private int keyColumns() {
      int rows = tpi2.output(0) | (tpi2.output(1) << 8);
      int columns = model.highProfile() ? 255 : 63 | tpi2.peek(5);
      for(int i = 0; i < 16; i++)
         if((rows & (1 << i)) == 0) columns &= ~keys.get(i);
      return columns;
   }

   @Override public void setJoystick(int port, int pressed) {
      sticks.set(Objects.checkIndex(port - 1, 2), pressed & 31);
   }

   private int dataPins() {
      int buttons = ((sticks.get(0) & 16) << 2) | ((sticks.get(1) & 16) << 3);
      return ieee.data() & ~buttons;
   }

   private int joystickPins() {
      return 255 ^ ((sticks.get(0) & 15) | ((sticks.get(1) & 15) << 4));
   }

   /** PA1 selects the direction of both the IEEE data drivers and the handshake buffers. */
   private void updateIeee() {
      int pins = tpi1.output(0);
      boolean talk = (pins & 2) != 0;
      int lines = IeeeBus.IFC | IeeeBus.SRQ | IeeeBus.REN;
      if(talk) lines |= IeeeBus.NRFD | IeeeBus.NDAC | ((pins & 56) >>> 3);
      else lines |= IeeeBus.ATN | IeeeBus.DAV | IeeeBus.EOI | ((pins & 128) >>> 4) | ((pins & 64) >>> 2);
      ieee.write(lines, talk ? cia.portA() : 255);
      int levels = ieee.lines();
      tpi1.inputs(0, 7 | ((levels & 7) << 3) | ((levels & IeeeBus.NRFD) << 4) | ((levels & IeeeBus.NDAC) << 2));
   }

   private int colorRead(int cell) { return banks[SYSTEM_BANK][0xd400 + (cell & 1023)] & 15; }
   int character(int address) { return roms.character(address); }

   /** P500 PC6 and PC7 select a 16 KiB block of the video bank. */
   private int dynamicVideo(int address) {
      return banks[0][((tpi2.output(2) & 192) << 8) | (address & 0x3fff)] & 255;
   }

   /** TPI1 selects static character ROM on phi1 and screen RAM on phi2 independently. */
   private int dotRead(int address) {
      return tpi1.cb() ? roms.character(address) : dynamicVideo(address);
   }

   private int matrixRead(int address) {
      return tpi1.ca() ? banks[SYSTEM_BANK][0xd000 + (address & 1023)] & 255 : dynamicVideo(address);
   }

   int screenCode(int cell) {
      if(vic != null) return matrixRead(((vic.peek(0x18) & 0xf0) << 6) + cell);
      return banks[SYSTEM_BANK][0xd000 + ((crtc.startAddress() + cell) & 2047)] & 255;
   }

   @Override protected int busRead(int address, boolean peek) { return readBank(cpu.currentBank(), address, peek); }
   @Override protected void busWrite(int address, int value) { writeBank(cpu.currentBank(), address, value); }

   public int peekBank(int bank, int address) {
      return readBank(Objects.checkIndex(bank, 16), address & 65535, true);
   }

   private int readBank(int bank, int address, boolean peek) {
      if(address < 2) return cpu.readBank(address);
      if(bank != SYSTEM_BANK) return banks[bank] == null ? 255 : banks[bank][address] & 255;
      if(address < 2048) return banks[bank][address] & 255;
      if(address < 0xd000 || address >= 0xe000) return roms.read(address);
      if(address < 0xd800) {
         if(vic != null && address >= 0xd400) return colorRead(address) | (vic.phi1Data() & 240);
         return banks[bank][address] & 255;
      }
      return switch(address >>> 8) {
         case 0xd8 -> vic == null ? crtc.read(address) : peek ? vic.peek(address) : vic.read(address);
         case 0xda -> peek ? sid.peek(address) : sid.read(address);
         case 0xdc -> peek ? cia.peek(address) : cia.read(address);
         case 0xdd -> peek ? acia.peek(address) : acia.read(address);
         case 0xde -> peek ? tpi1.peek(address) : tpi1.read(address);
         case 0xdf -> {
            if((address & 7) == 2) tpi2.inputs(2, keyColumns());
            yield peek ? tpi2.peek(address) : tpi2.read(address);
         }
         default -> 255;
      };
   }

   public void writeBank(int bank, int address, int value) {
      address &= 65535;
      value &= 255;
      if(address < 2) cpu.writeBank(address, value);
      else if(bank != SYSTEM_BANK) {
         if(banks[bank] != null) banks[bank][address] = (byte)value;
      } else if(address < 2048 || address >= 0xd000 && address < 0xd800) {
         banks[bank][address] = (byte)(vic != null && address >= 0xd400 ? value & 15 : value);
      } else switch(address >>> 8) {
         case 0xd8 -> {
            if(vic == null) crtc.write(address, value);
            else vic.write(address, value);
         }
         case 0xda -> sid.write(address, value);
         case 0xdc -> {
            cia.write(address, value);
            if((address & 13) == 0) updateIeee();
         }
         case 0xdd -> acia.write(address, value);
         case 0xde -> {
            tpi1.write(address, value);
            if((address & 7) == 0 || (address & 7) == 3) updateIeee();
         }
         case 0xdf -> tpi2.write(address, value);
      }
   }

   /** The editor consumes up to ten PETSCII bytes from the system-bank keyboard buffer. */
   public void type(String command) {
      if(command.length() > 10 || peekBank(15, 0xd1) != 0)
         throw new IllegalStateException("CBM-II keyboard buffer full");
      for(int i = 0; i < command.length(); i++) writeBank(15, 0x3ab + i, command.charAt(i));
      writeBank(15, 0xd1, command.length());
   }

   @Override public PrgLoader.LoadedPrg autostart(byte[] prg, Integer entry) {
      var loaded = PrgLoader.inspect(prg);
      if(loaded.startAddress() < 2) throw new IllegalArgumentException("PRG overlaps 6509 bank registers");
      if(entry != null && (entry < 2 || entry > 65535)) throw new IllegalArgumentException("Invalid entry address");
      // Wait at the editor's LDA $D1 (buffer count). Earlier KERNAL initialization
      // clears RAM and can overwrite an injected program or a queued command.
      int wait = model.vic() ? 0xe128 : 0xe136;
      long limit = getCycles() + 24_000_000;
      while(!atInstructionBoundary() || executionBank() != 15 || getProgramCounter() != wait) {
         if(getCycles() > limit) throw new IllegalStateException("CBM-II did not reach the BASIC input loop");
         step();
      }
      PrgLoader.loadToMemory(prg, getMemory());
      if(entry == null && loaded.startAddress() == 3) {
         // BASIC 4 keeps the end of the program in bank 15 independently of
         // the variables, which live in another bank on the business boards.
         int end = loaded.endAddress() + 1;
         writeBank(15, 0x2f, end);
         writeBank(15, 0x30, end >>> 8);
         type("RUN\r");
      } else {
         cpu.writeBank(0, model.programBank());
         cpu.writeBank(1, model.programBank());
         setStatus(getStatus() | 4);
         setStackPointer(255);
         setProgramCounter(entry == null ? loaded.startAddress() : entry);
      }
      return loaded;
   }

   public InProcessCbm2Runtime fork() {
      var copy = new InProcessCbm2Runtime(roms, chips);
      copy.restore(this);
      return copy;
   }

   public void restore(InProcessCbm2Runtime saved) {
      if(saved.roms != roms || !chips.equals(saved.chips))
         throw new IllegalArgumentException("Expected matching CBM-II firmware and chips");
      copyCpuStateFrom(saved);
      for(int i = 0; i < banks.length; i++)
         if(banks[i] != null && banks[i] != getMemory()) System.arraycopy(saved.banks[i], 0, banks[i], 0, 65536);
      tpi1.copyStateFrom(saved.tpi1);
      tpi2.copyStateFrom(saved.tpi2);
      cia.copyStateFrom(saved.cia);
      acia.copyStateFrom(saved.acia);
      sid.copyStateFrom(saved.sid);
      if(vic != null) vic.copyStateFrom(saved.vic);
      if(crtc != null) crtc.copyStateFrom(saved.crtc);
      for(int i = 0; i < keys.length(); i++) keys.set(i, saved.keys.get(i));
      for(int i = 0; i < sticks.length(); i++) sticks.set(i, saved.sticks.get(i));
      ieee = saved.ieee.copy();
      sidPhase = saved.sidPhase;
      retrace = saved.retrace;
      period = saved.period;
   }
}
