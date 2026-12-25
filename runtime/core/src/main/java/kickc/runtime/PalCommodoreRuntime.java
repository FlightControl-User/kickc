package kickc.runtime;

import kickc.ic.C64Cia;
import kickc.ic.C64Sid;
import kickc.ic.C64VicII;
import kickc.ic.ClockedCpu;
import kickc.runtime.diskdrive.iec.IecDrive;
import kickc.runtime.diskdrive.iec.IecBus;

/**
 * Wiring shared by PAL Commodore boards with a processor port, VIC, SID
 * and two 6526s. The board supplies memory decoding and the VIC bus.
 */
public abstract class PalCommodoreRuntime extends IecMachine {
   protected final byte[] color;
   protected final C64Cia cia1, cia2;
   protected final C64Sid sid;
   protected final C64VicII vic;
   private final SwitchMatrix keys = new SwitchMatrix();
   private volatile int joystick1, joystick2;
   private volatile boolean restore, tapeSense;
   private boolean penLow;
   private int busAddress, busData;
   private boolean writeCycle;

   protected PalCommodoreRuntime(RuntimeCpu cpu, C64VicII.Module video, C64Cia.Module first,
                                  C64Cia.Module second, C64Sid.Module sound, int colorSize) {
      super(cpu, true);
      color = new byte[colorSize];
      cia1 = first.create();
      cia2 = second.create();
      if(cia1 == cia2) throw new IllegalArgumentException("The CIA sockets require independent chip instances");
      sid = sound.create();
      vic = video.create(this::videoRead, this::colorRead);
      cia1.inputs(() -> matrix() & 255, () -> matrix() >>> 8);
      cia2.inputs(this::serialInputs, () -> 255);
   }

   public abstract int videoRead(int offset);
   public abstract int colorRead(int index);
   @Override public int clockHz() { return C64Sid.CLOCK_HZ; }
   @Override public int clocksPerFrame() { return C64VicII.CYCLES_PER_FRAME; }
   @Override public java.awt.image.BufferedImage displayImage() { return vic.image(); }
   @Override public void audio(java.util.function.IntConsumer samples) { sid.audio(samples); }

   public C64Cia cia1() { return cia1; }
   public C64Cia cia2() { return cia2; }
   public C64Sid sid() { return sid; }
   public C64VicII vic() { return vic; }

   protected final void restoreBoard(PalCommodoreRuntime saved) {
      if(getCpu() != saved.getCpu() || color.length != saved.color.length
            || vic.getClass() != saved.vic.getClass() || sid.getClass() != saved.sid.getClass()
            || cia1.getClass() != saved.cia1.getClass() || cia2.getClass() != saved.cia2.getClass())
         throw new IllegalArgumentException("Checkpoint uses different chip models");
      copyCpuStateFrom(saved);
      System.arraycopy(saved.color, 0, color, 0, color.length);
      cia1.copyStateFrom(saved.cia1);
      cia2.copyStateFrom(saved.cia2);
      restoreDrives(saved);
      sid.copyStateFrom(saved.sid);
      vic.copyStateFrom(saved.vic);
      keys.copyStateFrom(saved.keys);
      joystick1 = saved.joystick1;
      joystick2 = saved.joystick2;
      restore = saved.restore;
      tapeSense = saved.tapeSense;
      busAddress = saved.busAddress;
      busData = saved.busData;
      writeCycle = saved.writeCycle;
      penLow = saved.penLow;
   }

   @Override
   public void resetTo(int address) {
      super.resetTo(address);
      vic.reset();
      sid.reset();
      cia1.reset();
      cia2.reset();
      resetDrives();
      penLow = false;
      busAddress = -1;
      busData = 0;
      writeCycle = false;
   }

   /** Read the processor's port pins, including inputs from the cassette connector. */
   public int processorPort() {
      return peek(1);
   }

   @Override protected boolean hostKernalVisible() { return false; }

   @Override
   protected int portInputs() {
      return tapeSense ? 0x07 : 0x17;
   }

   public void setTapeSense(boolean pressed) {
      tapeSense = pressed;
   }

   public void setRestorePressed(boolean pressed) {
      restore = pressed;
   }

   public boolean restorePressed() {
      return restore;
   }

   public void setKey(int column, int row, boolean pressed) {
      keys.setKey(column, row, pressed);
   }

   /** Bits 0 to 4 indicate pressed up, down, left, right and fire switches. */
   public void setJoystick(int port, int pressed) {
      switch(port) {
         case 1 -> joystick1 = pressed & 31;
         case 2 -> joystick2 = pressed & 31;
         default -> throw new IllegalArgumentException("Expected joystick port 1 or 2");
      }
   }

   private int matrix() {
      return keys.pins(cia1.portA() & ~joystick2, cia1.portB() & ~joystick1 & extraRows());
   }

   // The inverters see the CIA pins, including the pull-ups on inputs. With
   // zeroes in PRA a fastloader can clock bits by changing DDRA alone.
   @Override protected int serialOutputs() { return cia2.portA(); }

   private int serialInputs() {
      if(iecBus() != null) return iecBus().inputs();
      return 255 ^ ((serialOutputs() & 0x30) << 2);
   }

   /** Additional keyboard columns driven by the VIC-IIe on the C128. */
   protected int extraRows() { return 255; }

   protected int cpuColorIndex(int address) { return address & 1023; }

   protected int readIo(int address, boolean peek) {
      return switch(address >>> 8) {
         case 0xd0, 0xd1, 0xd2, 0xd3 -> peek ? vic.peek(address) : vic.read(address);
         case 0xd4, 0xd5, 0xd6, 0xd7 -> peek ? sid.peek(address) : sid.read(address);
         case 0xd8, 0xd9, 0xda, 0xdb -> 0xf0 | color[cpuColorIndex(address)];
         case 0xdc -> peek ? cia1.peek(address) : cia1.read(address);
         case 0xdd -> peek ? cia2.peek(address) : cia2.read(address);
         default -> 255; // unconnected IO1/IO2
      };
   }

   protected void writeIo(int address, int value) {
      switch(address >>> 8) {
         case 0xd0, 0xd1, 0xd2, 0xd3 -> vic.write(address, value);
         case 0xd4, 0xd5, 0xd6, 0xd7 -> sid.write(address, value);
         case 0xd8, 0xd9, 0xda, 0xdb -> color[cpuColorIndex(address)] = (byte)(value & 15);
         case 0xdc -> cia1.write(address, value);
         case 0xdd -> {
            cia2.write(address, value);
            if(iecBus() != null && ((address & 15) == 0 || (address & 15) == 2))
               iecBus().host(serialOutputs());
         }
      }
   }

   @Override
   protected boolean irqAsserted() {
      return irq();
   }

   /** Live IRQ level, including requests masked by the processor status. */
   public boolean irq() {
      return vic.irq() || cia1.irq();
   }

   /** Live NMI level. Only a new assertion requests CPU service. */
   public boolean nmi() {
      return cia2.irq() || restore;
   }

   /** One PAL clock, including DMA and interrupt entry. An instruction may span many ticks. */
   public ClockedCpu.Event tick() {
      return clockOneCycle();
   }

   /** CPU bus pins of the last tick. Address -1 means the VIC disconnected the CPU. */
   public int cpuBusAddress() { return busAddress; }
   public int cpuBusData() { return busData; }
   public boolean cpuBusWrite() { return writeCycle; }

   @Override protected void cpuBusAccess(int address, int data, boolean write) {
      // The processor tri-states its external data pins on internal port writes.
      // RAM sees the byte left by the VIC on phi1 (Bauer, section 4).
      if(write && address < 2) {
         data = vic.phi1Data();
         portRamWrite(address, data);
      }
      busAddress = address;
      busData = data;
      writeCycle = write;
   }

   protected void portRamWrite(int address, int data) { getMemory()[address] = (byte)data; }

   /** The VIC owns phi1. During phi2 BA holds reads and AEC gates the entire CPU bus. */
   @Override protected ClockedCpu.Event clockMachine(ClockedCpu processor) {
      boolean aec = tickDevices();
      busAddress = -1;
      writeCycle = false;
      var event = processor.tick(!vic.baLow(), aec, irq(), nmi());
      if(aec && vic.baLow()) vic.cpuBus(busData);
      return event;
   }

   protected boolean tickDevices() {
      return tickDevices(false);
   }

   /** Clock the PAL peripherals once. The C128 can split the IEC timeline
    * between the two 8502 bus cycles within this PAL clock. */
   protected final boolean tickDevices(boolean halfClock) {
      boolean stolen = vic.tick();
      cia1.tick();
      cia2.tick();
      tickDrive(halfClock);
      sid.tick();
      boolean pen = (cia1.portB() & ~joystick1 & 16) == 0;
      if(pen && !penLow) vic.lightPen();
      penLow = pen;
      return !stolen;
   }

   @Override protected void tickIec(IecBus iec) {
      if(!iec.fastSerial()) {
         iec.tick();
         return;
      }
      boolean sending = fastSerialOutput();
      iec.fastHost(!sending || cia1.sp(), !sending || cia1.cnt());
      iec.tick();
      if(!sending && fastSerialInput()) {
         int pins = iec.asserted();
         cia1.setSp((pins & IecDrive.DATA) == 0);
         cia1.setCnt((pins & IecDrive.SRQ) == 0);
      }
   }

   /** Only the C128 connects CIA1's shift register to IEC DATA and SRQ. */
   protected boolean fastSerialInput() { return false; }
   protected boolean fastSerialOutput() { return false; }

   /** CPU cycles and PAL clocks coincide at normal speed. */
   @Override public long palClocks() { return getCycles(); }
}
