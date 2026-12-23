package kickc.ide.machine;

import kickc.ide.compiler.KickCCompiler;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TestLinkerScript {
   @Test
   void debugChecksOnlyTheRequestedOutputAndItsExplicitFormat() {
      Path program = Path.of("build/main.prg");
      String others = """
            // .file [name="main.prg", type="bin"]
            .file [name="assets/main.prg", type="bin"]
            .file [name="tiles.bin", type="bin"]
            """;
      assertEquals("", LinkerScript.nonPrgType(others, program));
      assertEquals("", LinkerScript.nonPrgType(others + ".file [name=\"main.prg\"]", program));
      assertEquals("", LinkerScript.nonPrgType(others + ".file [name=\"main.prg\", type=\"PRG\"]", program));
      assertEquals("bin", LinkerScript.nonPrgType(others + ".file [name=\"./main.prg\", type=\"bin\"]", program));
      assertEquals("bin", LinkerScript.nonPrgType(".cpu _6502NoIllegals.file [type=\"bin\", name=\"main.prg\"]", program));
   }

   @Test
   void sdkScriptsRoundTrip() throws IOException {
      try(var files = Files.list(new KickCCompiler().targetDirectory())) {
         var scripts = files.filter(p -> p.toString().endsWith(".ld")).toList();
         assertFalse(scripts.isEmpty());
         for(Path path : scripts) {
            String text = Files.readString(path);
            var script = new LinkerScript(text);
            assertEquals(text, script.text());
            assertEquals(text.lines().filter(line -> line.stripLeading().startsWith(".file ")).count(), script.outputs().size(), path.toString());
            assertEquals(text.lines().filter(line -> line.stripLeading().startsWith(".segmentdef ")).count(), script.segments().size(), path.toString());
            for(var output : script.outputs()) {
               assertEquals("", output.name());
               assertTrue(output.get("name").startsWith("%O"));
               for(String key : new String[]{"name", "type", "segments"})
                  assertEquals(text, script.set(output, key, output.get(key)));
            }
            for(var segment : script.segments()) {
               assertFalse(segment.name().isBlank());
               for(String key : new String[]{"start", "startAfter", "min", "max", "align", "segments"})
                  assertEquals(text, script.set(segment, key, segment.get(key)));
            }
         }
      }
   }

   @Test
   void segmentEditsPreserveExpressionsFlagsAndComments() {
      String source = """
            /*
            .segmentdef Hidden [start=$4000] // %E
            */
            .segmentdef   Code [ start = max(%P, table[3]), /* where */ max = $fff9, fill, modify="XexFormat", _RunAddr=%E ] // keep
            .segmentdef GameRam [start=$200,max=$7ff, virtual]
            .segment Code
            :BasicUpstart(%E)
            """;
      var script = new LinkerScript(source);
      assertEquals(source.indexOf("%E", source.indexOf("_RunAddr")), script.entryOffset());
      assertEquals(-1, new LinkerScript("// %E").entryOffset());
      assertEquals(2, script.segments().size());
      var code = script.segments().getFirst();
      assertEquals("max(%P, table[3])", code.get("start"));
      assertEquals("%E", code.get("_RunAddr"));
      assertTrue(code.has("fill"));
      assertFalse(code.has("virtual"));
      assertTrue(script.segments().getLast().has("virtual"));
      assertEquals(source.replace("$fff9", "$fffa"), script.set(code, "max", "$fffa"));
      assertEquals(source.replace("max = $fff9, ", ""), script.set(code, "max", ""));
      assertEquals(source.replace("_RunAddr=%E", "_RunAddr=%E, align=$100"), script.set(code, "align", "$100"));
      String moved = script.set(code, "startAfter", "Basic");
      assertEquals(source.replace("start = max(%P, table[3])", "startAfter = \"Basic\""), moved);
      var next = new LinkerScript(moved);
      assertEquals(source, next.set(next.segments().getFirst(), "start", "max(%P, table[3])"));
   }

   @Test
   void quotedOutputAttributesAndMultilineLists() {
      String text = """
            .file [
                name = "%O", // Output
                type = "bin",
                segments = "Code, Data", modify="B2exe"
            ]
            """;
      var script = new LinkerScript(text);
      var file = script.outputs().getFirst();
      assertEquals("Code, Data", file.get("segments"));
      assertEquals(text.replace("Code, Data", "Program"), script.set(file, "segments", "Program"));
      String name = "data\\[test], \"result\".bin";
      var renamed = new LinkerScript(script.set(file, "name", name));
      assertEquals(name, renamed.outputs().getFirst().get("name"));
      assertEquals(text.replace("\"bin\"", "\"prg\""), script.set(file, "type", "prg"));
      var removed = new LinkerScript(script.set(file, "type", ""));
      assertTrue(removed.text().contains("// Output"));
      assertFalse(removed.outputs().getFirst().has("type"));
      assertEquals("B2exe", removed.outputs().getFirst().get("modify"));
   }

   @Test
   void insertionSkipsMultilineCommentsAndKeepsByteOrderMark() {
      String text = "\uFEFF.segmentdef Bank /* bank\nlocation */\n.segment Bank\n";
      var script = new LinkerScript(text);
      assertEquals("Bank", script.segments().getFirst().name());
      var next = new LinkerScript(script.addSegment("Data"));
      assertEquals(2, next.segments().size());
      assertEquals(text, next.remove(next.segments().getLast()));
      var output = new LinkerScript(script.addOutput("%O"));
      assertTrue(output.text().startsWith("\uFEFF.file "));
      assertEquals(text, output.remove(output.outputs().getFirst()));
   }

   @Test
   void bareDeclarationsAndLineEndings() {
      String text = ".segmentdef NesRom  // comment\r\n.segment NesRom\r\n";
      var script = new LinkerScript(text);
      String withAttributes = script.set(script.segments().getFirst(), "segments", "Tiles, Header");
      assertEquals(".segmentdef NesRom [segments=\"Tiles, Header\"]  // comment\r\n.segment NesRom\r\n", withAttributes);
      var next = new LinkerScript(withAttributes);
      assertEquals(text, next.set(next.segments().getFirst(), "segments", ""));
      assertEquals("  // comment\r\n.segment NesRom\r\n", script.remove(script.segments().getFirst()));
      var added = new LinkerScript(script.addSegment("Tiles"));
      assertEquals(text.replace(".segment NesRom", ".segmentdef Tiles\r\n.segment NesRom"), added.text());
      assertEquals(text, added.remove(added.segments().getLast()));
      assertThrows(IllegalArgumentException.class, () -> script.addSegment("NesRom"));
      assertThrows(IllegalArgumentException.class, () -> script.addSegment("bad]"));
      var output = new LinkerScript(script.addOutput("%O_tiles"));
      assertEquals("bin", output.outputs().getFirst().get("type"));
      assertEquals("%O_tiles", output.outputs().getFirst().get("name"));
      assertEquals(text, output.remove(output.outputs().getFirst()));
   }
}
