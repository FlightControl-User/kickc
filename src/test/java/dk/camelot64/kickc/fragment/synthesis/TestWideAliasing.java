package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static dk.camelot64.kickc.fragment.synthesis.SignatureInputs.address;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestWideAliasing {
    private static final Path OUTPUT = Path.of("target/fragment-verification/alias");

    private static void point(SignatureInputs inputs, String name, int target) {
        int base = address(name);
        inputs.before[base] = (byte) target;
        inputs.before[base + 1] = (byte) (target >>> 8);
    }

    @Test
    void destinationCanOverwriteItsOwnPointer() throws IOException {
        Mos6502CorpusVerifier.verify(List.of("_deref_pwsz1=_deref_pwsz1_rol_1", "_deref_pwuz1=vwum2"),
                OUTPUT.resolve("self"), false, in -> point(in, "z1", address("z1") + in.sample % 3 - 1));
    }

    @Test
    void byteStoresReuseTheScalarTableFetchWithLiveOrLoadedIndices() throws IOException {
        var names = List.of("(qbuc1_derefidx_vbuxx)_derefidx_vbuc2=vbuaa",
                "_deref_(qbuc1_derefidx_vbuxx)=vbuaa", "_deref_(qbuc1_derefidx_vbuyy)=vbuaa",
                "_deref_(qbuz1_derefidx_vbuyy)=vbuaa", "_deref_(qbuz1_derefidx_vbuc1)=vbuxx");
        Mos6502CorpusVerifier.verifyGenerated(names, OUTPUT.resolve("indices"));
        var template = AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(names.get(0)), TargetCpu.MOS6502);
        // Keep the displacement in Y. Folding it into a temporary word more than doubles the size.
        assertTrue(template.getBody().contains("ldy #{c2}"));
    }

    @Test
    void indexedWordsCanCoincideOrBeAdjacentAcrossAPage() throws IOException {
        Mos6502CorpusVerifier.verify(List.of("pwuz1_derefidx_vbuyy=pwuz2_derefidx_vbuyy",
                        "pwuz1_derefidx_vbuyy=pwuz2_derefidx_vbuyy_plus_vwum3"),
                OUTPUT.resolve("overlap"), false, in -> {
                    point(in, "z1", 0x70ff);
                    point(in, "z2", 0x70ff + 2 * (in.sample % 3 - 1));
                });
    }

    @Test
    void shiftingAProjectionPreservesUnreadBytesOfTheSameValue() throws IOException {
        var cases = new ArrayList<String>();
        for (String value : List.of("vdum1", "vduz1"))
            for (String field : List.of("word0", "word1", "byte1", "byte2", "byte3"))
                for (int count : List.of(1, 8, 9, 15, 16, 17, 24))
                    cases.add(value + "=(_" + field + "_" + value + ")_rol_" + count);
        Mos6502CorpusVerifier.verifyGenerated(cases, OUTPUT.resolve("projections"));
    }

    @Test
    void carryChainsBitwiseAndCompositionKeepOriginalOperands() throws IOException {
        Mos6502CorpusVerifier.verify(List.of(
                "vdum1=vwum1_dword_vwum2", "vdum1=_word1_vdum1", "vdum1=vdum2_setword0_vwum1",
                "vdum1=(_word0_vdum1)_dword_(_word1_vdum1)", "vdum1=(_word1_vdum1)_dword_(_word0_vdum1)",
                "vwum1=_deref_pbuz2_plus_vwum3", "vwum1=_deref_pbuz2_band_vwum3",
                "vdum1=_deref_pwuz2_bxor_vdum3", "vdum1=_deref_pwuz2_plus_vdum3",
                "vdum1=_deref_pwuz2_rol_8", "vdum1=_deref_pwuz2", "vdum1=_deref_pduz2_ror_8",
                "vdum1=_deref_pwuz2_rol_1", "vdum1=_deref_pwsz2_ror_8", "vdum1=_deref_pwsz2_minus_vdum1",
                "vdum1=_deref_pduz2_minus_vdum1", "vdum1=_deref_pduz2_band_vdum1",
                "vdum1=_deref_pduz2_bor_vdum1", "vdum1=(_word1_vdum1)_dword__deref_pwuz2",
                "vdum1=(_word0_vdum1)_dword__deref_pwuz2"
        ), OUTPUT.resolve("wide-arithmetic"), false, in -> {
            int delta = in.sample % 7 - 3;
            point(in, "z2", address("m1") + delta);
        });
        Mos6502CorpusVerifier.verify(List.of(
                "vwum1=(pwuz2_derefidx_1)_band__deref_pwuz3", "vwum1=(pwuz2_derefidx_1)_minus__deref_pwuz3"
        ), OUTPUT.resolve("word-arithmetic"), false, in -> {
            int delta = 2 * (in.sample % 3 - 1);
            // The first operand has a one-byte displacement in the signature.
            point(in, "z2", address("m1") + delta - 1);
            point(in, "z3", address("m1") - delta);
        });
    }
}
