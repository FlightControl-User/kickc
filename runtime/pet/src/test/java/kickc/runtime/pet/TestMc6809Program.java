package kickc.runtime.pet;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TestMc6809Program {
   @TempDir Path temp;
   private final byte[] memory = new byte[65536];

   @Test void motorolaRecordsUseBigEndianAddressAndTerminationEntry() throws IOException {
      var file = Files.writeString(temp.resolve("test.s19"), """
            S1052000123494
            S105100056781C
            S9031000EC
            """);
      assertEquals(0x1000, Mc6809Program.load(file, null, memory));
      assertEquals(0x12, memory[0x2000]);
      assertEquals(0x78, memory[0x1001]);
      assertEquals(0x2000, Mc6809Program.load(file, 0x2000, memory));
   }

   @Test void malformedRecordDoesNotPartiallyLoad() throws IOException {
      var file = Files.writeString(temp.resolve("bad.srec"), "S1052000123494\nS9031000FF");
      assertThrows(IOException.class, () -> Mc6809Program.load(file, null, memory));
      assertEquals(0, memory[0x2000]);
   }

   @Test void prgHasLittleEndianHeaderAndBinUsesExplicitAddress() throws IOException {
      var prg = Files.write(temp.resolve("hello.prg"), new byte[]{0, 0x12, 0x39});
      assertEquals(0x1200, Mc6809Program.load(prg, null, memory));
      assertEquals(0x39, memory[0x1200]);
      assertEquals(0x1201, Mc6809Program.load(prg, 0x1201, memory));
      var raw = Files.write(temp.resolve("hello.bin"), new byte[]{0x12, 0x39});
      assertThrows(IOException.class, () -> Mc6809Program.load(raw, null, memory));
      assertThrows(IOException.class, () -> Mc6809Program.load(raw, 0x7fff, memory));
      assertEquals(0x7ffe, Mc6809Program.load(raw, 0x7ffe, memory));
      assertEquals(0x12, memory[0x7ffe]);
      assertEquals(0x39, memory[0x7fff]);
   }
}
