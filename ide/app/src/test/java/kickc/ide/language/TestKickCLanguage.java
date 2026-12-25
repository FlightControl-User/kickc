package kickc.ide.language;

import kickc.ide.language.KickCLanguage.Document;
import kickc.ide.language.KickCLanguage.Kind;
import kickc.ide.language.KickCLanguage.Symbol;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static kickc.ide.language.KickCLanguage.*;
import static org.junit.jupiter.api.Assertions.*;

class TestKickCLanguage {

   private static Document source(String text) {
      return analyze(Path.of("main.c"), text);
   }

   private static List<String> suggest(String text, Document... project) {
      return complete(source(text), text.length(), List.of(project)).stream().map(Symbol::name).toList();
   }

   @Test
   void lexerPreservesEditorOffsetsAndKickCSyntax() {
      Document input = source("// \uD83C\uDF10\n__zp byte i = $fa; for(i : 0..9) { asm { lda #%1010 } }");
      assertEquals(List.of("__zp"), tokens(input, Kind.DIRECTIVE));
      assertEquals(List.of("byte"), tokens(input, Kind.TYPE));
      assertEquals(List.of("$fa", "0", "9", "%1010"), tokens(input, Kind.NUMBER));
      assertEquals(List.of("lda"), tokens(input, Kind.ASSEMBLY));
      assertTrue(tokens(input, Kind.OPERATOR).contains(".."));
      Document inline = source("void draw() { asm { lda {color} } byte local; }");
      assertEquals("local", inline.locals().getFirst().symbol().name());
   }

   private static List<String> tokens(Document document, Kind kind) {
      return document.spans().stream().filter(span -> span.kind() == kind)
            .map(span -> document.text().substring(span.start(), span.end())).toList();
   }

   @Test
   void outlineShowsProceduresAndDirectivesInSourceOrder() {
      Document input = analyze(Path.of("paint.c"), """
            #pragma target(cx16)
            #include <cx16.h>
            #import "gfx.h"
            typedef byte Color;
            Color __bank(cx16_ram, 1) paint(Color ink);
            #define INK(c) \\
                ((c) & 15)
            __interrupt(hardware_clobber) void irq() {
               #ifdef ENABLE
               byte local = paint(INK(1));
               #endif
            }
            // #error ignored
            """);
      List<Symbol> outline = input.outline();
      assertEquals(List.of("#pragma target(cx16)", "#include <cx16.h>", "#import \"gfx.h\"", "Color",
            "paint", "#define INK(c) \\", "irq", "#ifdef ENABLE", "#endif"), outline.stream().map(Symbol::name).toList());
      assertEquals(List.of(1, 2, 3, 4, 5, 6, 8, 9, 11), outline.stream().map(Symbol::line).toList());
      assertEquals(Kind.FUNCTION, outline.get(4).kind());
      assertEquals("Color __bank(cx16_ram, 1) paint(Color ink)", outline.get(4).signature());
      assertEquals(Kind.DIRECTIVE, outline.get(5).kind());
      assertEquals(Kind.FUNCTION, outline.get(6).kind());
      assertEquals(List.of("Color", "paint", "INK", "irq"), input.symbols().stream().map(Symbol::name).toList());
      assertEquals(List.of("INK"), suggest("INK", input));
   }

   @Test
   void declarationsAcrossFilesAndNestedCalls() {
      Document header = analyze(Path.of("gfx.h"), """
            /// Paint a pixel.
            /// Uses the active palette.
            void draw(byte x, byte y);
            #define WIDTH 40
            """);
      Document input = source("void main() { draw(f(\")\"), /* ) */ ");
      assertEquals(List.of("draw"), suggest("dra", header));
      assertEquals(List.of("WIDTH"), suggest("WID", header));
      Symbol draw = info(input, input.text().indexOf("draw") + 2, List.of(header)).orElseThrow();
      assertEquals(header.path(), draw.path());
      assertEquals(3, draw.line());
      assertEquals("void draw(byte x, byte y)", draw.signature());
      assertEquals("Paint a pixel.\nUses the active palette.", draw.documentation());
      assertEquals(draw, callInfo(input, input.text().length(), List.of(header)).orElseThrow());
   }

   @Test
   void offerOnlyIdentifiersInScope() {
      String program = "void earlier() { byte previous; } void render(word prism) { char present; ";
      assertEquals(List.of("present", "prism"), suggest(program + "pr"));
      assertTrue(suggest("pre", source(program)).isEmpty());
      assertTrue(suggest(program + "// pre").isEmpty());
      assertTrue(suggest(program + "/* pre").isEmpty());
      assertTrue(suggest(program + "\"pre").isEmpty());
      assertTrue(suggest(program + "\"present\"").isEmpty());
      assertFalse(suggest("void newName() { ea", source(program)).contains("earlier"));
      assertEquals(List.of("earlier", "render"), source(program).symbols().stream().map(Symbol::name).toList());
   }

   @Test
   void registerMembersAndDocumentation() {
      Document hardware = analyze(Path.of("vic.h"), """
            struct Chip {
               /// Current raster line
               byte RASTER;
               byte COLOR;
            };
            struct Chip* const VICII = (struct Chip*)0xd000;
            """);
      assertEquals(List.of("RASTER"), suggest("VICII->RA", hardware));
      assertEquals(List.of("COLOR"), suggest("struct Chip vic; vic.CO", hardware));
      Document use = source("VICII->RASTER");
      assertEquals("Current raster line", info(use, 10, List.of(hardware)).orElseThrow().documentation());
      assertTrue(suggest("RAS", hardware).isEmpty());
   }

   @Test
   void kickcSyntaxAndHeaderCompletions() {
      assertEquals(List.of("__interrupt"), suggest("__inter"));
      assertEquals(List.of("#pragma"), suggest("#pra"));
      assertEquals(List.of("target"), suggest("#pragma tar"));
      assertTrue(suggest("asm { ld").contains("lda"));
      assertEquals(List.of("conio.h"), suggest("#include <con", analyze(Path.of("conio.h"), "")));
      String partial = "#import \"gfx/sprite.";
      assertEquals("sprite.", partial.substring(prefixStart(partial, partial.length())));
      assertEquals(List.of("sprite.h"), suggest(partial, analyze(Path.of("gfx/sprite.h"), "")));
   }

   @Test
   void navigationRequiresACompleteIncludeOrImport() {
      Document input = source("  #include <gfx/draw.h> // note\n#import \"my header.h\"");
      assertEquals("<gfx/draw.h>", includeAt(input, 3).orElseThrow());
      assertEquals("<gfx/draw.h>", includeAt(input, 15).orElseThrow());
      assertEquals("\"my header.h\"", includeAt(input, input.text().length()).orElseThrow());
      assertTrue(includeAt(input, input.text().indexOf("note")).isEmpty());
      assertTrue(includeAt(source("/*\n#include <draw.h>\n*/"), 14).isEmpty());
      assertTrue(includeAt(source("#include <draw.h"), 13).isEmpty());
      assertTrue(includeAt(source("puts(\"draw.h\");"), 8).isEmpty());
   }

   @Test
   void incompleteIncludesAndMultipleDeclarators() {
      Document input = source("#include <con\nconst byte a = 1, b = 2;\nvoid main() { byte x, y; }");
      assertEquals(List.of("a", "b", "main"), input.symbols().stream().map(Symbol::name).toList());
      assertEquals("const byte b = 2", input.symbols().get(1).signature());
      assertEquals(List.of("x", "y"), input.locals().stream().map(local -> local.symbol().name()).toList());
      assertEquals(3, input.symbols().get(2).line());
   }

   @Test
   void preferIncludedHeaderAndShowAddressRepresentations() {
      Document c64 = analyze(Path.of("c64.h"), "char * const SCREEN = (char*)0x0400;");
      Document vic = analyze(Path.of("vic20.h"), "char * const SCREEN = (char*)0x1e00;");
      Document input = source("#include <c64.h>\nSCREEN");
      assertEquals(c64.path(), info(input, 12, List.of(vic, c64)).orElseThrow().path());
      assertEquals(c64.path(), info(input, input.text().length(), List.of(vic, c64)).orElseThrow().path());
      assertEquals("$400  ·  1024  ·  %10000000000",
            info(c64, c64.text().indexOf("0x"), List.of()).orElseThrow().documentation());
   }
}
