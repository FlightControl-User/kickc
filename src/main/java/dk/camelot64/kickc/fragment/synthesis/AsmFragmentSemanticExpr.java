package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.model.operators.OperatorUnary;

/**
 * Minimal semantic-expression layer for synthesis.
 * <p>
 * This batch only models the unary forms we need to normalize today:
 * direct access, byte extraction, and transparent casts.
 */
sealed interface AsmFragmentSemanticExpr permits
        AsmFragmentSemanticExpr.Access,
        AsmFragmentSemanticExpr.ByteExtract,
        AsmFragmentSemanticExpr.TransparentCast {

    /** A direct loadable/storable semantic access. */
    record Access(AsmFragmentSemanticAccess access) implements AsmFragmentSemanticExpr {
    }

    /** Extract one byte from a wider source access. */
    record ByteExtract(AsmFragmentSemanticAccess sourceAccess, int byteOffset) implements AsmFragmentSemanticExpr {
    }

    /** A cast that is semantically transparent for the current synthesis step. */
    record TransparentCast(OperatorUnary operator, AsmFragmentSemanticExpr operand) implements AsmFragmentSemanticExpr {
    }
}

