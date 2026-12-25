package kickc.debugger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static kickc.debugger.DebugSession.Mode.*;
import static org.junit.jupiter.api.Assertions.*;

class DebugSessionTest {
   @TempDir Path dir;

   private Path program(int... bytes) throws IOException {
      byte[] prg = new byte[bytes.length + 2];
      prg[0] = 1;
      prg[1] = 8;
      for(int i = 0; i < bytes.length; i++) prg[i + 2] = (byte) bytes[i];
      return Files.write(dir.resolve("prog.prg"), prg);
   }

   private DebugSession nestedCalls() throws IOException {
      Path prg = program(0x20, 0x05, 0x08, 0, // RT entry JSR $0805, BRK
                         0x20, 0x09, 0x08, 0x60, // JSR $0809, RTS
                         0xa9, 0x42, 0x8d, 0, 4, 0x60); // LDA #$42, STA $0400, RTS
      return new DebugSession(new Rt6502Target(prg, null), DebugMap.empty());
   }

   private static String run(DebugSession session, DebugSession.Mode mode) {
      return session.execute(mode, Set.of(), () -> false);
   }

   @Test
   void nestedStepsTrackCallsAndStopOnTheOuterRts() throws IOException {
      var session = nestedCalls();
      var cpu = session.target();
      run(session, INTO);
      assertEquals(0x0805, cpu.pc());
      assertEquals(List.of(0x0801), session.callStack());
      run(session, OVER);
      assertEquals(0x0808, cpu.pc());
      assertEquals(0x42, cpu.memory()[0x0400]);
      assertEquals(0xfd, cpu.sp());
      assertFalse(session.halted());
      String stop = run(session, OUT);
      assertTrue(stop.contains("RTS"));
      assertEquals(0x0804, cpu.pc());
      assertTrue(session.callStack().isEmpty());
      assertTrue(session.halted());
      assertEquals(stop, run(session, CONTINUE));
      assertEquals(0x0804, cpu.pc());

      session.reset();
      assertFalse(session.halted());
      assertEquals(0, cpu.cycles());
      assertEquals(0x20, cpu.memory()[0x0400]);
      assertEquals(0xff, cpu.sp());
      assertEquals(0x0801, cpu.pc());
   }

   @Test
   void breakpointInsideStepOverAndResumeWithStepOut() throws IOException {
      var session = nestedCalls();
      run(session, INSTRUCTION);
      String stop = session.execute(OVER, Set.of(0x080b), () -> false);
      assertTrue(stop.contains("$080B"));
      assertEquals(List.of(0x0805, 0x0801), session.callStack());
      assertEquals(0x42, session.target().a());
      assertEquals(0x20, session.target().memory()[0x0400]);
      run(session, OUT);
      assertEquals(0x0808, session.target().pc());
      assertEquals(List.of(0x0801), session.callStack());
      session.reset();
      assertTrue(session.callStack().isEmpty());
   }

   @Test
   void entryBreakpointResumesExactlyOneIterationAndLoopCanPause() throws IOException {
      Path prg = program(0x4c, 1, 8); // JMP $0801
      var session = new DebugSession(new Rt6502Target(prg, null), DebugMap.empty());
      var cpu = session.target();
      var stops = Set.of(0x0801);
      assertTrue(session.execute(CONTINUE, stops, () -> cpu.cycles() >= 30).contains("$0801"));
      assertEquals(0, cpu.cycles());
      assertTrue(session.execute(CONTINUE, stops, () -> cpu.cycles() >= 30).contains("$0801"));
      assertEquals(3, cpu.cycles());
      assertEquals("Paused", session.execute(CONTINUE, Set.of(), () -> cpu.cycles() >= 30));
      assertEquals(30, cpu.cycles());
      assertFalse(session.halted());
   }

   @Test
   void brkUsesRtStopInsteadOfVectoringAndFaultsAreReported() throws IOException {
      var session = new DebugSession(new Rt6502Target(program(0), null), DebugMap.empty());
      assertTrue(run(session, INSTRUCTION).contains("BRK"));
      assertEquals(0x0802, session.target().pc());
      assertEquals(7, session.target().cycles());
      assertTrue(session.halted());
      var fault = new DebugSession(new Rt6502Target(program(2), null), DebugMap.empty());
      assertTrue(run(fault, CONTINUE).contains("$0801"));
      assertTrue(fault.halted());
   }

   @Test
   void basicSysSimulatesCallerWhileExplicitEntryWins() throws IOException {
      Path prg = program(0x0b, 8, 10, 0, 0x9e, '2', '0', '6', '1', 0, 0, 0,
                         0x20, 0x12, 8, 0xe8, 0x60, 0xc8, 0x60); // JSR $0812, INX, RTS, INY, RTS
      var cpu = new Rt6502Target(prg, null);
      assertEquals(0x080d, cpu.pc());
      assertEquals(0xfd, cpu.sp());
      var session = new DebugSession(cpu, DebugMap.empty());
      assertTrue(run(session, CONTINUE).contains("RTS"));
      assertEquals(1, cpu.x());
      assertEquals(1, cpu.y());
      assertEquals(0xff, cpu.sp());
      assertEquals(0x0812, new Rt6502Target(prg, 0x0812).pc());
      assertThrows(IllegalArgumentException.class, () -> new Rt6502Target(prg, 65536));
      Path truncated = program(0x0b, 8, 10, 0, 0x9e, '2', '0', '6', '1', 0, 0, 0);
      assertEquals(0x0801, new Rt6502Target(truncated, null).pc());
   }

   @Test
   void sourceStepGroupsInstructionsOnTheSameCLine() throws IOException {
      Path prg = program(0xa9, 1, 0x85, 2, 0xe8, 0);
      Files.writeString(dir.resolve("prog.c"), "counter = 1;\ni++;\n");
      Files.writeString(dir.resolve("prog.asm"), "// prog.c:1\nlda #1\nsta 2\n// prog.c:2\ninx\n");
      Files.writeString(dir.resolve("prog.dbg"), """
              <C64debugger version="1.0">
              <Sources>
              1,prog.asm
              </Sources>
              <Segment>
              <Block>
              $0801,$0802,1,2,1,2,6
              $0803,$0804,1,3,1,3,5
              $0805,$0805,1,5,1,5,3
              </Block>
              </Segment>
              </C64debugger>
              """);
      var session = new DebugSession(new Rt6502Target(prg, null), DebugMap.load(prg));
      run(session, INTO);
      assertEquals(0x0805, session.target().pc());
      assertEquals(1, session.target().memory()[2]);
      assertEquals(0, session.target().x());
      session.back(false);
      assertEquals(0x0801, session.target().pc());
      assertEquals(0, session.target().memory()[2]);
      assertFalse(session.canRewind());
      session.reset();
      run(session, INSTRUCTION);
      assertEquals(0x0803, session.target().pc());
   }

   @Test
   void sourceAndMachineStepsDifferAcrossCallsAndUnmappedInstructions() throws IOException {
      Path prg = program(0x20, 0x08, 8, 0xea, 0xe8, 0xc8, 0, // JSR $0808, NOP, INX, INY, BRK
                         0xea, 0xa9, 0x42, 0x60,             // NOP, LDA #$42, RTS
                         0x20, 1, 8, 0);                     // Outer RT caller at $080C
      Files.writeString(dir.resolve("prog.c"), "x = f();\ny++;\nreturn 0x42;\n");
      Files.writeString(dir.resolve("prog.asm"), """
            // prog.c:1
            jsr f
            // @kickc {}
            nop
            // prog.c:1
            inx
            // prog.c:2
            iny
            // @kickc {}
            f: nop
            // prog.c:3
            lda #$42
            rts
            """);
      Files.writeString(dir.resolve("prog.dbg"), """
            <Sources>
            1,prog.asm
            </Sources>
            $0801,$0803,1,2,1
            $0804,$0804,1,4,1
            $0805,$0805,1,6,1
            $0806,$0806,1,8,1
            $0808,$0808,1,10,1
            $0809,$080a,1,12,1
            $080b,$080b,1,13,1
            """);
      var session = new DebugSession(new Rt6502Target(prg, 0x080c), DebugMap.load(prg));
      var cpu = session.target();
      run(session, INSTRUCTION);
      run(session, INSTRUCTION);
      assertEquals(0x0808, cpu.pc());
      run(session, INSTRUCTION_OUT);
      assertEquals(0x0804, cpu.pc());
      run(session, OVER);
      assertEquals(0x0805, cpu.pc());
      session.reset();
      run(session, INSTRUCTION);
      run(session, INSTRUCTION_OVER);
      assertEquals(0x0804, cpu.pc());
      session.reset();
      run(session, INSTRUCTION);
      run(session, INTO);
      assertEquals(0x0809, cpu.pc());
      run(session, OUT);
      assertEquals(0x0805, cpu.pc());
      session.reset();
      run(session, INSTRUCTION);
      run(session, OVER);
      assertEquals(0x0806, cpu.pc());
      assertEquals(1, cpu.x());
      assertEquals(0x42, cpu.a());
      session.back(false);
      assertEquals(0x0801, cpu.pc());
      assertEquals(0, cpu.x());
      session.reset();
      run(session, INSTRUCTION);
      assertTrue(session.execute(OVER, Set.of(0x0804), () -> false).contains("$0804"));
      assertEquals(0x0804, cpu.pc());
   }

   @Test
   void historyRestoresStackRegistersRamAndHaltWithoutChangingOldTrace() throws IOException {
      var session = nestedCalls();
      var cpu = session.target();
      run(session, CONTINUE);
      var traces = session.history();
      assertEquals(6, traces.size());
      assertEquals(0x0808, traces.get(0).pc());
      assertTrue(traces.get(2).changes().contains("$0400=$42"));
      assertTrue(traces.get(3).changes().contains("A=$42"));
      long total = cpu.cycles();
      long beforeStore = traces.get(2).id();
      DebugState preview = session.inspectHistory(beforeStore);
      assertEquals(0x080b, preview.pc());
      assertEquals(0x42, preview.a());
      assertEquals(0x20, preview.memory()[0x0400]);
      assertTrue(session.halted());
      assertEquals(0x42, cpu.memory()[0x0400]);
      session.back(true);
      assertFalse(session.halted());
      assertEquals(List.of(0x0801), session.callStack());
      session.rewind(beforeStore);
      assertEquals(List.of(0x0805, 0x0801), session.callStack());
      assertEquals(3, session.history().size());
      assertEquals(0xfb, cpu.sp());
      assertArrayEquals(preview.memory(), cpu.memory());
      assertEquals(preview.cycles(), cpu.cycles());
      assertEquals(0x080b, cpu.pc());
      run(session, CONTINUE);
      assertEquals(total, cpu.cycles());
      assertEquals(0x42, cpu.memory()[0x0400]);
      assertEquals(0x20, preview.memory()[0x0400]);
      assertTrue(session.history().get(0).id() > traces.get(0).id());
      assertNull(session.inspectHistory(beforeStore));
      session.reset();
      assertFalse(session.canRewind());
      assertTrue(session.history().isEmpty());
   }

   @Test
   void boundedHistoryAcrossCheckpointsReplaysAndBranches() throws IOException {
      // INC $02, JMP $0801. Each pair takes 8 cycles.
      var session = new DebugSession(new Rt6502Target(program(0xe6, 2, 0x4c, 1, 8), null), DebugMap.empty());
      var cpu = session.target();
      session.execute(CONTINUE, Set.of(), () -> cpu.cycles() >= 24000);
      var history = session.history();
      assertEquals(4096, history.size());
      assertNull(session.inspectHistory(1));
      long before = history.get(1000).id();
      session.rewind(before);
      assertEquals(0x0803, cpu.pc());
      assertEquals(2499 * 8 + 5, cpu.cycles());
      assertEquals(2500 & 255, cpu.memory()[2] & 255);
      session.back(false);
      assertEquals(2499 * 8, cpu.cycles());
      assertEquals(2499 & 255, cpu.memory()[2] & 255);
      session.execute(CONTINUE, Set.of(), () -> cpu.cycles() >= 24000);
      assertEquals(3000 & 255, cpu.memory()[2] & 255);
      assertTrue(session.history().get(0).id() > history.get(0).id());
   }

   @Test
   void oldestVisibleInstructionReplaysFromAnExpiredCheckpointPrefixAndAcceptsInput() throws IOException {
      var session = new DebugSession(new Rt6502Target(program(0xe6, 2, 0x4c, 1, 8), null), DebugMap.empty());
      var cpu = session.target();
      session.execute(CONTINUE, Set.of(), () -> cpu.cycles() >= 24000);
      long oldest = session.history().get(4095).id();
      assertEquals(6000 - 4096 + 1, oldest);
      assertNull(session.inspectHistory(oldest - 1));
      var preview = session.inspectHistory(oldest);
      assertEquals(952 * 8, preview.cycles());
      assertEquals(952 & 255, preview.peek(2));
      session.rewind(oldest);
      assertFalse(session.canRewind());
      assertTrue(session.history().isEmpty());
      cpu.memory()[2] = 17;
      session.inputChanged();
      run(session, INSTRUCTION);
      session.back(true);
      assertFalse(session.canRewind());
      assertEquals(preview.cycles(), cpu.cycles());
      assertEquals(17, cpu.peek(2));
      session.execute(CONTINUE, Set.of(), () -> cpu.cycles() >= 32000);
      assertEquals(4096, session.history().size());

      // Rapid external changes must also bound the number of short checkpoints.
      for(int i = 0; i < 20; i++) {
         cpu.memory()[2] = (byte)i;
         session.inputChanged();
         run(session, INSTRUCTION);
      }
      var history = session.history();
      assertEquals(16, history.size());
      assertEquals(4, session.inspectHistory(history.getLast().id()).peek(2));
      assertEquals(19, session.inspectHistory(history.getFirst().id()).peek(2));
   }
}
