package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * Isolated tester for Q-prefix (double-indirect pointer) fragment signatures.
 *
 * <p>Each signature is exercised in both {@code c1} (absolute pointer-of-pointer constant)
 * and {@code z1} (zero-page pointer-of-pointer) addressing variants. The test asserts that
 * {@link AsmFragmentTableGenerator#generate} produces a non-null template; on failure the
 * full edge-relevance probe listing (as produced by {@link FragmentEdgeRelevanceProbe}) is
 * embedded in the failure message to drive solver fixes.
 *
 * <p>These tests are expected to fail until the graph solver learns the missing edges for
 * double-indirect pointer addressing modes.
 */
public class TestQPrefixFragmentSolver {

    /** Pairs of (c1-variant, z1-variant) Q-prefix signatures. */
    private static final String[][] Q_PREFIX_PAIRS = new String[][] {
            // Store A through a pointer-of-pointer, indexed by Y.
            // Hand-coded reference exists for the c1 form; z1 is the mirror.
            { "(_deref_qbuc1)_derefidx_vbuyy=vbuaa",
              "(_deref_qbuz1)_derefidx_vbuyy=vbuaa" },

            // Store A through a pointer-of-pointer (no index).
            { "_deref_(_deref_qbuc1)=vbuaa",
              "_deref_(_deref_qbuz1)=vbuaa" },

            // Load A through a pointer-of-pointer, indexed by Y.
            { "vbuaa=(_deref_qbuc1)_derefidx_vbuyy",
              "vbuaa=(_deref_qbuz1)_derefidx_vbuyy" },

            // Load A through a pointer-of-pointer (no index).
            { "vbuaa=_deref_(_deref_qbuc1)",
              "vbuaa=_deref_(_deref_qbuz1)" },

            // Word-sized variant: store/load word through pointer-of-pointer.
            { "(_deref_qwuc1)_derefidx_vbuyy=vwuc2",
              "(_deref_qwuz1)_derefidx_vbuyy=vwuc2" },

            // Fused read-modify-write OR through a Q-prefix pointer, with cross-indexed RHS load.
            // RHS indexes the second operand `pbuc1` via X or M2; LHS index varies among M2/X/Y.
            { "(_deref_qbuc1)_derefidx_vbum2=(_deref_qbuc1)_derefidx_vbum2_bor_pbuc1_derefidx_vbuxx",
              "(_deref_qbuz1)_derefidx_vbum2=(_deref_qbuz1)_derefidx_vbum2_bor_pbuc1_derefidx_vbuxx" },
            { "(_deref_qbuc1)_derefidx_vbuxx=(_deref_qbuc1)_derefidx_vbuxx_bor_pbuc1_derefidx_vbum2",
              "(_deref_qbuz1)_derefidx_vbuxx=(_deref_qbuz1)_derefidx_vbuxx_bor_pbuc1_derefidx_vbum2" },
            { "(_deref_qbuc1)_derefidx_vbuxx=(_deref_qbuc1)_derefidx_vbuxx_bor_pbuc1_derefidx_vbuyy",
              "(_deref_qbuz1)_derefidx_vbuxx=(_deref_qbuz1)_derefidx_vbuxx_bor_pbuc1_derefidx_vbuyy" },

            // Store A through a pointer obtained by indexing a constant pointer table by X,
            // then indexed by another constant (C2). c1 form only — z1 mirror has no natural
            // form (zero-page pointers aren't indexed by a single constant byte table the same way),
            // so we mirror onto z1 by swapping the outer base to z1 still indexed by X.
            { "(qbuc1_derefidx_vbuxx)_derefidx_vbuc2=vbuaa",
              "(qbuz1_derefidx_vbuxx)_derefidx_vbuc2=vbuaa" },
    };

    @TestFactory
    Stream<DynamicTest> qPrefixSignaturesSolveOnMos6502() {
        List<DynamicTest> tests = new ArrayList<>();
        for (String[] pair : Q_PREFIX_PAIRS) {
            for (String signature : pair) {
                tests.add(DynamicTest.dynamicTest(
                        "mos6502: " + signature,
                        () -> assertSignatureSolves(signature, TargetCpu.MOS6502)));
            }
        }
        return tests.stream();
    }

    private static void assertSignatureSolves(String signature, TargetCpu cpu) {
        FragmentEdgeRelevanceProbe.Analysis analysis =
                FragmentEdgeRelevanceProbe.analyze(signature, cpu);
        if (analysis.generatedTemplate()) {
            return;
        }

        StringBuilder msg = new StringBuilder();
        msg.append("AsmFragmentTableGenerator returned null for Q-prefix signature\n");
        msg.append("  signature : ").append(signature).append('\n');
        msg.append("  cpu       : ").append(cpu.getName()).append('\n');
        if (analysis.stats() != null) {
            msg.append("  goal kind : ").append(analysis.stats().kind()).append('\n');
            msg.append("  stats     : edgesEvaluated=").append(analysis.stats().edgesEvaluated())
                    .append(" edgesAccepted=").append(analysis.stats().edgesAccepted())
                    .append(" expanded=").append(analysis.stats().expanded())
                    .append(" budgetExhausted=").append(analysis.stats().budgetExhausted())
                    .append('\n');
        }
        msg.append("  considered edges : ").append(analysis.consideredEdges().size()).append('\n');
        msg.append("  chosen edges     : ").append(analysis.chosenEdges().size()).append('\n');
        msg.append("---- edge_relevance_begin ----\n");
        for (String line : FragmentEdgeRelevanceProbe.renderEdgeRelevanceLines(
                signature,
                analysis.consideredEdges(),
                analysis.chosenEdges(),
                analysis.stats(),
                false)) {
            msg.append(line).append('\n');
        }
        msg.append("---- edge_relevance_end ----\n");
        fail(msg.toString());
    }
}
