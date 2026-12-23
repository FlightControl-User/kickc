package dk.camelot64.kickciq;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VariablesTest {
   @TempDir Path dir;

   private Rt6502Target program() throws IOException {
      // $1000: LDX #3 / LDA #7 / INX / NOP / BRK
      Path prg = Files.write(dir.resolve("sample.prg"),
            new byte[]{0, 0x10, (byte)0xa2, 3, (byte)0xa9, 7, (byte)0xe8, (byte)0xea, 0});
      return new Rt6502Target(prg, null);
   }

   private Variables load() throws IOException {
      Path prg = dir.resolve("sample.prg");
      return Variables.load(prg, DebugMap.load(prg));
   }

   @Test
   void automaticWatchesFollowTheActiveProcedureAndCurrentStorage() throws IOException {
      var cpu = program();
      Files.writeString(dir.resolve("sample.asm"), """
            main: {
              // @kickc {"main.i":["$400","uchar","char i","local","main"],"send.i":["$04","uchar","char i","parameter","send"]}
              ldx #3
              // @kickc {"main.i":["X","uchar","char i","local","main"]}
              lda #7
              // @kickc {"main.i":["$10","uchar","char i","local","main"]}
              inx
            }
            send: {
              // @kickc {"send.i":["$04","uchar","char i","parameter","send"]}
              nop
              // @kickc {}
              brk
            }
            """);
      Files.writeString(dir.resolve("sample.dbg"), """
            <Sources>
            1,sample.asm
            </Sources>
            $1000,$1001,1,3,1
            $1002,$1003,1,5,1
            $1004,$1004,1,7,1
            $1005,$1005,1,11,1
            $1006,$1006,1,13,1
            """);
      Variables vars = load();
      var local = List.of(new Variables.Automatic("main.i", false));
      var argument = List.of(new Variables.Automatic("send.i", true));
      cpu.memory()[0x400] = 9;
      cpu.memory()[0x10] = 4;
      assertEquals(local, vars.automatic(cpu, true, true));
      assertTrue(vars.automatic(cpu, false, true).isEmpty());
      assertEquals("Memory", vars.inspect("main.i", cpu).storage());
      assertEquals("9  $09", vars.inspect("main.i", cpu).value());
      cpu.step();
      assertEquals("Register", vars.inspect("main.i", cpu).storage());
      assertEquals("3  $03", vars.inspect("main.i", cpu).value());
      cpu.step();
      assertEquals("Zero page", vars.inspect("main.i", cpu).storage());
      assertEquals("4  $04", vars.inspect("main.i", cpu).value());
      cpu.step();
      assertEquals(argument, vars.automatic(cpu, true, true));
      assertTrue(vars.automatic(cpu, true, false).isEmpty());
      assertEquals("Unavailable here", vars.inspect("main.i", cpu).value());
      cpu.step();
      assertTrue(vars.automatic(cpu, false, true).isEmpty(), "End of parameter lifetime");
      assertEquals("Unavailable here", vars.inspect("send.i", cpu).value());
      assertEquals("", vars.inspect("send.i", cpu).storage());
   }

   @Test
   void pinnedNamesResolveAgainstTheCurrentFrameAndInlineSite() throws IOException {
      var cpu = program();
      Files.writeString(dir.resolve("sample.asm"), """
            // @kickc {"i":["!$80","uchar","char i"]}
            main: {
              // @kickc {"main.i":["$04","uchar","char i","local","main"],"send.i":["$05","uchar","char i","parameter","send"]}
              ldx #3
              // @kickc {"main.i":["$04","uchar","char i","local","main"],"send.i":["X","uchar","char i","parameter","send","inline"]}
              lda #7
              // @kickc {"main.i":["$06","uchar","char i","local","main"]}
              inx
              // @kickc {}
              nop
            }
            """);
      Files.writeString(dir.resolve("sample.dbg"), """
            <Sources>
            1,sample.asm
            </Sources>
            $1000,$1001,1,4,1
            $1002,$1003,1,6,1
            $1004,$1004,1,8,1
            $1005,$1005,1,10,1
            """);
      var vars = load();
      cpu.memory()[4] = 2;
      cpu.memory()[6] = 8;
      cpu.memory()[0x80] = 9;
      var pinned = vars.watch("i");
      assertEquals(2, pinned.read(cpu).number());
      assertEquals(List.of(new Variables.Automatic("main.i", false)), vars.automatic(cpu, true, true));
      cpu.step();
      assertEquals(3, pinned.read(cpu).number());
      assertEquals("2  $02", vars.inspect("main.i", cpu).value());
      assertEquals(List.of(new Variables.Automatic("send.i", true)), vars.automatic(cpu, false, true));
      cpu.step();
      assertEquals(8, pinned.read(cpu).number());
      assertEquals("Unavailable here", vars.inspect("send.i", cpu).value());
      cpu.step();
      assertEquals(9, pinned.read(cpu).number());
      assertTrue(vars.automatic(cpu, true, true).isEmpty());
   }

   @Test
   void conditionsCheckTheCurrentDeclarationWhenALocalShadowsAnArray() throws IOException {
      var cpu = program();
      Files.writeString(dir.resolve("sample.asm"), """
            // @kickc {"items":["!$80","mem,2","char items[2]"]}
            main: {
              // @kickc {"main.items":["$04","uchar","char items","local","main"]}
              ldx #3
              // @kickc {}
              lda #7
            }
            """);
      Files.writeString(dir.resolve("sample.dbg"), """
            <Sources>
            1,sample.asm
            </Sources>
            $1000,$1001,1,4,1
            $1002,$1003,1,6,1
            """);
      var vars = load();
      cpu.memory()[4] = 2;
      cpu.memory()[0x81] = 9;
      var comparison = new BreakConditions(List.of("items == 2")).monitor(vars);
      var change = new BreakConditions(List.of("changed(items)")).monitor(vars);
      assertNotNull(comparison.check(cpu));
      assertNull(change.check(cpu));
      assertEquals("Not an array", vars.inspect("items[1]", cpu).value());
      cpu.step();
      assertNull(comparison.check(cpu));
      assertNotNull(change.check(cpu));
      assertEquals("9  $09", vars.inspect("items[1]", cpu).value());
   }

   @Test
   void liveVariablesUseScopedAddressesAndStopAtRegisterWrites() throws IOException {
      var target = program();
      Files.writeString(dir.resolve("sample.vs"), """
            al C:1000 .main
            al C:0002 .value__0
            al C:0004 .value__1
            al C:0006 .i
            """);
      Files.writeString(dir.resolve("sample.asm"), """
            // @kickc {"count":["!$80","uint","unsigned int count"]}
            aux: {
              .label value = 2
            }
            main: {
              .label value = 4
              // @kickc {}
              ldx #3
              // @kickc {"main.i":["X","uchar","char i"],"main.value":["@main.value","sint","int value"],"x":["=-2","schar","signed char x"]}
              lda #7
              inx
              nop
              // @kickc {}
              brk
            }
            """);
      Files.writeString(dir.resolve("sample.dbg"), """
            <Sources>
            1,sample.asm
            </Sources>
            <Segment>
            $1000,$1001,1,8,2,8,6
            $1002,$1003,1,10,2,10,6
            $1004,$1004,1,11,2,11,4
            $1005,$1005,1,12,2,12,4
            $1006,$1006,1,14,2,14,4
            </Segment>
            <Labels>
            Code,$0002,value,1,3,10,3,14
            Code,$0004,value,1,6,10,6,14
            </Labels>
            """);
      var vars = load();
      assertEquals(List.of("count", "main.i", "main.value", "x"), vars.names());
      assertEquals("main", vars.label(0x1000));
      assertEquals("Unavailable here", vars.inspect("i", target).value());
      assertEquals("$0080", vars.inspect("count", target).address());

      target.memory()[4] = -1;
      target.memory()[5] = -1;
      target.step();
      assertEquals(new Variables.Value("main.i", "uchar", "X", "3  $03", "char i"), vars.inspect("main.i", target));
      assertEquals("$0004", vars.inspect("value", target).address());
      assertEquals("-1  $FFFF", vars.inspect("value", target).value());
      assertEquals("-2  $FE", vars.inspect("x", target).value());
      target.step(); // LDA leaves X untouched
      assertEquals("3  $03", vars.inspect("i", target).value());
      target.step(); // INX changes the input
      assertEquals("Unavailable here", vars.inspect("i", target).value());
      assertEquals("4  $04", vars.inspect("%x", target).value());
      assertEquals(List.of(new Variables.Automatic("main.value", false)), vars.automatic(target, true, true));
      target.step(); // empty marker clears all local locations
      assertEquals("Unavailable here", vars.inspect("main.value", target).value());
      assertEquals("Unavailable here", vars.inspect("i", target).value());
      assertEquals("$0080", vars.inspect("count", target).address());
   }

   @Test
   void watchMetadataAndArrayElementsUseThePausedMemory() throws IOException {
      var target = program();
      Files.writeString(dir.resolve("sample.vs"), """
            al C:0200 .items
            al C:0300 .message
            al C:0040 .ptr
            al C:0400 .SCREEN
            al C:FFFE .large
            """);
      Files.writeString(dir.resolve("sample.runtime.meta"), """
            items\tmem,2\tLOAD_STORE\tint items[2]
            message\tstring,4\tCONSTANT\tchar message[4]
            ptr\tptr\tLOAD_STORE\tint *ptr
            SCREEN\tptr\tCONSTANT\tchar * const SCREEN
            large\tulong\tLOAD_STORE\tunsigned long large
            missing\tuchar\tLOAD_STORE\tchar missing
            """);
      var vars = load();
      byte[] ram = target.memory();
      ram[0x202] = -2;
      ram[0x203] = -1;
      ram[0x300] = 1;
      ram[0x301] = 2;
      ram[0x302] = 0;
      ram[0x303] = 3;
      ram[0x40] = 0;
      ram[0x41] = 2;
      ram[0xfffe] = ram[0xffff] = ram[0] = ram[1] = -1;
      assertEquals("00 00 FE FF", vars.inspect("items", target).value());
      assertEquals("-2  $FFFE", vars.inspect("items[1]", target).value());
      assertEquals("Index out of range", vars.inspect("items[2]", target).value());
      assertEquals("\"ab\"", vars.inspect("message", target).value());
      assertEquals("$0200", vars.inspect("ptr", target).value());
      assertEquals("$0202", vars.inspect("ptr[1]", target).address());
      assertEquals("$0400", vars.inspect("SCREEN", target).value());
      assertEquals("$0403", vars.inspect("SCREEN[3]", target).address());
      assertEquals("4294967295  $FFFFFFFF", vars.inspect("large", target).value());
      assertEquals("Missing address for missing", vars.inspect("missing", target).value());
      ram[0x202] = -3;
      assertEquals("-3  $FFFD", vars.inspect("items[1]", target).value());
   }

   @Test
   void barePrgAndBrokenSidecarsStillSupportRegistersAndAddresses() throws IOException {
      var target = program();
      assertEquals("4096  $1000", load().inspect("%PC", target).value());
      Files.writeString(dir.resolve("sample.runtime.meta"), "counter\tunknown");
      Files.writeString(dir.resolve("sample.vs"), "al C:1000 .entry");
      Files.writeString(dir.resolve("sample.asm"), "// @kickc junk");
      var vars = load();
      assertFalse(vars.warnings().isEmpty());
      for(String expr : List.of("entry", "0x1000", "$1000", "4096", "$0fff[1]"))
         assertEquals("162  $A2", vars.inspect(expr, target).value());
      for(String expr : List.of("bad", "%other", "", "[]", "$10000", "0x1000000000000", "$FFFF[1]")) {
         var value = vars.inspect(expr, target);
         assertEquals("", value.address());
         assertFalse(value.value().isBlank());
      }
   }
}
