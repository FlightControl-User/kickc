package kickc.runtime.c128;

import kickc.ic.C128Mmu;
import kickc.ic.C128Vdc;
import kickc.ic.C64VicII;
import kickc.ic.ClockedCpu;
import kickc.ic.Z80;
import kickc.runtime.C64MemoryMap;
import kickc.runtime.PrgLoader;
import kickc.runtime.c64.C64Board;
import kickc.runtime.diskdrive.iec.IecDrive;
import kickc.runtime.diskdrive.image.D81Image;
import kickc.runtime.diskdrive.image.MfmImage;

import java.io.IOException;
import java.util.Objects;

/** PAL Commodore 128. The MMU grants one CPU at a time access to the shared board. */
public final class InProcessC128Runtime extends C64Board {
   private final C128Chips chips;
   private C128Roms roms;
   private final C128Mmu mmu;
   private final C128Vdc vdc;
   private final Z80 z80;
   private int tStates;
   private boolean firstHandoff, resetting8502, nmiLevel;
   private CpmDrive drive;
   private boolean nativeCpm;
   private long mfmPromptClock;
   private boolean mfmReturn;
   private final byte[] bank1 = new byte[65536];
   private volatile int extraKeys;
   private volatile boolean capsLock;
   private long palClocks;
   private boolean extraCycle;

   public InProcessC128Runtime() throws IOException {
      this(C128Roms.discover());
   }

   public InProcessC128Runtime(C128Roms roms) {
      this(roms, false);
   }

   public InProcessC128Runtime(C128Roms roms, boolean columns80) {
      this(roms, C128Chips.pal(), columns80);
   }

   public InProcessC128Runtime(C128Roms roms, C128Chips chips, boolean columns80) {
      super(chips.cpu(), chips.vic(), chips.cia1(), chips.cia2(), chips.sid(), 2048, chips.pla());
      this.chips = chips;
      this.roms = Objects.requireNonNull(roms);
      setC64Roms(roms.compatibility());
      mmu = chips.mmu().create();
      z80 = chips.z80().create(new Z80.Bus() {
         @Override public int read(int address) { return readMapped(mmu.z80Memory(address, false), false); }
         @Override public void write(int address, int value) { writeMapped(mmu.z80Memory(address, true), value); }
         @Override public int in(int port) { return readMapped(mmu.z80Port(port, false), false); }
         @Override public void out(int port, int value) { writeMapped(mmu.z80Port(port, true), value); }
      });
      vdc = chips.vdc().create();
      mmu.set80Columns(columns80);
      resetFromVector();
   }

   public C128Mmu mmu() { return mmu; }
   public boolean c64Mode() { return mmu.c64Mode(); }
   public C128Vdc vdc() { return vdc; }
   public Z80 z80() { return z80; }
   public boolean z80Active() { return tStates > 0 || mmu.z80Selected(); }
   public int peekZ80(int address) { return readMapped(mmu.z80Memory(address & 65535, false), true); }
   public int peekPort(int port) { return readMapped(mmu.z80Port(port & 65535, false), true); }
   @Override public int getProgramCounter() { return z80Active() ? z80.pc() : super.getProgramCounter(); }
   @Override public boolean atInstructionBoundary() {
      return z80Active() ? tStates <= 0 : super.atInstructionBoundary();
   }

   /** Physical memory. RT's getMemory() is bank zero, also used for PRG injection. */
   public byte[] bank(int index) {
      return Objects.checkIndex(index, 2) == 0 ? getMemory() : bank1;
   }

   @Override public void resetTo(int address) {
      super.resetTo(address);
      vdc.reset();
      mmu.reset();
      z80.reset();
      tStates = 0;
      nmiLevel = firstHandoff = resetting8502 = false;
      drive = null;
      nativeCpm = false;
      mfmPromptClock = 0;
      mfmReturn = false;
      z80.pc(0xffed);
      // Start after the Z80 boot stub selects the 8502 and exposes the ROM reset vector.
      mmu.write(0xd501, 0x3f);
      mmu.write(0xd502, 0x7f);
      mmu.write(0xd503, 0x3e);
      mmu.write(0xd504, 0x7e);
      mmu.write(0xd505, 0xb1);
      mmu.write(0xd506, 0x0b);
      palClocks = 0;
      extraCycle = false;
   }

   /** Power up at the first Z80 BIOS instruction. The BIOS installs the 8502 reset trampoline. */
   public void powerOn() {
      resetTo(0);
      mmu.reset();
      z80.reset();
      firstHandoff = true;
   }

   /** Hold the Commodore switch through the Z80 ROM's power-on scan. The BIOS
    * selects C64 mode and the 8502 reads its own reset vector through the PLA. */
   public void bootC64() {
      requireCompatibility();
      powerOn();
      setKey(7, 5, true);
      try {
         do {
            step();
            if(palClocks > 2L * C64VicII.CYCLES_PER_FRAME)
               throw new IllegalStateException("Z80 BIOS did not select C64 mode. Check the C128 KERNAL ROM.");
         } while(!c64Mode() || z80Active());
      } finally {
         setKey(7, 5, false);
      }
   }

   private void requireCompatibility() {
      if(!hasC64Roms())
         throw new IllegalStateException("C64 mode requires BASIC 2.0 and KERNAL ROMs. Select a C64 ROM directory or set C64_ROM_DIR.");
   }

   @Override protected boolean fastSerialInput() { return !c64Mode(); }
   @Override protected boolean fastSerialOutput() { return !c64Mode() && (mmu.read(0xd505) & 8) != 0; }

   @Override public void attachDrive(IecDrive drive) {
      if(this.drive != null) throw new IllegalStateException("CP/M already uses device 8");
      super.attachDrive(drive);
   }

   /** Boot a Commodore CP/M system disk in device 8, including its 8502 boot sector. */
   public void boot(CpmDisk disk) {
      if(!drives().isEmpty()) throw new IllegalStateException("An IEC drive is already attached");
      powerOn();
      drive = new CpmDrive(disk.fork());
   }

   /** Let the Z80 and 8502 firmware boot from physical IEC device 8. This
    * path never creates the accelerated CP/M KERNAL channel adapter. */
   public void bootNative() {
      if(drive8() == null || !drive8().hasDisk())
         throw new IllegalStateException("Native boot requires a disk on IEC device 8");
      // The 1581 boots via the KERNAL's own sector probe. Its disk contains
      // both the DOS autoloader and the CPU bootstrap.
      if(drive8().mountedImage() instanceof D81Image d81) CpmD81Boot.validate(d81, roms);
      byte[] loader = drive8().mountedImage() instanceof MfmImage disk ? CpmMfmBoot.bootstrap(disk, roms) : null;
      powerOn();
      IecStartup.prepareCpm(iecBus(), cia2.portA());
      // On MFM the KERNAL's GCR boot probe returns to the editor. Run the
      // first-stage SYS program there. It fetches sector zero via burst IEC.
      if(loader != null) {
         autostart(loader, null);
         mfmPromptClock = palClocks + C64VicII.CYCLES_PER_FRAME;
      }
      nativeCpm = true;
   }

   /** The May 1987 BIOS asks for a format when it first logs into an MFM
    * disk. The system image has a known layout. Confirm that selection once
    * via the keyboard, including during an unattended --com launch. */
   private void checkMfmPrompt() {
      if(mfmReturn || palClocks > 2500L * C64VicII.CYCLES_PER_FRAME) {
         mfmReturn = false;
         mfmPromptClock = 0;
         return;
      }
      boolean wide = (mmu.read(0xd505) & 0x80) == 0;
      for(String row : screenRows(wide)) {
         if(row.contains("KayPro IV")) {
            mfmReturn = true;
            break;
         }
      }
      mfmPromptClock = palClocks + (mfmReturn ? 6L : 10L) * C64VicII.CYCLES_PER_FRAME;
   }

   public void loadComNative(byte[] program) {
      bootNative();
      startTransient(program, 12_000);
   }

   /** Let the disk BIOS initialize CP/M Plus, then enter a transient in place of
    * the first CCP. The warm boot vector reloads the disk's original CCP on exit. */
   public void loadCom(CpmDisk disk, byte[] program) {
      if(program.length == 0) throw new IllegalArgumentException("Empty CP/M program");
      boot(disk);
      startTransient(program, 1500);
   }

   private void startTransient(byte[] program, int frames) {
      if(program.length == 0) throw new IllegalArgumentException("Empty CP/M program");
      long limit = (long)frames * C64VicII.CYCLES_PER_FRAME;
      while(!z80Active() || z80.pc() != 0x100 || (mmu.read(0xff00) & 64) == 0
            || peekZ80(0) != 0xc3 || peekZ80(5) != 0xc3) {
         if(palClocks >= limit) throw new IllegalStateException("CP/M did not reach the command processor. Check the system disk.");
         step();
      }
      // The jump at $0005 points into the first page of the resident BDOS.
      int stack = (peekZ80(7) << 8) - 2;
      if(program.length > stack - 0x100)
         throw new IllegalArgumentException("COM does not fit below the resident BDOS and stack");
      for(int i = 0; i < program.length; i++) writeMapped(mmu.z80Memory(0x100 + i, true), program[i]);
      z80.sp(stack);
      writeMapped(mmu.z80Memory(stack, true), 0);
      writeMapped(mmu.z80Memory(stack + 1, true), 0);
      // Empty command tail and default FCBs for a launch without arguments.
      for(int i = 0x5c; i < 0x81; i++) {
         int field = (i - 0x5c) & 15;
         int value = i < 0x7c && field >= 1 && field <= 11 ? 32 : 0;
         writeMapped(mmu.z80Memory(i, true), value);
      }
      writeMapped(mmu.z80Memory(0x81, true), 13);
   }

   /** Load a standalone Z80 binary in all-RAM bank one without a disk operating system. */
   public void loadZ80(byte[] program, int address) {
      if(address < 0 || address >= 65536 || program.length == 0 || program.length > 65536 - address)
         throw new IllegalArgumentException("Z80 program must fit in the 64 KiB address space");
      powerOn();
      firstHandoff = false;
      mmu.write(0xff00, 0x7f);
      mmu.write(0xd508, 1);
      mmu.write(0xd507, 0);
      mmu.write(0xd50a, 1);
      mmu.write(0xd509, 1);
      System.arraycopy(program, 0, bank1, address, program.length);
      z80.pc(address);
   }

   public InProcessC128Runtime fork() {
      var copy = new InProcessC128Runtime(roms, chips, false);
      copy.restore(this);
      return copy;
   }

   public void restore(InProcessC128Runtime saved) {
      if(saved == this) return;
      if(mmu.getClass() != saved.mmu.getClass() || vdc.getClass() != saved.vdc.getClass()
            || z80.getClass() != saved.z80.getClass())
         throw new IllegalArgumentException("Checkpoint uses different C128 chips");
      restoreC64Board(saved);
      roms = saved.roms;
      System.arraycopy(saved.bank1, 0, bank1, 0, bank1.length);
      mmu.copyStateFrom(saved.mmu);
      vdc.copyStateFrom(saved.vdc);
      z80.copyStateFrom(saved.z80);
      tStates = saved.tStates;
      firstHandoff = saved.firstHandoff;
      resetting8502 = saved.resetting8502;
      nmiLevel = saved.nmiLevel;
      drive = saved.drive == null ? null : saved.drive.fork();
      nativeCpm = saved.nativeCpm;
      mfmPromptClock = saved.mfmPromptClock;
      mfmReturn = saved.mfmReturn;
      extraKeys = saved.extraKeys;
      capsLock = saved.capsLock;
      palClocks = saved.palClocks;
      extraCycle = saved.extraCycle;
   }

   public void setCapsLock(boolean pressed) { capsLock = pressed; }

   @Override protected int portInputs() {
      return super.portInputs() | (capsLock ? 0 : 0x40);
   }

   public synchronized void setExtraKey(int column, int row, boolean pressed) {
      int bit = 1 << (Objects.checkIndex(column, 3) * 8 + Objects.checkIndex(row, 8));
      extraKeys = pressed ? extraKeys | bit : extraKeys & ~bit;
   }

   @Override protected int extraRows() {
      int rows = 255, selected = vic.peek(0x2f), held = extraKeys;
      if(mfmReturn && (cia1.portA() & 1) == 0) rows &= ~2; // RETURN, column 0 row 1
      for(int column = 0; column < 3; column++)
         if((selected & (1 << column)) == 0) rows &= ~(held >>> (column * 8));
      return rows;
   }

   @Override protected int cpuColorIndex(int address) {
      if(c64Mode()) return super.cpuColorIndex(address);
      return ((processorPort() & 1) << 10) | (address & 1023);
   }

   @Override public int colorRead(int index) {
      if(c64Mode()) return super.colorRead(index);
      return color[((processorPort() & 2) << 9) | (index & 1023)];
   }

   @Override protected int c64RamAddress(int address) { return mmu.ramAddress(address); }
   @Override protected byte[] c64RamBank(int index) { return bank(index); }
   @Override protected int c64VicBank() { return mmu.vicBank(); }

   @Override public int videoRead(int offset) {
      if(c64Mode()) return super.videoRead(offset);
      if((offset & 0x3000) == 0x1000 && (processorPort() & 4) == 0) return roms.chargen(offset);
      int address = ((~cia2.portA() & 3) << 14) | (offset & 0x3fff);
      return bank(mmu.vicBank())[address] & 255;
   }

   @Override protected int busRead(int address, boolean peek) {
      if(c64Mode()) return super.busRead(address, peek);
      var target = mmu.cpu(address, false);
      // BA can hold the 8502 on a CIA interrupt register for several clocks.
      // Acknowledge it only when the CPU accepts the byte. Otherwise a held
      // read can consume serial completion before the KERNAL sees it.
      if(target == C128Mmu.Target.IO && (address & 0xfe0f) == 0xdc0d && vic.baLow()) peek = true;
      if(drive != null && target == C128Mmu.Target.KERNAL && address >= 0xff00
            && address == super.getProgramCounter() && super.atInstructionBoundary()
            && drive.handles(this, address)) return 0x60; // KERNAL service returns via the real 8502 stack.
      return readMapped(target, target == C128Mmu.Target.RAM ? mmu.ramAddress(address) : address, peek);
   }

   private int readMapped(C128Mmu.Mapping map, boolean peek) {
      return readMapped(map.target(), map.address(), peek);
   }

   private int readMapped(C128Mmu.Target target, int address, boolean peek) {
      return switch(target) {
         case RAM -> bank(address >>> 16)[address & 0xffff] & 255;
         case BASIC -> roms.basic(address);
         case KERNAL -> roms.kernal(address);
         case CHARGEN -> roms.chargen(address);
         case MMU -> mmu.read(address);
         case INTERNAL, EXTERNAL -> 255;
         case IO -> readIo(address, peek);
      };
   }

   // The PLA replaces the MMU's I/O select in C64 mode, but the C128 keeps
   // its VIC-IIe extensions and VDC ports in place of the extra SID mirrors.
   @Override protected int readIo(int address, boolean peek) {
      return switch(address >>> 8) {
         case 0xd5, 0xd7 -> 255;
         case 0xd6 -> peek ? vdc.peek(address) : vdc.read(address);
         default -> super.readIo(address, peek);
      };
   }

   @Override protected void writeIo(int address, int value) {
      switch(address >>> 8) {
         case 0xd5, 0xd7 -> { }
         case 0xd6 -> vdc.write(address, value);
         default -> super.writeIo(address, value);
      }
   }

   @Override protected void busWrite(int address, int value) {
      if(c64Mode()) {
         super.busWrite(address, value);
         return;
      }
      var target = mmu.cpu(address, true);
      writeMapped(target, target == C128Mmu.Target.RAM ? mmu.ramAddress(address) : address, value);
   }

   private void writeMapped(C128Mmu.Mapping map, int value) {
      writeMapped(map.target(), map.address(), value);
   }

   private void writeMapped(C128Mmu.Target target, int address, int value) {
      switch(target) {
         case MMU -> {
            if(address == 0xd505 && (value & 0x40) != 0) requireCompatibility();
            mmu.write(address, value);
         }
         case IO -> writeIo(address, value);
         case RAM -> bank(address >>> 16)[address & 0xffff] = (byte)value;
         default -> { }
      }
   }

   private void writeRam(int address, int value) {
      int physical = mmu.ramAddress(address);
      bank(physical >>> 16)[physical & 0xffff] = (byte)value;
   }

   @Override protected void portRamWrite(int address, int data) { writeRam(address, data); }

   @Override public long palClocks() { return palClocks; }

   /** Charge two effective Z80 T states per available PAL clock, retaining odd half cycles.
    * The Z80 executes atomically. Drain its timing debt before releasing the bus on OUT. */
   @Override protected ClockedCpu.Event clockMachine(ClockedCpu processor) {
      if(mfmPromptClock != 0 && palClocks >= mfmPromptClock) checkMfmPrompt();
      if(z80Active() && processor.atInstructionBoundary()) {
         palClocks++;
         vdc.tick();
         boolean bus = super.tickDevices();
         if(nmi() && !nmiLevel) z80.nmi();
         nmiLevel = nmi();
         if(!bus) return ClockedCpu.Event.STALLED;
         if(tStates <= 0) {
            z80.irq(irq());
            tStates += z80.step();
         }
         tStates -= 2;
         if(tStates > 0) return ClockedCpu.Event.RUNNING;
         if(!mmu.z80Selected() && firstHandoff) {
            firstHandoff = false;
            resetting8502 = true;
            processor.beginReset();
            return ClockedCpu.Event.RUNNING;
         }
         return ClockedCpu.Event.INSTRUCTION;
      }
      int pc = super.getProgramCounter();
      var event = super.clockMachine(processor);
      if(event == ClockedCpu.Event.RESET && resetting8502) {
         resetting8502 = false;
         return ClockedCpu.Event.INSTRUCTION;
      }
      if(drive != null && event == ClockedCpu.Event.FETCH && pc >= 0xff00
            && mmu.cpu(pc, false) == C128Mmu.Target.KERNAL && drive.handles(this, pc))
         drive.call(this, pc);
      if(drive != null && event == ClockedCpu.Event.INSTRUCTION && super.getProgramCounter() == 0xc25e
            && mmu.cpu(0xc25e, false) == C128Mmu.Target.KERNAL) drive.start(this);
      return event;
   }

   @Override public boolean servicePendingInterrupts() {
      return !z80Active() && super.servicePendingInterrupts();
   }

   /** One tick per CPU cycle. FAST doubles CPU throughput while peripherals retain PAL time. */
   @Override protected boolean tickDevices() {
      if(extraCycle) {
         extraCycle = false;
         tickDrive(true);
         return true;
      }
      palClocks++;
      extraCycle = (vic.peek(0x30) & 1) != 0;
      vdc.tick();
      return super.tickDevices(extraCycle);
   }

   /** Wait for the stock editor's keyboard loop and submit a command through BASIC 7. */
   @Override public PrgLoader.LoadedPrg autostart(byte[] prg, Integer entry) {
      if(c64Mode()) return super.autostart(prg, entry);
      if(entry != null && (entry < 0 || entry > 0xffff))
         throw new IllegalArgumentException("Invalid SYS address");
      // The C128 probes device 8 for a boot sector. With an empty 1541 the
      // original drive DOS retries the read before the editor can accept RUN.
      int frames = drive8() == null ? 300 : 750;
      long limit = palClocks + (long)frames * C64VicII.CYCLES_PER_FRAME;
      while(z80Active() || getProgramCounter() != 0xc25e || mmu.cpu(0xc25e, false) != C128Mmu.Target.KERNAL) {
         if(palClocks >= limit)
            throw new IllegalStateException("C128 editor did not reach the BASIC input loop within " + frames + " frames");
         step();
      }
      byte[] ram = getMemory();
      var loaded = PrgLoader.loadToMemory(prg, ram);
      boolean basic = entry == null && loaded.startAddress() == 0x1c01;
      if(basic) {
         int end = loaded.endAddress() + 1;
         ram[0x1210] = (byte)end;
         ram[0x1211] = (byte)(end >>> 8);
      }
      String command = basic ? "RUN\r" : "SYS" + (entry == null ? loaded.startAddress() : entry) + "\r";
      for(int i = 0; i < command.length(); i++) ram[0x34a + i] = (byte)command.charAt(i);
      ram[0xd0] = (byte)command.length();
      return loaded;
   }

   /** Text approximation of the VIC default screen or the current VDC text page. */
   public String[] screenRows(boolean columns80) {
      if(!columns80 && c64Mode()) return C64MemoryMap.screenRows(bank(mmu.vicBank()));
      boolean cpm = nativeCpm || drive != null;
      if(!columns80 && !cpm) return C64MemoryMap.screenRows(getMemory());
      int address = columns80 ? vdc.register(12) << 8 | vdc.register(13) : (vic.peek(0x18) & 0xf0) << 6;
      int stride = columns80 ? vdc.register(1) + vdc.register(27) : 40;
      int width = columns80 ? 80 : 40;
      String[] rows = new String[25];
      for(int y = 0; y < rows.length; y++, address += stride) {
         var row = new StringBuilder(width);
         for(int x = 0; x < width; x++) {
            int code = (columns80 ? vdc.peekVram(address + x) : videoRead(address + x)) & 127;
            // CP/M's VIC font places lowercase letters at screen codes 1..26.
            if(cpm && !columns80 && code >= 1 && code <= 26) code += 96;
            char ch = !cpm ? C64MemoryMap.decodePetsciiLowCaps(code) : code >= 32 && code < 127 ? (char)code : 0;
            row.append(ch == 0 ? '.' : ch);
         }
         rows[y] = row.toString();
      }
      return rows;
   }
}
