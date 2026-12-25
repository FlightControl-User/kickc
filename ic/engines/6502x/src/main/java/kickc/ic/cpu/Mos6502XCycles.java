package kickc.ic.cpu;

import kickc.cpu.CpuAddressingMode;
import kickc.cpu.CpuOpcode;
import kickc.ic.ClockedCpu;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;

import static kickc.cpu.CpuAddressingMode.*;

/**
 * Resumable NMOS bus sequences. The phase identifies the next physical bus
 * access, so a held read needs neither speculative execution nor rollback.
 * See MOS MCS6500 Hardware Manual, appendix A (single-cycle execution).
 */
public class Mos6502XCycles extends Mos6502XEngine implements ClockedCpu {
   private enum Phase {
      FETCH, IMPLIED, IMMEDIATE, ZERO_PAGE, INDEX_ZERO, ABS_LOW, ABS_HIGH,
      POINTER_LOW, POINTER_HIGH, INDEX_FIX, DATA, MODIFY_READ,
      OFFSET, BRANCH, BRANCH_FIX, INDIRECT_LOW, INDIRECT_HIGH,
      STACK_DUMMY, PULL_DUMMY, PULL, JSR_LOW, JSR_DUMMY, JSR_HIGH,
      RETURN_LOW, RETURN_HIGH, RTS_LAST,
      DISCARD, PADDING, RESET_HIGH, RESET_LOW, RESET_STATUS, VECTOR_LOW, VECTOR_HIGH,
      // During the BA warning the CPU can still finish consecutive write cycles.
      STORE(true), MODIFY_OLD(true), PUSH(true), PUSH_HIGH(true), PUSH_LOW(true), PUSH_STATUS(true);

      final boolean write;
      Phase() { this(false); }
      Phase(boolean write) { this.write = write; }
   }

   private final CpuOpcode[] decode;
   private Phase phase;
   private CpuOpcode op;
   private int address, pointer, low, operand, vector;
   private boolean crossed, takeBranch;
   private boolean irqSample, nmiLevel, nmiEdge;
   private Event pending, sequence;

   public Mos6502XCycles(CpuBus bus, CpuOpcode[] decode) {
      super(bus);
      this.decode = decode;
   }

   @Override public void reset(int start) {
      super.reset(start);
      phase = Phase.FETCH;
      op = null;
      pending = sequence = null;
      irqSample = nmiLevel = nmiEdge = crossed = takeBranch = false;
      address = pointer = low = operand = vector = 0;
   }

   @Override public void copyStateFrom(CpuEngine source) {
      super.copyStateFrom(source);
      var other = (Mos6502XCycles)source;
      phase = other.phase;
      op = other.op;
      address = other.address;
      pointer = other.pointer;
      low = other.low;
      operand = other.operand;
      vector = other.vector;
      crossed = other.crossed;
      takeBranch = other.takeBranch;
      irqSample = other.irqSample;
      nmiLevel = other.nmiLevel;
      nmiEdge = other.nmiEdge;
      pending = other.pending;
      sequence = other.sequence;
   }

   @Override public void beginReset() {
      reset(pc);
      sp = 0;
      sequence = Event.RESET;
      vector = 0xfffc;
      phase = Phase.DISCARD;
   }

   @Override public boolean atInstructionBoundary() { return phase == Phase.FETCH; }
   @Override public CpuOpcode currentOpcode() { return op; }
   @Override public boolean interruptPending() {
      return pending != null || sequence == Event.IRQ || sequence == Event.NMI;
   }

   @Override public void requestInterrupt(boolean nmi) {
      if(nmi) pending = Event.NMI;
      else if(pending == null && !getFlag(FLAG_INTERRUPT_DISABLE)) pending = Event.IRQ;
   }

   @Override public Event tick(boolean ready, boolean aec, boolean irq, boolean nmi) {
      // The I flag seen by the poll precedes the final cycle of CLI, SEI and PLP.
      boolean takeIrq = irqSample && !getFlag(FLAG_INTERRUPT_DISABLE);
      Event event = transfer(ready, aec, takeIrq);
      irqSample = irq;
      if(nmi && !nmiLevel) nmiEdge = true;
      nmiLevel = nmi;
      return event;
   }

   private Event transfer(boolean ready, boolean aec, boolean takeIrq) {
      if(!aec) return Event.STALLED;
      if(phase == Phase.FETCH && pending != null) {
         sequence = pending;
         pending = null;
         if(sequence == Event.NMI) nmiEdge = false;
         phase = Phase.DISCARD;
      }
      if(phase.write) return writeCycle(takeIrq);

      // RDY holds the address. Reads still reach the selected device until AEC goes low.
      int value = readCycle(ready);
      if(!ready) return Event.STALLED;
      switch(phase) {
         case FETCH -> {
            op = decode[value];
            if(op == null)
               throw new UnsupportedOperationException("Unsupported opcode $%02X at $%04X".formatted(value, pc));
            incrementPc();
            phase = firstPhase();
            return Event.FETCH;
         }
         case IMPLIED -> {
            super.execute(op);
            return finish(takeIrq);
         }
         case IMMEDIATE -> {
            incrementPc();
            operand = value;
            super.execute(op);
            return finish(takeIrq);
         }
         case ZERO_PAGE -> {
            incrementPc();
            address = value;
            phase = switch(op.getAddressingMode()) {
               case ZP -> dataPhase();
               case IZY -> Phase.POINTER_LOW;
               default -> Phase.INDEX_ZERO;
            };
         }
         case INDEX_ZERO -> {
            var mode = op.getAddressingMode();
            address = (address + (mode == ZPY ? y : x)) & 255;
            phase = mode == IZX ? Phase.POINTER_LOW : dataPhase();
         }
         case POINTER_LOW -> {
            low = value;
            address = (address + 1) & 255;
            phase = Phase.POINTER_HIGH;
         }
         case POINTER_HIGH -> indexed(low | value << 8, op.getAddressingMode() == IZY ? y : 0,
               op.getAddressingMode() == IZY);
         case ABS_LOW -> {
            incrementPc();
            low = value;
            phase = Phase.ABS_HIGH;
         }
         case ABS_HIGH -> {
            incrementPc();
            int base = low | value << 8;
            var mode = op.getAddressingMode();
            if(mode == IND) {
               pointer = base;
               phase = Phase.INDIRECT_LOW;
            } else if(op.getMnemonic().equals("jmp")) {
               pc = base;
               return finish(takeIrq);
            } else indexed(base, mode == ABX ? x : mode == ABY ? y : 0, mode != ABS);
         }
         case INDIRECT_LOW -> {
            low = value;
            // NMOS JMP ($xxff) wraps within the pointer page.
            pointer = (pointer & 0xff00) | ((pointer + 1) & 255);
            phase = Phase.INDIRECT_HIGH;
         }
         case INDIRECT_HIGH, JSR_HIGH -> {
            pc = low | value << 8;
            return finish(takeIrq);
         }
         case INDEX_FIX -> phase = dataPhase();
         case DATA -> {
            operand = value;
            super.execute(op);
            return finish(takeIrq);
         }
         case MODIFY_READ -> {
            operand = value;
            phase = Phase.MODIFY_OLD;
         }
         case OFFSET -> {
            incrementPc();
            poll(takeIrq);
            if(!takeBranch) return complete();
            address = (pc + (byte)value) & 0xffff;
            phase = Phase.BRANCH;
         }
         case BRANCH -> {
            if(!pageCrossed(pc, address)) {
               pc = address;
               return complete();
            }
            pc = (pc & 0xff00) | (address & 255);
            phase = Phase.BRANCH_FIX;
         }
         case BRANCH_FIX -> {
            pc = address;
            return finish(takeIrq);
         }
         case JSR_LOW -> {
            incrementPc();
            low = value;
            phase = Phase.JSR_DUMMY;
         }
         case JSR_DUMMY -> phase = Phase.PUSH_HIGH;
         case STACK_DUMMY -> phase = switch(op.getMnemonic()) {
            case "pha", "php" -> Phase.PUSH;
            default -> Phase.PULL_DUMMY;
         };
         case PULL_DUMMY -> {
            adjustStack(1);
            phase = op.getMnemonic().equals("rts") ? Phase.RETURN_LOW : Phase.PULL;
         }
         case PULL -> {
            if(op.getMnemonic().equals("pla")) {
               a = value;
               setZN(a);
            } else p = statusFromStack(value);
            if(!op.getMnemonic().equals("rti")) return finish(takeIrq);
            adjustStack(1);
            phase = Phase.RETURN_LOW;
         }
         case RETURN_LOW -> {
            low = value;
            adjustStack(1);
            phase = Phase.RETURN_HIGH;
         }
         case RETURN_HIGH -> {
            pc = low | value << 8;
            if(op.getMnemonic().equals("rti")) return finish(takeIrq);
            phase = Phase.RTS_LAST;
         }
         case RTS_LAST -> {
            incrementPc();
            return finish(takeIrq);
         }
         case DISCARD -> phase = Phase.PADDING;
         case PADDING -> {
            if(sequence == null) incrementPc(); // BRK consumes its padding byte
            phase = sequence == Event.RESET ? Phase.RESET_HIGH : Phase.PUSH_HIGH;
         }
         case RESET_HIGH, RESET_LOW, RESET_STATUS -> {
            adjustStack(-1);
            if(phase == Phase.RESET_STATUS) {
               setFlag(FLAG_INTERRUPT_DISABLE, true);
               phase = Phase.VECTOR_LOW;
            } else phase = phase == Phase.RESET_HIGH ? Phase.RESET_LOW : Phase.RESET_STATUS;
         }
         case VECTOR_LOW -> {
            low = value;
            phase = Phase.VECTOR_HIGH;
         }
         case VECTOR_HIGH -> {
            pc = low | value << 8;
            Event result = sequence == null ? Event.INSTRUCTION : sequence;
            sequence = null;
            phase = Phase.FETCH;
            return result;
         }
         default -> throw new IllegalStateException("Invalid NMOS 6502 read phase " + phase);
      }
      return Event.RUNNING;
   }

   private int readCycle(boolean ready) {
      return switch(phase) {
         case FETCH, IMMEDIATE, ZERO_PAGE, ABS_LOW, ABS_HIGH, OFFSET, JSR_LOW, JSR_HIGH -> bus.fetch(pc);
         case INDEX_ZERO, POINTER_LOW, POINTER_HIGH, MODIFY_READ -> bus.read(address);
         case DATA -> readData(op.getAddressingMode(), op.getMnemonic(), address);
         case INDEX_FIX -> readData(op.getAddressingMode(), op.getMnemonic(), pointer);
         case INDIRECT_LOW, INDIRECT_HIGH -> bus.read(pointer);
         case JSR_DUMMY, PULL_DUMMY, RESET_HIGH, RESET_LOW, RESET_STATUS -> bus.read(stackAddress(0));
         case PULL, RETURN_LOW, RETURN_HIGH -> ready
               ? bus.pop(stackAddress(0), phase != Phase.PULL) : bus.read(stackAddress(0));
         case VECTOR_LOW -> bus.read(vector);
         case VECTOR_HIGH -> bus.read(vector + 1);
         case IMPLIED, STACK_DUMMY, RTS_LAST, BRANCH, BRANCH_FIX, DISCARD, PADDING -> bus.read(pc);
         default -> throw new IllegalStateException("Invalid NMOS 6502 read phase " + phase);
      };
   }

   private Event writeCycle(boolean takeIrq) {
      switch(phase) {
         case MODIFY_OLD -> {
            bus.write(address, operand);
            phase = Phase.STORE;
         }
         case STORE -> {
            super.execute(op);
            return finish(takeIrq);
         }
         case PUSH -> {
            push8(op.getMnemonic().equals("pha") ? a : p | FLAG_BREAK | FLAG_UNUSED);
            return finish(takeIrq);
         }
         case PUSH_HIGH -> {
            push8(pc >>> 8, true);
            phase = Phase.PUSH_LOW;
         }
         case PUSH_LOW -> {
            push8(pc & 255, true);
            phase = sequence == null && op.getMnemonic().equals("jsr") ? Phase.JSR_HIGH : Phase.PUSH_STATUS;
         }
         case PUSH_STATUS -> {
            push8((p & ~FLAG_BREAK) | FLAG_UNUSED | (sequence == null ? FLAG_BREAK : 0));
            setFlag(FLAG_INTERRUPT_DISABLE, true);
            // An early NMI can take over BRK or IRQ before vector selection.
            if(nmiEdge && sequence != Event.NMI) {
               nmiEdge = false;
               if(sequence == Event.IRQ) sequence = Event.NMI;
               vector = 0xfffa;
            } else vector = sequence == Event.NMI ? 0xfffa : 0xfffe;
            phase = Phase.VECTOR_LOW;
         }
         default -> throw new IllegalStateException("Invalid NMOS 6502 write phase " + phase);
      }
      return Event.RUNNING;
   }

   private Phase firstPhase() {
      return switch(op.getMnemonic()) {
         case "brk" -> Phase.PADDING;
         case "jsr" -> Phase.JSR_LOW;
         case "pha", "php", "pla", "plp", "rti", "rts" -> Phase.STACK_DUMMY;
         default -> switch(op.getAddressingMode()) {
            case NON -> Phase.IMPLIED;
            case IMM -> Phase.IMMEDIATE;
            case REL -> {
               // Resolve the condition before reading the displacement. An SO
               // edge during that read sets V for the next BVC/BVS poll.
               takeBranch = branchTaken();
               yield Phase.OFFSET;
            }
            case ZP, ZPX, ZPY, IZX, IZY -> Phase.ZERO_PAGE;
            case ABS, ABX, ABY, IND -> Phase.ABS_LOW;
            default -> throw new UnsupportedOperationException("Unsupported NMOS 6502 addressing mode " + op);
         };
      };
   }

   private Phase dataPhase() {
      return switch(op.getMnemonic()) {
         case "sta", "stx", "sty", "sax", "ahx", "tas", "shx", "shy" -> Phase.STORE;
         case "asl", "lsr", "rol", "ror", "inc", "dec",
              "slo", "rla", "sre", "rra", "isc", "dcp" -> Phase.MODIFY_READ;
         default -> Phase.DATA;
      };
   }

   private void indexed(int base, int index, boolean indexed) {
      address = (base + index) & 0xffff;
      crossed = pageCrossed(base, address);
      pointer = (base & 0xff00) | (address & 255);
      Phase next = dataPhase();
      phase = indexed && (crossed || next != Phase.DATA) ? Phase.INDEX_FIX : next;
   }

   private boolean branchTaken() {
      return switch(op.getMnemonic()) {
         case "bcc" -> !getFlag(FLAG_CARRY);
         case "bcs" -> getFlag(FLAG_CARRY);
         case "bne" -> !getFlag(FLAG_ZERO);
         case "beq" -> getFlag(FLAG_ZERO);
         case "bpl" -> !getFlag(FLAG_NEGATIVE);
         case "bmi" -> getFlag(FLAG_NEGATIVE);
         case "bvc" -> !getFlag(FLAG_OVERFLOW);
         case "bvs" -> getFlag(FLAG_OVERFLOW);
         default -> throw new IllegalStateException("Invalid NMOS 6502 branch " + op);
      };
   }

   private void incrementPc() { pc = (pc + 1) & 0xffff; }

   private void poll(boolean takeIrq) {
      if(nmiEdge) pending = Event.NMI;
      else if(takeIrq && pending == null) pending = Event.IRQ;
   }

   private Event finish(boolean takeIrq) {
      poll(takeIrq);
      return complete();
   }

   private Event complete() {
      phase = Phase.FETCH;
      return Event.INSTRUCTION;
   }

   // The final cycle reuses the NMOS ALU with operands already latched on
   // previous cycles. Flat RT uses the normal instruction-level accessors.
   @Override protected int readOperandValue(CpuAddressingMode mode, String mnemonic) {
      return phase == Phase.FETCH ? super.readOperandValue(mode, mnemonic) : operand;
   }

   @Override protected int resolveWriteAddress(CpuAddressingMode mode) {
      return phase == Phase.FETCH ? super.resolveWriteAddress(mode) : address;
   }

   @Override protected ResolvedAddress resolveAddress(CpuAddressingMode mode) {
      return phase == Phase.FETCH ? super.resolveAddress(mode) : new ResolvedAddress(address, crossed);
   }

   @Override protected int readForModify(int target) {
      return phase == Phase.FETCH ? super.readForModify(target) : operand;
   }
}
