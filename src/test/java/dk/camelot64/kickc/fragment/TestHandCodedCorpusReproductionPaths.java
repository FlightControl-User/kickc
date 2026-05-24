package dk.camelot64.kickc.fragment;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TestHandCodedCorpusReproductionPaths {

    @Test
    void sanitizeFilePart_capsLength_and_keeps_stable_suffix() {
        String signature = "0_neq_(qbuz1_derefidx_vbuyy)_derefidx_vbuxx_then_la1__very_long_signature_tail_for_windows_path_budget";
        String sanitized = TestHandCodedCorpusReproduction.sanitizeFilePart(signature, 32);

        assertTrue(sanitized.length() <= 32);
        assertTrue(sanitized.contains("__"));
        assertEquals(sanitized, TestHandCodedCorpusReproduction.sanitizeFilePart(signature, 32));
    }

    @Test
    void sanitizeFilePart_replaces_non_filename_chars() {
        String sanitized = TestHandCodedCorpusReproduction.sanitizeFilePart("cpu/name:with*chars?", 24);
        assertFalse(sanitized.contains("/"));
        assertFalse(sanitized.contains(":"));
        assertFalse(sanitized.contains("*"));
        assertFalse(sanitized.contains("?"));
    }
}

