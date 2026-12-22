package dk.camelot64.kickc.test.runtime;

import dk.camelot64.kickc.runtime.Mos6502Runner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import javax.json.Json;
import javax.json.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TestMos6502Json {
   @Test
   void reportsReturnAndObservedMemory(@TempDir Path dir) throws IOException {
      Path prg = Files.write(dir.resolve("sample.prg"), new byte[] {
            0x01, 0x08,                         // load at $0801
            0x20, 0x05, 0x08, 0,               // JSR $0805, BRK
            (byte) 0xa9, 0x2a,                  // LDA #$2a
            (byte) 0x8d, 0, 0x04,               // STA $0400
            (byte) 0x8d, 0, 0x20, 0x60          // STA $2000, RTS
      });
      Path out = dir.resolve("results");
      int exit = new CommandLine(new Mos6502Runner()).execute("--out", out.toString(), "--json",
            "--no-default-regions", "--dump", "Output=2000:2001", "--screen=false", "--state=false", prg.toString());
      assertEquals(0, exit);
      JsonObject report = read(out.resolve("sample.runtime.json"));
      assertEquals("sample.prg", report.getString("program"));
      assertEquals("RETURN", report.getString("termination"));
      assertEquals(0x0804, report.getInt("pc"));
      assertEquals(0xff, report.getInt("sp"));
      assertEquals(13, report.getInt("payloadBytes"));
      assertFalse(report.containsKey("passed"));
      var observations = report.getJsonArray("observations");
      assertEquals(2, observations.size());
      var output = observations.getJsonObject(0);
      assertEquals("Output", output.getString("name"));
      assertEquals("$2000", output.getString("address"));
      assertEquals("2A 00", output.getString("actual"));
      var screen = observations.getJsonObject(1);
      assertEquals("$0400", screen.getString("address"));
      assertTrue(screen.getString("actual").startsWith("2A 00 "));
      assertEquals(1000, screen.getString("actual").split(" ").length);
   }

   @Test
   void reportsTimeoutAndPreservesExitStatus(@TempDir Path dir) throws IOException {
      Path prg = Files.write(dir.resolve("loop.prg"), new byte[] {1, 8, 0x4c, 1, 8}); // JMP $0801
      int exit = new CommandLine(new Mos6502Runner()).execute("--json", "-n", "3",
            "--screen=false", "--state=false", prg.toString());
      assertEquals(1, exit);
      JsonObject report = read(dir.resolve("loop.runtime.json"));
      assertEquals("TIMEOUT", report.getString("termination"));
      assertEquals(3, report.getInt("instructions"));
      assertFalse(report.containsKey("passed"));
   }

   private static JsonObject read(Path path) throws IOException {
      try(var input = Files.newInputStream(path); var reader = Json.createReader(input)) {
         return reader.readObject();
      }
   }
}
