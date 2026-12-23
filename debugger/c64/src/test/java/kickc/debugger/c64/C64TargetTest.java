package kickc.debugger.c64;

import kickc.debugger.BreakConditions;
import kickc.debugger.DebugBackend;
import kickc.debugger.DebugMap;
import kickc.debugger.DebugSession;
import kickc.debugger.RtBackend;
import kickc.debugger.Variables;

import kickc.runtime.C64MemoryMap;
import kickc.runtime.c64.C64Roms;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static kickc.debugger.DebugSession.Mode.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Drive the debugger through a real BASIC SYS call with the stock C64 firmware. */
class C64TargetTest {
   @TempDir Path directory;

   private RtBackend open(String program) throws IOException {
      Path roms = Path.of("../..", "runtime", "c64", "roms");
      if(!Files.isDirectory(roms)) roms = Path.of("runtime", "c64", "roms");
      for(String file : List.of("kernal-901227-03.bin", "basic-901226-01.bin", "chargen-901225-01.bin"))
         assumeTrue(Files.isRegularFile(roms.resolve(file)), "Run runtime/c64/FetchRoms.java for firmware tests");
      // $0801 10 SYS2061. Machine code starts at $080d.
      String image = "0108 0b08 0a00 9e 32303631 00 0000 " + program;
      Path prg = Files.write(directory.resolve("test.prg"), HexFormat.of().parseHex(image.replace(" ", "")));
      var map = DebugMap.load(prg);
      var target = new C64Target(prg, null, C64Roms.load(roms), null);
      return new RtBackend(target, null, map, Variables.load(prg, map));
   }

   private static DebugBackend.Stop run(RtBackend backend, DebugSession.Mode mode, Set<Integer> stops, String... rules) {
      var budget = new AtomicInteger(10000);
      var result = backend.execute(mode, stops, new BreakConditions(List.of(rules)),
            () -> budget.decrementAndGet() <= 0, frame -> {});
      assertTrue(budget.get() > 0, "C64 instruction budget exhausted");
      return result;
   }

   @Test
   void bootCallBankOutIoAndReturnToBasic() throws IOException {
      try(var backend = open(
            "78 20 1208 60 " +      // $080d SEI, JSR $0812, RTS
            "a9 02 8d 20d0 " +      // $0812 set the VIC border
            "a9 30 85 01 " +        // $0817 expose RAM
            "a9 4a 8d 20d0 " +      // $081b write beneath the VIC
            "a9 37 85 01 60")) {    // $0820 restore I/O, RTS
         var start = backend.initial();
         assertEquals(0x080d, start.pc());
         assertTrue(String.join("\n", C64MemoryMap.screenRows(start.memory())).contains("38911 basic bytes free"));
         assertTrue(((C64Snapshot) backend.devices()).frames() > 0);

         var call = run(backend, CONTINUE, Set.of(0x0812));
         assertEquals(0x0812, call.pc());
         assertEquals(List.of(0x080e), call.callStack());
         var ram = run(backend, CONTINUE, Set.of(0x0820));
         assertEquals(0x0820, ram.pc());
         assertEquals(0x4a, ram.peek(0xd020));
         var devices = (C64Snapshot) backend.devices();
         assertEquals(0, devices.port() & 7);
         assertEquals(2, devices.vic(0x20) & 15);

         var returned = run(backend, INSTRUCTION_OUT, Set.of());
         assertEquals(0x0811, returned.pc());
         assertTrue(returned.callStack().isEmpty());
         assertEquals(0xf2, returned.peek(0xd020));
         assertEquals(0x4a, ram.peek(0xd020));
         var end = run(backend, CONTINUE, Set.of());
         assertTrue(end.halted());
         assertTrue(end.reason().contains("BASIC"));
         var restart = backend.restart();
         assertEquals(start.cycles(), restart.cycles());
         assertArrayEquals(start.memory(), restart.memory());
         assertTrue(backend.history().isEmpty());
      }
   }

   @Test
   void watchAndHistoryPreserveCiaInterruptUntilCpuRead() throws IOException {
      try(var backend = open(
            "78 a9 0a 8d 18d4 " +   // $080d SEI, change SID volume
            "a9 00 8d 0edc " +      // $0813 stop CIA1 timer A
            "ad 0ddc " +            // $0818 clear previous requests
            "a9 20 8d 04dc " +      // $081b timer latch = 32
            "a9 00 8d 05dc " +
            "a9 81 8d 0ddc " +      // $0825 enable timer A IRQ
            "a9 19 8d 0edc " +      // $082a one shot, force load, start
            "a2 00 ca d0 fd " +     // $082f 256 iterations, spanning several checkpoints
            "ad 0ddc 8d 00c0 60")) { // $0834 acknowledge, save status, RTS
         var armed = run(backend, CONTINUE, Set.of(0x082f));
         assertEquals(0, armed.peek(0xdc0d));
         var watch = run(backend, CONTINUE, Set.of(), "changed($dc0d)");
         assertTrue(watch.reason().contains("changed($dc0d)"));
         assertEquals(0x81, watch.peek(0xdc0d));
         assertTrue(((C64Snapshot) backend.devices()).irq());
         var pending = run(backend, CONTINUE, Set.of(0x0834));
         assertEquals(0x0834, pending.pc());
         var chips = (C64Snapshot) backend.devices();
         assertEquals(0x81, chips.cia1(13));
         assertEquals(10, chips.sid(0x18));
         assertTrue(Arrays.stream(chips.samples()).anyMatch(sample -> sample != 0));
         var read = run(backend, INSTRUCTION, Set.of());
         assertEquals(0x81, read.a());
         assertEquals(0, read.peek(0xdc0d));
         assertFalse(((C64Snapshot) backend.devices()).irq());

         var back = backend.back(true);
         assertEquals(pending.pc(), back.pc());
         assertArrayEquals(pending.memory(), back.memory());
         assertTrue(((C64Snapshot) backend.devices()).irq());
         var loop = backend.history().stream().filter(trace -> trace.pc() == 0x082f).findFirst().orElseThrow();
         assertEquals(armed.cycles(), backend.rewind(loop.id()).cycles());
         var replay = run(backend, CONTINUE, Set.of(0x0834));
         var restored = (C64Snapshot) backend.devices();
         assertEquals(pending.cycles(), replay.cycles());
         assertArrayEquals(pending.memory(), replay.memory());
         assertEquals(chips.cycle(), restored.cycle());
         assertEquals(chips.raster(), restored.raster());
         assertArrayEquals(chips.cia1(), restored.cia1());
         assertArrayEquals(chips.samples(), restored.samples());
         assertEquals(0x81, run(backend, CONTINUE, Set.of()).peek(0xc000));
      }
   }
}
