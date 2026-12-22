package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.model.symbols.Variable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A cached global index is valid only if an indirect store cannot change it. */
class TestGlobalStoreAliases {
    @TempDir Path temp;

    @Test
    void fullByteIndexCrossesPageIntoOrdinaryRam() throws IOException {
        byte[] ram = run("page", "(unsigned char*)0x41f0", (memory, symbols) -> memory[0x6002] = (byte) 0xff);
        assertEquals(0xa5, ram[0x42ef] & 255);
        assertEquals(0xff, ram[0x400] & 255);
    }

    @Test
    void addressTakenIndexChangesThroughPointer() throws IOException {
        byte[] ram = run("address", "&idx", (memory, symbols) -> memory[0x6002] = 0);
        assertEquals(0xa5, ram[0x400] & 255);
    }

    @Test
    void highPointerCanWrapBackIntoZeroPage() throws IOException {
        byte[] ram = run("wrap", "(unsigned char*)0xffff", (memory, symbols) ->
                memory[0x6002] = (byte) (zeroPage(symbols, "idx") + 1));
        assertEquals(0xa5, ram[0x400] & 255);
    }

    @ParameterizedTest
    @ValueSource(strings = {"idx", "screen"})
    void pointerReadFromRamCanOverwriteIndexOrItself(String target) throws IOException {
        byte[] ram = run("raw-" + target, "(unsigned char*) *(unsigned int*)0x6000", (memory, symbols) -> {
            // supply screen + 1 == &target without exposing that address to the compiler
            memory[0x6000] = (byte) (zeroPage(symbols, target) - 1);
            memory[0x6001] = 0;
            memory[0x6002] = 1;
        });
        assertEquals(target.equals("idx") ? 0xa5 : 1, ram[0x400] & 255);
        if (target.equals("screen")) assertEquals(0xa5, ram[0x401] & 255);
    }

    private byte[] run(String name, String alternate, BiConsumer<byte[], String> initialize) throws IOException {
        Path source = Files.writeString(temp.resolve("global-store-" + name + ".c"), """
                __ma __zp unsigned char idx;
                __ma __zp unsigned char* screen = (unsigned char*)0x4100;
                void main() {
                    if (*(unsigned char*)0x6003) screen = %s;
                    idx = *(unsigned char*)0x6002;
                    screen[idx] = 0xa5;
                    *(unsigned char*)0x400 = idx;
                    *(unsigned char*)0x401 = BYTE0((unsigned int)screen);
                }
                """.formatted(alternate));
        var program = FragmentCompilation.compile(temp, source, "rt", false);
        var screen = (Variable) program.getScope().getLocalSymbol("screen");
        assertEquals(name.equals("page"), new FragmentGlobalAliases(program).test(screen.getVariableRef()), name);
        return FragmentCompilation.runWithSymbols(temp, source, (memory, symbols) -> {
            memory[0x6003] = 1;
            initialize.accept(memory, symbols);
        });
    }

    private static int zeroPage(String symbols, String name) {
        var match = Pattern.compile("[.]label " + name + "=[$]([0-9a-fA-F]+)").matcher(symbols);
        assertTrue(match.find(), symbols);
        int address = Integer.parseInt(match.group(1), 16);
        assertTrue(address > 0 && address < 255, symbols);
        return address;
    }
}
