package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGraphPolicy;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestIndexedScalarArithmetic {
    private static final String INDIRECT = "pbuz1_derefidx_vbuyy";
    private static final String ADD = INDIRECT + "=" + INDIRECT + "_plus_vbuaa";
    private static final String NESTED = "_deref_(_deref_qbuc1)=_deref_(_deref_qbuc1)_plus_vbuaa";
    private static final Path OUTPUT = Path.of("target/fragment-verification/indexed-scalar");

    @Test
    void directArithmeticPreservesTheIndexAndBothOperandOrders() throws IOException {
        var signatures = List.of(ADD, INDIRECT + "=vbuaa_minus_" + INDIRECT,
                INDIRECT + "=" + INDIRECT + "_minus_vbuaa", NESTED);
        Mos6502CorpusVerifier.verifyGenerated(signatures, OUTPUT.resolve("ordinary"));
        // The destination may be one of the bytes of its own pointer. The single
        // store must follow both the pointer read and the operand read.
        Mos6502CorpusVerifier.verify(signatures.subList(0, 3), OUTPUT.resolve("alias"), false, input -> {
            int pointer = SignatureInputs.address("z1");
            int base = pointer + (input.sample & 1) - input.y;
            input.before[pointer] = (byte) base;
            input.before[pointer + 1] = (byte) (base >>> 8);
        });
    }

    @Test
    void directAndNestedSchedulesRespectProtectedRegisters() {
        assertNotNull(AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(ADD), TargetCpu.MOS6502));
        var direct = FragmentAStarSolver.solveGoal(FragmentAStarSolver.lastGoal(),
                FragmentGraphPolicy.withProtected(ResourceNode.X, ResourceNode.Y));
        assertNotNull(direct);
        assertEquals(5, direct.bytes());
        assertFalse(direct.clobber().isRegisterX() || direct.clobber().isRegisterY());

        assertNotNull(AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(NESTED), TargetCpu.MOS6502));
        var nested = FragmentAStarSolver.solveGoal(FragmentAStarSolver.lastGoal(),
                FragmentGraphPolicy.withProtected(ResourceNode.X));
        assertNotNull(nested);
        assertEquals(17, nested.bytes());
        assertFalse(nested.clobber().isRegisterX());
    }
}
