package kickc.test;

import kickc.KickC;
import kickc.runtime.InProcess6502Runtime;
import kickc.runtime.PrgLoader;
import kickc.runtime.VsSymbolTable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.json.Json;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Exercise the real compiler, linker and assembler with the program shipped with KickC-Debug. */
class TestDebugInfo {
   private static final Path EXAMPLE = Path.of("../debugger/examples/counter.c");

   private static byte[] compile(Path dir, String option, Path source) throws IOException, InterruptedException {
      Files.createDirectories(dir);
      // The assembler keeps files open on Windows. End the CLI process before JUnit cleans up.
      String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
      String classpath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
      Process compiler = new ProcessBuilder(java, "-cp", classpath, KickC.class.getName(), option, "-target", "rt",
            "-P", "src/main/kc/target", "-F", "src/main/fragment",
            "-odir", dir.toString(), source.toString()).redirectErrorStream(true).start();
      String output = new String(compiler.getInputStream().readAllBytes());
      assertEquals(0, compiler.waitFor(), output);
      return Files.readAllBytes(dir.resolve(source.getFileName().toString().replaceFirst("\\.c$", ".prg")));
   }

   @Test
   void phiCallsAndTheirArgumentMovesKeepEachCallersSourceLine(@TempDir Path temp) throws Exception {
      Path source = Files.writeString(temp.resolve("calls.c"), """
            char * const output = (char*)0x0400;
            void clearOutput() { output[0] = 0; }
            void sendBytes(char first, char second) { output[1] = first; output[2] = second; }
            void main() {
               clearOutput();
               sendBytes(1, 2);
               sendBytes(3, 4);
            }
            """);
      Path dir = temp.resolve("debug");
      compile(dir, "-g", source);
      var lines = Files.readAllLines(dir.resolve("calls.asm")).stream().map(String::strip).toList();
      int main = lines.indexOf("main: {");
      assertTrue(main >= 0);
      int expectedLine = 5;
      int chunks = 0;
      for(int i = main + 1; i < lines.size() && expectedLine <= 7; i++) {
         String line = lines.get(i);
         if(line.startsWith("// @kickc ")) {
            assertEquals("// @kickc {}", line);
            assertEquals("// " + source + ":" + expectedLine, lines.get(i + 1));
            chunks++;
         } else if(line.startsWith("jsr ")) {
            assertEquals(expectedLine == 5 ? "jsr clearOutput" : "jsr sendBytes", line);
            assertTrue(chunks >= (expectedLine == 5 ? 1 : 2), "Missing call or argument mapping");
            expectedLine++;
            chunks = 0;
         }
      }
      assertEquals(8, expectedLine);

      for(String key : new String[]{"sendBytes.first", "sendBytes.second"}) {
         String marker = lines.stream().filter(line -> line.startsWith("// @kickc ") && line.contains("\"" + key + "\""))
               .findFirst().orElseThrow();
         try(var reader = Json.createReader(new StringReader(marker.substring("// @kickc ".length())))) {
            var binding = reader.readObject().getJsonArray(key);
            assertEquals("parameter", binding.getString(3));
            assertEquals("sendBytes", binding.getString(4));
         }
      }
   }

   @Test
   void blockDeclarationsKeepTheirNamesWhenTheAssemblerRenamesThem(@TempDir Path temp) throws Exception {
      Path source = Files.writeString(temp.resolve("loops.c"), """
            char * const screen = (char*)0x0400;
            void main() {
               for(char i=0; i<10; i++)
                  screen[i] = i;
               for(char i=0; i<8; i++)
                  screen[10+i] = i;
               for(char i1=0; i1<6; i1++)
                  screen[20+i1] = i1;
            }
            """);
      Path dir = temp.resolve("debug");
      byte[] debug = compile(dir, "-g", source);
      assertArrayEquals(compile(temp.resolve("plain"), "-a", source), debug);
      var lines = Files.readAllLines(dir.resolve("loops.asm")).stream().map(String::strip).toList();
      // i1 is a real declaration here. Guessing by stripping digits would break it.
      for(int line : new int[]{4, 6, 8}) {
         int at = lines.indexOf("// " + source + ":" + line);
         assertTrue(at > 0, "Missing source line " + line);
         String marker = lines.get(at - 1);
         String name = line == 8 ? "i1" : "i";
         try(var reader = Json.createReader(new StringReader(marker.substring("// @kickc ".length())))) {
            var bindings = reader.readObject();
            var location = bindings.getJsonArray("main." + name);
            assertNotNull(location, marker);
            assertEquals("char " + name, location.getString(2));
            assertEquals("local", location.getString(3));
         }
      }
   }

   @Test
   void debugLocationsSurviveLinkingWithoutChangingTheProgram(@TempDir Path temp) throws IOException, InterruptedException {
      Path normal = temp.resolve("normal");
      Path debug = temp.resolve("debug");
      byte[] plain = compile(normal, "-a", EXAMPLE);
      byte[] prg = compile(debug, "-g", EXAMPLE);
      assertArrayEquals(plain, prg);
      assertFalse(Files.readString(normal.resolve("counter.asm")).contains("// @kickc"));

      String asm = Files.readString(debug.resolve("counter.asm"));
      assertTrue(asm.contains("\"letter\":[\"!@letter\""));
      assertTrue(asm.contains("\"code\":[\"!@code\""));
      int screenLine = Files.readAllLines(EXAMPLE).stream().map(String::strip).toList().indexOf("screen[i] = code;") + 1;
      assertTrue(screenLine > 0);
      var lines = asm.lines().map(String::strip).toList();
      String globals = lines.stream().filter(line -> line.startsWith("// @kickc ") && line.contains("\"!@letter\""))
            .findFirst().orElseThrow();
      try(var reader = Json.createReader(new StringReader(globals.substring("// @kickc ".length())))) {
         assertEquals(3, reader.readObject().getJsonArray("letter").size());
      }
      String location = "// " + EXAMPLE.toAbsolutePath().normalize() + ":" + screenLine;
      int marker = lines.indexOf(location);
      assertTrue(marker > 0, "Missing source location " + location);
      String json = lines.get(marker - 1).substring("// @kickc ".length());
      try(var reader = Json.createReader(new StringReader(json))) {
         var binding = reader.readObject().getJsonArray("main.i");
         assertTrue(binding.getString(0).matches("[AXY]"));
         assertEquals("local", binding.getString(3));
         assertEquals("main", binding.getString(4));
      }
      int instructionLine = marker + 2;
      String dump = Files.readString(debug.resolve("counter.dbg"));
      String asmSource = dump.lines().map(String::strip)
            .filter(row -> row.endsWith("counter.asm")).findFirst().orElseThrow();
      String sourceId = asmSource.substring(0, asmSource.indexOf(','));
      assertTrue(dump.lines().anyMatch(row -> row.strip().startsWith("$") &&
            row.contains("," + sourceId + "," + instructionLine + ",")),
            () -> "No mapping for " + asmSource + " line " + instructionLine + "\n" + dump);

      var labels = VsSymbolTable.parse(debug.resolve("counter.vs"));
      assertTrue(labels.address("letter") >= 0 && labels.address("letter") < 0x100);
      assertTrue(labels.address("code") >= 0x100);
      var runtime = new InProcess6502Runtime();
      runtime.resetTo(PrgLoader.loadToMemory(prg, runtime.getMemory()).startAddress());
      assertEquals(InProcess6502Runtime.StopReason.BRK, runtime.runUntilStop(10000).stopReason());
      for(int i = 0; i < 26; i++) assertEquals(i + 1, runtime.getMemory()[0x0400 + i]);
      for(int i = 26; i < 1000; i++) assertEquals(32, runtime.getMemory()[0x0400 + i]);
      assertEquals(26, runtime.getMemory()[labels.address("letter")]);
      assertEquals(26, runtime.getMemory()[labels.address("code")]);
   }
}
