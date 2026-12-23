package dk.camelot64.kickc.runtime;

import dk.camelot64.cpufamily6502.CpuAddressingMode;
import dk.camelot64.cpufamily6502.CpuOpcode;
import dk.camelot64.cpufamily6502.cpus.Cpu6502Illegal;

/**
 * In-process official NMOS 6502 emulator for compiler/runtime tests.
 * <p>
 * Goals:
 * <ul>
 *   <li>Support the full official 6502 instruction set</li>
 *   <li>Model correct flags, stack behaviour, addressing modes and vectors</li>
 *   <li>Support externally requested IRQ/NMI plus BRK/RTI/SEI/CLI semantics</li>
 *   <li>Preserve the earlier test-friendly default where BRK stops execution unless explicitly disabled</li>
 * </ul>
 * This emulator is intentionally not cycle-accurate.
 */
public class InProcess6502Runtime {

   private record ResolvedAddress(int address, boolean pageCrossed) {
   }

   private record Operand(int value, boolean pageCrossed) {
   }

   static final int FLAG_CARRY = 0x01;
   private static final int FLAG_ZERO = 0x02;
   private static final int FLAG_INTERRUPT_DISABLE = 0x04;
   private static final int FLAG_DECIMAL = 0x08;
   private static final int FLAG_BREAK = 0x10;
   private static final int FLAG_UNUSED = 0x20;
   private static final int FLAG_OVERFLOW = 0x40;
   private static final int FLAG_NEGATIVE = 0x80;

   private static final CpuOpcode[] OPCODES = buildOpcodeTable();

   private final byte[] memory;
   private CbmKernal kernal;

   /** Bare CPU tests can still execute RAM at any address until RT services are enabled. */
   public void enableCbmKernal() {
      if(kernal == null) kernal = new CbmKernal();
   }

   public boolean isKernalEntry() {
      return kernalEntry() != null;
   }

   /** Keyboard CHRIN suspends at its entry until a complete line is available. */
   public boolean isWaitingForInput() {
      return kernalEntry() == CbmKernal.Entry.CHRIN && kernal.waitingForLine();
   }

   private CbmKernal.Entry kernalEntry() {
      return kernal != null && hostKernalVisible() ? CbmKernal.Entry.at(pc) : null;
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
      if (monitor != null && sp != 0xff)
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

   private int pc;
   private int sp;
   private int a;
   private int x;
   private int y;
   private int p;

   private long cycles;

   private boolean pendingIrq;
   private boolean pendingNmi;
   private long irqCount, nmiCount;

   /** Hardware interrupts accepted by the CPU since reset. BRK uses the IRQ vector separately. */
   public long irqCount() { return irqCount; }
   public long nmiCount() { return nmiCount; }

   /** Restore execution state without sharing instrumentation or host callbacks. */
   protected final void copyCpuStateFrom(InProcess6502Runtime source) {
      System.arraycopy(source.memory, 0, memory, 0, memory.length);
      pc = source.pc;
      sp = source.sp;
      a = source.a;
      x = source.x;
      y = source.y;
      p = source.p;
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
      this(true);
   }

   /** A machine with separate video registers and color RAM can start with blank RAM. */
   protected InProcess6502Runtime(boolean initializeFlatScreen) {
      this.memory = new byte[C64MemoryMap.MEMORY_SIZE];
      this.sp = 0xff;
      this.p = FLAG_UNUSED;
      if(!initializeFlatScreen) return;
      // Initialise C64 KERNAL power-on defaults so the screen renders with correct colors
      // Border: $D020 = 14 (light blue), Background: $D021 = 6 (blue)
      memory[C64MemoryMap.VIC_BORDER_COLOR & 0xffff]        = 14;
      memory[C64MemoryMap.VIC_BACKGROUND_COLOR_0 & 0xffff]  = 6;
      // Color RAM $D800–$DBE7: 14 (light blue foreground)
      for(int i = 0; i < C64MemoryMap.COLOR_RAM_SIZE; i++) {
         memory[(C64MemoryMap.COLOR_RAM_START + i) & 0xffff] = 14;
      }
   }

   private static CpuOpcode[] buildOpcodeTable() {
      CpuOpcode[] table = new CpuOpcode[256];
      for(CpuOpcode opcode : Cpu6502Illegal.INSTANCE.getAllOpcodes()) {
         int[] bytes = opcode.getOpcode();
         if(bytes.length == 1) {
            table[bytes[0] & 0xff] = opcode;
         }
      }
      return table;
   }

   /** Physical RAM, including RAM hidden by banked devices. Used by the PRG loader. */
   public byte[] getMemory() {
      return memory;
   }

   /** CPU address space. Debuggers and traces must never acknowledge an interrupt. */
   public int peek(int address) {
      return memory[address & 0xffff] & 0xff;
   }

   public int read(int address) {
      return peek(address);
   }

   public void write(int address, int value) {
      memory[address & 0xffff] = (byte)value;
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
      return sp == 0xff && (!service || peek(pc) == 0);
   }

   public int getProgramCounter() {
      return pc & 0xffff;
   }

   public int getStackPointer() {
      return sp & 0xff;
   }

   public int getAccumulator() {
      return a & 0xff;
   }

   public int getX() {
      return x & 0xff;
   }

   public int getY() {
      return y & 0xff;
   }

   public int getStatus() {
      return normalizeStatus(p);
   }

   public long getCycles() {
      return cycles;
   }

    public void setProgramCounter(int programCounter) {
      this.pc = programCounter & 0xffff;
   }

   public void setStackPointer(int stackPointer) {
      this.sp = stackPointer & 0xff;
   }

   public void setAccumulator(int accumulator) {
      this.a = accumulator & 0xff;
   }

   public void setX(int x) {
      this.x = x & 0xff;
   }

   public void setY(int y) {
      this.y = y & 0xff;
   }

   public void setStatus(int status) {
      this.p = normalizeStatus(status);
   }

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
      pc = startAddress & 0xffff;
      sp = 0xff;
      a = 0;
      x = 0;
      y = 0;
      p = FLAG_UNUSED;
      cycles = 0L;
      irqCount = nmiCount = 0;
      if(kernal != null) kernal = new CbmKernal();
      clearPendingInterrupts();
   }

   public void resetFromVector() {
      resetTo(read16(C64MemoryMap.VECTOR_RESET));
   }

   public ExecutionResult runUntilStop(int maxInstructions) {
        int executed = 0;
        final long cyclesAtStart = cycles;
        final long runStartNanos = (clockSpeedKhz > 0) ? System.nanoTime() : 0L;

        while(executed < maxInstructions) {
            ExecutionResult stop = stepUntilStop(executed);
            if(stop != null) return stop;
            executed++;

            // Cycle-exact wall-clock throttling (only when a speed limit is configured)
            if (clockSpeedKhz > 0) {
                throttle(cyclesAtStart, runStartNanos);
            }
        }
        return new ExecutionResult(StopReason.TIMEOUT, executed, pc, sp, cycles, "Instruction budget exceeded");
   }

   /**
    * Like {@link #runUntilStop(int)} but also returns early with {@link StopReason#CYCLE_BUDGET}
    * once the accumulated cycle counter reaches {@code absoluteMaxCycles}.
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
            return new ExecutionResult(StopReason.CYCLE_BUDGET, executed, pc, sp, cycles, null);
         }
         ExecutionResult stop = stepUntilStop(executed);
         if(stop != null) return stop;
         executed++;
         // No per-instruction throttle — the caller paces via Thread.sleep between frames.
      }
      return new ExecutionResult(StopReason.TIMEOUT, executed, pc, sp, cycles, "Instruction budget exceeded");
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
   private ExecutionResult stepUntilStop(int executed) {
      try {
         return stepChecked(executed);
      } catch (RuntimeMemoryMonitor.Fault fault) {
         currentMemAccesses = null;
         pc = fault.violation().pc();
         return new ExecutionResult(StopReason.MEMORY_VIOLATION, executed, pc, sp, cycles, fault.getMessage());
      }
   }

   private ExecutionResult stepChecked(int executed) {
      // Interrupts can redirect execution before the next instruction is fetched.
      servicePendingInterrupts();
      var entry = kernalEntry();
      if(entry == CbmKernal.Entry.CHRIN && kernal.waitingForLine())
         return new ExecutionResult(StopReason.WAITING_FOR_INPUT, executed, pc, sp, cycles, "CHRIN waiting for RETURN");
      int opcode = entry == null ? peek(pc) : 0x60;
      if(breakStopsExecution && opcode == 0x00) {
         advance(7);
         pc = (pc + 1) & 0xffff;
         return new ExecutionResult(StopReason.BRK, executed + 1, pc, sp, cycles, null);
      }
      try {
         executeInstruction(entry);
      } catch(UnsupportedOperationException e) {
         return new ExecutionResult(StopReason.UNSUPPORTED_OPCODE, executed, pc, sp, cycles, e.getMessage());
      }
      // A direct JSR to a service can also occur in a flat PRG without the JSR/BRK stub.
      if(opcode == 0x60 && returnedFromProgram(entry != null)) {
         return new ExecutionResult(StopReason.BRK, executed + 1, pc, sp, cycles, "RTS unwound stack to initial position", true);
      }
      return null;
   }

   public void step() {
      servicePendingInterrupts();
      if(isWaitingForInput()) return;
      executeInstruction(kernalEntry());
   }

   private void executeInstruction(CbmKernal.Entry entry) {

       // Read opcode byte directly — bypasses the trace hook so the fetch itself is
       // not recorded as a data-memory access (it is shown as the raw instruction byte instead).
       final int instrPc   = pc & 0xffff;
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
       String operandStr = traceEnabled ? decodeOperandString(opcode, instrPc) : null;

       // ── Start per-instruction trace (only cycle counter needed for delta) ─
       if(traceEnabled) {
           tracePreCycles = cycles;
           currentMemAccesses = new java.util.ArrayList<>();
       }

       if(entry != null) callKernal(entry);

       // Advance PC past the opcode byte; operand bytes consumed by fetch8() inside executeOpcode().
       pc = (pc + 1) & 0xffff;
       advance(baseCycles(opcode));

       executeOpcode(opcode);

       // ── Emit trace entry (captures post-execution state) ─────────────────
       if(traceEnabled && currentMemAccesses != null) {
           traceLog.add(buildTraceEntry(instrPc, entry, opcode, operandStr));
           currentMemAccesses = null;
       }
   }

   private void callKernal(CbmKernal.Entry entry) {
      switch(entry) {
         case CLRSCR -> kernal.screen.clear(a, this::write8);
         case CHROUT -> {
            if(kernal.io.hasOutput()) {
               kernal.io.call(entry, this, this::write8);
               return;
            }
            kernal.screen.write(memory, a, this::write8);
            setFlag(FLAG_CARRY, false);
         }
         case PLOT -> {
            if(getFlag(FLAG_CARRY)) {
               x = kernal.screen.row();
               y = kernal.screen.column();
            } else {
               kernal.screen.position(x, y);
            }
         }
         case SCREEN -> {
            x = C64MemoryMap.SCREEN_WIDTH;
            y = C64MemoryMap.SCREEN_HEIGHT;
         }
         case GETIN, CHRIN -> {
            if(kernal.io.hasInput()) {
               kernal.io.call(entry, this, this::write8);
               return;
            }
            if(kernal.io.screenInput()) a = kernal.screen.read(memory);
            else a = entry == CbmKernal.Entry.GETIN ? kernal.getin() : kernal.chrin();
            setZN(a);
            setFlag(FLAG_CARRY, false);
         }
         case KBHIT -> {
            a = kernal.kbhit() ? 1 : 0;
            setZN(a);
            setFlag(FLAG_CARRY, false);
         }
         case STOP -> {
            boolean pressed = kernal.stop();
            if(pressed) kernal.io.call(CbmKernal.Entry.CLRCHN, this, this::write8);
            setFlag(FLAG_ZERO, pressed);
         }
         case SETTIM -> kernal.setTime(cycles, a | (x << 8) | (y << 16));
         case RDTIM -> {
            int time = kernal.readTime(cycles);
            a = time & 0xff;
            x = (time >>> 8) & 0xff;
            y = time >>> 16;
         }
         default -> kernal.io.call(entry, this, this::write8);
      }
   }

    /**
     * Decode operand string for logging, similar to KickAssembler.
     */
    private String decodeOperandString(CpuOpcode opcode, int pc) {
        CpuAddressingMode mode = opcode.getAddressingMode();
        int operandStart = (pc + 1) & 0xffff;
        try {
            if(CpuAddressingMode.IMM.equals(mode)) {
                int value = peek(operandStart);
                return String.format("#$%02X", value);
            } else if(CpuAddressingMode.ABS.equals(mode) || CpuAddressingMode.IND.equals(mode)) {
                int lo = peek(operandStart);
                int hi = peek((operandStart + 1) & 0xffff);
                int addr = lo | (hi << 8);
                return String.format("$%04X", addr);
            } else if(CpuAddressingMode.ZP.equals(mode)) {
                int value = peek(operandStart);
                return String.format("$%02X", value);
            } else if(CpuAddressingMode.ABX.equals(mode)) {
                int lo = peek(operandStart);
                int hi = peek((operandStart + 1) & 0xffff);
                int addr = lo | (hi << 8);
                return String.format("$%04X,X", addr);
            } else if(CpuAddressingMode.ABY.equals(mode)) {
                int lo = peek(operandStart);
                int hi = peek((operandStart + 1) & 0xffff);
                int addr = lo | (hi << 8);
                return String.format("$%04X,Y", addr);
            } else if(CpuAddressingMode.ZPX.equals(mode)) {
                int value = peek(operandStart);
                return String.format("$%02X,X", value);
            } else if(CpuAddressingMode.ZPY.equals(mode)) {
                int value = peek(operandStart);
                return String.format("$%02X,Y", value);
            } else if(CpuAddressingMode.IZX.equals(mode)) {
                int value = peek(operandStart);
                return String.format("($%02X,X)", value);
            } else if(CpuAddressingMode.IZY.equals(mode)) {
                int value = peek(operandStart);
                return String.format("($%02X),Y", value);
            } else if(CpuAddressingMode.NON.equals(mode)) {
                return "";
            } else if(CpuAddressingMode.REL.equals(mode)) {
                int offset = (byte) peek(operandStart);
                int target = (pc + 2 + offset) & 0xffff;   // pc here is still at the opcode byte
                return String.format("$%04X", target);
            }
        } catch(Exception e) {
            return "?";
        }
        return "";
    }

   /** Debuggers can stop on the first instruction of a hardware handler. */
   public boolean servicePendingInterrupts() {
      instructionPc = pc & 0xffff;
      if(pendingNmi) {
         pendingNmi = false;
         nmiCount++;
         serviceInterrupt(C64MemoryMap.VECTOR_NMI, false, true);
      } else if((pendingIrq || irqAsserted()) && !getFlag(FLAG_INTERRUPT_DISABLE)) {
         pendingIrq = false;
         irqCount++;
         serviceInterrupt(C64MemoryMap.VECTOR_IRQ_BRK, false, true);
      } else return false;
      return true;
   }

   protected CpuOpcode decodeOpcode(int opcodeByte) {
      return OPCODES[opcodeByte & 0xff];
   }

   private void executeOpcode(CpuOpcode opcode) {
      String mnemonic = opcode.getMnemonic();
      CpuAddressingMode mode = opcode.getAddressingMode();

      switch(mnemonic) {
         case "adc":
            adc(readOperandValue(mode, mnemonic));
            return;
         case "and":
            a = a & readOperandValue(mode, mnemonic);
            setZN(a);
            return;
         case "asl":
            shiftLeft(mode);
            return;
         case "bcc":
            branch(!getFlag(FLAG_CARRY));
            return;
         case "bcs":
            branch(getFlag(FLAG_CARRY));
            return;
         case "beq":
            branch(getFlag(FLAG_ZERO));
            return;
         case "bit": {
            int value = readOperandValue(mode, mnemonic);
            setFlag(FLAG_ZERO, ((a & value) & 0xff) == 0);
            setFlag(FLAG_OVERFLOW, (value & 0x40) != 0);
            setFlag(FLAG_NEGATIVE, (value & 0x80) != 0);
            return;
         }
         case "bmi":
            branch(getFlag(FLAG_NEGATIVE));
            return;
         case "bne":
            branch(!getFlag(FLAG_ZERO));
            return;
         case "bpl":
            branch(!getFlag(FLAG_NEGATIVE));
            return;
         case "brk":
            pc = (pc + 1) & 0xffff;
            serviceInterrupt(C64MemoryMap.VECTOR_IRQ_BRK, true, false);
            return;
         case "bvc":
            branch(!getFlag(FLAG_OVERFLOW));
            return;
         case "bvs":
            branch(getFlag(FLAG_OVERFLOW));
            return;
         case "clc":
            setFlag(FLAG_CARRY, false);
            return;
         case "cld":
            setFlag(FLAG_DECIMAL, false);
            return;
         case "cli":
            setFlag(FLAG_INTERRUPT_DISABLE, false);
            return;
         case "clv":
            setFlag(FLAG_OVERFLOW, false);
            return;
         case "cmp":
            compare(a, readOperandValue(mode, mnemonic));
            return;
         case "cpx":
            compare(x, readOperandValue(mode, mnemonic));
            return;
         case "cpy":
            compare(y, readOperandValue(mode, mnemonic));
            return;
         case "dec":
            decrement(mode);
            return;
         case "dex":
            x = (x - 1) & 0xff;
            setZN(x);
            return;
         case "dey":
            y = (y - 1) & 0xff;
            setZN(y);
            return;
         case "eor":
            a = a ^ readOperandValue(mode, mnemonic);
            setZN(a);
            return;
         case "inc":
            increment(mode);
            return;
         case "inx":
            x = (x + 1) & 0xff;
            setZN(x);
            return;
         case "iny":
            y = (y + 1) & 0xff;
            setZN(y);
            return;
         case "jmp":
            if(CpuAddressingMode.IND.equals(mode)) {
               pc = read16JmpIndirectBug(fetch16());
            } else {
               pc = fetch16();
            }
            return;
         case "jsr": {
            int target = fetch16();
            push16((pc - 1) & 0xffff);
            pc = target;
            return;
         }
         case "lda":
            a = readOperandValue(mode, mnemonic);
            setZN(a);
            return;
         case "ldx":
            x = readOperandValue(mode, mnemonic);
            setZN(x);
            return;
         case "ldy":
            y = readOperandValue(mode, mnemonic);
            setZN(y);
            return;
         case "lsr":
            shiftRight(mode);
            return;
         case "nop":
            if(mode != CpuAddressingMode.NON) readOperandValue(mode, mnemonic);
            return;
         case "ora":
            a = a | readOperandValue(mode, mnemonic);
            setZN(a);
            return;
         case "pha":
            push8(a);
            return;
         case "php":
            push8(normalizeStatus(p) | FLAG_BREAK);
            return;
         case "pla":
            a = pop8();
            setZN(a);
            return;
         case "plp":
            p = statusFromStack(pop8());
            return;
         case "rol":
            rotateLeft(mode);
            return;
         case "ror":
            rotateRight(mode);
            return;
         case "rti":
            p = statusFromStack(pop8());
            pc = pop16();
            return;
         case "rts":
            pc = (pop16() + 1) & 0xffff;
            return;
         case "sbc":
            sbc(readOperandValue(mode, mnemonic));
            return;
         case "sec":
            setFlag(FLAG_CARRY, true);
            return;
         case "sed":
            setFlag(FLAG_DECIMAL, true);
            return;
         case "sei":
            setFlag(FLAG_INTERRUPT_DISABLE, true);
            return;
         case "sta":
            write8(resolveWriteAddress(mode), a);
            return;
         case "stx":
            write8(resolveWriteAddress(mode), x);
            return;
         case "sty":
            write8(resolveWriteAddress(mode), y);
            return;
         case "tax":
            x = a & 0xff;
            setZN(x);
            return;
         case "tay":
            y = a & 0xff;
            setZN(y);
            return;
         case "tsx":
            x = sp & 0xff;
            setZN(x);
            return;
         case "txa":
            a = x & 0xff;
            setZN(a);
            return;
         case "tya":
            a = y & 0xff;
            setZN(a);
            return;
         case "txs":
            if (memoryMonitor != null) memoryMonitor.changeStackPointer(instructionPc);
            sp = x & 0xff;
            return;

         // ── Undocumented / illegal NMOS 6502 opcodes ─────────────────────

         // axs / SBX: X = (A & X) - imm  (like CMP but result in X)
         case "axs": {
            int imm = readOperandValue(mode, mnemonic);
            int ax  = a & x;
            int res = ax - imm;
            setFlag(FLAG_CARRY, ax >= imm);
            x = res & 0xff;
            setZN(x);
            return;
         }
         // lax: load A and X from memory
         case "lax": {
            int val = readOperandValue(mode, mnemonic);
            a = val; x = val;
            setZN(a);
            return;
         }
         // sax: store A AND X
         case "sax":
            write8(resolveWriteAddress(mode), a & x);
            return;
         // dcp: DEC then CMP
         case "dcp": {
            int addr = resolveWriteAddress(mode);
            int val  = (readForModify(addr) - 1) & 0xff;
            write8(addr, val);
            compare(a, val);
            return;
         }
         // isc: INC then SBC
         case "isc": {
            int addr = resolveWriteAddress(mode);
            int val  = (readForModify(addr) + 1) & 0xff;
            write8(addr, val);
            sbc(val);
            return;
         }
         // slo: ASL then ORA
         case "slo": {
            int addr = resolveWriteAddress(mode);
            int val  = readForModify(addr);
            setFlag(FLAG_CARRY, (val & 0x80) != 0);
            val = (val << 1) & 0xff;
            write8(addr, val);
            a = (a | val) & 0xff;
            setZN(a);
            return;
         }
         // rla: ROL then AND
         case "rla": {
            int addr    = resolveWriteAddress(mode);
            int val     = readForModify(addr);
            int newCarry = (val >> 7) & 1;
            val = ((val << 1) | (getFlag(FLAG_CARRY) ? 1 : 0)) & 0xff;
            setFlag(FLAG_CARRY, newCarry != 0);
            write8(addr, val);
            a = (a & val) & 0xff;
            setZN(a);
            return;
         }
         // sre: LSR then EOR
         case "sre": {
            int addr = resolveWriteAddress(mode);
            int val  = readForModify(addr);
            setFlag(FLAG_CARRY, (val & 0x01) != 0);
            val = (val >> 1) & 0xff;
            write8(addr, val);
            a = (a ^ val) & 0xff;
            setZN(a);
            return;
         }
         // rra: ROR then ADC
         case "rra": {
            int addr     = resolveWriteAddress(mode);
            int val      = readForModify(addr);
            int newCarry = val & 1;
            val = ((val >> 1) | (getFlag(FLAG_CARRY) ? 0x80 : 0)) & 0xff;
            setFlag(FLAG_CARRY, newCarry != 0);
            write8(addr, val);
            adc(val);
            return;
         }
         // anc / anc2: AND then copy N to C
         case "anc": case "anc2":
            a = (a & readOperandValue(mode, mnemonic)) & 0xff;
            setZN(a);
            setFlag(FLAG_CARRY, getFlag(FLAG_NEGATIVE));
            return;
         // alr: AND then LSR A
         case "alr":
            a = (a & readOperandValue(mode, mnemonic)) & 0xff;
            setFlag(FLAG_CARRY, (a & 0x01) != 0);
            a = (a >> 1) & 0xff;
            setZN(a);
            return;
         // arr: AND then ROR A (with complex V/C flags)
         case "arr": {
            a = (a & readOperandValue(mode, mnemonic)) & 0xff;
            int oldCarry = getFlag(FLAG_CARRY) ? 1 : 0;
            a = ((a >> 1) | (oldCarry << 7)) & 0xff;
            setZN(a);
            setFlag(FLAG_CARRY,    (a & 0x40) != 0);
            setFlag(FLAG_OVERFLOW, ((a & 0x40) ^ ((a & 0x20) << 1)) != 0);
            return;
         }
         // xaa: unstable, approximate as TXA then AND
         case "xaa":
            a = (x & readOperandValue(mode, mnemonic)) & 0xff;
            setZN(a);
            return;
         // las: SP = A = X = mem AND SP
         case "las": {
            if (memoryMonitor != null) memoryMonitor.changeStackPointer(instructionPc);
            int val = readOperandValue(mode, mnemonic) & sp;
            sp = val; a = val; x = val;
            setZN(a);
            return;
         }
         // Unstable NMOS stores. Approximate the high-byte mask on page crossings.
         case "tas": case "shy": case "shx": case "ahx": {
            if (memoryMonitor != null) throw new UnsupportedOperationException("Unmodeled store " + mnemonic);
            ResolvedAddress dest = resolveAddress(mode);
            int address = dest.address();
            int mask = (address >>> 8) + (dest.pageCrossed() ? 0 : 1);
            if(mnemonic.equals("tas")) sp = a & x;
            int value = mask & switch(mnemonic) {
               case "shy" -> y;
               case "shx" -> x;
               default -> a & x;
            };
            if(dest.pageCrossed()) address = (value << 8) | (address & 255);
            write8(address, value);
            return;
         }

         default:
            throw new UnsupportedOperationException("Unsupported mnemonic " + mnemonic + " in 6502 runtime");
      }
   }

   private Operand readOperand(CpuAddressingMode mode, String mnemonic) {
      if(CpuAddressingMode.IMM.equals(mode)) {
         return new Operand(fetch8(), false);
      }
      ResolvedAddress resolvedAddress = resolveAddress(mode);
      if(resolvedAddress.pageCrossed() && hasReadPageCrossPenalty(mnemonic, mode)) {
         advance(1);
      }
      return new Operand(read8(resolvedAddress.address()), resolvedAddress.pageCrossed());
   }

   private int readOperandValue(CpuAddressingMode mode, String mnemonic) {
      return readOperand(mode, mnemonic).value();
   }

   private int resolveWriteAddress(CpuAddressingMode mode) {
      return resolveAddress(mode).address();
   }

   private ResolvedAddress resolveAddress(CpuAddressingMode mode) {
      if(CpuAddressingMode.ZP.equals(mode)) {
         return new ResolvedAddress(fetch8(), false);
      }
      if(CpuAddressingMode.ZPX.equals(mode)) {
         return new ResolvedAddress((fetch8() + x) & 0xff, false);
      }
      if(CpuAddressingMode.ZPY.equals(mode)) {
         return new ResolvedAddress((fetch8() + y) & 0xff, false);
      }
      if(CpuAddressingMode.ABS.equals(mode)) {
         return new ResolvedAddress(fetch16(), false);
      }
      if(CpuAddressingMode.ABX.equals(mode)) {
         int base = fetch16();
         int address = (base + x) & 0xffff;
         return new ResolvedAddress(address, pageCrossed(base, address));
      }
      if(CpuAddressingMode.ABY.equals(mode)) {
         int base = fetch16();
         int address = (base + y) & 0xffff;
         return new ResolvedAddress(address, pageCrossed(base, address));
      }
      if(CpuAddressingMode.IZX.equals(mode)) {
         int zp = (fetch8() + x) & 0xff;
         return new ResolvedAddress(read16Zp(zp), false);
      }
      if(CpuAddressingMode.IZY.equals(mode)) {
         int zp = fetch8();
         int base = read16Zp(zp);
         int address = (base + y) & 0xffff;
         return new ResolvedAddress(address, pageCrossed(base, address));
      }
      throw new IllegalArgumentException("Addressing mode not supported for operand address resolution: " + mode.getName());
   }

   private void branch(boolean condition) {
      int offset = (byte) fetch8();
      if(condition) {
         int oldPc = pc;
         pc = (pc + offset) & 0xffff;
         advance(1);
         if(pageCrossed(oldPc, pc)) {
            advance(1);
         }
      }
   }

   // NMOS read-modify-write instructions put the original byte on the bus first.
   // In particular ASL $D019 depends on this write to acknowledge a raster IRQ.
   private int readForModify(int address) {
      int value = read8(address);
      if(emulateDummyWrites()) write8(address, value);
      return value;
   }

   protected boolean emulateDummyWrites() {
      return false;
   }

   private void shiftLeft(CpuAddressingMode mode) {
      if(CpuAddressingMode.NON.equals(mode)) {
         setFlag(FLAG_CARRY, (a & 0x80) != 0);
         a = (a << 1) & 0xff;
         setZN(a);
      } else {
         int address = resolveWriteAddress(mode);
         int value = readForModify(address);
         setFlag(FLAG_CARRY, (value & 0x80) != 0);
         value = (value << 1) & 0xff;
         write8(address, value);
         setZN(value);
      }
   }

   private void shiftRight(CpuAddressingMode mode) {
      if(CpuAddressingMode.NON.equals(mode)) {
         setFlag(FLAG_CARRY, (a & 0x01) != 0);
         a = (a >> 1) & 0xff;
         setZN(a);
      } else {
         int address = resolveWriteAddress(mode);
         int value = readForModify(address);
         setFlag(FLAG_CARRY, (value & 0x01) != 0);
         value = (value >> 1) & 0xff;
         write8(address, value);
         setZN(value);
      }
   }

   private void rotateLeft(CpuAddressingMode mode) {
      int carryIn = getFlag(FLAG_CARRY) ? 1 : 0;
      if(CpuAddressingMode.NON.equals(mode)) {
         int value = a;
         setFlag(FLAG_CARRY, (value & 0x80) != 0);
         a = ((value << 1) | carryIn) & 0xff;
         setZN(a);
      } else {
         int address = resolveWriteAddress(mode);
         int value = readForModify(address);
         setFlag(FLAG_CARRY, (value & 0x80) != 0);
         value = ((value << 1) | carryIn) & 0xff;
         write8(address, value);
         setZN(value);
      }
   }

   private void rotateRight(CpuAddressingMode mode) {
      int carryIn = getFlag(FLAG_CARRY) ? 0x80 : 0x00;
      if(CpuAddressingMode.NON.equals(mode)) {
         int value = a;
         setFlag(FLAG_CARRY, (value & 0x01) != 0);
         a = ((value >> 1) | carryIn) & 0xff;
         setZN(a);
      } else {
         int address = resolveWriteAddress(mode);
         int value = readForModify(address);
         setFlag(FLAG_CARRY, (value & 0x01) != 0);
         value = ((value >> 1) | carryIn) & 0xff;
         write8(address, value);
         setZN(value);
      }
   }

   private void increment(CpuAddressingMode mode) {
      int address = resolveWriteAddress(mode);
      int value = (readForModify(address) + 1) & 0xff;
      write8(address, value);
      setZN(value);
   }

   private void decrement(CpuAddressingMode mode) {
      int address = resolveWriteAddress(mode);
      int value = (readForModify(address) - 1) & 0xff;
      write8(address, value);
      setZN(value);
   }

   private void compare(int registerValue, int value) {
      int diff = (registerValue - value) & 0x1ff;
      setFlag(FLAG_CARRY, (registerValue & 0xff) >= (value & 0xff));
      setFlag(FLAG_ZERO, ((registerValue - value) & 0xff) == 0);
      setFlag(FLAG_NEGATIVE, (diff & 0x80) != 0);
   }

   private void adc(int value) {
      int carryIn = getFlag(FLAG_CARRY) ? 1 : 0;
      int sum = a + value + carryIn;
      setFlag(FLAG_OVERFLOW, (~(a ^ value) & (a ^ sum) & 0x80) != 0);

      if(getFlag(FLAG_DECIMAL)) {
         int low = (a & 0x0f) + (value & 0x0f) + carryIn;
         int high = (a & 0xf0) + (value & 0xf0);
         if(low > 0x09) {
            low += 0x06;
            high += 0x10;
         }
         if((high & 0x1f0) > 0x90) {
            high += 0x60;
         }
         setFlag(FLAG_CARRY, high > 0xff);
         a = (low & 0x0f) | (high & 0xf0);
      } else {
         setFlag(FLAG_CARRY, sum > 0xff);
         a = sum & 0xff;
      }

      setZN(a);
   }

   private void sbc(int value) {
      int carryIn = getFlag(FLAG_CARRY) ? 1 : 0;
      int diff = a - value - (1 - carryIn);
      setFlag(FLAG_OVERFLOW, ((a ^ value) & (a ^ diff) & 0x80) != 0);
      setFlag(FLAG_CARRY, diff >= 0);

      if(getFlag(FLAG_DECIMAL)) {
         int low = (a & 0x0f) - (value & 0x0f) - (1 - carryIn);
         int high = (a & 0xf0) - (value & 0xf0);
         if(low < 0) {
            low -= 0x06;
            high -= 0x10;
         }
         if(high < 0) {
            high -= 0x60;
         }
         a = (low & 0x0f) | (high & 0xf0);
      } else {
         a = diff & 0xff;
      }

      setZN(a);
   }

   private void serviceInterrupt(int vectorAddress, boolean breakFlag, boolean addCycles) {
      if(addCycles) {
         advance(7);
      }
      push16(pc);
      push8((normalizeStatus(p) & ~FLAG_BREAK) | (breakFlag ? FLAG_BREAK : 0));
      setFlag(FLAG_INTERRUPT_DISABLE, true);
      pc = read16(vectorAddress);
   }

   private int baseCycles(CpuOpcode opcode) {
      return (int) Math.floor(opcode.getCycles());
   }

   private boolean hasReadPageCrossPenalty(String mnemonic, CpuAddressingMode mode) {
      if(!(CpuAddressingMode.ABX.equals(mode) || CpuAddressingMode.ABY.equals(mode) || CpuAddressingMode.IZY.equals(mode))) {
         return false;
      }
      return switch(mnemonic) {
         case "adc", "and", "cmp", "eor", "lda", "ldx", "ldy", "ora", "sbc", "las", "lax", "nop" -> true;
         default -> false;
      };
   }

   private boolean pageCrossed(int baseAddress, int effectiveAddress) {
      return (baseAddress & 0xff00) != (effectiveAddress & 0xff00);
   }

   private int fetch8() {
      // Direct memory access — does NOT go through read8() so that instruction-byte
      // fetches are not recorded as data-memory reads in the trace.
      // The raw instruction bytes are captured separately in buildTraceEntry().
      int value = read(pc);
      pc = (pc + 1) & 0xffff;
      return value;
   }

   private int fetch16() {
      int lo = fetch8();
      int hi = fetch8();
      return lo | (hi << 8);
   }

   private int read8(int addr) {
      int value = read(addr & 0xffff);
      if(currentMemAccesses != null) {
         currentMemAccesses.add(new int[]{0, addr & 0xffff, value, -1});  // READ
      }
      return value;
   }

   private int read16(int addr) {
      int lo = read8(addr);
      int hi = read8((addr + 1) & 0xffff);
      return lo | (hi << 8);
   }

   private int read16Zp(int addr) {
      int zp = addr & 0xff;
      int lo = read8(zp);
      int hi = read8((zp + 1) & 0xff);
      return lo | (hi << 8);
   }

   private int read16JmpIndirectBug(int addr) {
      int lo = read8(addr);
      int hi = read8((addr & 0xff00) | ((addr + 1) & 0x00ff));
      return lo | (hi << 8);
   }

   private void write8(int addr, int value) {
      write8(addr, value, false, false);
   }

   private void write8(int addr, int value, boolean push, boolean returnByte) {
      int effAddr = addr & 0xffff;
      if (memoryMonitor != null)
         memoryMonitor.write(instructionPc, peek(instructionPc), effAddr,
               peek(effAddr), value & 0xff, push, returnByte);
      if(currentMemAccesses != null) {
         int before = peek(effAddr);
         currentMemAccesses.add(new int[]{1, effAddr, before, value & 0xff});  // WRITE
      }
      write(effAddr, value & 0xff);
   }

   private void push8(int value) {
      push8(value, false);
   }

   private void push8(int value, boolean returnByte) {
      // Route through write8() so stack writes appear in the trace.
      write8(C64MemoryMap.STACK_START + (sp & 0xff), value, true, returnByte);
      sp = (sp - 1) & 0xff;
   }

   private void push16(int value) {
      push8((value >> 8) & 0xff, true);
      push8(value & 0xff, true);
   }

   private int pop8() {
      return pop8(false);
   }

   private int pop8(boolean returnByte) {
      // Route through read8() so stack reads appear in the trace.
      if (memoryMonitor != null)
         memoryMonitor.pop(instructionPc, C64MemoryMap.STACK_START + ((sp + 1) & 0xff), returnByte);
      sp = (sp + 1) & 0xff;
      return read8(C64MemoryMap.STACK_START + (sp & 0xff));
   }

   private int pop16() {
      int lo = pop8(true);
      int hi = pop8(true);
      return lo | (hi << 8);
   }

   private boolean getFlag(int mask) {
      return (p & mask) != 0;
   }

   void setZN(int value) {
      setFlag(FLAG_ZERO, (value & 0xff) == 0);
      setFlag(FLAG_NEGATIVE, (value & 0x80) != 0);
   }

   void setFlag(int mask, boolean enabled) {
      if(enabled) {
         p |= mask;
      } else {
         p &= ~mask;
      }
      p = normalizeStatus(p);
   }

   private int normalizeStatus(int status) {
      return (status | FLAG_UNUSED) & 0xff;
   }

   private int statusFromStack(int status) {
      return (status | FLAG_UNUSED) & ~FLAG_BREAK & 0xff;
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
       String flagsAfter  = flagsString(normalizeStatus(p));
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
             + "  |A=%02X X=%02X Y=%02X SP=%02X P=$%02X[%s] PC=$%04X +%dcyc"
             + "  |%s",
               instrPc,
               rawBytes.toString(),
               instrText,
               a & 0xff, x & 0xff, y & 0xff, sp & 0xff, normalizeStatus(p), flagsAfter, pc & 0xffff, cycleDelta,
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

