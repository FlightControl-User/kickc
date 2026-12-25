package kickc.debugger.vic20;

import kickc.debugger.BreakConditions;
import kickc.debugger.DebugBackend;
import kickc.debugger.DebugMap;
import kickc.debugger.DebugSession;
import kickc.debugger.RtBackend;
import kickc.debugger.Variables;
import kickc.runtime.JoystickBridge;
import kickc.runtime.vic20.InProcessVic20Runtime;
import kickc.runtime.vic20.Vic20Model;
import kickc.runtime.vic20.Vic20Roms;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static kickc.debugger.DebugSession.Mode.CONTINUE;
import static kickc.debugger.DebugSession.Mode.INSTRUCTION;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.abort;

class Vic20TargetTest {
   @TempDir Path temp;

   /** Reset at $E000, jump to the editor's wait point and simulate BASIC's JSR. */
   static InProcessVic20Runtime board(Vic20Model model, int entry) {
      byte[] kernal = new byte[8192];
      kernal[0x1ffd] = (byte)0xe0;
      kernal[0] = 0x4c;
      kernal[1] = (byte)0xe8;
      kernal[2] = (byte)0xe5;
      kernal[0x5e8] = 0x20;
      kernal[0x5e9] = (byte)entry;
      kernal[0x5ea] = (byte)(entry >>> 8);
      return new InProcessVic20Runtime(model, new Vic20Roms(new byte[8192], kernal, new byte[4096]));
   }

   private Path sys(Vic20Model model, String body) throws IOException {
      int page = model.basicStart() >> 8, entry = model.basicStart() + 12;
      String digits = HexFormat.of().formatHex(Integer.toString(entry).getBytes(java.nio.charset.StandardCharsets.US_ASCII));
      String line = "01%02x0b%02x0a009e%s000000".formatted(page, page, digits);
      return Files.write(temp.resolve("test.prg"), HexFormat.of().parseHex(line + body.replace(" ", "")));
   }

   private static RtBackend open(InProcessVic20Runtime machine, Path program) throws IOException {
      return new RtBackend(new Vic20Target(program, null, machine, null), null, DebugMap.empty(), Variables.empty());
   }

   private static DebugBackend.Stop run(RtBackend backend, DebugSession.Mode mode, Set<Integer> stops, String... rules) {
      var budget = new AtomicInteger(10000);
      var result = backend.execute(mode, stops, new BreakConditions(List.of(rules)),
            () -> budget.decrementAndGet() <= 0, image -> {});
      assertTrue(budget.get() > 0, "Instruction budget exhausted");
      return result;
   }

   static List<Vic20Model> presets() { return Vic20Model.presets(); }

   @ParameterizedTest @MethodSource("presets")
   void firmwareStepsAndRewindsAtReset(Vic20Model model) throws IOException {
      try(var backend = open(board(model, 0), null)) {
         var start = backend.initial();
         assertEquals(0xe000, start.pc());
         assertEquals(model.standard().width, start.display().getWidth());
         assertEquals(model.standard().height, start.display().getHeight());
         assertEquals(model, assertInstanceOf(Vic20Snapshot.class, backend.devices()).model());
         assertEquals(0xe5e8, run(backend, INSTRUCTION, Set.of()).pc());
         assertArrayEquals(start.memory(), backend.back(true).memory());
         assertEquals(start.cycles(), backend.restart().cycles());
      }
   }

   @ParameterizedTest @ValueSource(strings = {"vic20", "vic20_3k", "vic20_8k", "vic20_35k", "vic20_b05_ntsc"})
   void sysEntryBreakpointsAndHistoryFollowTheExpansion(String id) throws IOException {
      var model = Vic20Model.parse(id);
      int entry = model.basicStart() + 12;
      var machine = board(model, entry);
      // LDA #$2A, STA $A000, STA $9400, STA $900E, RTS.
      try(var backend = open(machine, sys(model, "a92a 8d00a0 8d0094 8d0e90 60"))) {
         var start = backend.initial();
         assertEquals(entry, start.pc());
         var before = run(backend, CONTINUE, Set.of(entry + 8));
         assertEquals(entry + 8, before.pc());
         assertEquals(10, before.peek(0x9400) & 15);
         assertTrue(backend.history().stream().anyMatch(trace -> trace.changes().contains("$9400=$0A")));
         if(model.memory().hasBlock(5)) {
            assertEquals(42, before.peek(0xa000));
            assertTrue(backend.history().stream().anyMatch(trace -> trace.changes().contains("$A000=$2A")));
         } else assertEquals(0, machine.getMemory()[0xa000]);
         var after = run(backend, CONTINUE, Set.of(), "changed($900e)");
         assertEquals(entry + 11, after.pc());
         assertEquals(42, after.peek(0x900e));
         assertArrayEquals(before.memory(), backend.back(true).memory());
         assertArrayEquals(after.memory(), run(backend, INSTRUCTION, Set.of()).memory());
         assertTrue(run(backend, CONTINUE, Set.of()).halted());
         assertArrayEquals(start.memory(), backend.restart().memory());
         assertTrue(backend.history().isEmpty());
      }
   }

   @Test void queuedInputsReachBothViasAndReplay() throws IOException {
      var model = Vic20Model.PAL;
      // Select PB0 as the keyboard column. RESTORE is wired to CA1 on VIA 1.
      var file = Files.write(temp.resolve("raw.prg"), HexFormat.of().parseHex("0018a9ff8d2291a9fe8d209160"));
      try(var backend = open(board(model, 0x1800), file)) {
         assertEquals(0x1800, backend.initial().pc());
         backend.input(target -> {
            var vic = (Vic20Target)target;
            vic.key(0, 3, true);
            vic.joystick(1, JoystickBridge.FIRE);
            vic.restoreKey(true);
         });
         var stop = run(backend, CONTINUE, Set.of(0x180a));
         assertEquals(0, stop.peek(0x9111) & 32);
         assertEquals(2, stop.peek(0x911d) & 2);
         assertEquals(0xf7, stop.peek(0x9121));
         backend.back(true);
         assertArrayEquals(stop.memory(), run(backend, INSTRUCTION, Set.of()).memory());
         assertEquals(255, backend.restart().peek(0x9121));
      }
   }

   @ParameterizedTest @ValueSource(strings = {"vic20", "vic20_3k_ntsc", "vic20_8k", "vic20_35k_ntsc"})
   void stockFirmwareReturnsToBasic(String id) throws IOException {
      var model = Vic20Model.parse(id);
      Path local = Path.of("../../runtime/vic20/roms");
      Vic20Roms roms;
      try {
         roms = Files.isDirectory(local) ? Vic20Roms.load(local, model) : Vic20Roms.discover(model);
      } catch(IOException missing) {
         abort(missing.getMessage());
         return;
      }
      var machine = new InProcessVic20Runtime(model, roms);
      try(var backend = open(machine, sys(model, "a92a 8d0003 60"))) {
         assertEquals(model.basicStart() + 12, backend.initial().pc());
         var end = run(backend, CONTINUE, Set.of());
         assertTrue(end.halted());
         assertTrue(end.reason().contains("BASIC"));
         assertEquals(42, end.peek(0x0300));
      }
   }
}
