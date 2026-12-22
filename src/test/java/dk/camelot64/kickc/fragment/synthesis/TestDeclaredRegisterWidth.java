package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.model.CompileError;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestDeclaredRegisterWidth {
    @ParameterizedTest
    @CsvSource({"A,void*,2", "A,void**,2", "X,unsigned int,2", "Y,unsigned long,4", "Z,unsigned int,2"})
    void rejectsWideValuesInNamedCpuRegisters(String register, String type, int bytes, @TempDir Path dir) {
        String source = """
                void main() {
                    register(%s) %s value = (%s) *((unsigned int*)0xd012);
                    *((unsigned int*)0x400) = (unsigned int)value;
                }
                """.formatted(register, type, type);
        CompileError error = assertThrows(CompileError.class, () -> FragmentCompilation.compile(dir, source));
        assertTrue(error.getMessage().contains("value requires " + bytes + " bytes"), error.getMessage());
        assertTrue(error.getMessage().contains("register " + register), error.getMessage());
    }

    @Test
    void acceptsByteAndBooleanInAccumulator(@TempDir Path dir) throws IOException {
        var bytes = FragmentCompilation.compile(dir, """
                void main() {
                    register(A) unsigned char value = *((unsigned char*)0xd012);
                    *((unsigned char*)0x400) = value;
                }
                """);
        assertTrue(bytes.getAsm().toString().contains("$400"));
        var bool = FragmentCompilation.compile(dir, """
                void main() {
                    register(A) bool value = *((bool*)0xd012);
                    if (value) *((char*)0x400) = 42;
                }
                """);
        assertTrue(bool.getAsm().toString().contains("$400"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0x40", "0x420"})
    void acceptsWordInExplicitMemory(String address, @TempDir Path dir) throws IOException {
        var program = FragmentCompilation.compile(dir, """
                void main() {
                    __address(%s) unsigned int value = *((unsigned int*)0xd012);
                    *((unsigned int*)0x400) = value;
                }
                """.formatted(address));
        assertTrue(program.getAsm().toString().contains("$400+1"));
    }
}
