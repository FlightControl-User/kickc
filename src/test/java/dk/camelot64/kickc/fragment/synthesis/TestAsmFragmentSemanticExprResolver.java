package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.operators.Operators;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TestAsmFragmentSemanticExprResolver {

    @Test
    void cast_byte_over_byte_variable_normalizes_to_access() {
        AsmFragmentSignatureExpr expr = new AsmFragmentSignatureExpr.Unary(
                Operators.CAST_BYTE,
                new AsmFragmentSignatureExpr.Variable("vbuaa", null));

        AsmFragmentSemanticExpr semanticExpr = AsmFragmentTableGenerator.resolveSemanticExpr(expr);

        assertInstanceOf(AsmFragmentSemanticExpr.Access.class, semanticExpr);
        AsmFragmentSemanticAccess access = ((AsmFragmentSemanticExpr.Access) semanticExpr).access();
        assertEquals(AsmFragmentGeneratorLocation.REG_A, access.location);
    }

    @Test
    void cast_byte_over_byte_extract_preserves_normalized_byte_extract() {
        AsmFragmentSignatureExpr expr = new AsmFragmentSignatureExpr.Unary(
                Operators.CAST_BYTE,
                new AsmFragmentSignatureExpr.Unary(
                        Operators.BYTE1,
                        new AsmFragmentSignatureExpr.Variable("vwum1", null)));

        AsmFragmentSemanticExpr semanticExpr = AsmFragmentTableGenerator.resolveSemanticExpr(expr);

        assertInstanceOf(AsmFragmentSemanticExpr.ByteExtract.class, semanticExpr);
        AsmFragmentSemanticExpr.ByteExtract byteExtract = (AsmFragmentSemanticExpr.ByteExtract) semanticExpr;
        assertEquals(1, byteExtract.byteOffset());
        assertEquals(AsmFragmentGeneratorLocation.MEMORY, byteExtract.sourceAccess().location);
        assertEquals("m1", byteExtract.sourceAccess().binding);
    }
}

