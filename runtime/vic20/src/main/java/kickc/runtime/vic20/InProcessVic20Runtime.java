package kickc.runtime.vic20;

import kickc.ic.ClockedCpu;
import kickc.ic.Via;
import kickc.ic.VicI;
import kickc.runtime.IecMachine;
import kickc.runtime.PrgLoader;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Objects;
import java.util.function.IntConsumer;

/** VIC-20 motherboard. The VIC owns phi1 and the 6502 has a bus transfer on every phi2. */
public final class InProcessVic20Runtime extends IecMachine {
   private final Vic20Model model;
   private final Vic20Roms roms;
   private final Vic20Chips chips;
   private final VicI vic;
   private final Via via1, via2;
   private final Vic20Io io;

   public InProcessVic20Runtime(Vic20Model model) throws IOException {
      this(model, Vic20Roms.discover(model));
   }

   public InProcessVic20Runtime(Vic20Model model, Vic20Roms roms) {
      this(model, roms, Vic20Chips.stock(model));
   }

   public InProcessVic20Runtime(Vic20Model model, Vic20Roms roms, Vic20Chips chips) {
      super(chips.cpu(), false);
      this.model = Objects.requireNonNull(model);
      this.roms = Objects.requireNonNull(roms);
      this.chips = chips;
      vic = chips.vic().create(this::videoRead, this::colorRead);
      if(vic.standard() != model.standard()) throw new IllegalArgumentException("Wrong VIC-I for " + model.title());
      via1 = chips.via().create();
      via2 = chips.via().create();
      io = new Vic20Io(via1, via2, () -> iecBus() == null ? 0 : iecBus().asserted());
      resetFromVector();
   }

   public Vic20Model model() { return model; }
   public VicI vic() { return vic; }
   public Via via1() { return via1; }
   public Via via2() { return via2; }
   public boolean nmi() { return via1.irq(); }
   public boolean irq() { return via2.irq(); }
   public ClockedCpu.Event tick() { return clockOneCycle(); }
   public void setRestore(boolean pressed) { io.setRestorePressed(pressed); }
   public boolean restorePressed() { return io.restorePressed(); }
   public void setTapeSense(boolean pressed) { io.setTapeSense(pressed); }
   @Override public void setKey(int column, int row, boolean pressed) { io.setKey(column, row, pressed); }
   @Override public void setJoystick(int port, int pressed) { io.setJoystick(port, pressed); }
   @Override public String videoStandard() { return model.standard().name(); }
   @Override public int clockHz() { return model.standard().clockHz; }
   @Override public int clocksPerFrame() { return model.standard().cyclesPerFrame; }
   @Override public long palClocks() { return getCycles(); }
   @Override public BufferedImage displayImage() { return vic.image(); }
   @Override public void audio(IntConsumer samples) { vic.audio(samples); }
   @Override protected boolean irqAsserted() { return irq(); }
   @Override protected boolean hostKernalVisible() { return false; }
   @Override protected int serialOutputs() { return io.serialOutputs(); }

   @Override public void resetTo(int address) {
      super.resetTo(address);
      vic.reset();
      io.reset();
      resetDrives();
   }

   @Override protected ClockedCpu.Event clockMachine(ClockedCpu cpu) {
      vic.tick();
      if(io.tick()) vic.lightPen();
      if(iecBus() != null) {
         iecBus().host(serialOutputs());
         tickDrive(false);
      }
      return cpu.tick(true, true, irq(), nmi());
   }

   /** VA13 is inverted onto A15. Only onboard RAM and character ROM share the video bus. */
   public int videoRead(int address) {
      address &= 0x3fff;
      if(address < 0x1000) return roms.chargen(address);
      if(address >= 0x3000 || (address >= 0x2000 && address < 0x2400))
         return getMemory()[address & 0x1fff] & 255;
      return 255;
   }

   /** Keep color RAM in the physical memory image so debugger history includes color writes. */
   public int colorRead(int index) { return getMemory()[0x9400 | (index & 1023)] & 15; }

   @Override protected int busRead(int address, boolean peek) {
      if(model.memory().contains(address)) return getMemory()[address] & 255;
      if(address >= 0xe000) return roms.kernal(address);
      if(address >= 0xc000) return roms.basic(address);
      if(address >= 0x8000 && address < 0x9000) return roms.chargen(address);
      if((address & 0xfc00) == 0x9400) return (vic.phi1Data() & 0xf0) | colorRead(address);
      if((address & 0xfc00) != 0x9000) return vic.phi1Data();
      // The VIC decodes $90xx. A4 and A5 independently enable the VIAs in all four pages.
      if((address & 0x30) == 0 && address >= 0x9100) return vic.phi1Data();
      int value = address >= 0x9100 ? 255 : peek ? vic.peek(address) : vic.read(address);
      if((address & 0x10) != 0) value &= peek ? via1.peek(address) : via1.read(address);
      if((address & 0x20) != 0) value &= peek ? via2.peek(address) : via2.read(address);
      if(!peek && iecBus() != null) iecBus().host(serialOutputs());
      return value;
   }

   @Override protected void busWrite(int address, int value) {
      if(model.memory().contains(address)) {
         getMemory()[address] = (byte)value;
      } else if((address & 0xfc00) == 0x9400) {
         getMemory()[address] = (byte)(value & 15);
      } else if((address & 0xfc00) == 0x9000) {
         if(address < 0x9100) vic.write(address, value);
         if((address & 0x10) != 0) via1.write(address, value);
         if((address & 0x20) != 0) via2.write(address, value);
         if(iecBus() != null) iecBus().host(serialOutputs());
      }
   }

   private static int cpuAddress(int vicAddress) {
      return (vicAddress & 0x1fff) | ((vicAddress & 0x2000) == 0 ? 0x8000 : 0);
   }

   private int screenBase() { return ((vic.peek(5) & 0xf0) << 6) | ((vic.peek(2) & 128) << 2); }
   public int screenAddress() { return cpuAddress(screenBase()); }
   public int colorAddress() { return 0x9400 | (screenBase() & 0x200); }
   public int characterAddress() { return cpuAddress((vic.peek(5) & 15) << 10); }

   public String[] screenRows() {
      int base = screenBase();
      int columns = vic.peek(2) & 127;
      int rows = (vic.peek(3) & 0x7e) >>> 1;
      String[] text = new String[rows];
      for(int y = 0; y < rows; y++) {
         StringBuilder line = new StringBuilder(columns);
         for(int x = 0; x < columns; x++) {
            int code = videoRead(base + y * columns + x) & 127;
            line.append(code < 32 ? (char)(code + 64) : code < 64 ? (char)code : '.');
         }
         text[y] = line.toString();
      }
      return text;
   }

   public String screenText() { return String.join("\n", screenRows()); }

   @Override public PrgLoader.LoadedPrg autostart(byte[] prg, Integer entry) {
      if(entry != null && (entry < 0 || entry > 0xffff)) throw new IllegalArgumentException("Invalid SYS address");
      var range = PrgLoader.inspect(prg);
      for(int address = range.startAddress(); address <= range.endAddress(); address++) {
         if(!model.memory().contains(address))
            throw new IllegalArgumentException("PRG needs RAM at $%04X on %s".formatted(address, model.title()));
      }
      // The PAL and NTSC KERNALs poll the keyboard queue here after the RAM test and editor setup.
      long limit = getCycles() + 300L * clocksPerFrame();
      while(!atInstructionBoundary() || getProgramCounter() != 0xe5e8 || drivesStarting()) {
         if(getCycles() >= limit) throw new IllegalStateException("KERNAL did not reach the VIC-20 BASIC input loop");
         step();
      }
      var loaded = PrgLoader.loadToMemory(prg, getMemory());
      PrgLoader.submitBasicV2(loaded, entry, model.basicStart(), this::write);
      return loaded;
   }

   // A small VIC reaches READY while a 1541 still tests RAM. If a program asserts ATN
   // before DOS enables its VIA interrupt, the drive misses the edge. Keep clocking
   // both boards until startup finishes. Bound the wait for drives with a lit error LED.
   private boolean drivesStarting() {
      if(iecBus() == null) return false;
      for(var drive : drives()) {
         if(drive.getCycles() < 2_000_000 && (drive.isMotorOn() || drive.isLedOn())) return true;
      }
      return false;
   }

   public InProcessVic20Runtime fork() {
      var copy = new InProcessVic20Runtime(model, roms, chips);
      copy.restore(this);
      return copy;
   }

   public void restore(InProcessVic20Runtime saved) {
      if(!model.equals(saved.model) || roms != saved.roms || !chips.equals(saved.chips))
         throw new IllegalArgumentException("Checkpoint requires the same model, firmware and chips");
      copyCpuStateFrom(saved);
      vic.copyStateFrom(saved.vic);
      io.copyStateFrom(saved.io);
      restoreDrives(saved);
   }
}
