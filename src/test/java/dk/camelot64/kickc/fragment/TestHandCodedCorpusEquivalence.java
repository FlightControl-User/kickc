package dk.camelot64.kickc.fragment;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestHandCodedCorpusEquivalence {

    @Test
    void commutativeBandLoadOrderDifferenceIsAccepted() {
        assertTrue(
                TestHandCodedCorpusReproduction.isEquivalentNonFatalMismatch(
                        "vbuaa=vbuc1_band_vbum1",
                        "lda {m1}\nand #{c1}",
                        "lda #{c1}\nand {m1}"),
                "Expected commutative AND load-order swap to be treated as equivalent");
    }

    @Test
    void commutativePlusLoadOrderDifferenceIsAccepted() {
        assertTrue(
                TestHandCodedCorpusReproduction.isEquivalentNonFatalMismatch(
                        "vbuaa=vbuc1_plus_vbum1",
                        "lda {m1}\nclc\nadc #{c1}",
                        "lda #{c1}\nclc\nadc {m1}"),
                "Expected commutative ADC load-order swap to be treated as equivalent");
    }

    @Test
    void nonCommutativeMinusLoadOrderDifferenceIsRejected() {
        assertFalse(
                TestHandCodedCorpusReproduction.isEquivalentNonFatalMismatch(
                        "vbuaa=vbuc1_minus_vbum1",
                        "lda {m1}\nsec\nsbc #{c1}",
                        "lda #{c1}\nsec\nsbc {m1}"),
                "Non-commutative subtraction must remain a hard mismatch");
    }
}
