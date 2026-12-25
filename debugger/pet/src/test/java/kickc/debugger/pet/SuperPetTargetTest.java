package kickc.debugger.pet;

import kickc.debugger.*;
import kickc.runtime.pet.PetModel;
import kickc.runtime.pet.PetRoms;
import kickc.runtime.pet.WaterlooRoms;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

import static kickc.debugger.DebugSession.Mode.*;
import static org.junit.jupiter.api.Assertions.*;

class SuperPetTargetTest {
   @TempDir Path temp;
   private final Variables vars = Variables.empty();

   private static WaterlooRoms firmware() {
      var board = new PetRoms(PetModel.SUPERPET, new byte[0x3000], new byte[2048], new byte[4096], new byte[4096]);
      byte[] rom = new byte[0x6000];
      rom[0x5ffe] = (byte)0xa0;
      rom[0] = 0x12; // NOP
      return new WaterlooRoms(board, rom);
   }

   private RtBackend open(Path program) throws IOException {
      return new RtBackend(new SuperPetTarget(program, null, firmware(), () -> false), null, DebugMap.empty(), vars);
   }

   private DebugBackend.Stop run(RtBackend backend, DebugSession.Mode mode, Set<Integer> stops, String... conditions) {
      int[] remaining = {100};
      return backend.execute(mode, stops, new BreakConditions(List.of(conditions)), () -> --remaining[0] < 0, image -> {});
   }

   @Test void waterlooVideoClockAdvancesWithThe6809() throws Exception {
      var path = Files.write(temp.resolve("loop.prg"), HexFormat.of().parseHex("001020fe"));
      var target = new SuperPetTarget(path, null, firmware(), () -> false);
      var clock = target.frameClock();
      assertFalse(clock.nextFrame());
      long start = target.cycles();
      long firstFrame = target.board.frames();
      while(target.board.frames() == firstFrame && target.cycles() - start < 25_000) target.step();
      assertEquals(firstFrame + 1, target.board.frames());
      assertTrue(clock.nextFrame());
      assertFalse(clock.nextFrame());
   }

   @Test void bootFirmwareWithoutProgram() throws Exception {
      try(var backend = open(null)) {
         var start = backend.initial();
         assertEquals(0xa000, start.pc());
         assertEquals("nop", start.processor().decode(start, start.pc()).text());
         assertEquals("EFHINZVC", start.processor().flagNames());
         assertEquals(0xa001, run(backend, INSTRUCTION, Set.of()).pc());
         assertEquals(0xa000, backend.restart().pc());
         var devices = (PetSnapshot)backend.devices();
         assertTrue(devices.waterloo());
         assertTrue(devices.banks().stream().anyMatch(bank -> bank.read().equals("Waterloo ROM")));
      }
   }

   @Test void callsRegistersConditionsAndHistoryKeepAllSixteenBits() throws Exception {
      // LDX #$ABCD, LDD #$1234, BSR routine, BRA *, routine: STD $8000, RTS
      var path = Files.write(temp.resolve("demo.prg"), HexFormat.of().parseHex("00108eabcdcc12348d0220fefd800039"));
      try(var backend = open(path)) {
         var initial = backend.initial();
         assertEquals("ldx #$ABCD", initial.processor().decode(initial, 0x1000).text());
         var call = run(backend, CONTINUE, Set.of(), "%D == $1234");
         assertEquals(0x1006, call.pc());
         assertTrue(vars.inspect("%X", call).value().contains("$ABCD"));
         assertTrue(vars.inspect("%S", call).value().contains("$8000"));
         assertTrue(vars.inspect("%B", call).value().contains("$34"));
         assertTrue(vars.inspect("%B", initial).value().contains("$00"));
         assertTrue(backend.history().stream().anyMatch(trace -> trace.changes().contains("X=$ABCD")));
         var sub = run(backend, INSTRUCTION_OVER, Set.of(0x100a));
         assertEquals(0x100a, sub.pc());
         assertEquals(0x7ffe, sub.sp());
         assertEquals(List.of(0x1006), sub.callStack());
         var end = run(backend, INSTRUCTION_OUT, Set.of());
         assertEquals(0x1008, end.pc());
         assertEquals(0x12, end.peek(0x8000));
         assertEquals(0x34, end.peek(0x8001));
         assertEquals(0x100d, backend.back(true).pc());
         assertEquals(0, backend.back(true).peek(0x8000));
         assertEquals(0x1006, backend.back(true).pc());
         assertEquals(0x1008, run(backend, INSTRUCTION_OVER, Set.of()).pc());
         assertEquals(0x1000, backend.restart().pc());
      }
   }
}
