package kickc.debugger.c128;

import kickc.debugger.BreakConditions;
import kickc.debugger.DebugBackend;
import kickc.debugger.DebugMap;
import kickc.debugger.DebugSession;
import kickc.debugger.RtBackend;
import kickc.debugger.Variables;
import kickc.ic.C128Mmu;
import kickc.ic.C128Vdc;
import kickc.ic.C64VicII;
import kickc.runtime.c128.C128Roms;
import kickc.runtime.c128.InProcessC128Runtime;
import kickc.runtime.c64.C64Roms;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static kickc.debugger.DebugSession.Mode.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class C128TargetTest {
   /** Start at $E000 so the test can swap both banks below the KERNAL. */
   private static C128Target firmware(boolean wide, String program) throws IOException {
      byte[] basic = new byte[16384], kernal = new byte[16384];
      basic[0] = 0x5a;
      byte[] code = HexFormat.of().parseHex(program.replace(" ", ""));
      System.arraycopy(code, 0, kernal, 0x2000, code.length);
      kernal[0x3ffd] = (byte)0xe0;
      var roms = new C128Roms(basic, new byte[16384], kernal, new byte[8192]);
      return new C128Target(null, null, roms, null, wide);
   }

   private static RtBackend open(C128Target target) {
      return new RtBackend(target, null, DebugMap.empty(), Variables.empty());
   }

   @Test void rewindAcrossGo64RestoresBothMemoryDecodersAndTheLiveVdc() throws IOException {
      byte[] basic = new byte[8192], kernal = new byte[8192];
      basic[0] = 0x31;
      kernal[0x1ffd] = (byte)0xe0;
      var firmware = new C128Roms(new byte[16384], new byte[16384], new byte[16384], new byte[8192],
            new C64Roms(basic, kernal, new byte[4096]));
      var machine = new InProcessC128Runtime(firmware, true);
      machine.write(0xd600, 31);
      machine.write(0xd601, 0x7e);
      machine.setProgramCounter(2);
      var code = HexFormat.of().parseHex("a9f78d05d56cfcff");
      System.arraycopy(code, 0, machine.bank(0), 2, code.length);
      try(var backend = open(new C128Target(null, null, machine, null, true))) {
         var nativeState = backend.initial();
         assertFalse(((C128Snapshot)backend.devices()).c64Mode());
         assertFalse(((C128Snapshot.Secondary)backend.devices(nativeState.display(), false)).c64Mode());
         assertEquals(0, nativeState.peek(0xa000));
         var c64 = run(backend, CONTINUE, Set.of(), "changed($a000)");
         assertEquals(7, c64.pc());
         var snapshot = (C128Snapshot)backend.devices();
         assertTrue(snapshot.c64Mode());
         assertTrue(((C128Snapshot.Secondary)backend.devices(c64.display(), false)).c64Mode());
         assertEquals(0x31, c64.peek(0xa000));
         assertEquals(0x7e, snapshot.vram()[0]);
         assertEquals(0xe000, run(backend, INSTRUCTION, Set.of()).pc());
         assertEquals(7, backend.back(true).pc());
         var before = backend.back(true);
         assertEquals(4, before.pc());
         assertFalse(((C128Snapshot)backend.devices()).c64Mode());
         assertFalse(((C128Snapshot.Secondary)backend.devices(before.display(), false)).c64Mode());
         assertEquals(0, before.peek(0xa000));
         assertEquals(c64.cycles(), run(backend, INSTRUCTION, Set.of()).cycles());
         assertTrue(((C128Snapshot)backend.devices()).c64Mode());
         assertEquals(2, backend.restart().pc());
         assertFalse(((C128Snapshot)backend.devices()).c64Mode());
      }
   }

   private static DebugBackend.Stop run(RtBackend backend, DebugSession.Mode mode, Set<Integer> stops, String... rules) {
      var budget = new AtomicInteger(10000);
      var result = backend.execute(mode, stops, new BreakConditions(List.of(rules)),
            () -> budget.decrementAndGet() <= 0, frame -> {});
      assertTrue(budget.get() > 0, "C128 instruction budget exhausted");
      return result;
   }

   @Test
   void breakpointsAndWatchesFollowTheMmuAndForkKeepsItsOwnBankOne() throws IOException {
      var target = firmware(false,
            "a9 11 8d 0040 " + // $E000 write bank 0 under BASIC
            "a9 42 8d 00ff " + // $E005 map bank 1 RAM at $4000
            "a9 22 8d 0040 " + // $E00A write bank 1
            "a9 02 8d 00ff " + // $E00F expose bank 0 RAM
            "a9 00 8d 00ff " + // $E014 restore BASIC
            "a9 42 8d 00ff " + // $E019 reselect bank 1
            "a9 33 8d 0040 " + // $E01E overwrite bank 1
            "4c 23e0");
      try(var backend = open(target)) {
         var start = backend.initial();
         assertEquals("mos8502", start.cpu().id());
         assertEquals(0xe000, start.pc());
         assertEquals(0x5a, run(backend, CONTINUE, Set.of(0xe005)).peek(0x4000));
         var bank1 = run(backend, CONTINUE, Set.of(0xe00f));
         assertEquals(0xe00f, bank1.pc());
         assertEquals(0x42, bank1.peek(0xff00));
         assertEquals(0x22, bank1.peek(0x4000));
         var devices = (C128Snapshot)backend.devices();
         assertEquals(0x42, devices.mmu()[0]);
         assertEquals(0x11, devices.bank0()[0x4000]);
         var region = devices.regions().stream().filter(r -> r.first() <= 0x4000 && r.last() >= 0x4000)
               .findFirst().orElseThrow();
         assertEquals(C128Mmu.Target.RAM, region.read());
         assertEquals(0x14000, region.physical() + 0x4000 - region.first());
         assertTrue(backend.history().stream().anyMatch(t -> t.changes().contains("RAM1:$4000=$22")));
         var copy = target.fork();
         var watch = run(backend, CONTINUE, Set.of(), "changed($4000)");
         assertTrue(watch.reason().contains("changed($4000)"));
         assertEquals(0xe014, watch.pc());
         assertEquals(0x11, watch.peek(0x4000));
         assertEquals(0x5a, run(backend, CONTINUE, Set.of(0xe019)).peek(0x4000));
         assertEquals(0x22, run(backend, CONTINUE, Set.of(0xe01e)).peek(0x4000));
         assertEquals(0x33, run(backend, CONTINUE, Set.of(0xe023)).peek(0x4000));
         assertEquals(0x22, devices.bank1()[0x4000]);
         assertEquals(0x22, bank1.peek(0x4000));
         assertEquals(0x22, copy.peek(0x4000));
         var back = backend.back(true);
         assertEquals(0xe020, back.pc());
         assertEquals(0x22, back.peek(0x4000));
         var restart = backend.restart();
         assertEquals(start.cycles(), restart.cycles());
         assertArrayEquals(start.memory(), restart.memory());
         assertTrue(backend.history().isEmpty());
      }
   }

   @Test
   void vdcInspectionsNeverAdvanceTheDataPortAndRewindRestoresItsPointer() throws IOException {
      var target = firmware(true,
            "a9 1f 8d 00d6 " + // $E000 VDC data register
            "a9 41 8d 01d6 " +
            "a9 42 8d 01d6 " +
            "a9 13 8d 00d6 " + // $E00F rewind the update address
            "a9 00 8d 01d6 " +
            "a9 1f 8d 00d6 " +
            "a2 00 ca d0 fd " + // $E01E cross several history checkpoints
            "ad 01d6 ad 01d6 4c 29e0");
      try(var backend = open(target)) {
         var ready = run(backend, CONTINUE, Set.of(0xe01e));
         assertTrue(backend.history().stream().anyMatch(t -> t.changes().contains("VDC:$0001=$42")));
         assertEquals(0x41, ready.peek(0xd601));
         assertEquals(0x41, target.peek(0xd601));
         assertEquals(0x41, target.memory()[0xd601]);
         var vdc = (C128Snapshot)backend.devices();
         assertEquals(0, vdc.vdcAddress(18));
         assertEquals(0x41, vdc.vram()[0]);
         assertEquals(0x42, vdc.vram()[1]);
         var first = run(backend, CONTINUE, Set.of(), "changed($d601)");
         assertTrue(first.reason().contains("changed($d601)"));
         assertEquals(0xe026, first.pc());
         assertEquals(0x41, first.a());
         assertEquals(0x42, first.peek(0xd601));
         var afterRead = (C128Snapshot)backend.devices();
         assertEquals(1, afterRead.vdcAddress(18));
         assertEquals(0, vdc.vdcAddress(18));
         var loop = backend.history().stream().filter(trace -> trace.pc() == 0xe01e).findFirst().orElseThrow();
         assertEquals(0x41, backend.inspectHistory(loop.id()).peek(0xd601));
         assertEquals(0x42, run(backend, INSTRUCTION, Set.of()).a());
         assertArrayEquals(first.memory(), backend.back(true).memory());
         assertEquals(0x41, backend.back(true).peek(0xd601));
         assertEquals(ready.cycles(), backend.rewind(loop.id()).cycles());
         var replay = run(backend, CONTINUE, Set.of(0xe026));
         assertEquals(first.cycles(), replay.cycles());
         assertArrayEquals(first.memory(), replay.memory());
         var restored = ((C128Snapshot)backend.devices()).pal();
         assertEquals(afterRead.pal().cycle(), restored.cycle());
         assertEquals(afterRead.pal().raster(), restored.raster());
      }
   }

   @Test
   void displayKeySelectsTheStopImageAndBothMonitorsStayDetached() throws IOException {
      for(boolean wide : new boolean[]{false, true}) {
         var target = firmware(wide,
               "a9 01 8d 20d0 " + // white VIC border
               "a9 1a 8d 00d6 a9 02 8d 01d6 " + // blue VDC background
               "a9 00 8d 00d6 a9 7f 8d 01d6 " + // start VDC scanout
               "a2 00 ca d0 fd 4c 1ee0");
         try(var backend = open(target)) {
            var initial = backend.initial();
            var before = (C128Snapshot)backend.devices();
            assertEquals(wide, (initial.peek(0xd505) & 128) == 0);
            var stop = run(backend, CONTINUE, Set.of(0xe01e));
            var after = (C128Snapshot)backend.devices(stop.display(), true);
            var other = (C128Snapshot.Secondary)backend.devices(stop.display(), false);
            assertEquals(C64VicII.FULL_SCREEN_WIDTH, after.vicImage().getWidth());
            assertEquals(C64VicII.FULL_SCREEN_HEIGHT, after.vicImage().getHeight());
            assertEquals(C128Vdc.WIDTH, after.vdcImage().getWidth());
            assertEquals(C128Vdc.HEIGHT, after.vdcImage().getHeight());
            assertEquals(0xffffffff, after.vicImage().getRGB(0, 0));
            assertEquals(0xff0000aa, after.vdcImage().getRGB(0, 0));
            var selected = wide ? after.vdcImage() : after.vicImage();
            assertSame(selected, stop.display());
            assertEquals(wide ? C64VicII.FULL_SCREEN_WIDTH : C128Vdc.WIDTH, other.image().getWidth());
            assertEquals(selected.getWidth(), stop.display().getWidth());
            assertEquals(selected.getRGB(0, 0), stop.display().getRGB(0, 0));
            assertEquals(0xff000000, before.vicImage().getRGB(0, 0));
            assertEquals(0xff000000, before.vdcImage().getRGB(0, 0));
            assertEquals(0xff000000, initial.display().getRGB(0, 0));
            assertEquals(0xff000000, backend.restart().display().getRGB(0, 0));
            assertEquals(wide ? 0xff0000aa : 0xffffffff, stop.display().getRGB(0, 0));
            assertEquals(wide ? 0xffffffff : 0xff0000aa, other.image().getRGB(0, 0));
         }
      }
   }

   @Test
   void continuePublishesBothDisplaysOnPalFrameBoundariesWithoutAudio() throws IOException {
      var target = firmware(true, "4c 00e0");
      try(var backend = open(target)) {
         var frames = new AtomicInteger();
         long frame = C64VicII.CYCLES_PER_FRAME;
         var stop = backend.execute(CONTINUE, Set.of(), new BreakConditions(List.of()),
               () -> frames.get() == 2 || target.cycles() >= 3 * frame, image -> {
                  assertEquals(C128Vdc.WIDTH, image.getWidth());
                  var secondary = (C128Snapshot.Secondary)backend.devices(image, false);
                  assertEquals(C64VicII.FULL_SCREEN_WIDTH, secondary.image().getWidth());
                  long due = frames.incrementAndGet() * frame;
                  assertTrue(target.cycles() >= due && target.cycles() < due + 3);
               });
         assertEquals(2, frames.get());
         assertEquals("Paused", stop.reason());
         assertEquals(stop.cycles() + 3, run(backend, INSTRUCTION, Set.of()).cycles());
         assertEquals(stop.cycles(), backend.back(true).cycles());
      }
   }

   @Test
   void stockBasicSysSupportsStepOutReturnAndRestartOnBothDisplays(@TempDir Path directory) throws IOException {
      Path roms = Path.of("../..", "runtime", "c128", "roms");
      if(!Files.isDirectory(roms)) roms = Path.of("runtime", "c128", "roms");
      assumeTrue(Files.isRegularFile(roms.resolve("kernal-318020-05.bin")), "Run runtime/c128/FetchRoms.java for firmware tests");
      // 10 SYS7181. $1C0D JSR $1C11, RTS. Subroutine writes 42 to RAM.
      Path prg = Files.write(directory.resolve("test.prg"), HexFormat.of().parseHex(
            "011c0b1c0a009e3731383100000020111c60a92a8d003060"));
      for(boolean wide : new boolean[]{false, true}) {
         var target = new C128Target(prg, null, C128Roms.load(roms), null, wide);
         try(var backend = open(target)) {
            var start = backend.initial();
            assertEquals(0x1c0d, start.pc());
            assertEquals(wide ? C128Vdc.WIDTH : C64VicII.FULL_SCREEN_WIDTH, start.display().getWidth());
            assertEquals(wide, (start.peek(0xd505) & 128) == 0);
            var call = run(backend, CONTINUE, Set.of(0x1c11));
            assertEquals(List.of(0x1c0d), call.callStack());
            var returned = run(backend, INSTRUCTION_OUT, Set.of());
            assertEquals(0x1c10, returned.pc());
            assertTrue(returned.callStack().isEmpty());
            assertEquals(42, returned.peek(0x3000));
            var end = run(backend, CONTINUE, Set.of());
            assertTrue(end.halted());
            assertTrue(end.reason().contains("BASIC"));
            assertArrayEquals(start.memory(), backend.restart().memory());
         }
      }
   }
}
