package kickc.runtime.vic20;

import kickc.ic.VicI;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;

import static kickc.runtime.InProcess6502Runtime.StopReason.CYCLE_BUDGET;
import static org.junit.jupiter.api.Assertions.*;

class TestVic20Runtime {
   private static Vic20Roms roms() {
      byte[] basic = new byte[8192], kernal = new byte[8192], chars = new byte[4096];
      Arrays.fill(basic, (byte)0xab);
      Arrays.fill(chars, (byte)0xcd);
      kernal[0] = 0x4c; // JMP $E000
      kernal[2] = kernal[0x1ffd] = (byte)0xe0;
      return new Vic20Roms(basic, kernal, chars);
   }

   @Test void allModelsRoundTripAndExposeExactlyTheChosenRam() {
      var models = Vic20Model.all();
      assertEquals(64, models.size());
      assertEquals(14, Vic20Model.presets().size());
      var ids = new HashSet<String>();
      for(var model : models) {
         assertTrue(ids.add(model.id()));
         assertEquals(model, Vic20Model.parse(model.id()));
         var board = new InProcessVic20Runtime(model, roms());
         assertFalse(board.hasProcessorPort());
         assertEquals(0xe000, board.getProgramCounter());
         assertEquals(model.standard(), board.vic().standard());
         assertNotSame(board.via1(), board.via2());
         int writable = 0;
         for(int addr = 0; addr < 65536; addr++) {
            if(addr >= 0x9000 && addr < 0x9800) continue;
            int value = board.peek(addr) ^ 0xff;
            board.write(addr, value);
            boolean installed = addr < 0x0400 || addr >= 0x1000 && addr < 0x2000
                  || model.memory().hasBlock(addr >>> 13);
            if((board.peek(addr) == value) != installed) fail("%s at $%04X".formatted(model.id(), addr));
            if(installed) writable++;
         }
         assertEquals(model.memory().ramSize(), writable);
      }
   }

   @Test void presetsAndNonContiguousBlocks() {
      int[] sizes = {0, 3, 8, 11, 16, 19, 24, 27, 32, 35};
      for(int size : sizes) assertEquals((size + 5) * 1024, Vic20Memory.parse(size + "k").ramSize());
      assertEquals(Vic20Memory.ALL, Vic20Memory.parse("0,1,2,3,5"));
      assertEquals(Vic20Memory.parse("b135"), Vic20Memory.parse("5,3,1"));
      assertEquals(0x0401, Vic20Model.parse("vic20_b05_ntsc").basicStart());
      assertEquals("vic20_8k", Vic20Model.parse("vic20_16k").compilerTarget());
      for(String bad : new String[]{"4", "1,1", "3,4", "1,", "64k", "", "2k"})
         assertThrows(IllegalArgumentException.class, () -> Vic20Memory.parse(bad));
   }

   @Test void videoBusIsIsolatedFromCpuExpansionsAndIo() {
      var board = new InProcessVic20Runtime(Vic20Model.parse("vic20_35k"), roms());
      board.write(0, 0x26);
      board.write(0x0400, 0x34);
      board.write(0x1000, 0x11);
      board.write(0x2000, 0x22);
      board.write(0x8000, 0);
      board.write(0x9400, 0x98);
      board.write(0x9600, 0x75);
      assertEquals(0x26, board.videoRead(0x2000));
      assertEquals(0xff, board.videoRead(0x2400));
      assertEquals(0x11, board.videoRead(0x3000));
      assertEquals(0xcd, board.videoRead(0));
      assertEquals(0xcd, board.peek(0x8000));
      assertEquals(0xab, board.peek(0xc000));
      assertEquals(8, board.colorRead(0));
      assertEquals(5, board.peek(0x9600) & 15);
      board.write(0x9005, 0xf0);
      board.write(0x9002, 0x96);
      board.write(0x9003, 46);
      assertEquals(0x1e00, board.screenAddress());
      assertEquals(0x9600, board.colorAddress());
      assertEquals(0x8000, board.characterAddress());
      board.write(0x1e00, 1);
      assertEquals(23, board.screenRows().length);
      assertEquals(22, board.screenRows()[0].length());
      assertEquals('A', board.screenText().charAt(0));
   }

   @Test void viaMirrorsIrqNmiAndPeekHaveSeparateSideEffects() {
      var board = new InProcessVic20Runtime(Vic20Model.PAL, roms());
      board.write(0x9012, 0x47);
      assertEquals(0x47, board.peek(0x9002));
      assertEquals(0x47, board.peek(0x9112));
      board.write(0x9102, 0x18);
      assertEquals(0x47, board.peek(0x9002));
      board.write(0x9133, 0x80);
      assertEquals(0x80, board.peek(0x9113));
      assertEquals(0x80, board.peek(0x9123));
      board.write(0x915e, 0x82);
      board.setRestore(true);
      board.tick();
      assertTrue(board.nmi());
      board.peek(0x9111);
      assertTrue(board.nmi());
      board.read(0x9111);
      assertFalse(board.nmi());
      board.write(0x912e, 0xc0);
      board.write(0x9124, 2);
      board.write(0x9125, 0);
      for(int i = 0; i < 10; i++) board.tick();
      assertTrue(board.irq());
      board.peek(0x9124);
      assertTrue(board.irq());
      board.read(0x9124);
      assertFalse(board.irq());
   }

   @Test void replayMidInstructionWithAudioAndIndependentWiring() {
      for(var standard : VicI.Standard.values()) {
         var model = new Vic20Model(standard, Vic20Memory.ALL);
         var board = new InProcessVic20Runtime(model, roms());
         board.write(0x900a, 0xf4);
         board.write(0x900e, 15);
         board.write(0x9400, 0xa5);
         board.write(0xa000, 0x52);
         board.write(0x9124, 123);
         board.write(0x9125, 60);
         board.tick();
         assertFalse(board.atInstructionBoundary());
         var saved = board.fork();
         var first = new ArrayList<Integer>();
         var second = new ArrayList<Integer>();
         board.audio(first::add);
         assertEquals(CYCLE_BUDGET, board.runFrames(3).stopReason());
         assertEquals(3, board.vic().frames());
         assertEquals(board.getCycles() * VicI.SAMPLE_RATE / board.clockHz(), first.size());
         assertTrue(first.stream().anyMatch(x -> x != 0));
         saved.audio(second::add);
         saved.runFrames(3);
         assertEquals(first, second);
         assertEquals(board.getProgramCounter(), saved.getProgramCounter());
         assertEquals(board.peek(0x9124), saved.peek(0x9124));
         board.write(0xa000, 0);
         board.write(0x9400, 0);
         board.resetFromVector();
         assertEquals(0, board.vic().frames());
         board.restore(saved);
         assertEquals(0x52, board.peek(0xa000));
         assertEquals(5, board.colorRead(0));
         assertEquals(3, board.vic().frames());
      }
   }

   @Test void failedLoadsDoNotOverwritePartialRamOrBoot() {
      var board = new InProcessVic20Runtime(Vic20Model.parse("vic20_b15"), roms());
      long clocks = board.getCycles();
      assertThrows(IllegalArgumentException.class, () -> board.autostart(new byte[]{-1, 0x3f, 4, 2}, null));
      assertThrows(IllegalArgumentException.class, () -> board.autostart(new byte[]{0, (byte)0x90, 2}, null));
      assertThrows(IllegalArgumentException.class, () -> board.autostart(new byte[]{0, 16}, null));
      assertEquals(0, board.peek(0x3fff));
      assertEquals(clocks, board.getCycles());
   }
}
