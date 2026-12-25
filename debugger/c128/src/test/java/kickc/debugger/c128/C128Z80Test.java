package kickc.debugger.c128;

import kickc.debugger.BreakConditions;
import kickc.debugger.DebugBackend;
import kickc.debugger.DebugMap;
import kickc.debugger.DebugProcessor;
import kickc.debugger.DebugSession;
import kickc.debugger.RtBackend;
import kickc.debugger.Variables;
import kickc.runtime.c128.C128Roms;
import kickc.runtime.c128.InProcessC128Runtime;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static kickc.debugger.DebugSession.Mode.*;
import static org.junit.jupiter.api.Assertions.*;

class C128Z80Test {
   private static byte[] code(String hex) { return HexFormat.of().parseHex(hex.replace(" ", "")); }

   private static RtBackend open(InProcessC128Runtime board) throws IOException {
      var target = new C128Target(board, null, true, "test");
      return new RtBackend(target, null, DebugMap.empty(), Variables.empty());
   }

   private static DebugBackend.Stop run(RtBackend backend, DebugSession.Mode mode, Set<Integer> stops, String... rules) {
      var budget = new AtomicInteger(1000);
      var result = backend.execute(mode, stops, new BreakConditions(List.of(rules)),
            () -> budget.decrementAndGet() <= 0, frame -> {});
      assertTrue(budget.get() > 0, "Z80 did not stop");
      return result;
   }

   private static InProcessC128Runtime board(byte[] kernal) {
      return new InProcessC128Runtime(new C128Roms(new byte[16384], new byte[16384], kernal, new byte[8192]), true);
   }

   @Test void conditionalCallsRegisterWatchesAndRewindUseZ80State() throws IOException {
      var machine = board(new byte[16384]);
      // LD HL,$1234 / XOR A / CALL NZ (not taken) / CALL Z / HALT / INC HL / RET
      machine.loadZ80(code("213412 af c40b01 cc0b01 76 23 c9"), 0x100);
      try(var backend = open(machine)) {
         var start = backend.initial();
         assertEquals("ld hl,$1234", start.processor().decode(start, 0x100).text());
         var hl = run(backend, CONTINUE, Set.of(), "%HL == $1234");
         assertEquals(0x103, hl.pc());
         assertEquals(0, start.processor().register(start, "HL").value());
         assertEquals(0x104, run(backend, INSTRUCTION, Set.of()).pc());
         assertEquals(0x107, run(backend, INSTRUCTION_OVER, Set.of()).pc());
         var sub = run(backend, CONTINUE, Set.of(0x10b));
         assertEquals(List.of(0x107), sub.callStack());
         assertEquals(0xfffd, sub.sp());
         assertEquals(0x0a, sub.peek(sub.sp()));
         var ret = run(backend, INSTRUCTION_OUT, Set.of());
         assertEquals(0x10a, ret.pc());
         assertEquals(0x1235, ret.processor().register(ret, "HL").value());
         assertTrue(backend.history().stream().anyMatch(t -> t.changes().contains("HL=$1235")));
         assertEquals(0x10c, backend.back(true).pc());
         assertEquals(0x100, backend.restart().pc());
      }
   }

   @Test void stepOverSurvivesAStackSwitchAndAnInlineCallThatDiscardsItsReturnAddress() throws IOException {
      var machine = board(new byte[16384]);
      // CALL $0104, HALT. Save SP, switch to a private stack, CALL $010E,
      // POP HL instead of returning, restore SP, RET to the original caller.
      machine.loadZ80(code("cd0401 76 ed730030 310040 cd0e01 e1 ed7b0030 c9"), 0x100);
      try(var backend = open(machine)) {
         var done = run(backend, INSTRUCTION_OVER, Set.of());
         assertEquals(0x103, done.pc());
         assertTrue(done.callStack().isEmpty());
         assertEquals(0x113, backend.back(true).pc());
         assertEquals(0x103, run(backend, INSTRUCTION_OUT, Set.of()).pc());
      }
   }

   @Test void handoffChangesDecoderAndMemoryViewAndReplaysAcrossProcessors() throws IOException {
      var kernal = new byte[16384];
      var bios = code("0105d5 3e31 ed79 3e42 320020 76");
      var nativeCode = code("a930 8d05d5");
      System.arraycopy(bios, 0, kernal, 0x1000, bios.length);
      System.arraycopy(nativeCode, 0, kernal, 0x2000, nativeCode.length);
      kernal[0x3ffd] = (byte)0xe0;
      var machine = board(kernal);
      machine.powerOn();
      try(var backend = open(machine)) {
         assertInstanceOf(Z80Processor.class, backend.initial().processor());
         var handoff = run(backend, CONTINUE, Set.of(0xe000));
         assertSame(DebugProcessor.MOS, handoff.processor());
         assertEquals(0xa9, handoff.peek(handoff.pc()));
         var back = backend.back(true);
         assertInstanceOf(Z80Processor.class, back.processor());
         assertEquals(5, back.pc());
         assertEquals(1, back.peek(0));
         assertEquals(handoff.cycles(), run(backend, INSTRUCTION, Set.of()).cycles());
         var z80 = run(backend, CONTINUE, Set.of(7));
         assertInstanceOf(Z80Processor.class, z80.processor());
         assertEquals(0x31, z80.a());
         assertEquals(0x42, run(backend, CONTINUE, Set.of(), "changed($2000)").peek(0x2000));
         assertTrue(backend.history().stream().noneMatch(t -> t.changes().contains("Runtime error")));
         assertSame(DebugProcessor.MOS, backend.inspectHistory(backend.history().stream()
               .filter(t -> t.pc() == 0xe000).findFirst().orElseThrow().id()).processor());
      }
   }
}
