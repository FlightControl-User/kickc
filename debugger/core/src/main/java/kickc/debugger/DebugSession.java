package kickc.debugger;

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
   private record Frame(int pc, int slot) {}
   private final ArrayDeque<Frame> callers = new ArrayDeque<>();
   // A full board checkpoint can include several framebuffers. Keep the same instruction
   // window with fewer copies, allowing extra short blocks at external input boundaries.
   private static final int HISTORY_LIMIT = 4096, BLOCK_SIZE = 1024, MAX_BLOCKS = 16;
   private final ArrayDeque<Block> history = new ArrayDeque<>();
   private Block spare;
   private int retained;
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
      return callers.stream().map(Frame::pc).toList();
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
         spare = null;
         retained = 0;
         initial.start(target, List.of());
         history.push(initial);
      }
   }

   /** Immutable history, newest first. Identifiers remain unique across forks and restarts. */
   public List<DebugBackend.Trace> history() {
      List<DebugBackend.Trace> result = new ArrayList<>(retained);
      for(Block block : history) {
         block.describe();
         for(int i = block.size - 1; i >= block.first; i--) result.add(block.traces[i]);
      }
      return List.copyOf(result);
   }

   public boolean canRewind() {
      return retained != 0;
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
         for(int i = 0; i < index; i++) step(block.pcs[i]);
         while(history.peek() != block) history.pop();
         block.size = index;
         checkpointPending = index == 0 && history.size() > 1;
         if(checkpointPending) history.pop();
         retained = 0;
         for(Block remaining : history) retained += remaining.size - remaining.first;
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
         for(int i = block.size - 1; i >= block.first; i--) {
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
      if(checkpointPending && block.size == block.first) {
         block.start(target, List.copyOf(callers));
      } else if(checkpointPending || block.size == BLOCK_SIZE) {
         if(history.size() == MAX_BLOCKS) {
            spare = history.removeLast();
            retained -= spare.size - spare.first;
         }
         if(spare == null) {
            block = new Block(target.fork());
            block.callers = List.copyOf(callers);
         } else {
            block = spare;
            spare = null;
            block.start(target, List.copyOf(callers));
         }
         history.push(block);
      }
      checkpointPending = false;
      int i = block.size++;
      block.pcs[i] = pc;
      block.ids[i] = ++sequence;
      block.depths[i] = (byte) callers.size();
      block.traces[i] = null;
      if(++retained > HISTORY_LIMIT) {
         // The expired prefix is still needed to replay from the block's checkpoint.
         Block oldest = history.getLast();
         if(++oldest.first == oldest.size) spare = history.removeLast();
         retained--;
      }
   }

   /** Capture once per block. Compute register and RAM changes only for displayed history. */
   private static final class Block {
      private static final HexFormat HEX = HexFormat.of().withUpperCase();
      final DebugTarget checkpoint;
      List<Frame> callers = List.of();
      final long[] ids = new long[BLOCK_SIZE];
      final int[] pcs = new int[BLOCK_SIZE];
      final byte[] depths = new byte[BLOCK_SIZE];
      final DebugBackend.Trace[] traces = new DebugBackend.Trace[BLOCK_SIZE];
      int first, size;

      Block(DebugTarget checkpoint) {
         this.checkpoint = checkpoint;
      }

      void start(DebugTarget target, List<Frame> callers) {
         checkpoint.restore(target);
         this.callers = callers;
         first = size = 0;
      }

      int indexOf(long id) {
         return Arrays.binarySearch(ids, first, size, id);
      }

      void describe() {
         if(size == first || traces[size - 1] != null) return;
         DebugTarget replay = checkpoint.fork();
         byte[] ram = null;
         for(int i = 0; i < size; i++) {
            if(i < first || traces[i] != null) {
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
         var before = replay.processor().registers(replay);
         long start = replay.cycles();
         replay.step();
         StringBuilder text = new StringBuilder();
         var after = replay.processor().registers(replay);
         for(int i = 0; i < after.size(); i++) {
            var reg = after.get(i);
            // A bus handoff can change both the register layout and the meaning of PC.
            if(i >= before.size() || !before.get(i).name().equals(reg.name())
                  || (!reg.name().equals("PC") && before.get(i).value() != reg.value()))
               append(text, reg.name(), reg.value(), reg.word());
         }
         byte[] now = replay.historyMemory();
         // Keep one rolling image. This also captures implicit stack writes and
         // self-modifying instructions without duplicating addressing-mode logic.
         int pos = 0;
         while(pos < ram.length) {
            int diff = Arrays.mismatch(ram, pos, ram.length, now, pos, now.length);
            if(diff < 0) break;
            pos += diff;
            append(text, replay.historyAddress(pos), now[pos], false);
            ram[pos] = now[pos];
            pos++;
         }
         return text.isEmpty() ? "+" + (replay.cycles() - start) + " cycles" : text.toString();
      }

      private static void append(StringBuilder text, String name, int value, boolean word) {
         if(!text.isEmpty()) text.append("  ");
         text.append(name).append("=$").append(HEX.toHexDigits(value, word ? 4 : 2));
      }
   }

   private DebugTarget.Step step(int pc) {
      int previousSlot = target.returnSlot();
      var step = target.step();
      switch(step.flow()) {
         case CALL -> {
            int slot = target.returnSlot();
            if(slot >= 0) unwind(slot); // Reusing a return slot supersedes its earlier frame.
            // Bound the tracked depth even for unbalanced or recursive machine code.
            if(callers.size() == 128) callers.removeLast();
            callers.push(new Frame(pc, slot));
         }
         case RETURN -> {
            if(previousSlot >= 0) unwind(previousSlot);
            else if(!callers.isEmpty() && callers.peek().slot < 0) callers.pop();
         }
         case NORMAL -> { }
      }
      return step;
   }

   /** Firmware may switch stacks, pop inline data or use PUSH/RET as an indirect jump.
    * A return to a known slot also retires any abandoned inner frames. */
   private void unwind(int slot) {
      for(var frame : callers) {
         if(frame.slot != slot) continue;
         while(callers.pop() != frame) { }
         return;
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
            step = step(pc);
         } catch(RuntimeException e) {
            haltReason = "Runtime error at $%04X — %s".formatted(pc, e.getMessage());
            return haltReason;
         }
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
