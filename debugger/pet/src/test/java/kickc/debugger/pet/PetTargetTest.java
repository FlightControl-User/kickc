package kickc.debugger.pet;

import kickc.debugger.BreakConditions;
import kickc.debugger.DebugBackend;
import kickc.debugger.DebugMap;
import kickc.debugger.DebugSession;
import kickc.debugger.Rt6502Target;
import kickc.debugger.RtBackend;
import kickc.debugger.Variables;
import kickc.runtime.PrgLoader;
import kickc.runtime.pet.PetModel;
import kickc.runtime.pet.PetRoms;

import org.junit.jupiter.api.Test;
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
import static kickc.runtime.pet.PetModel.*;
import static org.junit.jupiter.api.Assertions.*;

class PetTargetTest {
   @TempDir Path temp;

   // Enter the editor wait loop directly and emulate BASIC's JSR with synthetic ROMs.
   static PetRoms firmware(PetModel model, int entry) {
      int wait = switch(model.basicVersion()) {
         case 1 -> 0x297;
         case 2 -> 0x29d;
         default -> 0xbf;
      };
      byte[] editor = new byte[2048], kernal = new byte[4096];
      kernal[0xffc] = (byte)wait;
      kernal[0xffd] = (byte)(0xe0 + (wait >>> 8));
      editor[wait] = 0x20;
      editor[wait + 1] = (byte)entry;
      editor[wait + 2] = (byte)(entry >>> 8);
      return new PetRoms(model, new byte[0xe000 - model.basicStart()], editor, kernal, new byte[2048]);
   }

   private Path program(PetModel model, String code) throws IOException {
      String header = model == PET2001 ? "000400" : "0104";
      byte[] bytes = HexFormat.of().parseHex(header + "0b040a009e31303337000000" + code.replace(" ", ""));
      return Files.write(temp.resolve("test.prg"), bytes);
   }

   private RtBackend open(PetModel model, String code) throws IOException {
      Path file = program(model, code);
      var map = DebugMap.load(file);
      var target = new PetTarget(file, null, firmware(model, 0x040d));
      return new RtBackend(target, null, map, Variables.load(file, map));
   }

   private static DebugBackend.Stop run(RtBackend backend, DebugSession.Mode mode, Set<Integer> stops, String... rules) {
      var budget = new AtomicInteger(10000);
      var result = backend.execute(mode, stops, new BreakConditions(List.of(rules)),
            () -> budget.decrementAndGet() <= 0, image -> {});
      assertTrue(budget.get() > 0, "PET instruction budget exhausted");
      return result;
   }

   @Test void videoClockPublishesOneFrameAtEachBoardBoundary() throws Exception {
      var file = program(PET8032, "4c0d04");
      var target = new PetTarget(file, null, firmware(PET8032, 0x040d));
      var clock = target.frameClock();
      assertFalse(clock.nextFrame());
      target.board.runFrames(1);
      assertTrue(clock.nextFrame());
      assertFalse(clock.nextFrame());
      target.board.runFrames(1);
      assertTrue(clock.nextFrame());
      assertFalse(target.frameClock().nextFrame());
   }

   @ParameterizedTest
   @EnumSource(PetModel.class)
   void sysEntryBreakpointRewindAndRestart(PetModel model) throws IOException {
      // $040d JSR $0411, RTS. Subroutine writes a screen cell.
      try(var backend = open(model, "201104 60 a92a 8d0080 60")) {
         var start = backend.initial();
         assertEquals(0x040d, start.pc());
         assertEquals("mos6502x", start.cpu().id());
         assertEquals(model.columns() * 8, start.display().getWidth());
         assertEquals(model, ((PetSnapshot)backend.devices()).model());
         assertEquals(4, start.peek(model == PET2001 ? 0x20d : 0x9e));
         if(model.ramSize() < 32768) assertEquals(255, start.peek(model.ramSize()));
         var hit = run(backend, CONTINUE, Set.of(0x0413));
         assertEquals(List.of(0x040d), hit.callStack());
         assertEquals(0x0413, hit.pc());
         var written = run(backend, INSTRUCTION, Set.of());
         assertEquals(42, written.peek(0x8000));
         assertEquals(model.columns() == 40 ? 42 : 0, written.peek(0x8400));
         assertArrayEquals(hit.memory(), backend.back(true).memory());
         assertEquals(0x0410, run(backend, INSTRUCTION_OUT, Set.of()).pc());
         var exit = run(backend, CONTINUE, Set.of());
         assertTrue(exit.halted());
         assertTrue(exit.reason().contains("BASIC"));
         var restart = backend.restart();
         assertEquals(start.cycles(), restart.cycles());
         assertArrayEquals(start.memory(), restart.memory());
         assertTrue(backend.history().isEmpty());
      }
   }

   @Test void timerWatchAndHistoryDoNotAcknowledgeTheVia() throws IOException {
      // Enable timer 1, start it, wait for the flag, then read the low counter to clear it.
      try(var backend = open(PET4032, "a9c0 8d4ee8 a90a 8d44e8 a900 8d45e8 a210 ca d0fd ad44e8 60")) {
         var flag = run(backend, CONTINUE, Set.of(), "changed($e84d)");
         assertTrue(flag.reason().contains("changed($e84d)"));
         assertEquals(0xc0, flag.peek(0xe84d) & 0xc0);
         var before = run(backend, CONTINUE, Set.of(0x0421));
         assertEquals(0x421, before.pc());
         assertTrue(((PetSnapshot)backend.devices()).irq());
         assertFalse(backend.history().isEmpty());
         assertEquals(0, run(backend, INSTRUCTION, Set.of()).peek(0xe84d) & 0xc0);
         assertArrayEquals(before.memory(), backend.back(true).memory());
         assertTrue(((PetSnapshot)backend.devices()).irq());
      }
   }

   @ParameterizedTest
   @EnumSource(value = PetModel.class, names = {"PET8096", "PET8296", "SUPERPET"})
   void rewindRestoresExpansionBankAndContents(PetModel model) throws IOException {
      String bank = model == SUPERPET ? "fcef" : "f0ff";
      try(var backend = open(model, "a980 8d" + bank + " a927 8d0090 a98c 8d" + bank + " 60")) {
         var selected = run(backend, CONTINUE, Set.of(0x419));
         assertEquals(39, selected.peek(0x9000));
         assertEquals(0, run(backend, INSTRUCTION, Set.of()).peek(0x9000));
         assertEquals(39, backend.back(true).peek(0x9000));
         assertEquals(39, selected.peek(0x9000));
      }
   }

   @Test void explicitEntryAndMalformedStub() throws IOException {
      Path file = program(PET2001, "ea60");
      var target = new PetTarget(file, 0x40e, firmware(PET2001, 0x40e));
      assertEquals(0x40e, target.pc());
      assertEquals('S', target.peek(0x20f));
      var ram = new byte[65536];
      var loaded = PrgLoader.loadToMemory(Files.readAllBytes(file), ram);
      assertNull(Rt6502Target.basicSys(loaded, ram));
      assertEquals(0x40d, Rt6502Target.basicSys(loaded, ram, 0x401));
      ram[0x400] = 1;
      assertNull(Rt6502Target.basicSys(loaded, ram, 0x401));
      ram[0x400] = 0;
      ram[0x401] = (byte)255;
      assertNull(Rt6502Target.basicSys(loaded, ram, 0x401));
   }
}
