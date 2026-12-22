package dk.camelot64.kickc.fragment.synthesis;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static dk.camelot64.kickc.fragment.synthesis.SignatureInputs.address;

class TestWordBoundaries {
    private static void point(SignatureInputs input, String slot, int base) {
        input.before[address(slot)] = (byte) base;
        input.before[address(slot) + 1] = (byte) (base >>> 8);
    }

    @Test
    void readHighByteBeforeClearingItInPlace(@TempDir Path output) throws IOException {
        Mos6502CorpusVerifier.verifyBoth(List.of("vwum1=pwuc1_derefidx_vbuyy_ror_8",
                "vwum1=pwuz2_derefidx_vbuyy_ror_8"), output, input -> {
            // The absolute base is fixed at assembly time. Y = 0 copies in place.
            if (input.signature.contains("pwuc1")) input.bindPointer(1, address("m1"));
            else point(input, "z2", address("m1") + 2 * (input.sample % 3 - 1) - input.y);
        });
    }

    @Test
    void wordsMayCoincideOrBeAdjacent(@TempDir Path output) throws IOException {
        Mos6502CorpusVerifier.verifyBoth(List.of("vwuz1=pwuz2_derefidx_vbuyy_minus_vwuz3",
                "pwuz1_derefidx_vbuyy=pwuz2"), output, input -> {
            boolean store = input.signature.startsWith("p");
            int target = address(store ? "z2" : "z1") + 2 * (input.sample % 3 - 1);
            point(input, store ? "z1" : "z2", target - input.y);
        });
    }

    @Test
    void storesMustPreserveAPointerNeededForTheNextByte(@TempDir Path output) throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of("vwuz1=_deref_pwuz1",
                "vwuz1=_deref_pwuz1_plus_vwum2", "vwuz1=_deref_pwuz1_ror_1"), output.resolve("read"));
        Mos6502CorpusVerifier.verifyBoth(List.of("pwuz1_derefidx_vbuyy=pwuz2"), output.resolve("write"),
                input -> point(input, "z1", address("z1") - input.y));
    }
}
