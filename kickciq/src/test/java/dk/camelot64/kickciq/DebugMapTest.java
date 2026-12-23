package dk.camelot64.kickciq;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DebugMapTest {
   @TempDir Path dir;

   @Test
   void joinsInclusiveDumpRangesAndIndexesEachSourceRangeOnce() throws IOException {
      Path c = Files.writeString(dir.resolve("first & second.c"), "void main() {\n  write();\n}\n");
      Path header = Files.writeString(dir.resolve("inline.h"), "return;\n");
      Path asm = Files.writeString(dir.resolve("demo,1.asm"), """
              jsr main
              // @kickc {}
              // first & second.c:2
              lda #1
              sta $0400
              // @kickc {}
              // inline.h:1
              nop
              // @kickc {}
              // first & second.c:2
              lda #2
              // @kickc {}
              rts
            """);
      Files.writeString(dir.resolve("demo,1.dbg"), """
            <C64debugger version="1.0">
              <Sources values="INDEX,FILE">
                0,KickAss.jar:/include/autoinclude.asm
                1,C:\\moved\\demo,1.asm
              </Sources>
              <Segment name="Program">
                <Block name="Basic">
                  $0801,$0802,0,38,2,38,6
                </Block>
                <Block name="Code">
                  $080d,$080f,1,1,3,1,5
                  $0810,$0811,1,4,3,4,5
                  $0812,$0814,1,5,3,5,5
                  $0815,$0815,1,8,3,8,5
                  $0816,$0817,1,11,3,11,5
                  $0818,$0818,1,13,3,13,5
                </Block>
              </Segment>
              <Segment name="Code">
                <Block name="Code">
                  $0810,$0811,1,4,3,4,5
                </Block>
              </Segment>
            </C64debugger>
            """);
      DebugMap map = DebugMap.load(dir.resolve("demo,1.prg"));
      assertEquals(List.of(), map.warnings());
      assertEquals(List.of(c, header), map.sources());
      assertEquals(List.of(asm), map.assemblies());
      assertEquals("  write();", map.lines(c).get(1));
      assertNull(map.assembly(0x0801));
      assertNull(map.source(0x080f));
      assertNull(map.source(0x0818));
      assertEquals(new DebugMap.Location(header, 1), map.source(0x0815));
      var line = new DebugMap.Location(c, 2);
      assertEquals(line, map.source(0x0814));
      assertEquals(List.of(0x0810, 0x0816), map.addresses(line));
      assertEquals(new DebugMap.Location(asm, 5), map.assembly(0x0814));
      assertEquals(List.of(0x0812), map.addresses(map.assembly(0x0814)));
      assertTrue(map.addresses(new DebugMap.Location(c, 3)).isEmpty());
   }

   @Test
   void missingSourcesAndInvalidRangesKeepUsableAssemblyAndClearPreviousMapping() throws IOException {
      Path c = Files.writeString(dir.resolve("test file.c"), "run();\n");
      Path asm = Files.writeString(dir.resolve("test.asm"), """
            // %s:1
            nop
            // missing.c:2
            rts
            """.formatted(c.toUri()));
      Files.writeString(dir.resolve("test.dbg"), """
            <Sources>
            1,test.asm
            </Sources>
            <Segment>
            $fffe,$fffe,1,2,1,2,3
            $ffff,$ffff,1,4,1,4,3
            $ffff,$10000,1,2,1,2,3
            $0000,$0000,1,0,1,0,3
            $ffff,$0000,1,2,1,2,3
            $garbage
            </Segment>
            """);
      DebugMap map = DebugMap.load(dir.resolve("test.prg"));
      assertEquals(new DebugMap.Location(c, 1), map.source(0xfffe));
      assertNull(map.source(0xffff));
      assertNull(map.assembly(0));
      assertEquals(new DebugMap.Location(asm, 4), map.assembly(0xffff));
      assertFalse(map.warnings().isEmpty());
   }

   @Test
   void labelsAreMatchedByDeclarationLineEvenWhenNamesCollide() throws IOException {
      Path asm = Files.writeString(dir.resolve("labels.asm"), """
            aux: {
               .label value = 2
            }
            main: {
               .label value = 4
            }
            """);
      Files.writeString(dir.resolve("labels.dbg"), """
            <Sources>
            1,labels.asm
            </Sources>
            <Labels values="SEGMENT,ADDRESS,NAME,START,END,FILE_IDX,LINE1,COL1,LINE2,COL2">
               Code,$0002,value,1,2,10,2,14
               Code,$0004,value,1,5,10,5,14
            </Labels>
            """);
      DebugMap map = DebugMap.load(dir.resolve("labels.prg"));
      assertEquals(2, map.labelAddress(new DebugMap.Location(asm, 2)));
      assertEquals(4, map.labelAddress(new DebugMap.Location(asm, 5)));
      assertEquals(-1, map.labelAddress(new DebugMap.Location(asm, 6)));
      assertTrue(map.addresses(new DebugMap.Location(asm, 2)).isEmpty());
   }

   @Test
   void rawBinaryAndUnmappedAssemblyCanStillBeOpened() throws IOException {
      Path prg = dir.resolve("raw.prg");
      assertTrue(DebugMap.load(prg).assemblies().isEmpty());
      Path asm = Files.writeString(dir.resolve("raw.asm"), "rts\n");
      DebugMap map = DebugMap.load(prg);
      assertEquals(List.of("rts"), map.lines(asm));
      assertTrue(map.sources().isEmpty());
      assertNull(map.assembly(0x0801));
      assertFalse(map.warnings().isEmpty());
   }
}
