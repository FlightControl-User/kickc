package dk.camelot64.kickciq;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

/** Synchronous, UI-independent run control for a single program. */
public final class DebugSession {
   /** INTO, OVER and OUT follow C source locations. Instruction modes stop at machine addresses. */
   public enum Mode { CONTINUE, INTO, OVER, OUT, INSTRUCTION, INSTRUCTION_OVER, INSTRUCTION_OUT }

   private final DebugTarget target;
   private final DebugMap map;
   private final ArrayDeque<Integer> callers = new ArrayDeque<>();
   // Reuse the oldest machine checkpoint, including any video and peripheral state.
   private static final int BLOCKS = 16, BLOCK_SIZE = 256;
   private final ArrayDeque<Block> history = new ArrayDeque<>();
   private boolean checkpointPending;
   private long sequence;
   private String haltReason;
   private int lastBreakpoint = -1;

   public DebugSession(DebugTarget target, DebugMap map) {
      this.target = target;
      this.map = map;
      DebugTarget initial = target.fork();
      if(initial != null) history.push(new Block(initial));
   }

   public DebugTarget target() {
      return target;
   }

   /** Call site addresses, innermost first. */
   public List<Integer> callStack() {
      return List.copyOf(callers);
   }

   public boolean halted() {
      return haltReason != null;
   }

   public void reset() {
      target.reset();
      checkpointPending = false;
      callers.clear();
      haltReason = null;
      lastBreakpoint = -1;
      if(!history.isEmpty()) {
         Block initial = history.pop();
         history.clear();
         initial.start(target, List.of());
         history.push(initial);
      }
   }

   /** Immutable history, newest first. Identifiers remain unique across forks and restarts. */
   public List<DebugBackend.Trace> history() {
      List<DebugBackend.Trace> result = new ArrayList<>(history.size() * BLOCK_SIZE);
      for(Block block : history) {
         block.describe();
         for(int i = block.size - 1; i >= 0; i--) result.add(block.traces[i]);
      }
      return List.copyOf(result);
   }

   public boolean canRewind() {
      return !history.isEmpty() && history.peek().size != 0;
   }

   /** Return independent pre-instruction state, or null for a discarded entry. */
   public DebugState inspectHistory(long id) {
      for(Block block : history) {
         int index = block.indexOf(id);
         if(index < 0) continue;
         DebugTarget preview = block.checkpoint.fork();
         for(int i = 0; i < index; i++) preview.step();
         return preview;
      }
      return null;
   }

   /** Restore the state immediately before the chosen instruction and discard its future. */
   public String rewind(long id) {
      for(Block block : history) {
         int index = block.indexOf(id);
         if(index < 0) continue;
         target.restore(block.checkpoint);
         callers.clear();
         callers.addAll(block.callers);
         for(int i = 0; i < index; i++) track(block.pcs[i], target.step().flow());
         while(history.peek() != block) history.pop();
         block.size = index;
         checkpointPending = index == 0 && history.size() > 1;
         if(checkpointPending) history.pop();
         haltReason = null;
         // We are already paused before this instruction. Continue should execute it once.
         lastBreakpoint = target.pc();
         return "Rewound to $%04X".formatted(target.pc());
      }
      return "History entry unavailable";
   }

   /** Back up through the last executed C line, stopping at loop and call boundaries. */
   public String back(boolean instruction) {
      if(!canRewind()) return "No earlier history";
      Block newest = history.peek();
      if(instruction || !map.hasSource()) return rewind(newest.ids[newest.size - 1]);
      long id = -1;
      DebugMap.Location source = null;
      // Reverse a completed call as part of its caller's line. At program exit
      // the outer RT frame is already gone, so start at the last mapped frame.
      int depth = halted() ? Integer.MAX_VALUE : callers.size();
      BitSet visited = new BitSet();
      for(Block block : history) {
         for(int i = block.size - 1; i >= 0; i--) {
            int previousDepth = Byte.toUnsignedInt(block.depths[i]);
            if(previousDepth > depth) continue;
            int pc = block.pcs[i];
            if(source != null && (previousDepth != depth || visited.get(pc))) return rewind(id);
            visited.set(pc);
            DebugMap.Location previous = map.source(pc);
            if(previous == null) continue;
            if(source != null && !source.equals(previous)) return rewind(id);
            source = previous;
            depth = previousDepth;
            id = block.ids[i];
         }
      }
      return source == null ? "No earlier C line" : rewind(id);
   }

   /** Replay must start from a new checkpoint after input from outside the CPU. */
   void inputChanged() {
      checkpointPending = true;
   }

   private void record(int pc) {
      Block block = history.peek();
      if(block == null) return;
      if(checkpointPending && block.size == 0) {
         block.start(target, callStack());
      } else if(checkpointPending || block.size == BLOCK_SIZE) {
         if(history.size() == BLOCKS) {
            block = history.removeLast();
            block.start(target, callStack());
         } else {
            block = new Block(target.fork());
            block.callers = callStack();
         }
         history.push(block);
      }
      checkpointPending = false;
      int i = block.size++;
      block.pcs[i] = pc;
      block.ids[i] = ++sequence;
      block.depths[i] = (byte) callers.size();
      block.traces[i] = null;
   }

   /** Capture once per block. Compute register and RAM changes only for displayed history. */
   private static final class Block {
      private static final HexFormat HEX = HexFormat.of().withUpperCase();
      final DebugTarget checkpoint;
      List<Integer> callers = List.of();
      final long[] ids = new long[BLOCK_SIZE];
      final int[] pcs = new int[BLOCK_SIZE];
      final byte[] depths = new byte[BLOCK_SIZE];
      final DebugBackend.Trace[] traces = new DebugBackend.Trace[BLOCK_SIZE];
      int size;

      Block(DebugTarget checkpoint) {
         this.checkpoint = checkpoint;
      }

      void start(DebugTarget target, List<Integer> callers) {
         checkpoint.restore(target);
         this.callers = callers;
         size = 0;
      }

      int indexOf(long id) {
         return Arrays.binarySearch(ids, 0, size, id);
      }

      void describe() {
         if(size == 0 || traces[size - 1] != null) return;
         DebugTarget replay = checkpoint.fork();
         byte[] ram = null;
         for(int i = 0; i < size; i++) {
            if(traces[i] != null) {
               replay.step();
               continue;
            }
            if(ram == null) ram = replay.historyMemory().clone();
            String text;
            try {
               text = changes(replay, ram);
            } catch(RuntimeException e) {
               text = "Runtime error";
            }
            traces[i] = new DebugBackend.Trace(ids[i], pcs[i], text);
         }
      }

      private static String changes(DebugTarget replay, byte[] ram) {
         int a = replay.a(), x = replay.x(), y = replay.y(), sp = replay.sp(), flags = replay.flags();
         long start = replay.cycles();
         replay.step();
         StringBuilder text = new StringBuilder();
         if(a != replay.a()) append(text, "A", replay.a());
         if(x != replay.x()) append(text, "X", replay.x());
         if(y != replay.y()) append(text, "Y", replay.y());
         if(sp != replay.sp()) append(text, "SP", replay.sp());
         if(flags != replay.flags()) append(text, "P", replay.flags());
         byte[] now = replay.historyMemory();
         // Keep one rolling image. This also captures implicit stack writes and
         // self-modifying instructions without duplicating addressing-mode logic.
         int pos = 0;
         while(pos < ram.length) {
            int diff = Arrays.mismatch(ram, pos, ram.length, now, pos, now.length);
            if(diff < 0) break;
            pos += diff;
            append(text, "$" + HEX.toHexDigits((short) pos), now[pos]);
            ram[pos] = now[pos];
            pos++;
         }
         return text.isEmpty() ? "+" + (replay.cycles() - start) + " cycles" : text.toString();
      }

      private static void append(StringBuilder text, String name, int value) {
         if(!text.isEmpty()) text.append("  ");
         text.append(name).append("=$").append(HEX.toHexDigits((byte) value));
      }
   }

   private void track(int pc, DebugTarget.Flow flow) {
      switch(flow) {
         case CALL -> {
            // The 6502's 256-byte stack can hold at most 128 return addresses.
            if(callers.size() == 128) callers.removeLast();
            callers.push(pc);
         }
         case RETURN -> callers.poll();
         case NORMAL -> { }
      }
   }

   /**
    * Run on the caller's thread until the requested step completes, a breakpoint
    * is reached, the caller requests a pause, or the target terminates.
    * C steps skip unmapped compiler instructions. A program without a C map
    * always steps by machine instruction.
    */
   public String execute(Mode mode, Set<Integer> breakpoints, BooleanSupplier pause) {
      if(halted()) return haltReason;
      if((mode == Mode.OUT || mode == Mode.INSTRUCTION_OUT) && callers.isEmpty()) return "No caller";

      int start = target.pc();
      int depth = callers.size();
      DebugMap.Location source = map.source(start);
      BitSet stops = new BitSet();
      breakpoints.forEach(stops::set);
      // A breakpoint stops before execution. Resume past it exactly once,
      // including when the instruction jumps back to its own address.
      if(mode == Mode.CONTINUE && start != lastBreakpoint && stops.get(start))
         return breakpoint(start);

      while(!pause.getAsBoolean()) {
         lastBreakpoint = -1;
         int pc = target.pc();
         record(pc);
         DebugTarget.Step step;
         try {
            step = target.step();
         } catch(RuntimeException e) {
            haltReason = "Runtime error at $%04X — %s".formatted(pc, e.getMessage());
            return haltReason;
         }
         track(pc, step.flow());
         if(step.stopReason() != null) {
            haltReason = step.stopReason();
            return haltReason;
         }

         int next = target.pc();
         if(stops.get(next)) return breakpoint(next);
         switch(mode) {
            case CONTINUE -> { }
            case INSTRUCTION -> { return "Instruction"; }
            case INSTRUCTION_OVER -> {
               if(callers.size() <= depth) return "Stepped over";
            }
            case OUT, INSTRUCTION_OUT -> {
               if(callers.size() < depth && (mode == Mode.INSTRUCTION_OUT || !map.hasSource() || map.source(next) != null))
                  return "Stepped out";
            }
            case INTO, OVER -> {
               if(mode == Mode.OVER && callers.size() > depth && (source != null || !map.hasSource())) continue;
               DebugMap.Location location = map.source(next);
               if(!map.hasSource() || next == start || location != null && (callers.size() != depth || !location.equals(source)))
                  return mode == Mode.INTO ? "Stepped into" : "Stepped over";
            }
         }
      }
      return "Paused";
   }

   private String breakpoint(int pc) {
      lastBreakpoint = pc;
      return "Breakpoint at $%04X".formatted(pc);
   }
}
