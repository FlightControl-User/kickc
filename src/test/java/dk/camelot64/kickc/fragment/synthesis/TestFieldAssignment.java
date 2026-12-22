package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.model.CompileError;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** Exercise the C field-lvalue rewrite before an invalid fragment can reach the assembler. */
class TestFieldAssignment {

   @TempDir Path directory;

   @Test
   void rejectsFieldWritesPastEndOfStorage() {
      rejects("char", "BYTE1", "A", 1, 2);
      rejects("char", "WORD0", "A", 1, 2);
      for(String register : new String[] { "A", "X", "Y" }) {
         rejects("int", "BYTE2", register, 2, 3);
         rejects("int", "BYTE3", register, 2, 4);
         rejects("int", "WORD1", register, 2, 4);
      }
   }

   private void rejects(String type, String field, String register, int size, int required) {
      String source = """
            __mem __ma volatile unsigned %s dest;
            void write(register(%s) unsigned char b) {
               %s(dest) = b;
            }
            void main() {
               write(*(unsigned char*)0xd012);
               *(unsigned %s*)0x0400 = dest;
            }
            """.formatted(type, register, field, type);
      CompileError error = assertThrows(CompileError.class, () -> FragmentCompilation.compile(directory, source));
      assertNotNull(error.getSource());
      assertEquals(3, error.getSource().getLineNumber());
      assertEquals("Cannot assign " + field + " to a " + size + "-byte value. The field requires at least " +
            required + " bytes.", error.getMessage());
   }

   @Test
   void acceptsWritesAtCorrectOffsets() throws IOException {
      var program = FragmentCompilation.compile(directory, """
            __mem __ma volatile unsigned int small;
            __mem __ma volatile unsigned long large;
            void main() {
               BYTE1(small) = *(unsigned char*)0xd012;
               *(unsigned int*)0x0400 = small;
               BYTE2(large) = *(unsigned char*)0xd012;
               *(unsigned long*)0x0402 = large;
               WORD1(large) = *(unsigned int*)0xd012;
               *(unsigned long*)0x0406 = large;
               BYTE3(large) = *(unsigned char*)0xd012;
               *(unsigned long*)0x040a = large;
            }
            """);
      String asm = program.getAsm().toString();
      for(String location : new String[] { "small+1", "large+2", "large+3" })
         assertTrue(asm.lines().anyMatch(line -> line.trim().matches("st[axy]\\s+" + Pattern.quote(location))), asm);
   }
}
