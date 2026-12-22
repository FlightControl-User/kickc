package dk.camelot64.kickc.fragment.synthesis;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TestIndexedProjectionAliasing {
    private static final Path OUTPUT = Path.of("target/fragment-verification/alias");

    @Test
    void boundOperandsAndPageCrossingStores() throws IOException {
        Mos6502CorpusVerifier.verifyBoth(List.of(
                "(_deref_qwuc1)_derefidx_vbuyy=vwuc2", "(_deref_qwuc1)_derefidx_vbuyy=vwum1",
                "pbuc1_derefidx_vbuyy=pbuc1_derefidx_vbuxx",
                "vwuz1=pwuz1_derefidx_vbuyy_minus_vwum2", "vwuz1=pwuz2_derefidx_vbuyy_minus_vwuz3"
        ), OUTPUT.resolve("indexed-stores"), input -> {});
    }

    @Test
    void lastWordCanReadTheHighByteOfItsOwnPointer() throws IOException {
        Mos6502CorpusVerifier.verifyBoth(List.of(
                "vbuaa=_byte1_pwuz1_derefidx_vbuyy",
                "vbuaa=_byte1_pwuz1_derefidx_vbuc1",
                "vbuaa=_byte1_qvoz1_derefidx_vbuc1"
        ), OUTPUT.resolve("pointer-high"), input -> {
            int pointer = SignatureInputs.address("z1");
            // With offset $fe the effective address wraps to the pointer itself.
            input.before[pointer] = (byte) (pointer + 2);
            input.before[pointer + 1] = (byte) 0xff;
        });
    }

    @Test
    void onlyTheScaledIndexIsAligned() {
        // Sample 4 supplies $ff in both A and Y. Profile 4 supplies all-one constants.
        var store = new SignatureInputs("(_deref_qwuc1)_derefidx_vbuyy=vwuc2", 4, 4);
        assertEquals(254, store.y);
        assertEquals(255, store.a);
        assertEquals("$ffff", store.bind("{c2}"));
        var mixed = new SignatureInputs("pwuc1_derefidx_vbuaa=pwuc1_derefidx_vbuaa_minus_pbuc2_derefidx_vbuyy", 4, 4);
        assertEquals(254, mixed.a);
        assertEquals(255, mixed.y);
        var table = new SignatureInputs("vbuaa=_byte1_qvoz1_derefidx_vbuc1", 4, 4);
        assertEquals("$fe", table.bind("{c1}"));
        var wide = new SignatureInputs("vdum1=pduz2_derefidx_vbuz1", 4, 4);
        assertEquals(252, wide.before[SignatureInputs.address("z1")] & 255);
    }
}
