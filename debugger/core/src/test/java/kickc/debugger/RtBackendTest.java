package kickc.debugger;

import kickc.runtime.RuntimeCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static kickc.debugger.DebugSession.Mode.CONTINUE;
import static kickc.debugger.DebugSession.Mode.INSTRUCTION;
import static kickc.debugger.DebugSession.Mode.INSTRUCTION_OUT;
import static kickc.debugger.DebugSession.Mode.INSTRUCTION_OVER;
import static org.junit.jupiter.api.Assertions.*;

/** Exercise the same detached stop, history and frame API used by the desktop application. */
class RtBackendTest {
   @TempDir Path dir;
   private static final BreakConditions NONE = new BreakConditions(List.of());

   @Test
   void commandLineSelectsTheRtCpuIndependentlyOfEntryAndRejectsOtherMachines() {
      var machines = List.of("rt", "c64");
      assertEquals(RuntimeCpu.defaultCpu(), KickCIQ.parse(new String[0], machines).cpu());
      var launch = KickCIQ.parse(new String[]{"--cpu", "45gs02", "--runtime", "rt", "test.prg", "c000"}, machines);
      assertEquals(new KickCIQ.Launch("rt", RuntimeCpu.parse("mega45gs02"), Path.of("test.prg"), 0xc000), launch);
      assertThrows(IllegalArgumentException.class, () -> KickCIQ.parse(new String[]{"--cpu", "missing"}, machines));
      assertThrows(IllegalArgumentException.class, () -> KickCIQ.parse(new String[]{"--cpu"}, machines));
      assertThrows(IllegalArgumentException.class,
            () -> KickCIQ.parse(new String[]{"--runtime", "c64", "--cpu", "65ce02"}, machines));
   }

   @Test
   void quadInstructionsKeepCpuAndZAcrossCheckpointsDisassemblyAndRestart() throws IOException {
      Path prg = Files.write(dir.resolve("quad.prg"), new byte[]{
            0, 0x10,
            0x42, 0x42, (byte)0xad, 9, 0x10, // LDQ $1009
            0x42, 0x42, 0x0a,                // ASLQ
            0, 1, 2, 3, 4
      });
      var cpu = RuntimeCpu.parse("mega45gs02");
      try(var backend = new RtBackend(prg, null, DebugMap.empty(), Variables.empty(), cpu)) {
         assertEquals(new Disassembler.Instruction(5, "ldq $1009"), Disassembler.decode(backend.initial(), 0x1000));
         var loaded = backend.execute(INSTRUCTION, Set.of(), NONE, () -> false, frame -> {});
         assertEquals(4, loaded.z());
         assertEquals(0x1005, loaded.pc());
         assertTrue(backend.history().getFirst().changes().contains("Z=$04"));
         backend.enqueueKey(65); // Start a block whose checkpoint has a nonzero Z.
         assertEquals(8, run(backend, "%Z == 8").z());
         var restored = backend.back(true);
         assertEquals(cpu, restored.cpu());
         assertEquals(4, restored.z());
         assertEquals(loaded.cycles(), restored.cycles());
         assertEquals(8, backend.execute(INSTRUCTION, Set.of(), NONE, () -> false, frame -> {}).z());
         assertEquals(cpu, backend.restart().cpu());
         assertEquals(0, backend.initial().z());
      }
   }

   private DebugBackend open(Integer entry) throws IOException {
      Path prg = Files.write(dir.resolve("draw.prg"), new byte[]{
            0, 0x10,
            0x20, 4, 0x10, 0,              // $1000 JSR main, BRK
            (byte)0xa2, 2,                 // $1004 main: LDX #2
            0x20, 0x0d, 0x10,              // $1006 loop: JSR draw
            (byte)0xca, (byte)0xd0, -6,    // $1009 DEX, BNE loop
            0x60,                          // $100c RTS
            (byte)0xee, 0, 4, 0x60,        // $100d draw: INC $0400, RTS
            0x4c, 0x11, 0x10               // $1011 spin: JMP spin
      });
      Files.writeString(dir.resolve("draw.vs"), """
              al C:1004 .main
              al C:100d .draw
              al C:0400 .counter
              """);
      Files.writeString(dir.resolve("draw.runtime.meta"), "counter\tuchar\tLOAD_STORE\tunsigned char counter\n");
      return open(prg, entry);
   }

   private DebugBackend open(Path prg, Integer entry) throws IOException {
      DebugBackend.Factory factory = RtBackend::new;
      DebugMap map = DebugMap.load(prg);
      return factory.open(prg, entry, map, Variables.load(prg, map));
   }

   @Test
   void kernalStepsBreakAndReplayWithInputAtAnInstructionBoundary() throws IOException {
      Path prg = Files.write(dir.resolve("keyboard.prg"), new byte[]{
            0, 0x10,
            0x20, 4, 0x10, 0,                  // $1000 JSR main, BRK
            (byte)0xa9, 'A',                   // $1004 main: LDA #'A'
            0x20, (byte)0xd2, -1,              // $1006 JSR CHROUT
            0x20, 0x7e, -1,                    // $1009 JSR RT kbhit
            0x20, (byte)0xe4, -1,              // $100c JSR GETIN
            0x20, (byte)0xd2, -1,              // $100f JSR CHROUT
            0x20, (byte)0xe1, -1, 0x60         // $1012 JSR STOP, RTS
      });
      try(DebugBackend backend = open(prg, null)) {
         var trap = backend.execute(CONTINUE, Set.of(0xffd2), NONE, () -> false, frame -> {});
         assertEquals(0xffd2, trap.pc());
         assertEquals(0, trap.memory()[trap.pc()]);
         assertTrue(backend.entryNames().apply(trap.pc()).contains("CHROUT"));
         assertEquals(List.of(0x1006, 0x1000), trap.callStack());
         var first = backend.execute(INSTRUCTION_OUT, Set.of(), NONE, () -> false, frame -> {});
         assertEquals(0x1009, first.pc());
         assertEquals(List.of(0x1000), first.callStack());
         assertEquals(1, first.memory()[0x400]);
         backend.enqueueKey('B');
         var hit = backend.execute(INSTRUCTION_OVER, Set.of(), NONE, () -> false, frame -> {});
         assertEquals(0x100c, hit.pc());
         assertNotEquals(0, hit.a());
         var input = backend.execute(INSTRUCTION_OVER, Set.of(), NONE, () -> false, frame -> {});
         assertEquals('B', input.a());
         backend.setStopPressed(true);
         var end = backend.execute(CONTINUE, Set.of(), NONE, () -> false, frame -> {});
         assertTrue(end.halted());
         assertEquals(2, end.memory()[0x401]);
         assertEquals(2, end.flags() & 2);

         var history = backend.history();
         long echoed = history.stream().filter(t -> t.pc() == 0x100f).findFirst().orElseThrow().id();
         assertEquals('B', backend.inspectHistory(echoed).a());
         assertEquals(0x20, backend.rewind(echoed).memory()[0x401]);
         var replay = backend.execute(CONTINUE, Set.of(), NONE, () -> false, frame -> {});
         assertArrayEquals(end.memory(), replay.memory());
         assertEquals(end.flags(), replay.flags());
         long beforeKey = history.stream().filter(t -> t.pc() == 0x1009).findFirst().orElseThrow().id();
         backend.rewind(beforeKey);
         assertEquals('B', backend.execute(CONTINUE, Set.of(0x100f), NONE, () -> false, frame -> {}).a());
         assertTrue(backend.history().get(0).changes().contains("A=$42"));
         backend.restart();
         assertEquals(0, backend.execute(CONTINUE, Set.of(0x100f), NONE, () -> false, frame -> {}).a());
      }
   }

   @Test
   void keyboardLineInputCanPauseAndResumeWithoutReturningEarly() throws IOException {
      Path prg = Files.write(dir.resolve("line.prg"), new byte[]{
            0, 0x10, 0x20, 4, 0x10, 0, 0x20, (byte)0xcf, -1, 0x60
      });
      try(DebugBackend backend = open(prg, null)) {
         backend.enqueueKey('A');
         var frame = new AtomicReference<BufferedImage>();
         var waiting = backend.execute(CONTINUE, Set.of(), NONE, () -> frame.get() != null, frame::set);
         assertFalse(waiting.halted());
         assertEquals(0xffcf, waiting.pc());
         assertEquals(2, waiting.callStack().size());
         backend.enqueueKey(0x0d);
         var done = backend.execute(CONTINUE, Set.of(), NONE, () -> false, frame::set);
         assertTrue(done.halted());
         assertEquals('A', done.a());
      }
   }

   @Test
   void historyPreservesOpenFilesAndSelectedChannels() throws IOException {
      Path prg = Files.write(dir.resolve("channels.prg"), new byte[]{
            0, 0x10,
            0x20, 0x14, 0x10, 0,                                 // JSR main, BRK
            'E', 'C', 'H', 'O', ',', 'S', ',', 'W',              // $1004
            'E', 'C', 'H', 'O', ',', 'S', ',', 'R',              // $100c
            (byte)0xa9, 2, (byte)0xa2, 8, (byte)0xa0, 2, 0x20, (byte)0xba, -1,     // SETLFS 2,8,2
            (byte)0xa9, 8, (byte)0xa2, 4, (byte)0xa0, 0x10, 0x20, (byte)0xbd, -1,  // SETNAM
            0x20, (byte)0xc0, -1, (byte)0xa2, 2, 0x20, (byte)0xc9, -1, // OPEN, CHKOUT
            (byte)0xa9, 'A', 0x20, (byte)0xd2, -1,               // CHROUT A
            (byte)0xa9, 'B', 0x20, (byte)0xd2, -1,               // CHROUT B
            0x20, (byte)0xcc, -1, (byte)0xa9, 2, 0x20, (byte)0xc3, -1, // CLRCHN, CLOSE
            (byte)0xa9, 2, (byte)0xa2, 8, (byte)0xa0, 2, 0x20, (byte)0xba, -1,     // SETLFS 2,8,2
            (byte)0xa9, 8, (byte)0xa2, 12, (byte)0xa0, 0x10, 0x20, (byte)0xbd, -1, // SETNAM
            0x20, (byte)0xc0, -1, (byte)0xa2, 2, 0x20, (byte)0xc6, -1, // OPEN, CHKIN
            0x20, (byte)0xcf, -1, (byte)0x8d, 0, 2,              // CHRIN, STA $0200
            0x20, (byte)0xcf, -1, (byte)0x8d, 1, 2,              // CHRIN, STA $0201
            0x20, (byte)0xcc, -1, 0x20, (byte)0xcf, -1, 0x60     // CLRCHN, keyboard CHRIN, RTS
      });
      try(DebugBackend backend = open(prg, null)) {
         for(int c : new int[]{'A', 'B'})
            assertEquals(c, backend.execute(CONTINUE, Set.of(0xffd2), NONE, () -> false, frame -> {}).a());
         // Force a checkpoint partway through writing and another while reading.
         backend.enqueueKey('K');
         backend.enqueueKey(0x0d);
         var firstRead = backend.execute(CONTINUE, Set.of(0xffcf), NONE, () -> false, frame -> {});
         assertEquals(0xffcf, firstRead.pc());
         backend.enqueueKey('L');
         assertEquals('A', backend.execute(INSTRUCTION_OUT, Set.of(), NONE, () -> false, frame -> {}).a());
         var history = backend.history();
         var write = history.stream().filter(t -> t.pc() == 0xffd2).findFirst().orElseThrow();
         assertEquals('B', backend.inspectHistory(write.id()).a());
         // History preview must leave the live channel's read position untouched.
         var end = backend.execute(CONTINUE, Set.of(), NONE, () -> false, frame -> {});
         assertEquals('A', end.memory()[0x200]);
         assertEquals('B', end.memory()[0x201]);
         assertEquals('K', end.a());
         assertEquals(0x20, end.memory()[0x400]);
         backend.rewind(write.id());
         var replay = backend.execute(CONTINUE, Set.of(), NONE, () -> false, frame -> {});
         assertArrayEquals(end.memory(), replay.memory());
         assertEquals('K', replay.a());
      }
   }

   @Test
   void clockSurvivesCheckpointRecyclingAndRewind() throws IOException {
      Path prg = Files.write(dir.resolve("time.prg"), new byte[]{
            0, 0x10,
            0x20, 4, 0x10, 0,                  // JSR main, BRK
            (byte)0xa9, 42, 0x20, (byte)0xdb, -1, // main: SETTIM to 42 jiffies
            (byte)0xa2, 24,                    // LDX #24
            (byte)0x88, (byte)0xd0, -3,        // loop: DEY, BNE loop
            (byte)0xca, (byte)0xd0, -6,        // DEX, BNE loop
            0x20, (byte)0xde, -1, 0x60         // JSR RDTIM, RTS
      });
      try(DebugBackend backend = open(prg, null)) {
         var end = backend.execute(CONTINUE, Set.of(), NONE, () -> false, frame -> {});
         assertEquals(43, end.a());
         var read = backend.history().stream().filter(t -> t.pc() == 0xffde).findFirst().orElseThrow();
         assertEquals(0xffde, backend.rewind(read.id()).pc());
         var replay = backend.execute(CONTINUE, Set.of(), NONE, () -> false, frame -> {});
         assertEquals(end.a(), replay.a());
         assertEquals(end.cycles(), replay.cycles());
      }
   }

   private Path mappedProgram() throws IOException {
      Files.writeString(dir.resolve("init.vs"), "al C:1004 .main\n");
      Files.writeString(dir.resolve("init.c"), "char value = 42;\nvoid main() {\n  value++;\n}\n");
      Files.writeString(dir.resolve("init.asm"), """
            main: {
               ldx #2
               // init.c:3
               inc $0400
            }
            __start: {
               // init.c:1
               lda #42
               sta $0400
            }
            """);
      Files.writeString(dir.resolve("init.dbg"), """
            <Sources>
            1,init.asm
            </Sources>
            $1004,$1005,1,2
            $1006,$1008,1,4
            $100a,$100b,1,8
            $100c,$100e,1,9
            """);
      return Files.write(dir.resolve("init.prg"), new byte[]{
            0, 0x10,
            0x20, 10, 0x10, 0,             // $1000 JSR __start, BRK
            (byte)0xa2, 2,                 // $1004 main: unmapped LDX #2
            (byte)0xee, 0, 4, 0x60,        // $1006 INC $0400, RTS
            (byte)0xa9, 42, (byte)0x8d, 0, 4, // $100a __start: LDA #42, STA $0400
            0x20, 4, 0x10, 0x60            // $100f JSR main, RTS
      });
   }

   @Test
   void openingAndRestartingRunInitializersAndPrologueBeforeFirstMainStatement() throws IOException {
      Path prg = mappedProgram();
      try(DebugBackend backend = open(prg, null)) {
         var start = backend.initial();
         assertEquals(0x1006, start.pc());
         assertEquals(42, start.memory()[0x0400]);
         assertEquals(2, start.x());
         assertEquals(List.of(0x100f, 0x1000), start.callStack());
         assertEquals(List.of(0x1004, 0x100f, 0x100c, 0x100a, 0x1000),
               backend.history().stream().map(DebugBackend.Trace::pc).toList());
         assertEquals(0x1004, backend.back(true).pc());
         assertEquals(43, backend.execute(CONTINUE, Set.of(), NONE, () -> false, frame -> {}).memory()[0x0400]);
         var restarted = backend.restart();
         assertFalse(restarted.halted());
         assertEquals(start.pc(), restarted.pc());
         assertEquals(start.cycles(), restarted.cycles());
         assertEquals(start.callStack(), restarted.callStack());
         assertArrayEquals(start.memory(), restarted.memory());
      }
      try(DebugBackend backend = open(prg, 0x1000)) {
         assertEquals(0x1000, backend.initial().pc());
         assertEquals(0x1000, backend.restart().pc());
         assertTrue(backend.history().isEmpty());
      }
   }

   @Test
   void basicSysCallsMappedMainAndCanReturnThroughItsCaller() throws IOException {
      Path prg = Files.write(dir.resolve("sys.prg"), new byte[]{
            1, 8, 0x0b, 8, 10, 0, (byte)0x9e, '2', '0', '6', '1', 0, 0, 0,
            0x20, 0x11, 8, 0x60, (byte)0xe8, 0x60 // $080d JSR main, RTS, INX, RTS
      });
      Files.writeString(dir.resolve("sys.vs"), "al C:0811 .main\n");
      Files.writeString(dir.resolve("sys.c"), "i++;\n");
      Files.writeString(dir.resolve("sys.asm"), "// sys.c:1\ninx\n");
      Files.writeString(dir.resolve("sys.dbg"), "<Sources>\n1,sys.asm\n</Sources>\n$0811,$0811,1,2\n");
      try(DebugBackend backend = open(prg, null)) {
         var start = backend.initial();
         assertEquals(0x0811, start.pc());
         assertEquals(0, start.x());
         assertEquals(List.of(0x080d), start.callStack());
         var end = backend.execute(CONTINUE, Set.of(), NONE, () -> false, frame -> {});
         assertTrue(end.halted());
         assertEquals(1, end.x());
         assertEquals(0xff, end.sp());
      }
   }

   @Test
   void mappedGlobalInitializerAloneDoesNotTriggerStartup() throws IOException {
      Path prg = mappedProgram();
      Files.writeString(dir.resolve("init.c"), "char value = 42;\n");
      try(DebugBackend backend = open(prg, null)) {
         assertEquals(0x1000, backend.initial().pc());
         assertTrue(backend.history().isEmpty());
      }
   }

   @Test
   void unreachableMainRestoresTheUnmodifiedMachineAtEntry() throws IOException {
      Path prg = mappedProgram();
      byte[] bytes = Files.readAllBytes(prg);
      bytes[2 + 0x0f] = 0x4c; // JMP $100f instead of JSR main after initialization
      bytes[2 + 0x10] = 0x0f;
      Files.write(prg, bytes);
      try(DebugBackend backend = open(prg, null)) {
         var start = backend.initial();
         assertEquals(0x1000, start.pc());
         assertEquals(0, start.cycles());
         assertEquals(0x20, start.memory()[0x0400]);
         assertTrue(start.callStack().isEmpty());
         assertTrue(backend.history().isEmpty());
         assertFalse(start.halted());
      }
   }

   private static DebugBackend.Stop run(DebugBackend backend, String condition) throws IOException {
      return backend.execute(CONTINUE, Set.of(), new BreakConditions(List.of(condition)), () -> false, frame -> {});
   }

   @Test
   void repeatedChangesStopAtEachWriteAndSnapshotsRemainDetached() throws IOException {
      try(DebugBackend backend = open(null)) {
         var start = backend.initial();
         var first = run(backend, "changed(counter)");
         var second = run(backend, "changed(counter)");
         var end = run(backend, "changed(counter)");
         assertTrue(first.reason().contains("changed(counter)"));
         assertEquals(0x1010, first.pc());
         assertEquals(0x1010, second.pc());
         assertEquals(0x20, start.memory()[0x0400]);
         assertEquals(0x21, first.memory()[0x0400]);
         assertEquals(0x22, second.memory()[0x0400]);
         assertTrue(second.cycles() > first.cycles());
         assertNotNull(first.display());
         assertNotSame(first.display(), second.display());
         assertTrue(end.halted());
         assertEquals(0x1003, end.pc());
         assertTrue(end.callStack().isEmpty());
         assertArrayEquals(start.memory(), backend.restart().memory());
         assertTrue(backend.history().isEmpty());
         assertEquals(0x21, run(backend, "changed(counter)").memory()[0x0400]);
      }
   }

   @Test
   void conditionalCallCanResumePreviewAndRewindTheSecondWrite() throws IOException {
      try(DebugBackend backend = open(null)) {
         String condition = "call(draw) && %X == 1";
         var call = run(backend, condition);
         assertTrue(call.reason().contains("call(draw)"));
         assertEquals(0x100d, call.pc());
         assertEquals(List.of(0x1006, 0x1000), call.callStack());
         assertEquals(0x21, call.memory()[0x0400]);
         assertTrue(run(backend, condition).halted());

         var write = backend.history().stream().filter(t -> t.pc() == 0x100d).findFirst().orElseThrow();
         var preview = backend.inspectHistory(write.id());
         assertArrayEquals(call.memory(), preview.memory());
         assertEquals(call.cycles(), preview.cycles());
         assertEquals(0x100c, backend.back(true).pc());
         var restored = backend.rewind(write.id());
         assertFalse(restored.halted());
         assertEquals(call.callStack(), restored.callStack());
         assertEquals(call.pc(), restored.pc());
         assertEquals(call.cycles(), restored.cycles());
         assertArrayEquals(call.memory(), restored.memory());
         assertEquals(0x22, run(backend, "changed(counter)").memory()[0x0400]);
         assertEquals(0x21, preview.memory()[0x0400]);
      }
   }

   @Test
   void runningLoopPublishesLiveFrameAndPausesForInstructionStepping() throws IOException {
      try(DebugBackend backend = open(0x1011)) {
         var live = new AtomicReference<BufferedImage>();
         long start = System.nanoTime();
         var paused = backend.execute(CONTINUE, Set.of(), NONE,
               () -> live.get() != null || System.nanoTime() - start > TimeUnit.SECONDS.toNanos(5),
               live::set);
         assertNotNull(live.get());
         assertNotSame(live.get(), paused.display());
         assertFalse(paused.halted());
         assertEquals("Paused", paused.reason());
         assertEquals(0x1011, paused.pc());
         var next = backend.execute(INSTRUCTION, Set.of(), NONE, () -> false, frame -> {});
         assertEquals(paused.cycles() + 3, next.cycles());
         assertEquals(paused.pc(), next.pc());
      }
   }
}
