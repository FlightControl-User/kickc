package kickc.fragment.synthesis;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Check parallel phi copies through the compiler, assembler and CPU. */
class TestParallelPhiCopies {
    @TempDir Path dir;

    @Test
    void pointerSwapPreservesBothInputsAcrossCalls() throws IOException {
        byte[] ram = FragmentCompilation.run(dir, Path.of("src/test/kc/compiler/pointers/pointer-swap.c"), null);
        // The program prints each pointer's low nibble. The two ten-byte arrays
        // have distinct nibbles, but their absolute addresses depend on code size.
        byte first = ram[0x402], second = ram[0x404];
        assertNotEquals(first, second);
        for (int i = 1; i <= 3; i++) {
            int row = 0x400 + 40 * i;
            assertEquals(i % 2 == 1 ? first : second, ram[row]);
            assertEquals(i % 2 == 1 ? second : first, ram[row + 2]);
            assertEquals(ram[row], ram[row + 4]);
        }
    }

    @Test
    void threeWordRotationPreservesTheFullCycle() throws IOException {
        Path source = Files.writeString(dir.resolve("rotate.c"), """
                word first = 0x1234;
                word second = 0x5678;
                word third = 0x9abc;
                word* output = (word*)0x0400;
                void rotate() {
                    word save = first;
                    first = second;
                    second = third;
                    third = save;
                    output[0] = first;
                    output[1] = second;
                    output[2] = third;
                    output += 3;
                }
                void main() {
                    rotate();
                    rotate();
                    rotate();
                    rotate();
                }
                """);
        byte[] ram = FragmentCompilation.run(dir, source, null);
        int[] words = {0x1234, 0x5678, 0x9abc};
        for (int i = 0; i < 12; i++) {
            int p = 0x400 + 2 * i;
            assertEquals(words[(i / 3 + 1 + i % 3) % 3], (ram[p] & 255) | ((ram[p + 1] & 255) << 8), "word " + i);
        }
    }
}
