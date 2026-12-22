package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.Operators;
import dk.camelot64.kickc.model.types.SymbolType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class TestFragmentGoalBuilderVectors {
    private final FragmentGoalBuilder goals = new FragmentGoalBuilder(TargetCpu.MOS6502);
    private final AsmFragmentSignatureExpr.Variable dst = new AsmFragmentSignatureExpr.Variable("vdum1", SymbolType.DWORD);
    private final AsmFragmentSignatureExpr.Variable value = new AsmFragmentSignatureExpr.Variable("vbuz2", SymbolType.BYTE);
    private final AsmFragmentSignatureExpr effect = new AsmFragmentSignatureExpr.Memset(value);

    @Test
    void unsupportedHalfCannotBecomeAWordOrDword() {
        for (var operator : java.util.List.of(Operators.WORD, Operators.DWORD)) {
            assertNull(goals.buildWideBinaryAssignmentGoal(dst, new AsmFragmentSignatureExpr.Binary(operator, value, effect)));
            assertNull(goals.buildWideBinaryAssignmentGoal(dst, new AsmFragmentSignatureExpr.Binary(operator, effect, value)));
        }
    }

    @Test
    void makeLongRequiresFourScalarBytes() {
        assertNotNull(goals.buildWideMakelong4Goal(dst, new AsmFragmentSignatureExpr.Makelong4(value, value, value, value)));
        assertNull(goals.buildWideMakelong4Goal(dst, new AsmFragmentSignatureExpr.Makelong4(value, value, effect, value)));
    }
}
