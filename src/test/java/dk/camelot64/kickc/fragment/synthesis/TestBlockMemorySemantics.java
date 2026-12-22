package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.asm.AsmFormat;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Execute the actual copy and zero-fill loops, comparing all non-scratch RAM to the expected ranges. */
class TestBlockMemorySemantics {
    private static final Path OUTPUT = Path.of("target/fragment-verification/block-memory");

    @Test
    void indexedCopySamplesReachTheLastOffsetAndCanCrossPhysicalPages() {
        String name = "pvoz1_derefidx_vbuyy=_deref_pvoc1_memcpy_vbuc2";
        var parsed = (AsmFragmentSignature.Assignment) AsmFragmentSignature.parse(name);
        var offsets = FragmentIndexRanges.scaledOffsets(parsed);
        int[] lengths = {1, 2, 3, 127, 128, 254, 255};
        assertEquals(lengths.length, SignatureInputs.profiles(name));
        boolean crossedPage = false;
        for (int p = 0; p < lengths.length; p++) {
            boolean reachedEnd = false;
            for (int sample = 0; sample < Mos6502CorpusVerifier.SAMPLES; sample++) {
                var input = new SignatureInputs(parsed, p, sample, 0, offsets);
                assertEquals(AsmFormat.getAsmNumber(lengths[p]), input.bind("{c2}"));
                int end = input.y + lengths[p];
                assertTrue(end <= 256, input::describe);
                reachedEnd |= end == 256;
                int start = input.location(parsed.getLValue());
                crossedPage |= (start & 255) + lengths[p] > 256;
            }
            assertTrue(reachedEnd, "Missing final offset $ff for length " + lengths[p]);
        }
        assertTrue(crossedPage);
    }

    @Test
    void bothIndexesRespectTheRuntimeCountIncludingSharedRegisters() {
        String name = "pvoc1_derefidx_vbuaa=pvoc2_derefidx_vbuyy_memcpy_vbuxx";
        boolean zero = false, longest = false;
        for (int sample = 0; sample < Mos6502CorpusVerifier.SAMPLES; sample++) {
            var input = new SignatureInputs(name, 0, sample);
            assertTrue(input.a + input.x <= 256 && input.y + input.x <= 256, input::describe);
            zero |= input.x == 0;
            longest |= input.x == 255;
        }
        assertTrue(zero && longest);
        assertEquals(128, new SignatureInputs("pvoz1_derefidx_vbuaa=_memset_vbuaa", 0, 4).a);
    }

    @Test
    void literalZeroNonIndexedZeroAndWordLengthsRemainAvailable() {
        var empty = new SignatureInputs("pvoz1_derefidx_vbuyy=_memset_0", 0, 4);
        assertEquals(255, empty.y);
        assertEquals("0", new SignatureInputs("_deref_pvoc1=_deref_pvoc2_memcpy_vbuc3", 0, 4).bind("{c3}"));
        var pages = new SignatureInputs("pvom1_derefidx_vbuxx=pvoz2_derefidx_vbuyy_memcpy_vwuc1", 8, 4);
        assertEquals("$201", pages.bind("{c1}"));
        assertEquals(255, pages.y);
    }

    @Test
    void registerCountsAndOffsetsSurviveAddressSetup() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "_deref_pvoc1=_deref_pvoc2_memcpy_vbuyy",
                "_deref_pvoc1=_deref_qvoc2_memcpy_vbuyy",
                "_deref_pvoc1=_memset_vbuxx",
                "_deref_pvoc1=_memset_vbuyy",
                "_deref_pvoc1=pvoc2_derefidx_vbuxx_memcpy_vbuc3",
                "_deref_pvoc1=pvoc2_derefidx_vbuyy_memcpy_vbuc3",
                "_deref_pvom1=pvom1_derefidx_vbuyy_memcpy_vbuxx",
                "pvoc1_derefidx_vbuxx=_deref_pvoc2_memcpy_vbuc3",
                "pvoc1_derefidx_vbuxx=pvoc2_derefidx_vbuxx_memcpy_vbuyy",
                "pvoc1_derefidx_vbuyy=_deref_pvoc2_memcpy_vbuc3",
                "pvoc1_derefidx_vbuyy=pvoc2_derefidx_vbuyy_memcpy_vbuxx",
                "pvoz1_derefidx_vbuyy=_deref_pvoc1_memcpy_vbuc2",
                "pvoz1_derefidx_vbuaa=_deref_pvoc1_memcpy_vbuc2",
                "pvoz1_derefidx_vbuxx=_deref_pvoc1_memcpy_vbuc2",
                "pvoz1_derefidx_vbuz2=_deref_pvoc1_memcpy_vbuc2",
                "_deref_pvoc1=pvoz1_derefidx_vbuyy_memcpy_vbuc2",
                "pvoz1_derefidx_vbuyy=_deref_pvoc1_memcpy_1",
                "pvoz1_derefidx_vbuyy=_deref_pvoc1_memcpy_3",
                "pvoz1_derefidx_vbuyy=_memset_vbuc1",
                "pvoc1_derefidx_vbuyy=_memset_vbuyy",
                "pvoc1_derefidx_vbuxx=_memset_vbuaa",
                "pvoz1_derefidx_vbuyy=pvoz2_derefidx_vbuyy_memcpy_vbum3",
                "_deref_pvom1=pvoz2_derefidx_vbuaa_memcpy_vbuaa",
                "_deref_pvoc1=_memset_vbuaa",
                "pvoz1_derefidx_vbuaa=pvoz2_derefidx_vbuaa_memcpy_vbuaa",
                "pvoz1_derefidx_vbuaa=_memset_vbuaa",
                "_deref_pvoz1=_memset_vbum3",
                "pvoc1_derefidx_vbuaa=pvoc2_derefidx_vbuyy_memcpy_vbuxx"
        ), OUTPUT.resolve("registers"));
    }

    @Test
    void literalLengthsAndSymbolicLimits() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "_deref_pvoc1=_memset_0", "_deref_pvoc1=_deref_pvoc2_memcpy_0",
                "_deref_pvoc1=_memset_1", "_deref_pvoc1=_deref_pvoc2_memcpy_1",
                "_deref_pvoc1=_memset_2", "_deref_pvoc1=_deref_pvoc2_memcpy_2",
                "_deref_pvoc1=_memset_3", "_deref_pvoc1=_deref_pvoc2_memcpy_3",
                "_deref_pvoz1=_memset_1", "_deref_pvoz1=_deref_pvoz2_memcpy_1",
                "_deref_pvom1=_deref_pvom2_memcpy_1",
                "_deref_pvoc1=_memset_vbuc2", "_deref_pvoc1=_deref_pvoc2_memcpy_vbuc3"
        ), OUTPUT.resolve("limits"));
    }

    @Test
    void exactPageLengthsAndTailsKeepBothPointersIntact() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "_deref_pvoc1=_memset_vwuc2",
                "_deref_pvoc1=_deref_pvoc2_memcpy_vwuc3",
                "_deref_pvoc1=_deref_pvoz1_memcpy_vwuc2",
                "_deref_pvoc1=_deref_pvoz1_memcpy_vwum2",
                "_deref_pvoc1=_deref_pvoz1_memcpy_vwuz2",
                "pvoz1_derefidx_vbuxx=_memset_vwum2",
                "pvom1_derefidx_vbuyy=_memset_vwuz2",
                "pvom1_derefidx_vbuxx=pvoz2_derefidx_vbuyy_memcpy_vwuc1"
        ), OUTPUT.resolve("pages"));
    }

    @Test
    void transfersCanOverwriteTheirOwnBindings() throws IOException {
        for (String target : List.of("z1", "z2", "m3")) {
            Mos6502CorpusVerifier.verify(List.of("_deref_pvoz1=_deref_pvoz2_memcpy_vbum3",
                    "_deref_pvoz1=_memset_vbum3"), OUTPUT.resolve("alias-" + target), false, in -> {
                int address = SignatureInputs.address(target);
                int pointer = SignatureInputs.address("z1");
                in.before[pointer] = (byte) address;
                in.before[pointer + 1] = (byte) (address >>> 8);
                in.before[SignatureInputs.address("m3")] = 5;
            });
        }
        // The first complete page overwrites the low count byte needed for the tail.
        Mos6502CorpusVerifier.verify(List.of("_deref_pvoz1=_deref_pvoz2_memcpy_vwum3",
                "_deref_pvoz1=_memset_vwum3"), OUTPUT.resolve("alias-word"), false, in -> {
            int address = SignatureInputs.address("m3");
            int pointer = SignatureInputs.address("z1");
            in.before[pointer] = (byte) address;
            in.before[pointer + 1] = (byte) (address >>> 8);
        });
    }

    @Test
    void unsupportedOffsetsAndCountsCannotBecomeByteStores() {
        for (String name : List.of(
                "_deref_pvoc1=_memset_vduc2", "_deref_pvoc1=_memset_vwuaa",
                "pvoc1_derefidx_vwum2=_memset_vbuxx", "_deref_pvoc1=_deref_pvoc2_memcpy_vduc3",
                "_deref_pvoc1=_memset_vbuzz")) {
            assertNull(AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(name), TargetCpu.MOS6502), name);
        }
    }
}
