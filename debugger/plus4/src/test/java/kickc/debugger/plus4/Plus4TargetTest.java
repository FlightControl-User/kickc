package kickc.debugger.plus4;

import kickc.debugger.BreakConditions;
import kickc.debugger.DebugBackend;
import kickc.debugger.DebugMap;
import kickc.debugger.DebugSession;
import kickc.debugger.RtBackend;
import kickc.debugger.Variables;
import kickc.ic.Ted;
import kickc.runtime.plus4.Plus4Model;
import kickc.runtime.plus4.Plus4Roms;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static kickc.debugger.DebugSession.Mode.*;
import static kickc.runtime.plus4.Plus4Model.C16;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

public class Plus4TargetTest {
   @TempDir Path temp;

   /** Reset at $E000, jump to the PAL editor wait loop, and simulate BASIC's JSR. */
   public static void installFirmware(Path directory, int entry) throws IOException {
      Files.createDirectories(directory);
      byte[] basic = new byte[16384], kernal = new byte[16384];
      basic[2] = 0x5a;
      kernal[0x3ffd] = (byte)0xe0;
      kernal[0x2000] = 0x4c;
      kernal[0x2001] = 0x0a;
      kernal[0x2002] = (byte)0xd9;
      kernal[0x190a] = 0x20;
      kernal[0x190b] = (byte)entry;
      kernal[0x190c] = (byte)(entry >>> 8);
      Files.write(directory.resolve("basic.rom"), basic);
      Files.write(directory.resolve("kernal.rom"), kernal);
   }

   private Path program(String hex) throws IOException {
      return Files.write(temp.resolve("test.prg"), HexFormat.of().parseHex(hex.replace(" ", "")));
   }

   private RtBackend open(Plus4Model model, Path program, int entry) throws IOException {
      installFirmware(temp, entry);
      var target = new Plus4Target(program, null, model, Plus4Roms.load(temp, model), null);
      return new RtBackend(target, null, DebugMap.empty(), Variables.empty());
   }

   private static DebugBackend.Stop run(RtBackend backend, DebugSession.Mode mode, Set<Integer> stops, String... rules) {
      var budget = new AtomicInteger(10000);
      var result = backend.execute(mode, stops, new BreakConditions(List.of(rules)),
            () -> budget.decrementAndGet() <= 0, image -> {});
      assertTrue(budget.get() > 0, "Instruction budget exhausted");
      return result;
   }

   @ParameterizedTest @EnumSource(Plus4Model.class)
   void firmwareCanStepAndRestartWithoutAPrg(Plus4Model model) throws IOException {
      try(var backend = open(model, null, 0x100d)) {
         var start = backend.initial();
         assertEquals(0xe000, start.pc());
         assertEquals("mos7501", start.cpu().id());
         assertEquals(Ted.FULL_SCREEN_WIDTH, start.display().getWidth());
         assertEquals(Ted.FULL_SCREEN_HEIGHT, start.display().getHeight());
         assertInstanceOf(Plus4Snapshot.class, backend.devices());
         assertEquals(0xd90a, run(backend, INSTRUCTION, Set.of()).pc());
         assertEquals(0xe000, backend.back(true).pc());
         assertEquals(start.cycles(), backend.restart().cycles());
      }
   }

   @ParameterizedTest @EnumSource(Plus4Model.class)
   void sysEntryBreakpointsAndHistoryFollowTheActiveMemoryMap(Plus4Model model) throws IOException {
      // 10 SYS4109. Call a subroutine to write a C16 mirror, write under BASIC and switch ROM out and in.
      var file = program("0110 0b10 0a00 9e34313039 000000 201110 60 a922 8d004c a933 8d0280 8d3fff 8d3eff 60");
      try(var backend = open(model, file, 0x100d)) {
         var start = backend.initial();
         assertEquals(0x100d, start.pc());
         assertEquals('R', start.peek(0x527));
         var before = run(backend, CONTINUE, Set.of(0x101b));
         assertEquals(List.of(0x100d), before.callStack());
         assertEquals(0x22, before.peek(0x4c00));
         assertEquals(model == C16 ? 0x22 : 0, before.peek(0xc00));
         assertEquals(0x5a, before.peek(0x8002));
         var after = run(backend, CONTINUE, Set.of(), "changed($8002)");
         assertEquals(0x101e, after.pc());
         assertEquals(0x33, after.peek(0x8002));
         String physical = model == C16 ? "$0002=$33" : "$8002=$33";
         assertTrue(backend.history().stream().anyMatch(trace -> trace.changes().contains(physical)));
         assertArrayEquals(before.memory(), backend.back(true).memory());
         assertArrayEquals(after.memory(), run(backend, INSTRUCTION, Set.of()).memory());
         var returned = run(backend, INSTRUCTION_OUT, Set.of());
         assertEquals(0x1010, returned.pc());
         assertEquals(0x5a, returned.peek(0x8002));
         assertTrue(run(backend, CONTINUE, Set.of()).halted());
         assertArrayEquals(start.memory(), backend.restart().memory());
         assertTrue(backend.history().isEmpty());
      }
   }

   @ParameterizedTest @EnumSource(Plus4Model.class)
   void rawPrgSamplesQueuedInputsAndReplaysTedLatch(Plus4Model model) throws IOException {
      var file = program("0020 a97f 8d30fd a9ff 8d08ff 8d30fd a9fb 8d08ff 60");
      try(var backend = open(model, file, 0x2000)) {
         assertEquals('S', backend.initial().peek(0x527));
         backend.input(target -> ((Plus4Target)target).key(7, 4, true));
         assertEquals(0xef, run(backend, CONTINUE, Set.of(0x200a)).peek(0xff08));
         backend.input(target -> ((Plus4Target)target).joystick(1, 17));
         assertEquals(0xbe, run(backend, CONTINUE, Set.of(0x2012)).peek(0xff08));
         assertEquals(0xef, backend.back(true).peek(0xff08));
         assertEquals(0xbe, run(backend, INSTRUCTION, Set.of()).peek(0xff08));
         assertEquals(0xff, backend.restart().peek(0xff08));
      }
   }

   @ParameterizedTest @EnumSource(Plus4Model.class)
   void stockFirmwareReturnsToBasic(Plus4Model model) throws IOException {
      Path roms = Path.of("../..", "runtime", "plus4", "roms");
      if(!Files.isDirectory(roms)) roms = Path.of("runtime", "plus4", "roms");
      assumeTrue(Files.isRegularFile(roms.resolve("kernal-318004-05.bin")), "Run runtime/plus4/FetchRoms.java");
      var file = program("0110 0b10 0a00 9e34313039 000000 a92a 8d000c 60");
      var target = new Plus4Target(file, null, model, Plus4Roms.load(roms, model), null);
      try(var backend = new RtBackend(target, null, DebugMap.empty(), Variables.empty())) {
         assertEquals(0x100d, backend.initial().pc());
         var end = run(backend, CONTINUE, Set.of());
         assertTrue(end.halted());
         assertTrue(end.reason().contains("BASIC"));
         assertEquals(42, end.peek(0xc00));
      }
   }
}
