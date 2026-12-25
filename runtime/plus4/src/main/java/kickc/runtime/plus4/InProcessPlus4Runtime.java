package kickc.runtime.plus4;

import kickc.ic.ClockedCpu;
import kickc.ic.Ted;
import kickc.runtime.PalMachine;
import kickc.runtime.PrgLoader;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Objects;
import java.util.function.IntConsumer;

/** PAL 264 motherboard. All editor, BASIC and KERNAL code runs on the emulated CPU. */
public final class InProcessPlus4Runtime extends PalMachine {
   private final Plus4Model model;
   private final Plus4Roms roms;
   private final Plus4Chips chips;
   private final Ted ted;
   private final Plus4Keyboard.Inputs inputs = new Plus4Keyboard.Inputs();
   private final int ramMask;
   private int bank, columns, userPort;
   private long clocks;
   private boolean secondCycle;

   public InProcessPlus4Runtime(Plus4Model model) throws IOException {
      this(model, Plus4Roms.discover(model));
   }

   public InProcessPlus4Runtime(Plus4Model model, Plus4Roms roms) {
      this(model, roms, Plus4Chips.pal());
   }

   public InProcessPlus4Runtime(Plus4Model model, Plus4Roms roms, Plus4Chips chips) {
      super(chips.cpu());
      this.model = Objects.requireNonNull(model);
      this.roms = Objects.requireNonNull(roms);
      this.chips = chips;
      ramMask = model.ramSize() - 1;
      ted = chips.ted().create(this::videoRead, value -> inputs.read(columns, value));
      resetFromVector();
   }

   public Plus4Model model() { return model; }
   public Ted ted() { return ted; }
   /** Low four address bits latched by the last write to $FDD0-$FDDF. */
   public int romBank() { return bank; }
   public boolean irq() { return ted.irq(); }
   public ClockedCpu.Event tick() { return clockOneCycle(); }
   public void setKey(int column, int row, boolean pressed) { inputs.setKey(column, row, pressed); }
   public void setJoystick(int port, int pressed) { inputs.setJoystick(port, pressed); }

   @Override public int clockHz() { return Ted.CLOCK_HZ; }
   @Override public int clocksPerFrame() { return Ted.CYCLES_PER_FRAME; }
   @Override public long palClocks() { return clocks; }
   @Override public BufferedImage displayImage() { return ted.image(); }
   @Override public void audio(IntConsumer samples) { ted.audio(samples); }
   @Override protected boolean irqAsserted() { return irq(); }
   @Override protected boolean hostKernalVisible() { return false; }
   @Override protected int portInputs() { return 0xcf; } // Idle IEC and cassette.

   @Override public void resetTo(int address) {
      super.resetTo(address);
      bank = 0;
      columns = userPort = 255;
      clocks = 0;
      secondCycle = false;
      ted.reset();
   }

   /** A single-speed clock contains zero (DMA), one, or two CPU bus transfers. */
   @Override protected ClockedCpu.Event clockMachine(ClockedCpu cpu) {
      int slots = secondCycle ? 1 : ted.cpuCycles();
      secondCycle = slots == 2;
      if(!secondCycle) {
         ted.tick();
         clocks++;
      }
      return cpu.tick(slots != 0, slots != 0, irq(), false);
   }

   public int videoRead(int address, boolean rom) {
      address &= 0xffff;
      if(rom && address >= 0x8000) return roms.read(address, bank, model);
      return getMemory()[address & ramMask] & 255;
   }

   // $FDDx selects the two halves independently. The KERNAL banking routines
   // at $FC00 remain visible in every ROM configuration, but not in RAM mode.
   @Override protected int busRead(int address, boolean peek) {
      if(address >= 0xfd00 && address < 0xff00) {
         return switch(address & 0xfff0) {
            case 0xfd00 -> model == Plus4Model.PLUS4 && (address & 3) == 1 ? 0x10 : 255;
            case 0xfd10 -> model == Plus4Model.PLUS4 ? userPort : 255;
            case 0xfd30 -> columns;
            default -> 255;
         };
      }
      if(address >= 0xff00 && address < 0xff20) return peek ? ted.peek(address) : ted.read(address);
      if(address >= 0x8000 && ted.romEnabled())
         return roms.read(address, (address & 0xff00) == 0xfc00 ? 0 : bank, model);
      return getMemory()[address & ramMask] & 255;
   }

   @Override protected void busWrite(int address, int value) {
      if(address >= 0xfd00 && address < 0xff00) {
         switch(address & 0xfff0) {
            case 0xfd10 -> { if(model == Plus4Model.PLUS4) userPort = value; }
            case 0xfd30 -> columns = value;
            case 0xfdd0 -> bank = address & 15;
         }
      } else if((address >= 0xff00 && address < 0xff20) || address == 0xff3e || address == 0xff3f) {
         ted.write(address, value);
      } else {
         getMemory()[address & ramMask] = (byte)value;
      }
   }

   /** Decode the current 40-column screen, including a relocated screen on a 16K board. */
   public String[] screenRows() {
      int base = ((ted.peek(0x14) & 0xf8) << 8) + 0x400;
      String[] rows = new String[25];
      for(int row = 0; row < rows.length; row++) {
         StringBuilder line = new StringBuilder(40);
         for(int col = 0; col < 40; col++) {
            int code = videoRead(base + row * 40 + col, ted.romEnabled()) & 127;
            line.append(code < 32 ? (char)(code + 64) : code < 64 ? (char)code : '.');
         }
         rows[row] = line.toString();
      }
      return rows;
   }

   /** Wait for the PAL KERNAL's editor loop, then type RUN or SYS via the keyboard buffer. */
   @Override public PrgLoader.LoadedPrg autostart(byte[] prg, Integer entry) {
      if(entry != null && (entry < 0 || entry > 0xffff)) throw new IllegalArgumentException("Invalid SYS address");
      if(prg == null || prg.length < 3) throw new IllegalArgumentException("PRG needs a load address and data");
      int start = (prg[0] & 255) | ((prg[1] & 255) << 8);
      if(prg.length - 2 > model.ramSize() - start)
         throw new IllegalArgumentException("PRG exceeds " + model.displayName() + " RAM");
      long limit = clocks + 300L * Ted.CYCLES_PER_FRAME;
      while(!atInstructionBoundary() || getProgramCounter() != 0xd90a) {
         if(clocks >= limit) throw new IllegalStateException("BASIC did not reach the PAL editor input loop");
         step();
      }
      byte[] ram = getMemory();
      var loaded = PrgLoader.loadToMemory(prg, ram);
      boolean basic = entry == null && start == 0x1001;
      if(basic) {
         int end = loaded.endAddress() + 1;
         for(int ptr = 0x2d; ptr <= 0x31; ptr += 2) {
            ram[ptr] = (byte)end;
            ram[ptr + 1] = (byte)(end >>> 8);
         }
      }
      String command = basic ? "RUN\r" : "SYS" + (entry == null ? start : entry) + "\r";
      for(int i = 0; i < command.length(); i++) ram[0x527 + i] = (byte)command.charAt(i);
      ram[0xef] = (byte)command.length();
      return loaded;
   }

   public InProcessPlus4Runtime fork() {
      var copy = new InProcessPlus4Runtime(model, roms, chips);
      copy.restore(this);
      return copy;
   }

   public void restore(InProcessPlus4Runtime saved) {
      if(model != saved.model || roms != saved.roms || !chips.equals(saved.chips))
         throw new IllegalArgumentException("Checkpoint requires the same model, firmware and chips");
      copyCpuStateFrom(saved);
      ted.copyStateFrom(saved.ted);
      inputs.copyStateFrom(saved.inputs);
      bank = saved.bank;
      columns = saved.columns;
      userPort = saved.userPort;
      clocks = saved.clocks;
      secondCycle = saved.secondCycle;
   }
}
