package kickc.runtime.pet;

import kickc.runtime.InProcess6502Runtime.StopReason;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.Locale;

import static kickc.runtime.pet.PetModel.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestInProcessPetRuntime {
   private static InProcessPetRuntime board(PetModel model) {
      // Reset to a loop in KERNAL ROM. The IRQ handler acknowledges PIA1 and increments $02.
      byte[] kernal = new byte[4096];
      byte[] code = HexFormat.of().parseHex("584c01f0ad12e8e60240");
      System.arraycopy(code, 0, kernal, 0, code.length);
      kernal[0xffd] = kernal[0xfff] = (byte)0xf0;
      kernal[0xffe] = 4;
      return new InProcessPetRuntime(new PetRoms(model, new byte[0xe000 - model.basicStart()],
            new byte[2048], kernal, new byte[2048]));
   }

   @ParameterizedTest
   @EnumSource(PetModel.class)
   void coldStartAndAddressDecoding(PetModel model) {
      var m = board(model);
      assertEquals(7, m.getCycles());
      assertEquals(0xf000, m.getProgramCounter());
      assertFalse(m.hasProcessorPort());
      assertNotSame(m.pia1(), m.pia2());
      assertEquals(model.crtc(), m.crtc() != null);
      m.write(0xf000, 0);
      assertEquals(0x58, m.read(0xf000));
      m.write(1, 0x31);
      assertEquals(0x31, m.read(1));
      m.write(model.ramSize() - 1, 0x5a);
      assertEquals(0x5a, m.read(model.ramSize() - 1));
      if(model.ramSize() < 32768) {
         m.write(model.ramSize(), 1);
         assertEquals(255, m.read(model.ramSize()));
      }
      m.write(0x8000, 3);
      m.write(0x8400, 4);
      assertEquals(model.columns() == 40 ? 4 : 3, m.read(0x8000));
      m.write(0x8800, 5);
      assertEquals(model == PET2001 || model == PET8296 ? 5 : 255, m.read(0x8800));
      assertEquals(model == PET2001 ? 5 : model.columns() == 40 ? 4 : 3, m.videoRead(0));
      assertThrows(IllegalArgumentException.class, () -> m.autostart(new byte[model.ramSize() + 3], null));
   }

   @Test
   void crtcTimingChangesTakeEffectAtTheFrameBoundary() {
      var m = board(PET8032);
      int initial = m.cyclesPerFrame();
      m.write(0xe880, 0);
      m.write(0xe881, 63);
      m.runUntilStopOrCycles(1000, 500);
      assertEquals(0, m.frames());
      m.write(0xe880, 4);
      m.write(0xe881, 30);
      m.write(0xe880, 9);
      m.write(0xe881, 9);
      m.runFrames(2);
      assertEquals(2, m.frames());
      assertEquals(64 * 310, m.cyclesPerFrame());
      assertEquals(initial + 64 * 310, m.getCycles());
   }

   @ParameterizedTest
   @EnumSource(PetModel.class)
   void autostartUsesTheModelEditorQueue(PetModel model) {
      var m = board(model);
      int editor = switch(model.basicVersion()) {
         case 1 -> 0xe297;
         case 2 -> 0xe29d;
         default -> 0xe0bf;
      };
      m.resetTo(editor);
      int count = model == PET2001 ? 0x20d : 0x9e;
      int buffer = model == PET2001 ? 0x20f : 0x26f;
      int start = model == PET2001 ? 0x400 : 0x401;
      var image = m.autostart(new byte[]{(byte)start, 4, 0, 0, 0}, null);
      assertEquals(start, image.startAddress());
      assertEquals(4, m.peek(count));
      assertEquals("RUN\r", new String(m.getMemory(), buffer, 4, java.nio.charset.StandardCharsets.US_ASCII));
      int variables = model == PET2001 ? 0x7c : 0x2a;
      for(int ptr = variables; ptr <= variables + 4; ptr += 2)
         assertEquals(start + 3, m.peek(ptr) | m.peek(ptr + 1) << 8);
      m.autostart(new byte[]{0, 16, 0x60}, 4097);
      assertEquals(0x60, m.peek(0x1000));
      assertEquals(8, m.peek(count));
      assertEquals("SYS4097\r", new String(m.getMemory(), buffer, 8, java.nio.charset.StandardCharsets.US_ASCII));
   }

   @Test
   void retraceDrivesPiaAndViaAndRomHandlesInterrupt() {
      var m = board(PET3032);
      m.write(0xe813, 5); // falling edge on CB1, IRQ enabled, data selected
      m.runUntilStopOrCycles(20000, 12800);
      assertEquals(0, m.peek(0xe840) & 32);
      assertEquals(0xff, m.peek(0xe812));
      assertTrue(m.irq());
      m.runFrames(1);
      assertFalse(m.irq());
      assertEquals(1, m.irqCount());
      assertEquals(1, m.peek(2));
      assertEquals(32, m.peek(0xe840) & 32);
      assertEquals(16640, m.getCycles());
   }

   @Test
   void ioSelectsAndIeeeLines() {
      var m = board(PET4032);
      m.write(0xe830, 15); // simultaneous select of both PIAs
      assertEquals(15, m.peek(0xe810));
      assertEquals(15, m.peek(0xe820));
      m.write(0xe820, 0);
      m.write(0xe821, 4);
      m.write(0xe822, 255);
      m.write(0xe823, 4);
      m.write(0xe822, 0x5a);
      assertEquals(0x5a, m.read(0xe820));
      m.write(0xe823, 0x34); // DAV low
      assertEquals(0, m.read(0xe840) & 128);
   }

   @ParameterizedTest
   @EnumSource(value = PetModel.class, names = {"PET8096", "PET8296"})
   void expansionMappingProtectionAndVideoBus(PetModel model) {
      var m = board(model);
      m.write(0x8000, 23);
      m.write(0xfff0, 0x80);
      m.write(0x8000, 7);
      m.write(0xf000, 9);
      assertEquals(23, m.videoRead(0));
      assertEquals(7, m.read(0x8000));
      assertEquals(9, m.read(0xf000));
      m.write(0xfff0, 0x8c);
      assertEquals(0, m.read(0x8000));
      assertEquals(0, m.read(0xf000));
      m.write(0xfff0, 0x83);
      m.write(0x8000, 99);
      m.write(0xf000, 99);
      assertEquals(7, m.read(0x8000));
      assertEquals(9, m.read(0xf000));
      m.write(0xfff0, 0xe0);
      assertEquals(23, m.read(0x8000));
      m.write(0xe810, 0x77);
      m.write(0xfff0, 0);
      assertEquals(0x77, m.peek(0xe810));
      assertEquals(0x58, m.read(0xf000));
   }

   @Test
   void superPetBankAndMidInstructionCheckpoint() {
      var m = board(SUPERPET);
      m.write(0x9000, 2);
      m.write(0xeffc, 0x8f);
      m.write(0x9000, 4);
      m.write(0xeff8, 1);
      m.write(0x9000, 6);
      m.tick();
      assertFalse(m.atInstructionBoundary());
      var saved = m.fork();
      m.write(0xeffc, 0);
      assertEquals(2, m.read(0x9000));
      m.runFrames(2);
      m.restore(saved);
      assertEquals(4, m.read(0x9000));
      assertEquals(8, m.getCycles());
      assertEquals(saved.runFrames(1), m.runFrames(1));
      assertArrayEquals(saved.getMemory(), m.getMemory());
   }

   @ParameterizedTest
   @EnumSource(PetModel.class)
   void stockFirmwareBootsAndRunsBasicSys(PetModel model) throws IOException {
      Path dir = Path.of("roms");
      assumeTrue(Files.isRegularFile(dir.resolve("basic-1.901439-09-05-02-06.bin")), "Optional VICE PET ROMs");
      var m = new InProcessPetRuntime(PetRoms.load(model, dir));
      // KickC's BASIC upstart layout, SYS 1037, LDA #42, STA $1800, RTS.
      String header = model == PET2001 ? "000400" : "0104";
      byte[] prg = HexFormat.of().parseHex(header + "0b040a009e31303337000000a92a8d001860");
      m.autostart(prg, null);
      String prompt = String.join("\n", PetDisplay.rows(m)).toUpperCase(Locale.ROOT);
      assertTrue(prompt.contains((model.ramSize() - 1025) + " BYTES FREE"), prompt);
      assertTrue(prompt.contains("READY."), prompt);
      assertEquals(StopReason.CYCLE_BUDGET, m.runFrames(20).stopReason());
      assertEquals(42, m.peek(0x1800));
      assertTrue(m.irqCount() > 0);
      assertTrue(m.displayEnabled());
      assertEquals(2, PetDisplay.rows(m).stream().filter(row -> row.strip().equalsIgnoreCase("READY.")).count());
   }
}
