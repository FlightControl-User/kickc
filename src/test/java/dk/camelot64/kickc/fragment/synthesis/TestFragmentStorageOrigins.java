package dk.camelot64.kickc.fragment.synthesis;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestFragmentStorageOrigins {
    @TempDir Path temp;

    @ParameterizedTest
    @CsvSource({"0x0100,true", "0xff00,true", "0xff01,false", "0xffff,false", "0x00ff,false"})
    void numericStoreMustStayOutOfZeroPageForTheEntireIndex(String base, boolean safe) throws IOException {
        var source = Files.writeString(temp.resolve("numeric.c"), """
                void main() {
                    unsigned char i = *(unsigned char*)0x6000;
                    ((unsigned char*)%s)[i] = 0x55;
                }
                """.formatted(base));
        var program = FragmentCompilation.compile(temp, source, "rt", false);
        assertEquals(safe, FragmentStorageOrigins.closed(program, root -> false));
    }

    @Test
    void anUninitializedOrWrappingStepCannotProveAReachableAddress() {
        var advance = new FragmentPointerBounds.Step(List.of(), 1, 0x401);
        for (var start : List.of(new FragmentPointerBounds.Position(-1, -1),
                new FragmentPointerBounds.Position(255, 0x400),
                new FragmentPointerBounds.Position(0, 0xff00)))
            assertFalse(advance.apply(start).get(0).safe(), start::toString);
        assertFalse(new FragmentPointerBounds.Position(0, Integer.MAX_VALUE).safe());
    }

    @Test
    void inlineAssemblyPreventsAClosedWriteSet() throws IOException {
        var source = Files.writeString(temp.resolve("opaque.c"), """
                void main() {
                    asm { sta ($20),y }
                }
                """);
        var program = FragmentCompilation.compile(temp, source, "rt", false);
        assertFalse(FragmentStorageOrigins.closed(program, root -> true));
    }
}
