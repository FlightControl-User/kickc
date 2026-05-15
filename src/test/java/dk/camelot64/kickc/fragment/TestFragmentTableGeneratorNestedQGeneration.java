package dk.camelot64.kickc.fragment;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Generator-only tests for nested-q / indexed-deref fragment signatures.
 * These assertions do not use any file fallback. They require direct generation
 * and print the signature/body so the result can be inspected by a human.
 */
public class TestFragmentTableGeneratorNestedQGeneration {

    static Stream<String> nestedQGenerationCases() {
        return Stream.of(
                "(_deref_qbuc1)_derefidx_vbuyy=vbuaa",
                "(_deref_qbuz1)_derefidx_vbum2=(_deref_qbuz1)_derefidx_vbum2_bor_pbuc1_derefidx_vbuxx",
                "(_deref_qbuz1)_derefidx_vbuxx=(_deref_qbuz1)_derefidx_vbuxx_bor_pbuc1_derefidx_vbum2",
                "(_deref_qbuz1)_derefidx_vbuxx=(_deref_qbuz1)_derefidx_vbuxx_bor_pbuc1_derefidx_vbuyy",
                "(_deref_qwuc1)_derefidx_vbuyy=vwuc2",
                "(_deref_qwuc1)_derefidx_vbuyy=vwum1",
                "(qbuc1_derefidx_vbuxx)_derefidx_vbuc2=vbuaa",
                "(qbuc1_derefidx_vbuyy)_derefidx_(pbuc2_derefidx_vbuxx)=vbuz1",
                "(qwuz1_derefidx_vbuyy)_derefidx_vbuc2=pwuz1_derefidx_vbuc2"
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nestedQGenerationCases")
    void generatesFragmentAndPrintsResult(String signature) {
        AsmFragmentSignature parsed = AsmFragmentSignature.parse(signature);
        assertNotNull(parsed, "signature parse failed: " + signature);

        AsmFragmentTemplate generated = AsmFragmentTableGenerator.generate(parsed, TargetCpu.MOS6502);

        System.out.println("=== FRAGMENT SIGNATURE ===");
        System.out.println(signature);
        System.out.println("=== GENERATED FRAGMENT ===");
        System.out.println(generated == null ? "<null>" : generated.getBody());

        assertNotNull(generated, "table generator returned null for " + signature);
    }
}


