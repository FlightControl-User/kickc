package kickc.runtime;

import kickc.cpu.CpuOpcode;
import kickc.ic.ClockedCpu;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;
import kickc.ic.ProcessorPort;

import static kickc.ic.CpuEngine.*;

/**
 * Machine host for a pluggable 65xx CPU. RT supplies flat RAM, optional host KERNAL
 * services and checked execution. Machines can override bus and clock behavior.
 */
public class InProcess6502Runtime {
   private RuntimeCpu cpu;
   private CpuEngine engine;
   private ClockedCpu sequencer;
   private String traceOperand;
   private final CpuBus bus = new MachineBus();

   private final byte[] memory;
   private volatile CbmKernal kernal;

   /** Bare CPU tests can still execute RAM at any address until RT services are enabled. */
   public void enableCbmKernal() {
      if(kernal == null) kernal = new CbmKernal();
   }

   boolean hasMemoryMonitor() {
      return memoryMonitor != null;
   }

   void clearTrace() {
      traceLog.clear();
   }

   public boolean isKernalEntry() {
      return kernalEntry() != null;
   }

   /** Keyboard CHRIN suspends at its entry until a complete line is available. */
   public boolean isWaitingForInput() {
      return kernalEntry() == CbmKernal.Entry.CHRIN && kernal.waitingForLine();
   }

   private CbmKernal.Entry kernalEntry() {
      return kernal != null && hostKernalVisible() ? CbmKernal.Entry.at(getProgramCounter()) : null;
   }

   public static String kernalEntryName(int address) {
      var entry = CbmKernal.Entry.at(address);
      return entry == null ? null : entry.name();
   }

   public void enqueueKey(int petscii) {
      if(kernal != null) kernal.enqueue(petscii);
   }

   public void setStopPressed(boolean pressed) {
      if(kernal != null) kernal.setStopPressed(pressed);
   }

   /** Seed an in-memory tape or disk file. PRG contents include the load address. */
   public void mountFile(int device, String filename, byte[] contents) {
      enableCbmKernal();
      kernal.io.mount(device, filename, contents);
   }

   /** Snapshot of the bytes sent to a virtual printer or plotter. */
   public byte[] deviceOutput(int device) {
      if(kernal == null) throw new IllegalStateException("KERNAL services are disabled");
      return kernal.io.output(device);
   }

   /** Restore the host-side part of a paused RT checkpoint after restoring the CPU. */
   public void copyKernalStateFrom(InProcess6502Runtime other) {
      kernal = other.kernal == null ? null : new CbmKernal(other.kernal, cycles - other.cycles);
   }

   // ── Instruction tracing ───────────────────────────────────────────────────

   /**
    * When {@code true} every instruction is traced with post-execution register state,
    * raw instruction bytes and all memory reads and writes.
    * Disabled by default to avoid overhead.  Enable with {@link #setTraceEnabled(boolean)}.
    */
   private boolean traceEnabled = false;
   private RuntimeMemoryMonitor memoryMonitor;
   private int instructionPc;

   /** Attach a fresh policy after reset, loading and host-side input initialization. */
   public void setMemoryMonitor(RuntimeMemoryMonitor monitor) {
      if (monitor != null && getStackPointer() != 0xff)
         throw new IllegalStateException("Start monitoring with an empty stack");
      memoryMonitor = monitor;
   }

   /**
    * Accumulated rich instruction trace lines.
    * Populated only while {@link #traceEnabled} is {@code true}.
    *
    * <p>Format per line:
    * <pre>
    * $PC   HH [HH [HH]]    MNEMONIC operand   | A=xx X=xx Y=xx SP=xx P=$xx[NV-BDIZC] PC=$xxxx +n cyc   | R:$addr=$val … W:$addr=$before->$after …
    * </pre>
    */
   private final java.util.ArrayList<String> traceLog = new java.util.ArrayList<>();

   /**
    * Per-instruction memory-access collector.
    * {@code null} when tracing is inactive (between instructions or when disabled).
    * Each {@code int[4]} entry: {@code [type, addr, before, after]}
    * where {@code type} 0 = READ, 1 = WRITE.
    */
   private java.util.ArrayList<int[]> currentMemAccesses = null;

   /** Cycle counter captured at the start of an instruction — used to compute the delta-cycles column. */
   private long tracePreCycles;

   private long cycles;

   private boolean pendingIrq;
   private boolean pendingNmi;
   private long irqCount, nmiCount;

   /** Hardware interrupts accepted by the CPU since reset. BRK uses the IRQ vector separately. */
   public long irqCount() { return irqCount; }
   public long nmiCount() { return nmiCount; }

   /** Restore execution state without sharing instrumentation or host callbacks. */
   public final void copyCpuStateFrom(InProcess6502Runtime source) {
      System.arraycopy(source.memory, 0, memory, 0, memory.length);
      if(cpu != source.cpu) setCpu(source.cpu);
      engine.copyStateFrom(source.engine);
      instructionPc = source.instructionPc;
      tracePreCycles = source.tracePreCycles;
      traceOperand = source.traceOperand;
      currentMemAccesses = traceEnabled && source.currentMemAccesses != null
            ? new java.util.ArrayList<>(source.currentMemAccesses) : null;
      cycles = source.cycles;
      pendingIrq = source.pendingIrq;
      pendingNmi = source.pendingNmi;
      irqCount = source.irqCount;
      nmiCount = source.nmiCount;
      breakStopsExecution = source.breakStopsExecution;
      copyKernalStateFrom(source);
   }

   /**
    * Compatibility mode for the original smoke tests: if enabled, encountering BRK in {@link #runUntilStop(int)}
    * returns {@link StopReason#BRK} instead of executing the BRK interrupt sequence.
    */
   private boolean breakStopsExecution = true;

   /**
    * Target emulated clock speed in KHz.
    * <ul>
    *   <li>0 (default) — run as fast as possible, no throttling.</li>
    *   <li>1000 — ~1 MHz (real NMOS 6502 / C64 speed).</li>
    *   <li>500 — 0.5 MHz.</li>
    * </ul>
    * Throttling is cycle-exact: the emulator compares elapsed emulated cycles against
    * wall-clock time ({@link System#nanoTime()}) and sleeps or busy-spins as needed to
    * keep the two in sync.
    */
   private int clockSpeedKhz = 0;

   public int getClockSpeedKhz() {
      return clockSpeedKhz;
   }

   /**
    * Sets the emulated clock speed.
    *
    * @param clockSpeedKhz target speed in KHz; 0 disables throttling (run as fast as possible).
    */
   public void setClockSpeedKhz(int clockSpeedKhz) {
      if (clockSpeedKhz < 0)
         throw new IllegalArgumentException("clockSpeedKhz must be >= 0, got " + clockSpeedKhz);
      this.clockSpeedKhz = clockSpeedKhz;
   }

   public InProcess6502Runtime() {
      this(RuntimeCpu.defaultCpu());
   }

   public InProcess6502Runtime(RuntimeCpu cpu) {
      this(cpu, true);
   }

   /** A machine with separate video registers and color RAM can start with blank RAM. */
   protected InProcess6502Runtime(boolean initializeFlatScreen) {
      this(RuntimeCpu.defaultCpu(), initializeFlatScreen);
   }

   protected InProcess6502Runtime(RuntimeCpu cpu, boolean initializeFlatScreen) {
      this.memory = new byte[C64MemoryMap.MEMORY_SIZE];
      setCpu(cpu);
      engine.reset(0);
      if(!initializeFlatScreen) return;
      // Fill the visible cells before loading the PRG so it can also supply screen data.
      java.util.Arrays.fill(memory, C64MemoryMap.SCREEN_RAM_START, C64MemoryMap.SCREEN_RAM_END + 1, (byte)0x20);
      // Border: $D020 = 14 (light blue), Background: $D021 = 6 (blue)
      memory[C64MemoryMap.VIC_BORDER_COLOR & 0xffff]        = 14;
      memory[C64MemoryMap.VIC_BACKGROUND_COLOR_0 & 0xffff]  = 6;
      // Color RAM $D800–$DBE7: 14 (light blue foreground)
      java.util.Arrays.fill(memory, C64MemoryMap.COLOR_RAM_START, C64MemoryMap.COLOR_RAM_END + 1, (byte)14);
   }

   public RuntimeCpu getCpu() {
      return cpu;
   }

   /** Boards with CPU-specific bus signals can inspect their own processor instance. */
   protected final CpuEngine cpuEngine() {
      return engine;
   }

   /** The interactive RT runner selects a CPU immediately before reset. */
   void setCpu(RuntimeCpu cpu) {
      if(sequencer != null) throw new IllegalStateException("Cannot replace a clocked board's CPU");
      engine = java.util.Objects.requireNonNull(cpu.module().create(bus));
      this.cpu = cpu;
   }

   /** Physical RAM, including RAM hidden by banked devices. Used by the PRG loader. */
   public byte[] getMemory() {
      return memory;
   }

   /** Opt in to physical bus cycles for machines with a shared clock. */
   protected final void enableCycleClock() {
      if(!(engine instanceof ClockedCpu clocked))
         throw new IllegalArgumentException("CPU " + cpu + " does not support a cycle clock");
      sequencer = clocked;
   }

   /** The board advances its devices, arbitrates the bus and ticks the processor once. */
   protected ClockedCpu.Event clockMachine(ClockedCpu processor) {
      return processor.tick(true, true, irqAsserted(), false);
   }

   public boolean atInstructionBoundary() {
      return sequencer == null || sequencer.atInstructionBoundary();
   }

   protected final ClockedCpu.Event clockOneCycle() {
      injectRequests();
      cycles++;
      ClockedCpu.Event event = clockMachine(sequencer);
      switch(event) {
         case IRQ -> irqCount++;
         case NMI -> nmiCount++;
         case FETCH -> {
            instructionPc = (getProgramCounter() - 1) & 0xffff;
            if(traceEnabled) {
               tracePreCycles = cycles - 1;
               traceOperand = RuntimeCpu.traceOperand(sequencer.currentOpcode(), instructionPc, this::peek);
               currentMemAccesses = new java.util.ArrayList<>();
            }
         }
         case INSTRUCTION -> {
            if(traceEnabled && currentMemAccesses != null)
               traceLog.add(buildTraceEntry(instructionPc, null, sequencer.currentOpcode(), traceOperand));
            currentMemAccesses = null;
         }
      }
      return event;
   }

   private void injectRequests() {
      if(!sequencer.atInstructionBoundary()) return;
      if(pendingNmi) {
         pendingNmi = false;
         sequencer.requestInterrupt(true);
      } else if(pendingIrq && !getFlag(FLAG_INTERRUPT_DISABLE)) {
         pendingIrq = false;
         sequencer.requestInterrupt(false);
      }
   }

   public final boolean hasProcessorPort() {
      return engine instanceof ProcessorPort;
   }

   /** Flat RT leaves the processor's input pins pulled high. */
   protected int portInputs() {
      return 0xff;
   }

   /** External memory bus, after the processor has claimed any on-chip registers. */
   protected int busRead(int address, boolean peek) {
      return memory[address] & 0xff;
   }

   protected void busWrite(int address, int value) {
      memory[address] = (byte)value;
   }

   private int access(int address, boolean peek) {
      address &= 0xffff;
      if(address < 2 && engine instanceof ProcessorPort port)
         return port.readPort(address, portInputs());
      return busRead(address, peek);
   }

   /** CPU address space. Debuggers and traces must never acknowledge an interrupt. */
   public int peek(int address) {
      return access(address, true);
   }

   public int read(int address) {
      return access(address, false);
   }

   public void write(int address, int value) {
      address &= 0xffff;
      if(address < 2 && engine instanceof ProcessorPort port)
         port.writePort(address, value & 0xff);
      else busWrite(address, value & 0xff);
   }

   protected boolean hostKernalVisible() {
      return true;
   }

   protected boolean irqAsserted() {
      return false;
   }

   /** Advance peripherals and return any additional cycles stolen from the CPU. */
   protected int clock(int cpuCycles) {
      return 0;
   }

   protected final void advance(int cpuCycles) {
      cycles += cpuCycles + clock(cpuCycles);
   }

   protected boolean returnedFromProgram(boolean service) {
      return getStackPointer() == 0xff && (!service || peek(getProgramCounter()) == 0);
   }

   public int getProgramCounter() { return engine.getProgramCounter(); }
   public void setProgramCounter(int value) { engine.setProgramCounter(value); }
   public int getStackPointer() { return engine.getStackPointer(); }
   public void setStackPointer(int value) { engine.setStackPointer(value); }
   public int getAccumulator() { return engine.getAccumulator(); }
   public void setAccumulator(int value) { engine.setAccumulator(value); }
   public int getX() { return engine.getX(); }
   public void setX(int value) { engine.setX(value); }
   public int getY() { return engine.getY(); }
   public void setY(int value) { engine.setY(value); }
   public int getZ() { return engine.getZ(); }
   public void setZ(int value) { engine.setZ(value); }
   public int getStatus() { return engine.getStatus(); }
   public void setStatus(int value) { engine.setStatus(value); }
   public long getCycles() { return cycles; }

   boolean getFlag(int mask) { return engine.getFlag(mask); }
   void setFlag(int mask, boolean enabled) { engine.setFlag(mask, enabled); }
   void setZN(int value) { engine.setZN(value); }

   public boolean isBreakStopsExecution() {
      return breakStopsExecution;
   }

   public void setBreakStopsExecution(boolean breakStopsExecution) {
      this.breakStopsExecution = breakStopsExecution;
   }

   public void requestIrq() {
      this.pendingIrq = true;
   }

   public void requestNmi() {
      this.pendingNmi = true;
   }

   public void clearPendingInterrupts() {
      this.pendingIrq = false;
      this.pendingNmi = false;
   }

   public void resetTo(int startAddress) {
      memoryMonitor = null;
      currentMemAccesses = null;
      engine.reset(startAddress);
      cycles = 0L;
      irqCount = nmiCount = 0;
      if(kernal != null) kernal = new CbmKernal();
      clearPendingInterrupts();
   }

   public void resetFromVector() {
      // Reset all on-chip registers and peripheral inputs before sampling the vector.
      resetTo(0);
      if(sequencer == null) {
         engine.startFromResetVector();
      } else {
         sequencer.beginReset();
         while(clockOneCycle() != ClockedCpu.Event.RESET) {
            // The CPU drives reset reads on the same bus as normal instructions.
         }
      }
   }

   public ExecutionResult runUntilStop(int maxInstructions) {
        int executed = 0;
        final long cyclesAtStart = cycles;
        final long runStartNanos = (clockSpeedKhz > 0) ? System.nanoTime() : 0L;

        while(executed < maxInstructions) {
            ExecutionResult stop = stepUntilStop(executed, Long.MAX_VALUE);
            if(stop != null) return stop;
            executed++;

            // Cycle-exact wall-clock throttling (only when a speed limit is configured)
            if (clockSpeedKhz > 0) {
                throttle(cyclesAtStart, runStartNanos);
            }
        }
        return new ExecutionResult(StopReason.TIMEOUT, executed, getProgramCounter(), getStackPointer(), cycles, "Instruction budget exceeded");
   }

   /**
    * Like {@link #runUntilStop(int)} but also returns early with {@link StopReason#CYCLE_BUDGET}
    * once the accumulated cycle counter reaches {@code absoluteMaxCycles}.
    * On cycle-clocked machines a budget may stop mid-instruction. Only finished instructions are counted.
    * No per-instruction clock throttling is applied; the caller is responsible for pacing.
    *
    * <p>Used by the interactive runner for frame-based execution: execute one frame's worth
    * of cycles, repaint, sleep to fill the frame period, repeat.
    *
    * @param maxInstructions  upper bound on the number of instructions to execute
    * @param absoluteMaxCycles stop (with {@link StopReason#CYCLE_BUDGET}) when
    *                          {@code cycles >= absoluteMaxCycles}
    */
   public ExecutionResult runUntilStopOrCycles(int maxInstructions, long absoluteMaxCycles) {
      int executed = 0;
      while(executed < maxInstructions) {
         if(cycles >= absoluteMaxCycles) {
            return new ExecutionResult(StopReason.CYCLE_BUDGET, executed, getProgramCounter(), getStackPointer(), cycles, null);
         }
         ExecutionResult stop = stepUntilStop(executed, absoluteMaxCycles);
         if(stop != null) return stop;
         executed++;
         // No per-instruction throttle — the caller paces via Thread.sleep between frames.
      }
      return new ExecutionResult(StopReason.TIMEOUT, executed, getProgramCounter(), getStackPointer(), cycles, "Instruction budget exceeded");
   }

   /**
    * Blocks (sleep + busy-spin) until wall-clock time has caught up with the number of
    * emulated cycles elapsed since {@code cyclesAtStart} / {@code runStartNanos}.
    *
    * <p>The expected wall time for {@code n} cycles at {@code clockSpeedKhz} KHz is:
    * <pre>
    *   expectedNanos = n * 1_000_000L / clockSpeedKhz
    * </pre>
    * (= n / (clockSpeedKhz × 1000) seconds, converted to nanoseconds.)
    *
    * <p>Waits of ≥ 1 ms use {@link Thread#sleep} to yield the CPU; shorter waits use a
    * busy-spin on {@link System#nanoTime()} for sub-millisecond accuracy.
    */
   private void throttle(long cyclesAtStart, long runStartNanos) {
      long cyclesSinceStart = cycles - cyclesAtStart;
      // cyclesSinceStart / (clockSpeedKhz * 1_000 Hz) * 1_000_000_000 ns
      // = cyclesSinceStart * 1_000_000L / clockSpeedKhz  (avoids overflow for reasonable values)
      long expectedNanos = cyclesSinceStart * 1_000_000L / clockSpeedKhz;
      long sleepNanos    = expectedNanos - (System.nanoTime() - runStartNanos);

      if (sleepNanos >= 1_000_000L) {
         // Coarse wait: yield the thread via sleep
         try {
            Thread.sleep(sleepNanos / 1_000_000L, (int)(sleepNanos % 1_000_000L));
         } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
         }
      } else if (sleepNanos > 0L) {
         // Fine wait: busy-spin for sub-millisecond precision
         long deadline = System.nanoTime() + sleepNanos;
         //noinspection StatementWithEmptyBody
         while (System.nanoTime() < deadline) { /* spin */ }
      }
   }

   /** Execute one instruction, returning a snapshot only if execution stops. */
   private ExecutionResult stepUntilStop(int executed, long limit) {
      try {
         if(sequencer == null) return stepChecked(executed);
         while(cycles < limit) {
            if(clockOneCycle() == ClockedCpu.Event.INSTRUCTION) return null;
         }
         return new ExecutionResult(StopReason.CYCLE_BUDGET, executed, getProgramCounter(), getStackPointer(), cycles, null);
      } catch(UnsupportedOperationException ex) {
         return new ExecutionResult(StopReason.UNSUPPORTED_OPCODE, executed, getProgramCounter(), getStackPointer(), cycles, ex.getMessage());
      } catch (RuntimeMemoryMonitor.Fault fault) {
         currentMemAccesses = null;
         setProgramCounter(fault.violation().pc());
         return new ExecutionResult(StopReason.MEMORY_VIOLATION, executed, getProgramCounter(), getStackPointer(), cycles, fault.getMessage());
      }
   }

   private ExecutionResult stepChecked(int executed) {
      // Interrupts can redirect execution before the next instruction is fetched.
      servicePendingInterrupts();
      var entry = kernalEntry();
      if(entry == CbmKernal.Entry.CHRIN && kernal.waitingForLine())
         return new ExecutionResult(StopReason.WAITING_FOR_INPUT, executed, getProgramCounter(), getStackPointer(), cycles, "CHRIN waiting for RETURN");
      int opcode = entry == null ? peek(getProgramCounter()) : 0x60;
      if(breakStopsExecution && opcode == 0x00) {
         advance(7);
         setProgramCounter(getProgramCounter() + 1);
         return new ExecutionResult(StopReason.BRK, executed + 1, getProgramCounter(), getStackPointer(), cycles, null);
      }
      executeInstruction(entry);
      // A direct JSR to a service can also occur in a flat PRG without the JSR/BRK stub.
      boolean returning = engine.isReturn(opcode);
      if(returning && returnedFromProgram(entry != null)) {
         return new ExecutionResult(StopReason.BRK, executed + 1, getProgramCounter(), getStackPointer(), cycles, "RTS unwound stack to initial position", true);
      }
      return null;
   }

   public void step() {
      if(sequencer != null) {
         while(clockOneCycle() != ClockedCpu.Event.INSTRUCTION) {
            // Includes DMA waits and any interrupt entry preceding the instruction.
         }
         return;
      }
      servicePendingInterrupts();
      if(isWaitingForInput()) return;
      executeInstruction(kernalEntry());
   }

   private void executeInstruction(CbmKernal.Entry entry) {

       // Read opcode byte directly — bypasses the trace hook so the fetch itself is
       // not recorded as a data-memory access (it is shown as the raw instruction byte instead).
       final int instrPc = getProgramCounter();
       // Execute a service atomically with a synthetic RTS. Use the ordinary
       // stack, cycle, monitor and trace paths without patching guest memory.
       final int opcodeByte = entry == null ? read(instrPc) : 0x60;
       CpuOpcode opcode = decodeOpcode(opcodeByte);
       if(opcode == null) {
          throw new UnsupportedOperationException(String.format("Unsupported opcode $%02X at $%04X", opcodeByte, instrPc));
       }

       // Decode the human-readable operand string BEFORE enabling the memory-access
       // collector — those read8() peek calls are instruction-byte reads, not data reads.
       instructionPc = instrPc;
       String operandStr = traceEnabled ? RuntimeCpu.traceOperand(opcode, instrPc, this::peek) : null;

       // ── Start per-instruction trace (only cycle counter needed for delta) ─
       if(traceEnabled) {
           tracePreCycles = cycles;
           currentMemAccesses = new java.util.ArrayList<>();
       }

       if(entry != null) callKernal(entry);

       // Skip the entire opcode, including 45GS02 prefixes, before fetching operands.
       setProgramCounter(instrPc + opcode.getOpcode().length);
       advance((int) opcode.getCycles());
       engine.execute(opcode);

       // ── Emit trace entry (captures post-execution state) ─────────────────
       if(traceEnabled && currentMemAccesses != null) {
           traceLog.add(buildTraceEntry(instrPc, entry, opcode, operandStr));
           currentMemAccesses = null;
       }
   }

   private void callKernal(CbmKernal.Entry entry) {
      switch(entry) {
         case CLRSCR -> kernal.screen.clear(getAccumulator(), this::write8);
         case CHROUT -> {
            if(kernal.io.hasOutput()) {
               kernal.io.call(entry, this, this::write8);
               return;
            }
            kernal.screen.write(memory, getAccumulator(), this::write8);
            setFlag(FLAG_CARRY, false);
         }
         case PLOT -> {
            if(getFlag(FLAG_CARRY)) {
               setX(kernal.screen.row());
               setY(kernal.screen.column());
            } else {
               kernal.screen.position(getX(), getY());
            }
         }
         case SCREEN -> {
            setX(C64MemoryMap.SCREEN_WIDTH);
            setY(C64MemoryMap.SCREEN_HEIGHT);
         }
         case GETIN, CHRIN -> {
            if(kernal.io.hasInput()) {
               kernal.io.call(entry, this, this::write8);
               return;
            }
            if(kernal.io.screenInput()) setAccumulator(kernal.screen.read(memory));
            else setAccumulator(entry == CbmKernal.Entry.GETIN ? kernal.getin() : kernal.chrin());
            setZN(getAccumulator());
            setFlag(FLAG_CARRY, false);
         }
         case KBHIT -> {
            setAccumulator(kernal.kbhit() ? 1 : 0);
            setZN(getAccumulator());
            setFlag(FLAG_CARRY, false);
         }
         case STOP -> {
            boolean pressed = kernal.stop();
            if(pressed) kernal.io.call(CbmKernal.Entry.CLRCHN, this, this::write8);
            setFlag(FLAG_ZERO, pressed);
         }
         case SETTIM -> kernal.setTime(cycles, getAccumulator() | (getX() << 8) | (getY() << 16));
         case RDTIM -> {
            int time = kernal.readTime(cycles);
            setAccumulator(time & 0xff);
            setX((time >>> 8) & 0xff);
            setY(time >>> 16);
         }
         default -> kernal.io.call(entry, this, this::write8);
      }
   }

   /** Debuggers can stop on the first instruction of a hardware handler. */
   public boolean servicePendingInterrupts() {
      if(sequencer != null) {
         injectRequests();
         if(!sequencer.interruptPending()) return false;
         ClockedCpu.Event event;
         do {
            event = clockOneCycle();
         } while(event != ClockedCpu.Event.IRQ && event != ClockedCpu.Event.NMI);
         return true;
      }
      instructionPc = getProgramCounter();
      if(pendingNmi) {
         pendingNmi = false;
         nmiCount++;
         engine.interrupt(C64MemoryMap.VECTOR_NMI);
      } else if((pendingIrq || irqAsserted()) && !getFlag(FLAG_INTERRUPT_DISABLE)) {
         pendingIrq = false;
         irqCount++;
         engine.interrupt(C64MemoryMap.VECTOR_IRQ_BRK);
      } else return false;
      return true;
   }

   protected CpuOpcode decodeOpcode(int opcodeByte) {
      return cpu.decode(opcodeByte, getProgramCounter(), this::peek);
   }

   protected boolean emulateDummyWrites() {
      return false;
   }

   /** Physical CPU transfer, excluding out-of-band debugger reads and writes. */
   protected void cpuBusAccess(int address, int data, boolean write) {}

   /** Route CPU accesses through the machine's bus, trace and optional memory policy. */
   private final class MachineBus implements CpuBus {
      @Override public int fetch(int address) {
         int value = InProcess6502Runtime.this.read(address & 0xffff);
         cpuBusAccess(address & 0xffff, value, false);
         return value;
      }
      @Override public int read(int address) { return read8(address); }
      @Override public void write(int address, int value) { write8(address, value); }
      @Override public void push(int address, int value, boolean returnByte) {
         write8(address, value, true, returnByte);
      }
      @Override public int pop(int address, boolean returnByte) {
         if(memoryMonitor != null) memoryMonitor.pop(instructionPc, address, returnByte);
         return read8(address);
      }
      @Override public void changingStackPointer() {
         if(memoryMonitor != null) memoryMonitor.changeStackPointer(instructionPc);
      }
      @Override public boolean monitored() { return memoryMonitor != null; }
      @Override public boolean emulateDummyWrites() { return InProcess6502Runtime.this.emulateDummyWrites(); }
      @Override public void advance(int cycles) { InProcess6502Runtime.this.advance(cycles); }
   }

   private int read8(int addr) {
      int value = read(addr & 0xffff);
      cpuBusAccess(addr & 0xffff, value, false);
      if(currentMemAccesses != null) {
         currentMemAccesses.add(new int[]{0, addr & 0xffff, value, -1});  // READ
      }
      return value;
   }

   private void write8(int addr, int value) {
      write8(addr, value, false, false);
   }

   private void write8(int addr, int value, boolean push, boolean returnByte) {
      int effAddr = addr & 0xffff;
      if (memoryMonitor != null)
         memoryMonitor.write(instructionPc, effAddr, peek(effAddr), value & 0xff, push, returnByte);
      if(currentMemAccesses != null) {
         int before = peek(effAddr);
         currentMemAccesses.add(new int[]{1, effAddr, before, value & 0xff});  // WRITE
      }
      write(effAddr, value & 0xff);
      cpuBusAccess(effAddr, value & 0xff, true);
   }

   // ── Public trace API ──────────────────────────────────────────────────────

   /**
    * Enables or disables the rich per-instruction trace.
    * When enabled every call to {@link #step()} records a trace line containing:
    * <ul>
    *   <li>PC, raw instruction bytes (op, op1, op2 as applicable)</li>
    *   <li>Decoded mnemonic + operand string</li>
    *   <li>All registers <em>after</em> execution (A, X, Y, SP, P with named flags, new PC, delta cycles)</li>
    *   <li>Every data-memory read: {@code R:$addr=$value}</li>
    *   <li>Every data-memory write: {@code W:$addr=$before->$after}</li>
    * </ul>
    * Stack reads and writes (push/pop) are included in the memory-access list.
    *
    * <p>Tracing is disabled by default to avoid overhead on large programs.
    *
    * @param enabled {@code true} to start collecting trace lines; {@code false} to stop
    */
   public void setTraceEnabled(boolean enabled) {
       this.traceEnabled = enabled;
   }

   /** Returns {@code true} if instruction tracing is currently enabled. */
   public boolean isTraceEnabled() {
       return traceEnabled;
   }

   /**
    * Returns the rich instruction trace collected so far.
    * The list is empty unless {@link #setTraceEnabled(boolean) tracing has been enabled}.
    *
    * @return unmodifiable view of the trace line list
    */
   public java.util.List<String> getTraceLog() {
       return java.util.Collections.unmodifiableList(traceLog);
   }

   /**
    * @deprecated Use {@link #getTraceLog()} for the full rich trace with memory accesses.
    *             Retained for source-level compatibility only; always returns an empty list
    *             unless {@link #setTraceEnabled} is called.
    */
   @Deprecated
   public java.util.List<String> getInstructionLog() {
       return getTraceLog();
   }

   /**
    * @deprecated Use {@link #getTraceLog()}.
    */
   @Deprecated
   public java.util.List<String> getLog() {
       return getTraceLog();
   }

   // ── Trace formatting ──────────────────────────────────────────────────────

   /**
    * Builds a single trace line for the instruction that just executed.
    *
    * <p>Format (one line):
    * <pre>
    * $1005  9D 00 04  STA $0400,X   | A=45 X=01 Y=00 SP=FF P=$20[nv-bdizc] PC=$1008 +5cyc  | W:$0401=$00->$45
    * </pre>
    * Columns: PC · raw bytes · mnemonic+operand · registers after (A X Y SP P flags) · new PC · delta cycles · memory accesses
    *
    * @param instrPc    program counter at the start of the instruction
     * @param entry      the host service for a synthetic RTS, otherwise null
    * @param opcode     resolved {@link CpuOpcode} descriptor
    * @param operandStr decoded human-readable operand (e.g. {@code "#$48"}, {@code "$0400,X"})
    */
    private String buildTraceEntry(int instrPc, CbmKernal.Entry entry, CpuOpcode opcode, String operandStr) {
       // ── Raw instruction bytes ──────────────────────────────────────────
        int instrLen = entry == null ? opcode.getBytes() : 0;
       StringBuilder rawBytes = new StringBuilder();
       for(int i = 0; i < instrLen; i++) {
           if(i > 0) rawBytes.append(' ');
           rawBytes.append(String.format("%02X", peek(instrPc + i)));
       }

       // ── Decoded instruction text ───────────────────────────────────────
        String instrText = entry != null ? entry.name() + " (RTS)" : opcode.getMnemonic().toUpperCase()
               + (operandStr.isEmpty() ? "" : " " + operandStr);

       // ── Post-execution register state ─────────────────────────────────
       String flagsAfter  = flagsString(getStatus());
       long   cycleDelta  = cycles - tracePreCycles;

       // ── Memory accesses ────────────────────────────────────────────────
       StringBuilder memPart = new StringBuilder();
       if(currentMemAccesses != null && !currentMemAccesses.isEmpty()) {
           for(int[] acc : currentMemAccesses) {
               if(memPart.length() > 0) memPart.append(' ');
               if(acc[0] == 0) {
                   // READ
                   memPart.append(String.format("R:$%04X=$%02X", acc[1], acc[2]));
               } else {
                   // WRITE
                   memPart.append(String.format("W:$%04X=$%02X->$%02X", acc[1], acc[2], acc[3]));
               }
           }
       } else {
           memPart.append("none");
       }

       return String.format(
               "$%04X  %-8s  %-16s"
             + "  |A=%02X X=%02X Y=%02X%s SP=%02X P=$%02X[%s] PC=$%04X +%dcyc"
             + "  |%s",
               instrPc,
               rawBytes.toString(),
               instrText,
               getAccumulator(), getX(), getY(), cpu.instructionSet().hasRegisterZ() ? " Z=%02X".formatted(getZ()) : "",
               getStackPointer(), getStatus(), flagsAfter, getProgramCounter(), cycleDelta,
               memPart.toString());
   }

   /**
    * Renders the 8 status-register flags as a compact 8-character string.
    * <p>Each flag is shown as its uppercase letter when set, lowercase when clear:
    * {@code N V - B D I Z C}  (bit 7 … bit 0).
    * Bit 5 (the "unused" bit) is always 1 on the NMOS 6502 and is shown as {@code -}.
    *
    * @param p status register value (will be masked to 8 bits)
    */
   private String flagsString(int p) {
       char n = ((p & FLAG_NEGATIVE)          != 0) ? 'N' : 'n';
       char v = ((p & FLAG_OVERFLOW)          != 0) ? 'V' : 'v';
       char u = '-'; // bit 5 — "unused", always 1 on NMOS 6502
       char b = ((p & FLAG_BREAK)             != 0) ? 'B' : 'b';
       char d = ((p & FLAG_DECIMAL)           != 0) ? 'D' : 'd';
       char i = ((p & FLAG_INTERRUPT_DISABLE) != 0) ? 'I' : 'i';
       char z = ((p & FLAG_ZERO)              != 0) ? 'Z' : 'z';
       char c = ((p & FLAG_CARRY)             != 0) ? 'C' : 'c';
       return new String(new char[]{n, v, u, b, d, i, z, c});
   }

   public enum StopReason {
      BRK,
      TIMEOUT,
      UNSUPPORTED_OPCODE,
      MEMORY_VIOLATION,
      WAITING_FOR_INPUT,
      /**
       * The per-frame cycle budget was exhausted.
       * Used internally by the interactive runner; never returned to end-user callers.
       */
      CYCLE_BUDGET
   }

   /** BRK historically also denotes a top-level RTS. The flag distinguishes these without parsing the diagnostic. */
   public record ExecutionResult(StopReason stopReason, int executedInstructions, int programCounter, int stackPointer,
                                 long cycles, String detail, boolean returnedByRts) {
      public ExecutionResult(StopReason stopReason, int executedInstructions, int programCounter, int stackPointer,
                             long cycles, String detail) {
         this(stopReason, executedInstructions, programCounter, stackPointer, cycles, detail, false);
      }

      /** True only when RTS returned to the expected entry-stub address with the reset stack restored. */
      public boolean returnedTo(int expectedPc) {
         return stopReason == StopReason.BRK && returnedByRts && programCounter == expectedPc && stackPointer == 0xff;
      }
   }
}

