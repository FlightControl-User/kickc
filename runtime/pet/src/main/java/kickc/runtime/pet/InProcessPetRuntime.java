package kickc.runtime.pet;

import kickc.ic.ClockedCpu;
import kickc.ic.Crtc;
import kickc.ic.Pia;
import kickc.ic.Via;
import kickc.runtime.InProcess6502Runtime;
import kickc.runtime.PrgLoader;

import java.io.IOException;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicIntegerArray;

import static kickc.runtime.pet.PetModel.*;

/** PET motherboard in 6502 mode. Firmware handles the editor, keyboard and KERNAL calls. */
public final class InProcessPetRuntime extends InProcess6502Runtime {
   private final PetModel model;
   private final PetChips chips;
   private final PetRoms roms;
   private final Pia pia1, pia2;
   private final Via via;
   private final Crtc crtc;
   private final PetExpansion expansion;
   private final AtomicIntegerArray keys = new AtomicIntegerArray(10);
   private final int videoMask;
   private PetSpeaker speaker;
   private boolean retrace;
   private int videoClock, framePeriod;
   private long frames;

   public InProcessPetRuntime(PetModel model) throws IOException {
      this(PetRoms.discover(model));
   }

   public InProcessPetRuntime(PetRoms roms) {
      this(roms, PetChips.stock(roms.model()));
   }

   public InProcessPetRuntime(PetRoms roms, PetChips chips) {
      super(chips.cpu(), false);
      if(hasProcessorPort()) throw new IllegalArgumentException("PET requires a CPU without a port at $00/$01");
      enableCycleClock();
      setBreakStopsExecution(false);
      this.roms = roms;
      this.chips = chips;
      model = roms.model();
      videoMask = model == PET8296 ? 4095 : model.columns() == 80 ? 2047 : 1023;
      expansion = switch(model) {
         case PET8096, PET8296, SUPERPET -> new PetExpansion(model);
         default -> null;
      };
      pia1 = chips.pia().create();
      pia2 = chips.pia().create();
      if(pia1 == pia2) throw new IllegalArgumentException("Each PIA socket requires a separate chip");
      via = chips.via().create();
      crtc = model.crtc() ? chips.crtc().create() : null;
      pia1.inputs(this::sense, this::keyboard);
      pia2.inputs(pia2::portB, () -> 255);
      via.inputs(() -> 255, this::status);
      resetFromVector();
   }

   public PetModel model() { return model; }
   public Pia pia1() { return pia1; }
   public Pia pia2() { return pia2; }
   public Via via() { return via; }
   public Crtc crtc() { return crtc; }
   public long frames() { return frames; }

   /** Physical offset in the expansion, or -1 when the base board drives this address. */
   public int expansionOffset(int address) {
      return expansion == null ? -1 : expansion.offset(address & 0xffff);
   }

   public boolean expansionWritable(int address) {
      return expansionOffset(address) >= 0 && !expansion.writeProtected(address & 0xffff);
   }

   /** Host playback stays attached to the live machine across resets and checkpoint restores. */
   PetSpeaker speaker() { return speaker; }
   public void setSpeaker(PetSpeaker speaker) { this.speaker = speaker; }

   @Override public void resetTo(int address) {
      super.resetTo(address);
      pia1.reset();
      pia2.reset();
      via.reset();
      if(expansion != null) expansion.reset();
      if(crtc != null) crtc.reset();
      videoClock = 0;
      framePeriod = crtc == null ? 64 * 260 : 64 * 312;
      frames = 0;
      retrace = false;
   }

   @Override protected boolean hostKernalVisible() { return false; }
   @Override protected boolean irqAsserted() { return irq(); }
   public boolean irq() { return pia1.irq() || pia2.irq() || via.irq(); }
   public ClockedCpu.Event tick() { return clockOneCycle(); }

   /** Finish the current frame and stop at the requested frame boundary. */
   public ExecutionResult runFrames(int count) {
      if(count < 1) throw new IllegalArgumentException("Expected a positive frame count");
      int instructions = 0;
      ExecutionResult result;
      do {
         result = runUntilStopOrCycles(Integer.MAX_VALUE, getCycles() + framePeriod - videoClock);
         instructions = (int)Math.min(Integer.MAX_VALUE, (long)instructions + result.executedInstructions());
      } while(--count > 0 && result.stopReason() == StopReason.CYCLE_BUDGET);
      return new ExecutionResult(result.stopReason(), instructions, result.programCounter(), result.stackPointer(),
            result.cycles(), result.detail(), result.returnedByRts());
   }

   /** The discrete timing chain uses 64 clocks per line. The editor programs later boards. */
   public int cyclesPerFrame() { return framePeriod; }

   @Override protected ClockedCpu.Event clockMachine(ClockedCpu processor) {
      tickDevices();
      return processor.tick(true, true, irq(), false);
   }

   /** Both SuperPET processors drive the same 1 MHz peripheral clock. */
   void tickDevices() {
      pia1.tick();
      pia2.tick();
      via.tick();
      if(speaker != null) speaker.tick(via.cb2());
      if(++videoClock >= framePeriod) {
         frames++;
         videoClock = 0;
         // Latch the new period once per frame. The editor writes the timing registers
         // one at a time, temporarily producing very short intermediate periods.
         if(crtc != null && crtc.clocksPerFrame() > 1) framePeriod = crtc.clocksPerFrame();
      }
      retrace = crtc == null ? videoClock >= 64 * 200 : crtc.vsync(videoClock);
      pia1.setCB1(!retrace);
      pia2.setCA1((via.portB() & 4) != 0);
   }

   /** Keyboard rows are decoded from PIA1 PA0..3. Closed switches pull columns low. */
   public void setKey(int row, int column, boolean pressed) {
      int bit = 1 << Objects.checkIndex(column, 8);
      keys.getAndUpdate(row, value -> pressed ? value | bit : value & ~bit);
   }

   private int keyboard() {
      int row = pia1.portA() & 15;
      return row < 10 ? 255 ^ keys.get(row) : 255;
   }

   private int sense() {
      int pins = pia1.ca2() ? 255 : 0xbf; // IEEE EOI
      return expansion != null && expansion.diagnostic() ? pins & 127 : pins;
   }

   private int status() {
      // IEEE NDAC, NRFD and DAV are read back on VIA PB0, PB6 and PB7.
      return 0x1e | (pia2.ca2() ? 1 : 0) | (retrace ? 0 : 32)
            | ((via.portB() & 2) << 5) | (pia2.cb2() ? 128 : 0);
   }

   public int rasterHeight() {
      return crtc == null || crtc.clocksPerFrame() == 1 ? 8 : crtc.rasterHeight();
   }
   public boolean displayEnabled() { return model != PET2001 || pia1.ca2(); }
   public boolean lowerCase() { return via.ca2(); }
   public int character(int address) { return roms.character(address); }

   public int videoRead(int cell) {
      int start = crtc == null ? 0 : crtc.startAddress() * (model.columns() / 40);
      return getMemory()[0x8000 + ((start + cell) & videoMask)] & 255;
   }

   @Override protected int busRead(int address, boolean peek) {
      if(address < 0x8000) return address < model.ramSize() ? getMemory()[address] & 255 : 255;
      if(expansion != null) {
         int offset = expansion.offset(address);
         if(offset >= 0) return expansion.read(offset);
      }
      if(address < 0x9000) {
         if(address >= 0x8800 && model != PET2001 && model != PET8296) return 255;
         return getMemory()[0x8000 + (address & videoMask)] & 255;
      }
      if((address & 0xff00) != 0xe800) return roms.read(address);
      // The four high bits of the low byte are independent chip selects.
      int data = 255;
      if((address & 0x10) != 0) data &= peek ? pia1.peek(address) : pia1.read(address);
      if((address & 0x20) != 0) data &= peek ? pia2.peek(address) : pia2.read(address);
      if((address & 0x40) != 0) data &= peek ? via.peek(address) : via.read(address);
      if((address & 0x80) != 0 && crtc != null) data &= crtc.read(address);
      return data;
   }

   @Override protected void busWrite(int address, int value) {
      if(address < 0x8000) {
         if(address < model.ramSize()) getMemory()[address] = (byte)value;
         return;
      }
      if(expansion != null && expansion.write(address, value)) return;
      if(address < 0x9000) {
         if(address < 0x8800 || model == PET2001 || model == PET8296)
            getMemory()[0x8000 + (address & videoMask)] = (byte)value;
      } else if((address & 0xff00) == 0xe800) {
         if((address & 0x10) != 0) pia1.write(address, value);
         if((address & 0x20) != 0) pia2.write(address, value);
         if((address & 0x40) != 0) via.write(address, value);
         if((address & 0x80) != 0 && crtc != null) crtc.write(address, value);
      }
   }

   /** Wait for the stock editor's keyboard loop before submitting a command through BASIC. */
   public PrgLoader.LoadedPrg autostart(byte[] prg, Integer entry) {
      if(entry != null && (entry < 0 || entry > 0xffff)) throw new IllegalArgumentException("Invalid SYS address");
      if(prg == null || prg.length < 3) throw new IllegalArgumentException("PRG needs a load address and data");
      int start = (prg[0] & 255) | ((prg[1] & 255) << 8);
      if(prg.length - 2 > model.ramSize() - start)
         throw new IllegalArgumentException("PRG exceeds " + model.id() + " main RAM");
      int wait = switch(model.basicVersion()) {
         case 1 -> 0xe297;
         case 2 -> 0xe29d;
         default -> 0xe0bf;
      };
      long limit = getCycles() + 6_000_000;
      while(!atInstructionBoundary() || getProgramCounter() != wait) {
         if(getCycles() >= limit) throw new IllegalStateException("PET did not reach the BASIC input loop");
         step();
      }
      byte[] ram = getMemory();
      var loaded = PrgLoader.loadToMemory(prg, ram);
      boolean basic = entry == null && (start == 0x401 || start == 0x400 && model == PET2001);
      if(basic) {
         int end = loaded.endAddress() + 1;
         int variables = model == PET2001 ? 0x7c : 0x2a;
         for(int ptr = variables; ptr <= variables + 4; ptr += 2) {
            ram[ptr] = (byte)end;
            ram[ptr + 1] = (byte)(end >>> 8);
         }
      }
      String command = basic ? "RUN\r" : "SYS" + (entry == null ? start : entry) + "\r";
      int buffer = model == PET2001 ? 0x20f : 0x26f;
      for(int i = 0; i < command.length(); i++) ram[buffer + i] = (byte)command.charAt(i);
      ram[model == PET2001 ? 0x20d : 0x9e] = (byte)command.length();
      return loaded;
   }

   public InProcessPetRuntime fork() {
      var copy = new InProcessPetRuntime(roms, chips);
      copy.restore(this);
      return copy;
   }

   public void restore(InProcessPetRuntime saved) {
      if(roms != saved.roms || !chips.equals(saved.chips))
         throw new IllegalArgumentException("Expected a checkpoint with the same PET firmware and chips");
      copyCpuStateFrom(saved);
      pia1.copyStateFrom(saved.pia1);
      pia2.copyStateFrom(saved.pia2);
      via.copyStateFrom(saved.via);
      if(crtc != null) crtc.copyStateFrom(saved.crtc);
      if(expansion != null) expansion.copyStateFrom(saved.expansion);
      for(int i = 0; i < keys.length(); i++) keys.set(i, saved.keys.get(i));
      videoClock = saved.videoClock;
      framePeriod = saved.framePeriod;
      frames = saved.frames;
      retrace = saved.retrace;
   }
}
